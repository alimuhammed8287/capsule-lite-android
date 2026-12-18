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

## Latest result — Dynamic Island Project v1.4.27 / code 75

Date: 2026-12-12 IST · local debug build from the current working tree

### Included since v1.4.26

- Adds independent custom solid background colors for the main, notification, and charging pills; custom colors take effect when blur is disabled. Adds a control to remove the blur tint, and sets both pill blur radius sliders to 0–100.
- Improves notification-listener recovery with bounded rebind retries while notification access remains enabled. The diagnostics page refreshes after a reconnect request.
- Changes custom image height to a percentage slider from 10–80% of screen height. The image now yields expanded content to any active activity; Maps navigation reclaims the pill even if the image widget had been manually opened.
- Adds optional overlapping notification app-icon stacks in the left notification pill and main pill.
- Adds automatic reduced motion after sustained slow frames, with the threshold based on display refresh rate.
- Adds hysteresis to notification badge collision avoidance to prevent position changes from minor layout updates.
- Keeps the pill anchored within the upper status-bar/cutout region. Android application overlays remain below protected status-bar windows; this build cannot promote the pill above that OS layer.

### Validation and artifact

- `:app:assembleDebug` passed with Gradle 8.13, compileSdk 36, targetSdk 34, and minSdk 24 (3m 35s).
- `aapt` confirmed package `com.example.capsulelite`, versionCode 75, versionName 1.4.27.
- `zipalign -c -p 4`: PASS. `apksigner verify`: PASS; debug signing certificate matches earlier builds (SHA-256 `6997b66c32b8e2571c17e61c5940570cf6094e4177feef2e9a28dab4106be905`).
- APK size: 6,327,954 bytes. SHA-256: `1568D3B98944581B68FCDDB6B83D12AAFF5B204E863DAC4515E4C9A155F8C492`.
- SDK XML v4 compatibility notice and existing Kotlin deprecation/unused-variable warnings did not block the build. Unit tests and CI were not run. No physical device test was performed.
- APK: `artifacts/Dynamic Island Project-v1.4.27-code75-debug-20261212.apk`.

### Remaining device validation

Install over v1.4.26 on the Redmi Note 12 5G. Check Maps turning while the custom image widget is enabled, listener recovery after disconnect, badge stability, both icon-stack settings, blur/custom colors, the image height range, and automatic reduced motion. Confirm the pill’s placement around the status bar; Android still draws protected system status-bar windows above the app overlay.

## Latest result — Dynamic Island Project v1.4.28 / code 76

Date: 2026-12-12 IST · local debug build

### Included changes

- Lets the configured long-press or swipe-up/left/right image gesture open the chosen image over the current main-pill activity. The underlying activity stays active and returns when the image closes; automatic image display remains idle-only.
- Adds a custom-image width slider and increases decode resolution for sharper large images.
- Shows notification icon stacks only when there are multiple notifications, sizes the pill to the visible stack, and adds an icon-size slider.
- Records notification-action send failures and keeps the expanded panel open with feedback if the PendingIntent is no longer available.
- Uses an accessibility overlay for the pill when Capsule’s accessibility service is connected, with application-overlay fallback when it is not.

### Validation and artifact

- `:app:assembleDebug --offline` passed with Gradle 8.13, compileSdk 36, targetSdk 34, and minSdk 24 (2m 8s).
- AAPT confirmed package `com.example.capsulelite`, versionCode 76, versionName 1.4.28.
- `zipalign -c -p 4`: PASS. `apksigner verify`: PASS; debug certificate SHA-256 `6997b66c32b8e2571c17e61c5940570cf6094e4177feef2e9a28dab4106be905`.
- APK size: 6,330,758 bytes. SHA-256: `69258715541630B81DD751744B7E544A72DE87F244EEF6C16013A73123B61B0F`.
- Existing Kotlin deprecation/unused-variable warnings and SDK XML v4 compatibility warning were non-blocking. Unit tests and CI were not run. ADB reported no connected device; no installation or physical-device test was performed.
- APK: `artifacts/Dynamic Island Project-v1.4.28-code76-debug-20261212.apk`.

