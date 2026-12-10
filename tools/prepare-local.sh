#!/usr/bin/env bash
set -euo pipefail
if [ "$#" -ne 2 ]; then
  echo "Usage: bash tools/prepare-local.sh /path/to/DaFit.xapk /path/to/Arogya.apk" >&2
  exit 2
fi
XAPK="$(realpath "$1")"
AROGYA="$(realpath "$2")"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
umask 077
mkdir -p inputs/splits
python3 tools/inspect_inputs.py "$XAPK" "$AROGYA" > inputs/inspection.json
python3 - "$XAPK" <<'PY'
import sys, zipfile, pathlib, shutil
with zipfile.ZipFile(sys.argv[1]) as z:
    for n in z.namelist():
        if n.endswith(".apk"):
            with z.open(n) as src, open(pathlib.Path("inputs/splits") / pathlib.Path(n).name, "wb") as dst:
                shutil.copyfileobj(src, dst)
PY
for tool in apktool jadx; do
  command -v "$tool" >/dev/null || { echo "Missing $tool; install it locally before decoding." >&2; exit 1; }
done
apktool d -f inputs/splits/com.crrepa.band.dafit.apk -o inputs/dafit-decoded
jadx --no-res -d inputs/dafit-java inputs/splits/com.crrepa.band.dafit.apk
jadx --no-res -d inputs/arogya-java "$AROGYA"
echo "Private local inspection and decompilation complete. No integrated APK has been produced."
