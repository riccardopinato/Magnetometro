# MagnetoMetalli — Stabilization branch

**Development / not release certified.** Kotlin 2.1 + Jetpack Compose, Android 7.0+, target API 36. This is a stabilization reconstruction from the last supplied ZIP, because the GitHub repository was initially empty.

## Build and verification

- JDK 17; Android SDK API 36 installed.
- `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`
- Android CI runs the same commands and uploads a **debug-only APK** if successful.
- No local/remote API keys are needed for development. The app uses Google's published test AdMob identifiers by default, not real ad units.

## Implemented code paths

- Single magnetometer owner shared between Activity and foreground service, user-started/stopped; field in µT and G.
- **Environmental reference** from 20 samples, and anomaly threshold; it is not a hardware hard/soft iron calibration.
- Alert notifications while an actively started FGS is running, maximum one every 30 seconds; request POST_NOTIFICATIONS on Android 13+.
- Timestamped SQLite history. Last 300 points for Free, unlimited storage for Pro, chart shows latest 120 data points; migration of previous `history_json` best-effort.
- CSV share through FileProvider (Pro only) with actual timestamps. Manual deletion with confirmation.
- Themes and six UI translations, onboarding.
- Billing Library 8 lifetime Pro product `magnetometalli_pro`, query/restore/acknowledge purchase, conservative offline cache.
- UMP consent request before AdMob initialization and ad loading; rewarded gives only 24h advertising removal and does not unlock Pro.

## Release blockers requiring user or external provider

1. **Do not publish from this branch without passing CI and physical-device acceptance.**
2. Confirm permanent package name: the app retains the ZIP package `com.tuonome.magnetometalli` to avoid changing update/data identity without approval.
3. Create and activate Google Play `magnetometalli_pro`, test purchase, pending/restore/refund/revoke and plan a trusted server-side token verification strategy. Local purchase state is not fraud-proof.
4. Configure real AdMob app/banner/rewarded IDs in Gradle properties or CI secrets; the release build refuses test/default IDs. Configure and publish appropriate UMP consent forms and publisher Privacy Policy, Play Data Safety, and app-ads.txt.
5. Declare `specialUse` FGS reason to Google Play, validate user-initiated service lifetime, OEM restrictions and device permissions. Reliable background sensor behavior is device-dependent.
6. Finalize signing keystore and release versioning, store listing, graphic assets, support URL and internal testing.
7. Test on-device sensor absence, accuracy, noise, baseline calibration, stops/restarts, locale switching, orientation, SQLite upgrade, free/pro history retention and backup expectations.

**Caution:** Phone magnetometers sense magnetic fields and anomalies, not all metals or live cables. No safety claims are supported.

## Source traceability

Factory baseline: `riccardopinato/App-Factory-Core` at `44bdca48b0c27ee4692780ff666102dac2221b2b`, Master v27 / Golden Index v31.

This PR has not been merged into `main` until automated and manual acceptance conditions are satisfied.

## Legal / Settings update (2 December 2026)

The Android Settings include an offline Privacy Policy, controller/contact display (when verified), privacy options via UMP when required, confirmed local-data deletion, Android permission settings, developer support, app details, one-time purchase disclosures and legal/SDK notices in six locales.

**An in-app notice does not complete publication compliance.** The final public HTTPS policy and Play Console metadata must be published/verified by the account owner. Production builds now require `PRIVACY_CONTROLLER_NAME`, `PRIVACY_CONTACT_EMAIL`, `PRIVACY_POLICY_URL` in addition to production AdMob identifiers. See [legal release checklist](docs/LEGAL_RELEASE_CHECKLIST.md) and [Data Safety worksheet](docs/PLAY_DATA_SAFETY_WORKSHEET.md).
