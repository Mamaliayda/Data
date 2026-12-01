"""
Experimental Ren'Py 8.3.7 parser bootstrap; execution/display code is never used.
"""
import sys, os, types, struct, zlib, hashlib, time, traceback, collections, importlib

from pathlib import Path
RENPY_SRC = str(Path(__file__).parent / "vendor")
sys.path.insert(0, RENPY_SRC)
STUBBED = []
import renpy  # noqa: E402  (needed so submodule stubs can be attached as attributes)

def stub(name, **attrs):
    if name in sys.modules:
        return sys.modules[name]
    mod = types.ModuleType(name)
    mod.__file__ = "<stub>"
    for k, v in attrs.items():
        setattr(mod, k, v)
    sys.modules[name] = mod
    if "." in name:
        parent, _, child = name.rpartition(".")
        if parent not in sys.modules:
            try:
                importlib.import_module(parent)
            except Exception:
                pmod = types.ModuleType(parent); pmod.__path__ = []; sys.modules[parent] = pmod
                if "." in parent:
                    gp, _, gc = parent.rpartition(".")
                    if gp in sys.modules:
                        setattr(sys.modules[gp], gc, pmod)
        setattr(sys.modules[parent], child, mod)
    STUBBED.append(name)
    return mod

# 1) pure-python port of renpy/lexersupport.pyx
def _letterlike(c):
    return ('a' <= c <= 'z') or ('A' <= c <= 'Z') or ('0' <= c <= '9') or c == '_'
def match_logical_word(s, pos):
    start, len_s, c = pos, len(s), s[pos]
    if c == ' ':
        pos += 1
        while pos < len_s and s[pos] == ' ':
            pos += 1
    elif _letterlike(c):
        pos += 1
        while pos < len_s and _letterlike(s[pos]):
            pos += 1
    else:
        pos += 1
    word = s[start:pos]
    magic = (pos - start) >= 3 and word[0] == '_' and word[1] == '_'
    return word, magic, pos
stub("renpy.lexersupport", match_logical_word=match_logical_word)
stub("renpy.pydict", DictItems=type("DictItems", (), {}), find_changes=lambda *a, **k: [])

# 2) display stack stubs (only referenced at *execution* time, never at parse time)
class _Dummy(object):
    def __init__(self, *a, **k): pass
stub("renpy.display.transform", Transform=_Dummy, ATLTransform=_Dummy)
stub("renpy.display.layout", Fixed=_Dummy, Container=_Dummy, Null=_Dummy)
stub("renpy.display.predict", displayable=lambda *a, **k: None)
stub("pygame_sdl2")
class _Addable(object):
    style_prefix = None
    def add(self, d, key): raise NotImplementedError
    def close(self, d): raise NotImplementedError
    def get_layer(self): raise Exception("Operation can only be performed on a layer.")
stub("renpy.ui", Addable=_Addable)
stub("renpy.styledata.stylesets", proxy_properties={}, all_properties={}, prefix_priority={}, prefix_alts={}, prefix_search={})

# 3) import Ren'Py modules in bootstrap order
import renpy.config, renpy.object, renpy.game, renpy.py3analysis, renpy.pyanalysis, renpy.parameter, renpy.ast, renpy.atl, renpy.curry, renpy.color, renpy.easy, renpy.translation, renpy.execution, renpy.script, renpy.lexer
import renpy.revertable, renpy.rollback, renpy.scriptedit
import renpy.sl2.slparser, renpy.test.testparser, renpy.parser
from renpy.compat.pickle import dumps, loads

RPYC2_HEADER = b"RENPY RPC2"

