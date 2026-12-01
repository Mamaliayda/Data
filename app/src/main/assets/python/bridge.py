"""Serial JSON bridge. Never execute game code; compilation uses the parser subset only."""
import json
import traceback
ENGINE_BUILD = "parser2-exports-fix"
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent / "unrpyc"))
import unrpyc


def convert(path, try_harder=False, init_offset=True):
    ctx = unrpyc.Context()
    source = Path(path)
    target = source.with_suffix('.rpy')
    try:
        if source.suffix.lower() != '.rpyc':
            raise ValueError('پسوند ورودی باید rpyc باشد')
        if source.stat().st_size > 32 * 1024 * 1024:
            raise ValueError('فایل بزرگ‌تر از محدودیت ۳۲ مگابایت است')
        unrpyc.decompile_rpyc(source, ctx, overwrite=True,
                             try_harder=bool(try_harder), init_offset=bool(init_offset))
        return json.dumps({'ok': ctx.state == 'ok', 'output': str(target),
                           'log': '\n'.join(ctx.log_contents), 'error': ''}, ensure_ascii=False)
    except Exception as exc:
        target.unlink(missing_ok=True)
        return json.dumps({'ok': False, 'output': '', 'log': '\n'.join(ctx.log_contents),
                           'error': type(exc).__name__ + ': ' + str(exc)}, ensure_ascii=False)


from renpy_compile import LOCK
_original_convert = convert

def convert(path, try_harder=False, init_offset=True):
    with LOCK:
        return _original_convert(path, try_harder, init_offset)


def compile_file(path, target_version='8.3.7', logical_name='script.rpy'):
    source = Path(path)
    target = source.with_suffix('.rpyc')
    temp = target.with_suffix('.rpyc.tmp')
    try:
        if target_version != '8.3.7':
            raise ValueError('فقط هدف Ren’Py 8.3.7 پشتیبانی می‌شود؛ نسخهٔ ۷ پشتیبانی نمی‌شود')
        if source.suffix.lower() != '.rpy':
            raise ValueError('پسوند ورودی باید rpy باشد')
        if source.stat().st_size > 2 * 1024 * 1024:
            raise ValueError('حداکثر اندازهٔ سورس برای کامپایل ۲ مگابایت است')
        parts = logical_name.replace('\\', '/').split('/')
        if any(p in ('', '.', '..') for p in parts) or not logical_name.endswith('.rpy'):
            raise ValueError('مسیر نسبی سورس نامعتبر است')
        from renpy_compile import compile_text
        raw = source.read_bytes()
        text = raw.decode('utf-8-sig')
        blob = compile_text(text, 'game/' + '/'.join(parts))
        import hashlib
        blob = blob[:-16] + hashlib.md5(raw).digest()
        temp.write_bytes(blob)
        temp.replace(target)
        return json.dumps({'ok': True, 'output': str(target), 'log': ENGINE_BUILD + ' — Ren’Py 8.3.7 — کامپایل آزمایشی', 'error': ''}, ensure_ascii=False)
    except Exception as exc:
        temp.unlink(missing_ok=True)
        # Existing output is never deleted on a failed compile.
        return json.dumps({'ok': False, 'output': '',
                           'log': ENGINE_BUILD + '\n' + traceback.format_exc(),
                           'error': ENGINE_BUILD + ' — ' + type(exc).__name__ + ': ' + str(exc)}, ensure_ascii=False)
