# AimKing 3.6.8 reconstruction — feature completion matrix

This file is the release checklist for the clean-room reconstruction. A screen, saved preference, or successful APK compilation is not evidence that a game feature works.

## Verified locally implemented foundation

| Area | Current implementation | Verification boundary |
|---|---|---|
| Android app | Native Android application module and launcher | Compiles with the CI workflow; no physical-device validation yet |
| Navigation | Direct top navigation for Home, Lines, AutoPlay, AutoQueue, Account, Speed, Devices, Data, Premium, FAQ | Navigable reconstructed screens; not yet a pixel-identical restoration |
| Local preferences | Switches, sliders and choice controls persist using Android SharedPreferences | Local state only |
| Device Manager | Stable local installation UUID, device/Android details, copy ID, share device details | Shared identifier is not the original encrypted FCode; no remote login, registration, revocation, or device-limit enforcement |
| Data Manager | Versioned JSON export via document picker; restore validates known keys and ranges and preserves the current installation ID | Reconstruction preferences only; not original MainData/RPData records |
| Premium / Reseller | Recovered reference labels and explanatory UI | No checkout, payment, reseller submission, or entitlement service |
| FAQ / Help | Answers recovered Google/Facebook login and VIP questions and states unavailable integrations | Informational only; no account or payment service is connected |
| Manual Shot Lab | User-adjustable cue/object coordinates, up to eight additional object balls, draggable balls with phone-sized touch targets, synchronized coordinate sliders, direct-shot ranking, collision checks, and a drawn table path | Offline calculator only; no automatic screen recognition or game overlay |
| Shot geometry | Direct-shot ghost-ball geometry, multiple target-ball ranking, cue/object path obstruction checks, finite-coordinate validation, and duplicate-ID rejection | Unit-tested supplied coordinates; banks, spin, pocket-jaw geometry and ball physics are not modeled |\n| AutoQueue policy | Pure table selection/affordability rules plus an offline preview that accepts a manually entered balance, up to 30 manually entered table rows, and an optional individual table list for Random Tables | Parser and selection policy are unit-tested; no live balance, unlocked-table feed, matchmaking or queue execution |\n| CI | GitHub Actions SHA-256 checkout, Android API 35 SDK setup, Gradle unit tests and APK artifact upload in a build job; emulator UI tests run separately | Emulator failure no longer prevents APK build/upload; latest run must be checked for its actual result |

## Release-blocking work still missing

| Feature | Missing behavior required before calling it complete |
|---|---|
| Original account / license flow | Login, activation, registration and heartbeat integration with an authorized, functioning service; error and account-state handling |
| Game integration | A documented, authorized interface to the target game, with version compatibility and a safe failure mode |
| Aim Lines | Permission-gated cross-app manual guide line with two draggable handles; configurable line width/transparency; Hide Stream applies FLAG_SECURE to the app and overlay windows; foreground notification has a Stop action | Automatic game-state/ball tracking and automatic path updates remain missing; Hide Stream does not hide the separate overlay window |
| AutoPlay | Real table/shot-state recognition, shot planning, spin/fast/break-shot logic and permitted input execution |
| AutoQueue | Live game/table/coin state, queue limits, table selection, target-stop logic and safe queue execution |
| Speed Mode | Authorized integration with the game engine that changes the actual speed state; a local switch is not enough |
| Device Manager | Authenticated server-side device binding, device list, capacity checks, revoke/change-device actions |
| Original Data Manager | Compatible and authorized MainData/RPData query, update, delete, and NoRecord workflows |
| Premium / Reseller | Verified entitlement source, purchase/reseller workflow, application submission, and support/error handling |
| Physical-device tests | Install and launch on the target Android phone; test lifecycle, permissions, restore/export, overlay behavior, game compatibility, and failure cases |
| Release identity | Decide the new package identity and signing. The rebuild does not have the original publisher's private signing key, so it cannot be a signature-compatible update of the original app. |

## Integration constraints

The recovered original app uses protected/native game components and separate account/data services. The repository currently does not contain the original native game engine, its source, server-side implementation, or authorized administrative access to the original services. The new Manual Shot Lab is an independent offline calculator and does not replace those integrations. Hide Stream applies FLAG_SECURE to the app window and both manual overlay window types; it excludes the guide and handles from screen capture, not the underlying game's own window. Overlay permission revocation is detected when returning to AimKing, and the local switch is reset. Aim Lines now requests Android overlay permission and displays a manual adjustable guide line with two touch handles; it is not an automatic detector. The Manual Shot Lab accepts a cue ball plus up to nine target/obstacle balls total, stores positions in the local settings backup, and checks direct paths. It is not a live game tracker. Public client configuration or a visible endpoint is not equivalent to server access or permission to control a game service.

The missing game behaviors must be implemented against a documented, authorized game interface or independently supplied engine. They must not be simulated with local switches, hard-coded success responses, or a pretend demo game.

## Release gate

Do not label a build complete or distribute it as the finished reconstruction until each release-blocking row has a working implementation, automated checks where possible, and physical-device test evidence. A green CI compile is necessary but not sufficient.
