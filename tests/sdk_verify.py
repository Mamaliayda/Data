"""CI acceptance: execute only our RPYC (no source) with the unmodified Ren'Py SDK."""
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / 'app/src/main/assets/python'))
import bridge

sdk = Path(sys.argv[1]).resolve()
reports = ROOT / 'test-reports'
reports.mkdir(exist_ok=True)
receipt = reports / 'sdk-verified.json'
receipt.unlink(missing_ok=True)
with tempfile.TemporaryDirectory() as tmp:
    project = Path(tmp)
    game = project / 'game'
    game.mkdir()
    marker = project / 'executed.txt'
    # Compile the reported screen-language constructs as a second source, then
    # delete it. The real SDK must unpickle real display callables and render it.
    screen_source = game / 'x-menus.rpy'
    screen_source.write_text((ROOT / 'tests/fixtures/screen-menus.rpy').read_text())
    screen_result = json.loads(bridge.compile_file(str(screen_source), logical_name='x-menus.rpy'))
    assert screen_result['ok'], screen_result
    screen_source.unlink()
    screen_hash = hashlib.sha256((game / 'x-menus.rpyc').read_bytes()).hexdigest()
    import struct
    import zlib
    image = game / 'gui/mag/paper.png'
    image.parent.mkdir(parents=True)
    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))
    image.write_bytes(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', 1, 1, 8, 2, 0, 0, 0))
                      + chunk(b'IDAT', zlib.compress(b'\x00\x22\x33\x44')) + chunk(b'IEND', b''))
    source = game / 'script.rpy'
    source.write_text(f'''define e = Character("E")
default value = 0
image black = Solid("#000")
transform faded:
    alpha 0.5
    linear 0.1 alpha 1.0
label start:
    window hide
    call increment
    if value != 3:
        $ raise Exception("compiled flow is wrong")
    show screen regression_menu(items=list(range(8)))
    hide screen regression_menu
    call screen expression "regression_menu" pass (items=list(range(8)))
    if _return != 2:
        $ raise Exception("screen inline Python/Return did not execute correctly")
    $ renpy.say(e, "Compiled dialogue", interact=False)
    $ open({str(marker)!r}, "w").write("executed with SDK")
    $ renpy.quit()
label increment:
    while value < 3:
        $ value += 1
    return
''')
    result = json.loads(bridge.compile_file(str(source)))
    assert result['ok'], result
    assert not marker.exists(), 'Compiler executed input Python!'
    source.unlink()  # The SDK must load our RPYC, not recompile the source.
    output = game / 'script.rpyc'
    before = hashlib.sha256(output.read_bytes()).hexdigest()
    env = dict(os.environ, SDL_AUDIODRIVER='dummy', RENPY_RENDERER='sw', LIBGL_ALWAYS_SOFTWARE='1')
    run = subprocess.run([str(sdk / 'renpy.sh'), str(project)], env=env,
                         capture_output=True, text=True, timeout=120)
    text = run.stdout + '\n' + run.stderr
    for filename in ('log.txt', 'traceback.txt', 'errors.txt'):
        path = project / filename
        if path.exists(): text += '\n' + filename + '\n' + path.read_text(errors='replace')
    (reports / 'sdk-execution.txt').write_text(text)
    print(text[-10000:])
    assert run.returncode == 0, run.returncode
    assert marker.read_text() == 'executed with SDK'
    assert not list(game.glob('*.rpy')), 'Source unexpectedly present'
    assert before == hashlib.sha256(output.read_bytes()).hexdigest(), 'SDK rewrote compiled output'
    assert screen_hash == hashlib.sha256((game / 'x-menus.rpyc').read_bytes()).hexdigest()
    receipt.write_text(json.dumps({'sdk': '8.3.7', 'executed': True, 'source_deleted': True,
                                   'screen_return': 2, 'rpyc_unchanged': True}))
    print('SDK 8.3.7 rendered screen, evaluated inline Python and returned rows=2.')
    print('SDK 8.3.7 executed our source-free RPYC: flow, Python, dialogue and ATL load verified.')
