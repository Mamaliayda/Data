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
with tempfile.TemporaryDirectory() as tmp:
    project = Path(tmp)
    game = project / 'game'
    game.mkdir()
    marker = project / 'executed.txt'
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
    print('SDK 8.3.7 executed our source-free RPYC: flow, Python, dialogue and ATL load verified.')
