# AimKing Android Reconstruction

This repository is the clean-room Android reconstruction workspace for the AimKing 3.6.8 feature set.

## Objective

Recreate the documented Android interface and independently implement the documented app workflows. The goal is functional behavior, not a screenshot-only mockup.

## Recovery baseline

The available recovery notes describe these original areas:

- Main dashboard and account/login entry points
- Speed Mode
- Aim Lines, including display and privacy settings
- AutoPlay, including general and break-shot settings
- AutoQueue, including game type, coin limits, table selection, queue limits, and victory-box options
- Device Manager
- Data Manager
- Premium and reseller screens

## Important implementation rule

A control is not considered implemented merely because it appears on screen or saves a preference. Each feature must be connected to its actual implementation, report its real state, handle errors, and be tested on a physical Android device.

No preview APK should be presented as a completed release.

## Current status

The native Android reconstruction, recovered settings screens, local backup/restore, direct-shot geometry, an offline AutoQueue table-selection preview, and an offline multi-ball Manual Shot Lab are present. The original live game integration and original account/data/payment services remain unavailable in this source tree.

The original app's protected implementation and its server-side services are not assumed to be available. Any replacement integration must be independently implemented and clearly documented.

## Development gates

1. Establish the Android project and verify a reproducible build.
2. Reconstruct screens from the recovered layout inventory.
3. Implement and test each feature's behavior independently.
4. Integrate supported game/service interfaces where legitimately available.
5. Run device-level tests and security checks.
6. Publish an APK only after all declared release-critical features pass.

## Repository policy

Do not commit signing keys, passwords, API secrets, session tokens, or private user data. Store deployment secrets in GitHub Actions secrets.


## Android foundation added

The initial native Android module now includes a launcher activity, persistent local settings for the reconstructed Lines / AutoPlay / AutoQueue controls, a Speed Mode reference screen, local installation identification, local settings export, and Premium / Reseller reference information. These local controls are not connected to the original protected game engine or original PAL/Firebase services and must not be represented as working in-game automation.

GitHub Actions now builds and uploads the debug APK in a dedicated job, independently from emulator UI tests. A successful debug build verifies compilation only; it does not establish game integration or release completeness.

## Verified current state

The Android app module has passed the GitHub Actions unit-test task and compiled successfully with `assembleDebug`. The workflow initializes Git using SHA-256 before checkout and installs Android API 35 plus build-tools 35.0.0. The latest recorded run also uploaded the APK artifact. This verifies the app's build and backup allow-list tests only; it is not a physical-device test or feature-completion sign-off.

The local Data Manager now saves a versioned JSON file through Android's document picker and can restore supported local preferences from a selected backup. Restore validates each supported key and value range—including additional shot-ball coordinates—and never overwrites the current installation ID. This is separate from the original remote MainData / RPData service.

See [Feature Completion Matrix](docs/FEATURE-COMPLETION-MATRIX.md) for the exact boundary between completed local work and features still blocked on original game-engine or service integration.


## Manual Shot Lab

Open **Lines → Open Manual Shot Lab** to adjust the cue-ball and object-ball positions on a 1000 × 500 table. Drag balls directly or use the coordinate sliders. Add up to eight extra object balls to act as targets or blockers. The app evaluates direct shots to six pockets, rejects obstructed paths, ranks the remaining candidates, and draws the top path. Ball positions are saved in local settings and included in validated settings backups. Geometry checks reject non-finite coordinates and duplicate ball identifiers. This is an offline calculator; it does not capture the game screen, detect live balls, render over another app, or execute a shot.

## Build pipeline

The unit-test and APK-build job now runs separately from Android emulator UI tests. The debug APK artifact is uploaded when unit tests and APK assembly succeed even when the emulator job has an infrastructure failure. The emulator job still reports separately and must pass before claiming UI-test success.


## Offline AutoQueue Table Preview

Open **AutoQueue → Table Choice → Offline Table Selection Preview**. Enter the coin balance you see in the game and one table per line in the form `name,entry coins,unlocked`, for example `London,1000,true`. The preview uses the selected Highest Table / Random Tables policy and the configured coin-limit percentage to list eligible choices. In Random Tables mode, enter one or more selected table names separated by commas to preview only those specific tables; leave that field blank to use the All / Clear setting. It validates names, amounts, unlock flags, duplicate entries, and a maximum of 30 rows. The preview is manual only; it does not read game state, authenticate to a service, or join a match.


## Manual Aim Lines Overlay

Enable **Lines → Enable Aim Lines** and grant Android's **Display over other apps** permission. The service shows a visible line over other apps with two draggable handles. Line width and transparency use the existing settings. A persistent Android notification indicates that the overlay is active and includes a Stop action. This is a manually placed guide only: it does not recognize balls, track table state, or automatically aim. Turning the switch off or tapping Stop ends the service. With Hide Stream enabled, the app window, line and both handles use FLAG_SECURE; the underlying game window is not secured by this app.

## Local license activation

The Account screen includes a local replacement license manager. On first use, create a 6–12 digit owner PIN. Enter that PIN to generate random license keys; generated keys are copied to the clipboard. A key can be activated only if it was issued by the same installation. The owner PIN and issued-key hashes are stored separately from the ordinary settings backup.

This is intentionally a local-only prototype: keys do not transfer to other phones, there is no remote account database, no online revocation, and clearing app data removes the local key store. It does not modify or activate the original AimKing application or its PAL service. A production multi-device license system requires a backend controlled by the app owner.
