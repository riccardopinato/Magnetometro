# MagnetoMetalli — Legal & Play release gates
Status: **NOT CERTIFIED** — updated 2026-12-02

## Delivered inside the Android Settings screen
- [x] Offline Privacy Policy with current processing summary (six locales).
- [x] Data-controller and privacy-contact fields (production build requires actual values; debug shows a clear missing-data warning).
- [x] Link to public Privacy Policy **only after** `PRIVACY_POLICY_URL` is configured.
- [x] Google UMP privacy options entry point **when the UMP SDK reports REQUIRED**.
- [x] Data deletion confirmation for locally stored app-managed readings, settings and cached CSV files. Never claims deletion from Google/third-party systems or recipient apps.
- [x] Android application permissions and platform permission manager.
- [x] App version, application ID, technical limitations, developer support, one-off Pro purchase/refund disclosure, SDK notices.
- [x] Localized content: English, Italian, French, German, Spanish, Portuguese.
- [x] Production Gradle guard requiring controller, contact, public HTTPS policy URL and real AdMob identifiers.

## Mandatory release work requiring publisher action
- [ ] **Confirm actual data controller** (name/organization used in the Play listing) and working **privacy email**. Set `PRIVACY_CONTROLLER_NAME`, `PRIVACY_CONTACT_EMAIL` in release build environment. Do not copy fictional data.
- [ ] Publish a **real, accessible HTTPS privacy page**, not a PDF, on a stable public site. Set `PRIVACY_POLICY_URL`, verify it opens without auth and from a mobile device; publish same URL in Google Play Console's Privacy Policy field. Adapt the in-app policy and the web version so content matches, including developer identity, lawful bases, retention and any final SDK behaviors.
- [ ] Confirm Google AdMob app and production ad units; set `ADMOB_APP_ID`, `ADMOB_BANNER_ID`, `ADMOB_REWARDED_ID`, and configure AdMob Privacy & messaging / suitable UMP GDPR messages. Test consent and withdrawal in EEA/UK/CH and other relevant regions, including restricted-data and non-consent paths.
- [ ] Audit Play Data Safety with real runtime and **SDK disclosures** (see `docs/PLAY_DATA_SAFETY_WORKSHEET.md`), not just first-party code. Reflect advertising identifiers, IP/network data and potential device activity per official SDK policies.
- [ ] Confirm Google Play package name (currently `com.tuonome.magnetometalli`) before first release, app signing and intended migration/update path.
- [ ] Declare foreground service `specialUse` use-case and validate permission, notification, Android 13-16, OEM restrictions and real-device background behavior. Correct if the declared functionality cannot be made reliable.
- [ ] Finalize target audience / content rating / advertising disclosures, Play developer contact, availability and **Digital Services Act trader-status declarations if applicable**.
- [ ] Create Play Billing one-time product `magnetometalli_pro`; validate purchase, restore, pending, refund/revoke with license testers; decide production-grade purchase-token verification.
- [ ] Audit all library transitive dependency attribution/license obligations. `docs/THIRD_PARTY_NOTICES.md` is a preliminary list only.
- [ ] Publish and verify help/support access. The debug fallback is GitHub Issues, which may require a GitHub account.
- [ ] Perform physical QA and internal testing from the exact release artifact, not only debug CI. Finalize Play listing, visuals, support details, app-ads.txt if applicable, and data disclosures.
- [ ] Have the final privacy text and controller details reviewed by the publisher or appropriate counsel for actual jurisdictions and processing.

## What is **not** required by default
- Account deletion workflow: currently there are **no user accounts** created by this application; do not pretend to delete Google accounts or purchase history.
- A separate Terms of Service page in every utility app is not universally mandated by Play; a clear one-off purchase disclosure is provided. Additional commercial or jurisdiction-specific terms can still be appropriate.

## Production build
Set public publisher properties via Gradle property files or CI secrets (not committed). For example:

```properties
PRIVACY_CONTROLLER_NAME=Actual publishing entity
PRIVACY_CONTACT_EMAIL=working-contact@valid-domain.example
PRIVACY_POLICY_URL=https://your-real-domain.example/magnetometalli/privacy
ADMOB_APP_ID=ca-app-pub-REAL_PUBLISHER_ID~APP_ID
ADMOB_BANNER_ID=ca-app-pub-REAL_PUBLISHER_ID/BANNER_ID
ADMOB_REWARDED_ID=ca-app-pub-REAL_PUBLISHER_ID/REWARDED_ID
```

**Example values above are placeholders; they are not valid release configuration.** Production builds fail closed until required properties are supplied. No personal address or email is fabricated.

Policy source references:
- Google Play Developer Program Policy, User Data: https://support.google.com/googleplay/android-developer/answer/10144311
- Google Play Developer Program Policy: https://support.google.com/googleplay/android-developer/answer/18265346
- Google UMP SDK: https://developers.google.com/admob/android/privacy
