# Play Data Safety — working mapping (NOT a final submission)
Version: 2026-12-02

This sheet is for verifying Play Console declarations. **Do not copy the table into Play without checking current SDK disclosures and actual behavior.**

| Area | App processing | Location / disclosure check |
| --- | --- | --- |
| Magnetic field + sensor accuracy + local timestamp | Read on device and saved to app-owned SQLite; CSV only when the user explicitly shares | No first-party remote upload in current source; confirm runtime |
| App configuration (theme, language, unit, threshold, baseline) | Stored in SharedPreferences on device | Cleared by Settings action or uninstall |
| Google Play Billing | Purchase identifiers/state and cached local Pro entitlement | Google Play processing, purchase tokens in SDK; verify SDK policy |
| AdMob / Mobile Ads | SDK may collect IP, ad IDs/device information, interactions, diagnostics; depends on consent & configuration | Review current Google Mobile Ads SDK Data Safety instructions before declaring collected/shared/optional |
| Google User Messaging Platform | Consent status and related signals | UMP/AdMob processing controlled by Google; review provider privacy |
| User-initiated CSV sharing | Data exported through ACTION_SEND to the selected recipient | Receiving app controls its own processing; user decides |
| Notifications and foreground service | Local permission, on-device threshold alerts | No app-specific remote notifications; verify Android behavior |

## Checks
- [ ] Is each SDK currently used and initialized only in allowed circumstances?
- [ ] What data does each SDK collect, process, share, and use for ads/diagnostics/security? Check Google's latest Play Data Safety documentation.
- [ ] Verify if data is collected as optional/required; what purposes/retention, in which countries, and the lawful bases.
- [ ] Use **same answers** in Google Play Data Safety form, externally published Privacy Policy and in-app disclosures.
- [ ] Account deletion checkbox: app offers no app-created account. Confirm before submission.
- [ ] Clear local data deletes only app-owned SQLite history, cache and preferences; SDK/Google data are outside its scope.
- [ ] Verify release app ID/ad consent and any new SDK introduced later.
