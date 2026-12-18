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

This repository has been initialized. The Android application source, game integration, service integration, automated tests, and release workflow have not yet been migrated or recreated in this repository.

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