### Device validation still needed

On the Redmi Note 12 5G, test each assigned image gesture with media, Maps, charging, and notifications active; check notification stack behavior as the count changes from one to multiple and back; tap notification actions; and confirm the pill overlays the status bar while the accessibility service is connected. Verify fallback behavior with that service disconnected.

## Source correction after v1.4.28 — included in v1.4.29 / code 77

Ali reported continuous pill blinking and that active notification/charging content would not expand. ADB showed no connected device, and the available diagnostic files predate this build, so the device-side cause is not confirmed. Source review found that the new accessibility-overlay path rebuilt the whole pill window on accessibility-service connect/disconnect. I removed that layer switch and lifecycle-triggered rebuild path, restoring the stable application-overlay window type. This also restores Android's limitation that the status bar may draw above a normal app overlay.

### v1.4.29 / code 77 build result

- Carries forward v1.4.28 image gestures, custom image width and quality changes, dynamic notification stacks and icon-size control, and notification-action failure feedback.
- Removes the accessibility-overlay window switch and accessibility lifecycle callbacks that rebuilt the entire pill window.
- `:app:assembleDebug --offline` passed with Gradle 8.13, compileSdk 36, targetSdk 34, and minSdk 24 (44 seconds).
- AAPT confirmed package `com.example.capsulelite`, versionCode 77, versionName 1.4.29. `zipalign -c -p 4` and `apksigner verify` passed; signing certificate SHA-256 `6997b66c32b8e2571c17e61c5940570cf6094e4177feef2e9a28dab4106be905`.
- APK size: 6,329,546 bytes. SHA-256: `3D37803865A0646228BD791E064605F596A13EC939EAA2D671A4382A9597D30A`.
- Kotlin deprecation/unused-variable warnings were non-blocking. Unit tests and CI were not run. ADB found no connected device, so no install or physical-device verification was performed.
- APK: `artifacts/Dynamic Island Project-v1.4.29-code77-debug-20261212.apk`.

Install over v1.4.28 on the Redmi Note 12 5G. Check first whether the pill stays stable and opens notification/charging content, then test notification+charging, media+Maps, and image gestures. The status bar may again draw above the standard app overlay.

## v1.4.30 / code 78 build result

- Adds a reusable HSV color picker with preview and hex entry for main, notification, charging, and pinned-panel backgrounds. The pinned panel keeps its separate opacity setting; pill backgrounds remain opaque.
- Expanded notifications wrap title and body across rows up to the configured height limit. Notification-provided actions appear in a right-side vertical column and use the existing height/minimum-width settings; quick replies remain below with independent styling and sizing.
- `:app:assembleDebug --offline` succeeded with Gradle 8.13/JDK 17, compileSdk 36, targetSdk 34, and minSdk 24 (37 seconds). An initial compile found three errors in the new picker code; those were corrected before the successful build.
- AAPT confirmed `com.example.capsulelite`, versionCode 78, versionName 1.4.30, compileSdk 36, targetSdk 34, and minSdk 24. `zipalign -c -p 4` and `apksigner verify` passed. Debug signing certificate SHA-256 matches prior builds: `6997b66c32b8e2571c17e61c5940570cf6094e4177feef2e9a28dab4106be905`.
- APK size: 6,335,474 bytes. SHA-256: `54E0E4095B35F4A44BD90F898180905797B7EC9B0B18B6A9B0A0C9021159CF4D`.
- Compiled DEX contains the color-picker, expanded-notification layout, and right-side action-column markers. Kotlin deprecation/unused-variable warnings were non-blocking. Unit tests and CI were not run. ADB found no connected device, so installation and Redmi Note 12 5G verification remain pending.
- APKs: `artifacts/Dynamic Island Project-v1.4.30-code78-debug-20261213.apk` and `C:/Users/sadda/OneDrive/Documents/ChatGPT/Dynamic Pill Project/Dynamic Island Project-v1.4.30-code78-debug-20261213.apk`.

