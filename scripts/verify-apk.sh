#!/usr/bin/env bash
set -euo pipefail
apk=${1:-app/build/outputs/apk/debug/app-debug.apk}
mkdir -p test-reports
# Pin the verifier to SDK build tools installed explicitly by the workflow.
tools="$ANDROID_HOME/build-tools/35.0.0"
unzip -t "$apk" > test-reports/apk-zip.txt
"$tools/apksigner" verify --verbose --print-certs "$apk" | tee test-reports/apk-signature.txt
"$tools/zipalign" -c -P 16 -v 4 "$apk" > test-reports/apk-alignment.txt
"$tools/aapt" dump badging "$apk" | tee test-reports/apk-badging.txt
python - "$apk" <<'PY'
import hashlib, json, pathlib, sys, zipfile
p = pathlib.Path(sys.argv[1])
with zipfile.ZipFile(p) as z:
    names = z.namelist()
    assert 'AndroidManifest.xml' in names
    assert 'classes.dex' in names
    abis = sorted({n.split('/')[1] for n in names if n.startswith('lib/') and n.endswith('.so')})
    assert 'arm64-v8a' in abis, abis
    assert 'x86_64' in abis, abis
receipt = {'file': p.name, 'bytes': p.stat().st_size, 'sha256': hashlib.sha256(p.read_bytes()).hexdigest(), 'abis': abis}
pathlib.Path('test-reports/apk-receipt.json').write_text(json.dumps(receipt, indent=2))
pathlib.Path(str(p) + '.sha256').write_text(receipt['sha256'] + '  ' + p.name + '\n')
print(receipt)
PY
