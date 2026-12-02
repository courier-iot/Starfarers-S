# Starfarers S

A space idle RPG for Android, inspired by IdleOn: scan deep space for credits, build an orbital station, assign your crew to fight, mine or scan, and push through star systems guarded by bosses.

## Build
Push to `main`. GitHub Actions builds the APK and publishes a release tagged `vX.Y.Z` (from `versionName` in `app/build.gradle.kts`).

## Signing (recommended)
Add these repo secrets so every release is signed with the same key (installs update in place):
- `SIGNING_KEYSTORE_BASE64` – your .jks file, base64-encoded
- `SIGNING_STORE_PASSWORD`
- `SIGNING_KEY_ALIAS`
- `SIGNING_KEY_PASSWORD`

Without them, the APK is debug-signed.
