"""Serial, JSON-only bridge. Never execute game code or import the real Ren'Py engine."""
import json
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
