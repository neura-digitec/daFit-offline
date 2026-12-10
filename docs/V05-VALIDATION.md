# v0.5 candidate validation

Native module commit: 7aa3ad4f27dfd4c28a340ffc1479b9719056dbf6.
Native compilation and D8 workflow: https://github.com/neura-digitec/daFit-offline/actions/runs/48506161521 (success).
Reference-model workflow: https://github.com/neura-digitec/daFit-offline/actions/runs/48506161678 (success; existing reference tests, not Android-device tests).

A local unsigned candidate was built from the previously validated v0.4 package. Package com.crrepa.band.dafit, versionCode 22778. Archive integrity, 16 KiB native alignment, manifest, separate Plan/Meds layout entries and byte equality of all twelve original DEX files and 42 native libraries were checked. No proprietary package or signing credentials have been uploaded to GitHub.

New source includes category phone pictograms and matching watch text symbols, Title:Body watch formatting, two-minute reminder defaults (water fixed), configurable advance alerts, Arogya-style timeline/Plan/Meds/settings, evening preview, range exports, routine backup and monthly archive attempt. Android/HyperOS background alarm timing and the watch's firmware icon rendering require physical testing. The original workout runtime has not been repaired or verified in this candidate; its binary is unchanged from v0.4. Export health data uses the existing v0.4 read-only database mapping; vendor units/series are not inferred. Source-level parity is partial.

## Release gate
The prior APK certificate SHA-256 is 31d9bb8cadd5929d72c53987fe6a5b70f55d85965a0c2bb722e6a8b031f1831c. The corresponding private key is unavailable in this execution environment. Do not uninstall v0.4 or attempt to install the unsigned candidate. The packaging script refuses to publish a purported update signed with a different certificate. The private key must be recovered and used securely before an in-place update can be released.
