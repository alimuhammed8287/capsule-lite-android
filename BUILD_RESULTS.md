# Historical build and validation results — Capsule Lite v38 (superseded)

Date: 2026-10-26

This section records the earlier v38 environment and is superseded by the v1.4.22 build record below. Its blocked-build status does not describe the current workspace.

## Completed locally

- `scripts/validate_source.py`: PASS — 38 XML files parsed and all 13 source/metadata assertions passed.
- Kotlin delimiter scan: PASS — all 10 Kotlin files have balanced delimiters; this is a sanity check, not a compiler.
- ZIP integrity: checked when packaging.

## Android build status

**APK build: NOT RUN / BLOCKED by environment.** This runtime has no Gradle executable, Gradle wrapper JAR, Android SDK, or `android.jar`. Network/DNS access to obtain a Gradle distribution is unavailable. Therefore no APK compilation, emulator test, or physical-device test is claimed.

## Reproducible build

From the project root in an Android development environment with JDK 17 and Android SDK installed:

```bash
gradle --no-daemon --stacktrace assembleDebug
```

Alternatively, push to GitHub and run `.github/workflows/build.yml` (`workflow_dispatch` is enabled). The workflow validates source/XML, runs `assembleDebug`, and uploads `app/build/outputs/apk/debug/app-debug.apk` as `capsule-lite-v38-debug-apk`.

## Release gate

Do not consider v38 release-ready until CI or Android Studio compiles it and the device test plan passes. A static source check cannot establish Kotlin compilation or runtime correctness.

## Historical result — Capsule Lite v1.4.22 / code 70

Date: 2026-10-31 17:39 UTC

### Included

- Independent notification action and quick-reply style, height, minimum-width, and alignment settings; notification-provided controls appear on auto-expand when available.
- Installed-app picker drag scrolling and pinned-app grid row/column controls; device testing later found that a drag inside the app list could still move the outer page, corrected in v1.4.23 below.
- Pinned-panel theme/transparent/custom surfaces, independent backdrop blur and dim controls; optional whole-screen backdrop blur behind the main pill with a radius control.
- Circular Wave charged and uncharged portions use a shared scalloped contour. The uncharged remainder stays still and has its own color/thickness setting; the charged portion animates with a small visible boundary gap that closes at full charge.

### Validation and artifact