def make_script():
    s = renpy.script.Script.__new__(renpy.script.Script)
    s.key = None
    s.namemap = {}; s.all_stmts = []; s.all_pycode = []; s.all_pyexpr = []
    s.need_analysis = []; s.record_pycode = True
    s.serial = 0
    # ScriptTranslator without its __init__ file scan (which needs renpy.exports.list_files)
    t = renpy.translation.ScriptTranslator.__new__(renpy.translation.ScriptTranslator)
    t.languages = set(); t.default_translates = {}; t.language_translates = {}
    t.chain_worklist = []; t.file_translates = collections.defaultdict(list)
    t.strings = collections.defaultdict(renpy.translation.StringTranslator)
    t.block = collections.defaultdict(list); t.early_block = collections.defaultdict(list)
    t.python = collections.defaultdict(list); t.additional_strings = collections.defaultdict(list)
    s.translator = t
    s.initcode = []; s.loaded_scripts = set(); s.load_languages = set()
    s.backup_list = []; s.duplicate_labels = []; s.digest = None
    renpy.game.script = s
    # A minimal execution context (the lexer only needs .init_phase); the real
    # Context.__init__ needs the display stack (ShownImageInfo/SceneLists).
    ctx = renpy.execution.Context.__new__(renpy.execution.Context)
    ctx.current = None; ctx.init_phase = False; ctx.rollback = False
    ctx.dynamic_stack = [{}]; ctx.info = renpy.revertable.RevertableObject()
    ctx.translate_language = None; ctx.translate_identifier = None
    renpy.game.contexts = [ctx]
    return s

# Only these two bundled, trusted registration modules are evaluated. Their execute/lint
# callbacks are never called; game-provided Python is NEVER evaluated by this compiler.
import renpy.statements
_handlers = []
exports = types.ModuleType('renpy.exports')
# Trusted common statement parsers use the script-facing renpy namespace.
# In particular show/call screen delegates argument parsing to this real parser.
exports.parser = renpy.parser
exports.register_statement = renpy.statements.register
exports.push_error_handler = lambda h: _handlers.append(h)
exports.pop_error_handler = lambda: _handlers.pop()
def parse_error(message):
    if _handlers:
        _handlers[-1](message)
    raise ValueError(message)
exports.error = parse_error
renpy.exports = exports
sys.modules['renpy.exports'] = exports
for _name in ('000statements.rpy.py', '000window.rpy.py'):
    _path = Path(__file__).parent / _name
    exec(compile(_path.read_text(encoding='utf-8'), str(_path), 'exec'),
         {'renpy': exports, 'config': renpy.config})

# Names extracted from Ren'Py 8.3.7 display/transform.py and common/000atl.rpy.
# Only membership is used by the parser; no display/runtime interpolation executes.
import json
import ast as python_ast
_atl_names = json.loads((Path(__file__).parent / 'atl_names.json').read_text())
renpy.atl.PROPERTIES.update(dict.fromkeys(_atl_names['properties']))
renpy.atl.warpers.update(dict.fromkeys(_atl_names['warpers']))

# Register standard SL2 using the unmodified upstream declarations. Every
# display callable is a pickle GLOBAL with its real engine module/name. These
# stand-ins are NEVER instantiated/executed; the SDK resolves the real callable.
def _no_display(*args, **kwargs):
    raise RuntimeError('Display execution is forbidden in the compiler')

def _display_symbol(module_name, name):
    module = sys.modules.get(module_name) or stub(module_name)
    value = type(name, (), {'__module__': module_name, '__init__': _no_display})
    setattr(module, name, value)
    return value

_DISPLAY_SYMBOLS = {
    'renpy.display.layout': ['Container', 'Null', 'MultiBox', 'Grid', 'Side', 'Window', 'NearRect'],
    'renpy.display.behavior': ['Timer', 'Input', 'Button', 'Bar', 'MouseArea', 'OnEvent', 'DismissBehavior', 'AreaPicker'],
    'renpy.display.motion': ['Transform'],
    'renpy.display.dragdrop': ['Drag', 'DragGroup'],
    'renpy.text.text': ['Text'],
    'renpy.ui': ['_key', '_imagebutton', '_textbutton', '_label', '_bar', '_vbar', '_hbar', '_viewport', '_vpgrid', '_imagemap', '_hotspot', '_hotbar'],
}
for _module, _names in _DISPLAY_SYMBOLS.items():
    for _name in _names:
        _display_symbol(_module, _name)
