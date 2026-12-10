#!/usr/bin/env python3
"""Patch the validated v0.4 package locally. Never publish proprietary APKs or signing keys."""
import argparse
import pathlib
import re
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET
import zipfile

EXPECTED_CERT = "31d9bb8cadd5929d72c53987fe6a5b70f55d85965a0c2bb722e6a8b031f1831c"
ANDROID = "{http://schemas.android.com/apk/res/android}"
APP = "http://schemas.android.com/apk/res-auto"

def run(*args):
    return subprocess.check_output([str(x) for x in args], stderr=subprocess.STDOUT, text=True)

def main():
    p = argparse.ArgumentParser()
    p.add_argument("--base", required=True, type=pathlib.Path)
    p.add_argument("--module", required=True, type=pathlib.Path, help="GitHub native module artifact ZIP")
    p.add_argument("--editor", required=True, type=pathlib.Path)
    p.add_argument("--zipalign", required=True, type=pathlib.Path)
    p.add_argument("--apksigner", required=True, type=pathlib.Path)
    p.add_argument("--out", required=True, type=pathlib.Path)
    p.add_argument("--keystore", type=pathlib.Path, help="Existing private keystore. Omit to produce unsigned build only.")
    p.add_argument("--alias")
    args = p.parse_args()
    verified = run("java", "-jar", args.apksigner, "verify", "--print-certs", args.base)
    if EXPECTED_CERT not in verified:
        raise SystemExit("Base does not use the expected v0.4 signing certificate.")
    ET.register_namespace("android", ANDROID[1:-1])
    ET.register_namespace("app", APP)
    with tempfile.TemporaryDirectory(prefix="dafit-v05-") as td:
        work = pathlib.Path(td); decoded = work / "decoded"
        run("java", "-Xmx3g", "-jar", args.editor, "d", "-i", args.base, "-o", decoded, "-t", "xml", "-dex", "-f")
        manifest = decoded / "AndroidManifest.xml"
        raw = manifest.read_text()
        if 'android:versionCode="22777"' not in raw or 'com.neura.offline.RoutineHubActivity' not in raw:
            raise SystemExit("Unexpected base package version or manifest.")
        raw = raw.replace('android:versionCode="22777"', 'android:versionCode="22778"', 1).replace('2.9.26-Offline-0.4','2.9.26-Offline-0.5', 1)
        manifest.write_text(raw)
        main_layout = decoded / "resources/package_1/res/layout/activity_main.xml"
        tree = ET.parse(main_layout); root = tree.getroot()
        old = root.findall(".//com.neura.offline.RoutineNavView")
        if len(old) != 1: raise SystemExit("Unexpected bottom navigation layout")
        parent = next(x for x in root.iter() if old[0] in list(x))
        node = old[0]; node.set(ANDROID+"contentDescription", "Plan")
        second = ET.Element(node.tag, dict(node.attrib)); second.set(ANDROID+"contentDescription","Meds"); parent.insert(list(parent).index(node)+1, second)
        tree.write(main_layout, encoding="utf-8", xml_declaration=True)
        dex = decoded / "dex/classes13.dex"
        if not dex.is_file(): raise SystemExit("Missing existing module DEX")
        with zipfile.ZipFile(args.module) as z:
            names = [n for n in z.namelist() if n.endswith("/classes.dex") or n=="classes.dex"]
            if len(names)!=1: raise SystemExit("Expected a single module DEX")
            new = z.read(names[0])
        if not new.startswith(b"dex\n") or b"RoutineHubActivity" not in new or b"TaskVisuals" not in new: raise SystemExit("Unexpected module DEX")
        dex.write_bytes(new)
        # Never reuse a signature block after modifying bytes.
        shutil.rmtree(decoded/"signatures", ignore_errors=True)
        for f in (decoded/"root/META-INF").glob("*"):
            if f.name.upper()=="MANIFEST.MF" or f.suffix.upper() in (".RSA",".DSA",".EC",".SF"): f.unlink()
        unsigned=work/"unsigned.apk"; aligned=work/"aligned.apk"
        run("java","-Xmx3g","-jar",args.editor,"b","-i",decoded,"-o",unsigned,"-t","xml","-f")
        run(args.zipalign,"-P","16","-f","4",unsigned,aligned)
        run(args.zipalign,"-c","-P","16","4",aligned)
        with zipfile.ZipFile(args.base) as original, zipfile.ZipFile(aligned) as modified:
            if modified.testzip(): raise SystemExit("Corrupt APK")
            unchanged=[n for n in original.namelist() if re.fullmatch(r"classes(?:[2-9]|1[0-2])?\.dex",n) or n.startswith("lib/") and n.endswith(".so")]
            if any(original.read(n)!=modified.read(n) for n in unchanged): raise SystemExit("Original DEX or native code changed")
        if args.keystore:
            if not args.alias: raise SystemExit("--alias required with --keystore")
            # Use apksigner's private interactive password prompt; never place passwords in command arguments.
            signed=work/"signed.apk"
            subprocess.run(["java","-jar",str(args.apksigner),"sign","--ks",str(args.keystore),"--ks-key-alias",args.alias,"--out",str(signed),str(aligned)],check=True)
            output=run("java","-jar",args.apksigner,"verify","--print-certs",signed)
            if EXPECTED_CERT not in output: raise SystemExit("Signing certificate mismatch; refusing to output an incompatible update")
            shutil.copyfile(signed,args.out)
        else:
            if "unsigned" not in args.out.name.lower(): raise SystemExit("Unsigned output name must contain UNSIGNED")
            shutil.copyfile(aligned,args.out)
    print(args.out)

if __name__=="__main__": main()
