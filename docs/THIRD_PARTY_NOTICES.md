# Third-party notices — initial dependency inventory
Updated 2026-12-02. **Not a complete dependency-license report.**

Direct dependencies observed in `app/build.gradle.kts`:

| Library / provider | Used for | Licensing or privacy reference |
| --- | --- | --- |
| AndroidX Activity, Lifecycle, Fragment, Core, Jetpack Compose and Material3 | UI, navigation, Android compatibility | Android Open Source licenses: https://source.android.com/docs/setup/about/licenses |
| Kotlin / Kotlin Compose compiler | Application code, Compose compiler | Kotlin project license: https://github.com/JetBrains/kotlin/blob/master/license/LICENSE.txt |
| Google Play Billing 8.x | One-time Pro purchase | Google Play policies: https://play.google.com/about/developer-content-policy/ |
| Google Mobile Ads SDK (AdMob) | Banner and rewarded ads | Google privacy: https://policies.google.com/privacy |
| Google User Messaging Platform (UMP) | Ad privacy choice management | https://developers.google.com/admob/android/privacy |

Apache 2.0 text: https://www.apache.org/licenses/LICENSE-2.0

Before production: run a dependency report covering **all transitive components** and carry any mandatory notices or license text in the released distribution. Do not assume every Google SDK is open source or covered by Apache-2.0. Review use of any third-party logo, icon and asset.
