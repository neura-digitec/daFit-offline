#!/usr/bin/env python3
"""Patch a decoded authorized v1.0 manifest; not a complete APK packager."""
import argparse
import pathlib
import xml.etree.ElementTree as ET
A="{http://schemas.android.com/apk/res/android}"
TYPES="STEPS DISTANCE EXERCISE ACTIVE_CALORIES_BURNED TOTAL_CALORIES_BURNED SLEEP BLOOD_PRESSURE BODY_TEMPERATURE HEART_RATE HEART_RATE_VARIABILITY OXYGEN_SATURATION RESPIRATORY_RATE".split()
def main():
    p=argparse.ArgumentParser()
    p.add_argument("manifest",type=pathlib.Path)
    args=p.parse_args()
    ET.register_namespace("android",A[1:-1])
    tree=ET.parse(args.manifest)
    root=tree.getroot()
    if root.get("package")!="com.crrepa.band.dafit": raise SystemExit("Wrong package")
    if root.get(A+"versionCode") not in ("22783","22784"): raise SystemExit("Unexpected version")
    app=root.find("application")
    if app is None or not any(n.get(A+"name")=="com.neura.offline.RoutineHubActivity" for n in app.findall("activity")): raise SystemExit("Missing baseline routine activity")
    existing={n.get(A+"name") for n in root.findall("uses-permission")}
    for name in TYPES:
        permission="android.permission.health.READ_"+name
        if permission not in existing:
            root.insert(list(root).index(app),ET.Element("uses-permission",{A+"name":permission}))
    name="com.neura.offline.HealthPermissionRationale"
    if not any(n.get(A+"name")==name for n in app.findall("activity")):
        ET.SubElement(app,"activity",{A+"name":name,A+"exported":"false"})
    alias=name+"Alias"
    if not any(n.get(A+"name")==alias for n in app.findall("activity-alias")):
        node=ET.SubElement(app,"activity-alias",{A+"name":alias,A+"targetActivity":name,A+"exported":"true",A+"permission":"android.permission.START_VIEW_PERMISSION_USAGE"})
        f=ET.SubElement(node,"intent-filter")
        ET.SubElement(f,"action",{A+"name":"android.intent.action.VIEW_PERMISSION_USAGE"})
        ET.SubElement(f,"category",{A+"name":"android.intent.category.HEALTH_PERMISSIONS"})
    root.set(A+"versionCode","22784")
    root.set(A+"versionName","2.9.26-Offline-1.1")
    tree.write(args.manifest,encoding="utf-8",xml_declaration=True)
if __name__=="__main__": main()
