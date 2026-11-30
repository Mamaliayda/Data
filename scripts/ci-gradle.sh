#!/usr/bin/env bash
set -uo pipefail
mkdir -p test-reports
./gradlew "$@" --stacktrace --info 2>&1 | tee "test-reports/gradle-$1.log"
status=${PIPESTATUS[0]}
if [ "$status" -ne 0 ]; then
  python - "$1" <<'PY'
import pathlib, sys
lines = pathlib.Path('test-reports/gradle-' + sys.argv[1] + '.log').read_text().splitlines()
interesting = [x for x in lines if any(k in x for k in ('e: ', 'Could not', 'Caused by:', 'failed', 'What went wrong', 'requires', 'Minimum supported', 'not found', '> '))]
message = '\n'.join(interesting)[-3500:]
print('::error::' + message.replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A'))
PY
fi
exit "$status"
