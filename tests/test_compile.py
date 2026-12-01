import json
import os
from pathlib import Path
import struct
import sys
import tempfile
import unittest
import zlib

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / 'app/src/main/assets/python'))
import bridge

SOURCE = '''define e = Character("E")
default count = 0
image solid = Solid("#000")
transform faded:
    alpha 0.5
label start:
    window show
    play music "theme.ogg"
    e "سلام"
    menu:
        "بله":
            $ count = 1
        "نه":
            pass
    if count:
        call sub
    else:
        jump end
    while count < 3:
        $ count += 1
    scene solid
    show solid at faded
    hide solid
    with dissolve
    pause 0.1
    stop music
label end:
    return
label sub:
    return
'''

class CompileTests(unittest.TestCase):
    def test_compile_roundtrip_and_switch_engines(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / 'script.rpy'
            for _ in range(3):
                path.write_text(SOURCE)
                result = json.loads(bridge.compile_file(str(path), logical_name='nested/script.rpy'))
                self.assertTrue(result['ok'], result)
                blob = path.with_suffix('.rpyc').read_bytes()
                self.assertEqual(blob[:10], b'RENPY RPC2')
                for slot in (1, 2):
                    number, start, length = struct.unpack_from('<III', blob, 10 + (slot-1)*12)
                    self.assertEqual(slot, number)
                    self.assertTrue(zlib.decompress(blob[start:start+length]))
                decoded = json.loads(bridge.convert(str(path.with_suffix('.rpyc'))))
                self.assertTrue(decoded['ok'], decoded)
                self.assertIn('label start:', path.read_text())
                self.assertIn('play music', path.read_text())

    def test_screen_statement_argument_parsers(self):
        source = '''label start:
    show screen test(1, caption="hello") nopredict with dissolve
    show screen expression "test" pass (2, caption="world") zorder 5 as preview
    hide screen test
    call screen test(items=list(range(8)))
    call screen expression "test" pass (items=[1, 2])
    return
'''
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / 'x-script.rpy'
            for _ in range(2):
                path.write_text(source)
                result = json.loads(bridge.compile_file(str(path), logical_name='x-script.rpy'))
                self.assertTrue(result['ok'], result)
                decoded = json.loads(bridge.convert(str(path.with_suffix('.rpyc'))))
                self.assertTrue(decoded['ok'], decoded)
                self.assertIn('call screen', path.read_text())

    def test_compiler_diagnostics_identify_installed_engine(self):
        with tempfile.TemporaryDirectory() as tmp:
            p = Path(tmp) / 'x-script.rpy'
            p.write_text('label broken\n')
            result = json.loads(bridge.compile_file(str(p)))
            self.assertFalse(result['ok'])
            self.assertIn('parser2-exports-fix', result['error'])
            self.assertIn('Traceback', result['log'])
            self.assertIn('compile_source', result['log'])
            p.write_text('label start:\n    call screen test(1)\n    return\n')
            result = json.loads(bridge.compile_file(str(p)))
            self.assertTrue(result['ok'], result)
            self.assertIn('parser2-exports-fix', result['log'])

    def test_call_screen_on_cold_python_start(self):
        import subprocess
        code = """
import json, sys
from pathlib import Path
sys.path.insert(0, sys.argv[1])
import bridge
p = Path(sys.argv[2])
p.write_text('label start:\\n    call screen menu(items=[1, 2])\\n    return\\n')
r = json.loads(bridge.compile_file(str(p), logical_name='x-script.rpy'))
assert r['ok'], r
"""
        with tempfile.TemporaryDirectory() as tmp:
            run = subprocess.run([sys.executable, '-c', code,
                                  str(ROOT / 'app/src/main/assets/python'), str(Path(tmp) / 'x-script.rpy')],
                                 capture_output=True, text=True)
            self.assertEqual(run.returncode, 0, run.stdout + run.stderr)

    def test_standard_screens_roundtrip_without_local_display_stubs(self):
        source = (ROOT / 'tests/fixtures/screen-menus.rpy').read_text()
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / 'x-menus.rpy'
            for _ in range(2):
                path.write_text(source)
                result = json.loads(bridge.compile_file(str(path), logical_name='x-menus.rpy'))
                self.assertTrue(result['ok'], result)
                blob = path.with_suffix('.rpyc').read_bytes()
                for slot in (1, 2):
                    _, start, length = struct.unpack_from('<III', blob, 10 + (slot-1)*12)
                    payload = zlib.decompress(blob[start:start+length])
                    self.assertNotIn(b'renpy_compile', payload)
                    self.assertNotIn(b'_Dummy', payload)
                decoded = json.loads(bridge.convert(str(path.with_suffix('.rpyc'))))
                self.assertTrue(decoded['ok'], decoded)
                self.assertIn('screen regression_menu', path.read_text())
                self.assertIn('add EXTRAS_BG', path.read_text())
                self.assertIn('rows = max', path.read_text())

    def test_screen_syntax_is_checked_not_executed(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / 'x-menus.rpy'
            marker = Path(tmp) / 'not-executed'
            path.write_text(f'screen probe():\n    $ open({str(marker)!r}, "w").write("bad")\n')
            self.assertTrue(json.loads(bridge.compile_file(str(path)))['ok'])
            self.assertFalse(marker.exists())
            for source in ('screen probe():\n    $ rows =\n',
                           'screen probe():\n    definitely_unknown_child 1\n'):
                path.write_text(source)
                result = json.loads(bridge.compile_file(str(path)))
                self.assertFalse(result['ok'], result)
                self.assertRegex(result['error'], r'line 2|:2:')

    def test_invalid_syntax_line_and_no_partial_output(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / 'bad.rpy'
            for source in ('label start\n    return\n', 'label start:\n    $ x =\n'):
                path.write_text(source)
                result = json.loads(bridge.compile_file(str(path)))
                self.assertFalse(result['ok'], result)
                self.assertRegex(result['error'], r'line [12]|:[12]:')
                self.assertFalse(path.with_suffix('.rpyc').exists())

    def test_duplicate_labels_and_newer_python_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / 'bad.rpy'
            for source in ('label x:\n    return\nlabel x:\n    return\n',
                           'label start:\n    python:\n        match 1:\n            case 1: pass\n'):
                path.write_text(source)
                self.assertFalse(json.loads(bridge.compile_file(str(path)))['ok'])

    def test_unsupported_and_version_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / 'bad.rpy'
            for source in ('python early:\n    x = 1\n', 'layeredimage x:\n    always "x"\n'):
                path.write_text(source)
                self.assertFalse(json.loads(bridge.compile_file(str(path)))['ok'])
            self.assertFalse(json.loads(bridge.compile_file(str(path), '7'))['ok'])

    def test_no_execution_and_existing_output_preserved_on_failure(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / 'safe.rpy'
            marker = Path(tmp) / 'must-not-exist'
            path.write_text(f'init python:\n    open({str(marker)!r}, "w").write("unsafe")\nlabel start:\n    return\n')
            result = json.loads(bridge.compile_file(str(path)))
            self.assertTrue(result['ok'], result)
            self.assertFalse(marker.exists())
            old = path.with_suffix('.rpyc').read_bytes()
            path.write_text('label broken\n')
            self.assertFalse(json.loads(bridge.compile_file(str(path)))['ok'])
            self.assertEqual(old, path.with_suffix('.rpyc').read_bytes())