## v1.4.31 / code 79 build result

- Custom image widget now fits the full image within its available bounds instead of cropping it.
- Notification-listener recovery no longer issues a second periodic rebind while connected; accessibility reconnects only request listener recovery when the listener is enabled and disconnected. Listener disconnect callback retries remain in place.
- Continuity transitions now carry the Maps direction arrow between the compact indicator and expanded route card when the direction-card layout is selected. Media artwork stays hidden behind its moving snapshot for the full transition to avoid the doubled-image flash at the endpoint.
- Cross-scenario source check: Maps transition is gated to the Maps activity owner and direction-card layout, media transition remains gated to media ownership, and interrupted Maps flights reuse their current image bounds. No Rapido support was added.
- `:app:assembleDebug --offline` succeeded with Gradle 8.13/JDK 17, compileSdk 36, targetSdk 34, minSdk 24 (30 seconds). A first compile caught a nullable-bounds type error in the new Maps transition; corrected before the final successful build.
- AAPT confirmed `com.example.capsulelite`, versionCode 79, versionName 1.4.31, compileSdk 36. `zipalign -c -p 4` and `apksigner verify` passed; signer SHA-256 `6997b66c32b8e2571c17e61c5940570cf6094e4177feef2e9a28dab4106be905`.
- APK size: 6,338,590 bytes. SHA-256: `866BAA89A4633EF1DB8CC64D49DA5398327D1CB105783AD76FFE9128D8D99C84`.
- Existing Kotlin deprecation/unused-variable warnings were non-blocking. Unit tests and CI were not run. ADB is unavailable in this workspace, so no install or Redmi Note 12 5G test was performed. Notification listener recovery still depends on Android allowing the listener to rebind; verify it on device and capture diagnostics if it disconnects again.
- APKs: `artifacts/Dynamic Island Project-v1.4.31-code79-debug-20261213.apk` and `C:/Users/sadda/OneDrive/Documents/ChatGPT/Dynamic Pill Project/Dynamic Island Project-v1.4.31-code79-debug-20261213.apk`.

## v1.4.32 / code 80 build result

- Prevents the charging ring flight from appearing during notification or other activity collapses; transition snapshots remain directional and are not overwritten during layout updates. Non-auto-expanding notifications refresh the compact preview.
- Expanded notification taps now open the notification PendingIntent, falling back to the sender app when the intent is unavailable. A failed launch leaves the queued notification visible.
- Adds optional on-device notification history (up to 100 entries), including complete captured title/body, timestamps, active/cleared state, grouping by app, per-entry removal, clear-all, and sender-app launch on tap. Exact deep-link restoration is unavailable after Android removes the original PendingIntent.
- Adds expanded task-preview auto-fit for width/height and Smart/Manual ordering with up/down reorder controls.
- `:app:assembleDebug --offline` succeeded with Gradle 8.13/JDK 17, compileSdk 36, targetSdk 34, minSdk 24 (6m 13s). The first compile attempt found receiver-scope errors in the toast and history text colors; these were corrected before the successful build.
- `aapt` confirmed `com.example.capsulelite`, versionCode 80, versionName 1.4.32, compileSdk 36, targetSdk 34, minSdk 24. `zipalign -c -p 4` passed; `apksigner verify` passed with v2 signature. Debug signing certificate SHA-256: `6997b66c32b8e2571c17e61c5940570cf6094e4177feef2e9a28dab4106be905`.
- `python scripts/validate_source.py`: PASS (149 XML files and all static source assertions). APK size: 6,356,786 bytes. SHA-256: `1E86E5E7916CC4EC83B5E73FC22F67C86FC416D0AE9F1405FC0B171E315EB651`.
- Existing Kotlin deprecation/unused-variable warnings were non-blocking. Unit tests and CI were not run. No ADB device was available, so installation and Redmi Note 12 5G behavior remain unverified.
- APKs: `artifacts/Dynamic Island Project-v1.4.32-code80-debug-20261213.apk` and `C:/Users/sadda/OneDrive/Documents/ChatGPT/Dynamic Pill Project/Dynamic Island Project-v1.4.32-code80-debug-20261213.apk`.

