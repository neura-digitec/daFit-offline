import argparse, hashlib, io, json, zipfile
from pathlib import Path

p = argparse.ArgumentParser()
p.add_argument("xapk", type=Path)
p.add_argument("arogya", type=Path)
args = p.parse_args()
def inspect(z):
    bad = z.testzip()
    if bad: raise ValueError("Corrupt entry: " + bad)
    return {"dex": [n for n in z.namelist() if n.endswith(".dex")], "native": [n for n in z.namelist() if n.endswith(".so")]}
with zipfile.ZipFile(args.xapk) as z:
    if z.testzip(): raise ValueError("Corrupt XAPK")
    report = {}
    for n in z.namelist():
        if n.endswith(".apk"):
            data = z.read(n)
            with zipfile.ZipFile(io.BytesIO(data)) as apk:
                report[n] = {"sha256": hashlib.sha256(data).hexdigest(), **inspect(apk)}
with zipfile.ZipFile(args.arogya) as z:
    report["Arogya"] = inspect(z)
print(json.dumps(report, indent=2))
