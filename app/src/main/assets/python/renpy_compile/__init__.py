"""Isolate real Ren'Py modules from unrpyc's fake `renpy` package. Serial API only."""
import importlib
import sys
import threading
from pathlib import Path

LOCK = threading.RLock()
_modules = {}


def _owned(name):
    return name == 'renpy' or name.startswith('renpy.') or name == 'pygame_sdl2'


def compile_text(source, logical_name):
    global _modules
    with LOCK:
        saved = {k: v for k, v in list(sys.modules.items()) if _owned(k)}
        for name in saved:
            del sys.modules[name]
        old_path = sys.path[:]
        # unrpyc installs a meta-path finder which otherwise creates fake submodules.
        old_meta = sys.meta_path[:]
        sys.meta_path[:] = [f for f in old_meta if not type(f).__module__.endswith('.magic')]
        try:
            sys.modules.update(_modules)
            sys.path.insert(0, str(Path(__file__).parent / 'vendor'))
            runtime = importlib.import_module('.runtime', __name__)
            return runtime.compile_source(source, logical_name)
        finally:
            _modules = {k: v for k, v in list(sys.modules.items()) if _owned(k)}
            for name in _modules:
                del sys.modules[name]
            sys.modules.update(saved)
            sys.path[:] = old_path
            sys.meta_path[:] = old_meta
