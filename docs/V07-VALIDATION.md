# v0.7 rescheduling correction

User reproduction: an unfinished water task scheduled for 17:30 was edited to 17:40 in Plan, while Today and notifications still displayed 17:30.

Root cause: RoutineStore.save formerly deleted a pending occurrence only if its original due time was in the future. The occurrence ID and old alarm remained valid when the task was overdue.

Fix: reconcile today's pending occurrences with the latest plan, preserve acknowledged occurrences and prior dates, replace mismatches with new occurrence IDs, append reschedule audit entries, cancel old alarms/notification/actions and guard against premature or obsolete broadcasts. This also reconciles stale pending occurrences on upgrade. Existing overdue tasks edited to a future time get the new due time; edits to an already due time may remind immediately.

Native source commit: 9059fbca35d5f133ce3f5b17cf28adcf71a1c32b.
Native build: https://github.com/neura-digitec/daFit-offline/actions/runs/48544306734 (success).
Reference tests: https://github.com/neura-digitec/daFit-offline/actions/runs/48544306796 (success, existing tests; not a device regression test).

Packaged locally as com.crrepa.band.dafit versionCode 22780, versionName 2.9.26-Offline-0.7. Removed the obsolete hidden RoutineHomeView element in fragment_band_today_data.xml; the card in item_band_weight.xml remains below layout_weight. All 12 vendor DEX files and 42 native libraries byte-identical to v0.6. Archive integrity, 16 KiB native alignment and APK v1/v2/v3 signatures verified. Certificate SHA-256 matches v0.6: 110d7864f54a9cd42620a30c9b37dd771cff8df9e509ce1dd6fb745dbc4b82f0.

No signing key or proprietary APK uploaded to GitHub.

Physical regression cases: edit pending task before/after original due time; delete overdue task; edit completed task without rewriting completion; edit medicine; change reminder intervals; observe phone/watch after edit and after Done. Dashboard card placement and actual notification behavior need phone/watch testing. The watch's native generic icon issue remains open; no unverified custom-message registrations were added. Existing watch notification history cannot be recalled by this patch.
