# Integration checkpoints
1. Inspect original XAPK splits and Arogya APK locally. Never commit original binaries or health data.
2. Decode base manifest and resources, identify real home activity/fragment, health persistence and BLE startup dependencies. Verify offline baseline before modifying UI.
3. Add a local task component to the existing home activity with previous/current/next and explicit DONE/NOT_DONE. Preserve historical occurrences when schedules change.
4. Add medication dose occurrences, water entries, configurable local reminders, and restart recovery.
5. Export date-wise tasks and medication alongside real health records. Missing readings must remain missing.
6. Rebuild compatible splits or a validated merged APK; sign with a dedicated test key. Original vendor signature is not available; back up existing records before installing. Verify fresh offline startup, pairing, reconnect and sync manually.
No standalone prototype may be described as an integrated APK.