import renpy.sl2.sldisplayables
renpy.sl2.slparser.init()

SUPPORTED = {'Screen', 'Init', 'Define', 'Default', 'Label', 'Say', 'Menu', 'If', 'While',
             'Jump', 'Call', 'Return', 'Pass', 'Scene', 'Show', 'Hide', 'With',
             'Image', 'Transform', 'Python', 'UserStatement', 'Translate',
             'EndTranslate', 'TranslateString', 'TranslateBlock', 'TranslateEarlyBlock'}

class CompileError(ValueError):
    pass


def compile_source(source, logical_name):
    """Return RPYC2 bytes, with no Python bytecode and no game code execution."""
    # Rebind explicitly on each invocation after namespace restoration. Never
    # use generic missing-attribute stubs for this parse-time dependency.
    exports.parser = renpy.parser
    renpy.exports = exports
    script = make_script()
    renpy.parser.parse_errors = []
    renpy.parser.deferred_parse_errors = collections.defaultdict(list)
    try:
        stmts = renpy.parser.parse(logical_name, filedata=source)
        if renpy.parser.parse_errors:
            raise CompileError('\n'.join(str(e) for e in renpy.parser.parse_errors[:20]))
        if renpy.parser.deferred_parse_errors:
            raise CompileError(str(dict(renpy.parser.deferred_parse_errors)))
        labels = set()
        for node in renpy.script.collapse_stmts(stmts):
            kind = type(node).__name__
            if kind == 'Label':
                if node.name in labels:
                    raise CompileError(f'{logical_name}:{node.linenumber}: duplicate label {node.name}')
                labels.add(node.name)
            if kind not in SUPPORTED:
                raise CompileError(f'{logical_name}:{node.linenumber}: {kind} در کامپایل آزمایشی پشتیبانی نمی‌شود')
        # Python syntax only. compile() builds a code object but does not execute it.
        for code in script.all_pycode:
            try:
                mode = 'eval' if code.mode == 'eval' else 'exec'
                tree = python_ast.parse(code.source, filename=logical_name, mode=mode, feature_version=(3, 9))
                compile(tree, logical_name, mode)
            except SyntaxError as exc:
                line = code.location[1] + (exc.lineno or 1) - 1
                raise CompileError(f'{logical_name}:{line}: {exc.msg}') from exc
        for expr in script.all_pyexpr:
            try:
                tree = python_ast.parse(str(expr), filename=logical_name, mode='eval', feature_version=(3, 9))
                compile(tree, logical_name, 'eval')
            except SyntaxError as exc:
                raise CompileError(f'{logical_name}:{expr.linenumber}: {exc.msg}') from exc
        script.assign_names(stmts, logical_name)
        data = {'version': renpy.script_version, 'key': 'unlocked',
                'deferred_parse_errors': dict(renpy.parser.deferred_parse_errors)}
        before = dumps((data, stmts))
        script.static_transforms(stmts)
        after = dumps((data, stmts))
        blobs = [zlib.compress(before, 3), zlib.compress(after, 3)]
        start = 10 + 3 * 12
        table = []
        for slot, blob in enumerate(blobs, 1):
            table.append(struct.pack('<III', slot, start, len(blob)))
            start += len(blob)
        return (RPYC2_HEADER + b''.join(table) + bytes(12) + b''.join(blobs)
                + hashlib.md5(source.encode('utf-8')).digest())
    finally:
        # Avoid retaining ASTs and source between files in a long-lived Android VM.
        renpy.game.script = None
        renpy.parser.parse_errors = []
        renpy.parser.deferred_parse_errors = collections.defaultdict(list)
        renpy.scriptedit.lines.clear()