## v1.4.34 / code 82 build result — Play-readiness candidate

- Adds a dedicated Notification Manager settings activity, separate from its inbox: history controls, app grouping and content visibility, retention, independent Android-panel auto-archive and Capsule-history saving, manager app filters, access recovery, disclosure review/withdrawal, and local history clearing.
- Adds explicit notification-data and optional Accessibility-service disclosures before their respective processing paths. Selected-app panel auto-archive only dismisses clearable notifications; saving archived entries in Capsule History is a separate opt-in. History is bounded to 500 entries and can be retained indefinitely or pruned by the selected retention period.
- Carries forward the local notification inbox/history and task-manager work. Registers the settings activity in the manifest.
- Raises `targetSdk` to 36 and advances to versionName `1.4.34`, versionCode `82`; compileSdk 36, minSdk 24. Google Play currently requires API 36 for new apps and updates (effective 2026-08-31).
- Static source validation passed (149 XML files and all configured assertions). `:app:assembleDebug` succeeded after correcting one Activity context reference. AAPT confirmed package `com.example.capsulelite`, versionCode 82, versionName 1.4.34, targetSdk 36, and minSdk 24. `zipalign -c -p 4` and `apksigner verify` passed; APK size 6,390,586 bytes; SHA-256 `187AF74ACE51F9758A450DD016AA975A7781B77E97C1973EF80EB4023FDFFDF5`. Kotlin deprecation/unused warnings remain non-blocking. Unit tests and CI were not run. ADB listed no connected device; no installation or physical-device validation was performed.
- This is a debug-signed APK for device testing, not the release-signed Android App Bundle needed for Play submission. Play Console still needs the app content/Data Safety forms and AccessibilityService declaration/demo video. The app also needs a publicly hosted privacy policy. The `WRITE_SECURE_SETTINGS` ADB-grant recovery path should be reviewed for Play distribution; a successful build does not guarantee policy approval.
- APK: `artifacts/Dynamic Island Project-v1.4.34-code82-debug.apk`; shared copy: `C:/Users/sadda/OneDrive/Documents/ChatGPT/Dynamic Pill Project/Dynamic Island Project-v1.4.34-code82-debug.apk`.

## v1.4.35 / code 83 build result

- Adds the separate, opt-in Panel Archive for clearable notifications from selected apps, with an on-device queue, app grouping/search through Notification Manager, per-item removal, and independent clearing. The Android notification strip opens the full Panel Archive from the app icons, +N count, or text.
- The icon strip displays up to three recent app icons with 48 dp targets, plus a count for additional archived alerts. The Task Manager and Notification Manager remain directly available in the app's main list.
- Panel Archive requires its own disclosure. Notification history, archive data, and archive consent are excluded from Android cloud/device-transfer backup. The archive remains separate from normal Capsule History unless the separate copy-to-history setting is enabled.
- Gradle 8.13/JDK 17 `:app:assembleDebug` succeeded (3m 37s), compileSdk 36, targetSdk 36, minSdk 24. AAPT confirmed package `com.example.capsulelite`, versionName 1.4.35, versionCode 83. `zipalign -c -p 4` and `apksigner verify` passed. The signing certificate matches v1.4.34/code82.
- AAPT confirmed the packaged archive layout and backup-exclusion XML resources. Kotlin emitted non-fatal deprecation and unused-value warnings. Unit tests and CI were not run. ADB found no connected device, so install and Redmi Note 12 5G behavior remain unverified.
- APK size: 6,404,598 bytes. SHA-256: `BD73C378995B564DC1FCB6FB1A0F65CA4151E2655A3937F6A9A8C7EDB6D2A889`.
- APK: `artifacts/Dynamic Island Project-v1.4.35-code83-debug.apk`; shared copy: `C:/Users/sadda/OneDrive/Documents/ChatGPT/Dynamic Pill Project/Dynamic Island Project-v1.4.35-code83-debug.apk`.