- `python scripts/validate_source.py`: PASS (149 XML files; source assertions include this version's controls and ring geometry).
- `:app:assembleDebug --offline`: PASS using Gradle 8.13/JDK 17, compileSdk 36 and targetSdk 34 (2m 30s).
- `aapt`: package `com.example.capsulelite`, versionCode 70, versionName 1.4.22.
- `apksigner verify`: PASS. Signing certificate SHA-256 `6997b66c32b8e2571c17e61c5940570cf6094e4177feef2e9a28dab4106be905`, matching v1.4.21 for in-place update.
- APK ZIP integrity and packaged DEX checks for the new notification, pinned-panel, blur, and remainder-thickness preference keys: PASS.
- APK: `artifacts/Dynamic Island Project-v1.4.22-code70-debug-20261031-230819.apk` (6,308,190 bytes; SHA-256 `69C45E84F29739F0DD0059182B80A4FEEFC5E03F3F900F19CE62116B139586F1`).
- Non-blocking warnings: Android SDK XML v4 compatibility notice and existing Kotlin deprecation/unused-variable warnings.
- Unit tests and CI were not run. Redmi Note 12 5G testing subsequently reproduced the nested-list gesture issue; v1.4.23 below records the fix and device retest.

### Remaining work and next milestone

The v1.4.22 device-test follow-up is recorded in v1.4.23 below. Remaining device validation: notification action/reply behavior, pinned/main blur combinations, and Circular Wave at 0%, partial, and full charge in compact and expanded states.

## Latest result — Capsule Lite v1.4.23 / code 71

Date: 2026-10-31 17:53 UTC

### Included

- Fixes installed-app picker gesture ownership by requesting parent touch-interception disallow from `dispatchTouchEvent` before a row can consume touch-down. The outer Settings page remains scrollable when a drag starts outside the picker.
- Carries forward v1.4.22 notification action/reply styling and auto-expand behavior, pinned-app grid/background controls, and shared-contour Circular Wave remainder settings.

### Validation and artifact

- `python scripts/validate_source.py`: PASS (149 XML files; all source assertions passed).
- `git -c core.whitespace=cr-at-eol diff --check`: PASS (only the existing CRLF/LF normalization warning).
- `:app:assembleDebug --offline`: PASS with Gradle 8.13/JDK 17, compileSdk 36 and targetSdk 34 (41s).
- `aapt`: package `com.example.capsulelite`, versionCode 71, versionName 1.4.23; `apksigner verify`: PASS. Signing certificate SHA-256 `6997b66c32b8e2571c17e61c5940570cf6094e4177feef2e9a28dab4106be905`, matching v1.4.22 for in-place update.
- APK: `artifacts/Dynamic Island Project-v1.4.23-code71-debug-20261031-232217.apk` (6,308,198 bytes; SHA-256 `1048FA7F64E60F9D0A46DD184CF06791C598B8DAB629CE05060F925ACBC82D6E`).
- Installed over v1.4.22 on the connected Redmi Note 12 5G (Android 14/API 34): PASS.
- Device picker retest: dragging inside the Installed apps list changed visible app rows from Adobe Express/Airtel to Blinkit/Calculator while the outer page position stayed fixed; dragging outside the list scrolled the outer settings page; selected-app count remained 2 of 8. PASS.
- Device activity smoke check: tapping the Charging pill while a notification companion was present expanded Charging details, and tapping again collapsed it; the notification did not take over the Charging expansion. App process and CapsuleService/CapsuleWatchdog remained present; no app `FATAL EXCEPTION` appeared in the inspected log window.
- Unit tests and CI were not run. Physical-device visual checks for media controls, notification actions/replies, map routing, and Circular Wave tuning at multiple charge levels remain pending. Non-blocking Kotlin deprecation/unused-value warnings remain.

### Next validation

Ali should try the Installed apps list on-device with slow and fast drags, especially beginning on an app row, and confirm selection still requires a tap. Then check notification actions/replies and Circular Wave tuning on the phone; report any behavior that differs from this controlled swipe/charging smoke test.


## Latest result — Capsule Lite v1.4.24 / code 72

Date: 2026-11-01 00:13 IST · source commit `28bb837` with uncommitted workspace changes

### Included

- Adds three selectable pill transitions: Camera-anchored unfold, Soft glide, and Elastic edge. Their shell, content-entry, and companion-pill motions are wired to each style; existing styles remain selectable.
- Circular Wave now draws a scalloped animated charged segment beside a fixed circular uncharged remainder. Its endpoint seam accounts for round stroke caps and scales with compact/expanded ring size; remainder color and thickness settings remain wired to the shared renderer used by Settings preview and pill.
- Preserves the system screen-backdrop blur option as requested. On Xiaomi/HyperOS it can blur more of the underlying screen than the pill bounds; the separate Frosted glass option remains a translucent pill surface.

### Validation and artifact

- `python scripts/validate_source.py`: PASS (149 XML files parsed; all source assertions passed).
- `:app:assembleDebug`: PASS with Gradle 8.13/JDK 17, compileSdk 36 and targetSdk 34 (1m 9s).
- `aapt`: package `com.example.capsulelite`, versionCode 72, versionName 1.4.24. APK signature verified; certificate SHA-256 `6997b66c32b8e2571c17e61c5940570cf6094e4177feef2e9a28dab4106be905`, matching v1.4.23 for in-place update.
- APK ZIP integrity and DEX strings for the three animation IDs, remainder-thickness preference, and cap-aware seam: PASS.
- APK: `artifacts/Dynamic Island Project-v1.4.24-code72-debug-20261101-001237.apk` (6,310,966 bytes; SHA-256 `6EE5A42614BFA83B8293ED14D6798B323B69F9C13A88462B04671B7266E7E9DB`).
- Build emitted the SDK XML v4 compatibility notice and existing Kotlin deprecation/unused-variable warnings; neither blocked packaging.
- No physical-device test or CI run. ADB currently lists only an Android emulator; Redmi Note 12 5G visual behavior remains unverified.

### Remaining device check

Install over v1.4.23 on the Redmi Note 12 5G. Compare the three new transitions in both directions, then inspect Circular Wave at 0%, a partial charge, and 100% in collapsed and expanded sizes. Specifically verify that the remainder stays circular and still, and that the small seam remains visible.

## Latest result — Capsule Lite v1.4.25 / code 73

Date: 2026-11-02 00:04 IST · source commit `28bb837` plus uncommitted workspace changes

### Included

- Carries forward v1.4.24’s selectable pill transitions and shared Circular Wave renderer.
- Fixes the left notification companion swipe-down path: it captures the displayed notification key, opens that notification in the main expanded pill, and keeps horizontal swipe-to-dismiss and taps distinct.
- Adds Maps recovery by reconciling active Maps navigation notifications after listener reconnect, when Maps details are re-enabled, and every 15 seconds while navigation is active. Maps remains owned by the navigation activity path instead of entering the ordinary notification queue.
- Adds a Circular Wave option to match the uncharged remainder’s color and thickness to the charged ring. The independent remainder thickness now ranges from 1–10 dp, and the gap between the charged wave and uncharged arc is adjustable from 0–12 dp. Preview, main, and companion rings share the same values.
- Adds a pill-only rounded background-blur option with a radius slider, separate from the preserved screen-backdrop blur option. The overlay window tracks the pill bounds and is disposed during rebuild and service teardown. Device/OEM blur support still needs physical verification.
- Preserves expanded state when rebuilding the overlay after settings changes or configuration changes.

### Validation and artifact

- `python scripts/validate_source.py`: PASS (149 XML files; source assertions passed).
- `git -c core.whitespace=cr-at-eol diff --check`: PASS (existing line-ending normalization notices only).
- `:app:assembleDebug --offline`: PASS with Gradle 8.13/JDK 17, compileSdk 36 and targetSdk 34 (2m 48s).
- APK metadata: package `com.example.capsulelite`, versionCode 73, versionName 1.4.25. `apksigner verify`: PASS; signing certificate SHA-256 `6997b66c32b8e2571c17e61c5940570cf6094e4177feef2e9a28dab4106be905`, matching v1.4.24 for in-place update.
- APK ZIP integrity and DEX markers for remainder matching, wave/remainder gap, pill-only blur, Maps reconciliation, and notification opening: PASS.
- APK: `artifacts/Dynamic Island Project-v1.4.25-code73-debug-20261102-000407.apk` (6,317,734 bytes; SHA-256 `2C8ED9DF09AFD6060A52F857749169EF57F73C3610ABA4DFE2BFA3B141EAD08F`).
- The SDK XML v4 notice and existing Kotlin deprecation/unused-variable warnings were non-blocking. Unit tests and CI were not run; no physical-device test was performed.

### Remaining validation

Install over v1.4.24 on the Redmi Note 12 5G. Test the left-pill swipe while media, charging, and Maps are active; toggle Maps details off/on during a route; compare pill-only and screen-backdrop blur; and check the Circular Wave match/gap controls at partial and full charge.

## Latest result — Dynamic Island Project v1.4.26 / code 74

Date: 2026-11-03 IST · source commit `28bb837` plus uncommitted workspace changes

### Included since v1.4.25

- Captures a visible notification/activity companion at touch-down in the overlay root and forwards the complete stream to that companion until release/cancellation. Companion streams cannot fall through into main-pill gestures. Effectively invisible companion surfaces are excluded.
- Cancels pending main gestures when a companion is touched, and clears captured ownership, swipe flags, and detector callbacks when the overlay detaches.
- Notification taps and swipes retain the displayed item key; opening a removed item cancels instead of falling back to another notification. Activity companion gestures retain their rendered activity identity, including when that activity moves to the foreground during the drag.
- Adds diagnostic entries for the touched surface and resulting selected activity without notification content or identifiers.
- Carries forward v1.4.25 remainder styling/gap controls, Maps recovery, and separate pill-only/screen-backdrop blur settings.

### Validation and artifact

- Existing source validator passed (149 XML files); whitespace check passed, with existing line-ending notices only.
- Independent source review found no blocking issue in the focused routing patch.
- `:app:testDebugUnitTest :app:assembleDebug --offline` passed in 2m 4s using Gradle 8.13/JDK 17, compileSdk 36/targetSdk 34.
- All 10 existing unit tests passed: 7 activity-scheduler tests and 3 spring tests, with no failures/errors/skips. These tests do not execute Android touch dispatch.
- APK metadata verified: package `com.example.capsulelite`, versionName 1.4.26, versionCode 74.
- APK signature verified; certificate SHA-256 `6997b66c32b8e2571c17e61c5940570cf6094e4177feef2e9a28dab4106be905` matches v1.4.25 for in-place update.
- APK ZIP integrity and 9 compiled routing/settings markers passed.
- APK: `artifacts/Dynamic Island Project-v1.4.26-code74-debug-20261103-212353.apk` (6,319,578 bytes; SHA-256 `D19888C968F3A75196CADEA33C42F9293C2F6E92BF450CBEB28EB6563C4CA0E3`).
- Existing Kotlin deprecation/unused-variable and SDK XML v4 warnings were non-blocking. No CI run or GitHub push.

### Remaining device validation

ADB listed no connected devices. The Redmi-reported notification swipe opening charging is not yet verified resolved. Install over v1.4.25 and check notification+charging first, then all three pills with media/Maps, notification replacement/removal mid-drag, and gestures during companion motion. If it still fails, the new gesture-origin/selected-activity diagnostics distinguish input routing from later state replacement.
