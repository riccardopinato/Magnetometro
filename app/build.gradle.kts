plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.tuonome.magnetometalli"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.tuonome.magnetometalli"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        manifestPlaceholders["admobAppId"] = providers.gradleProperty("ADMOB_APP_ID")
            .orElse("ca-app-pub-3940256099942544~3347511713").get()
        buildConfigField("String", "ADMOB_BANNER_ID", "\""+providers.gradleProperty("ADMOB_BANNER_ID").orElse("ca-app-pub-3940256099942544/6300978111").get()+"\"")
        buildConfigField("String", "PRIVACY_CONTROLLER_NAME", "\\\""+providers.gradleProperty("PRIVACY_CONTROLLER_NAME").orElse("").get()+"\\\"")
        buildConfigField("String", "PRIVACY_CONTACT_EMAIL", "\\\""+providers.gradleProperty("PRIVACY_CONTACT_EMAIL").orElse("").get()+"\\\"")
        buildConfigField("String", "PRIVACY_POLICY_URL", "\\\""+providers.gradleProperty("PRIVACY_POLICY_URL").orElse("").get()+"\\\"")
        buildConfigField("String", "ADMOB_REWARDED_ID", "\""+providers.gradleProperty("ADMOB_REWARDED_ID").orElse("ca-app-pub-3940256099942544/5224354917").get()+"\"")
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.06.00"))
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.fragment:fragment-ktx:1.8.9")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("com.android.billingclient:billing:8.0.0")
    implementation("com.google.android.gms:play-services-ads:23.4.0")
    implementation("com.google.android.ump:user-messaging-platform:3.0.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}

// A debug APK can use Google's official test ad IDs. Production must not.
val verifyProductionConfig = tasks.register("verifyProductionConfig") {
    doLast {
        listOf("ADMOB_APP_ID", "ADMOB_BANNER_ID", "ADMOB_REWARDED_ID").forEach { key ->
            val value = providers.gradleProperty(key).orNull
            check(!value.isNullOrBlank() && !value.startsWith("ca-app-pub-3940256099942544")) {
                "Release blocked: configure production $key and verify UMP/Privacy Policy before publishing"
            }
        }
        val privacyUrl = providers.gradleProperty("PRIVACY_POLICY_URL").orNull.orEmpty()
        val controller = providers.gradleProperty("PRIVACY_CONTROLLER_NAME").orNull.orEmpty()
        val email = providers.gradleProperty("PRIVACY_CONTACT_EMAIL").orNull.orEmpty()
        check(privacyUrl.startsWith("https://") && !privacyUrl.contains("example.com") && !privacyUrl.endsWith(".pdf", ignoreCase = true)) {
            "Release blocked: set a public, accessible HTTPS PRIVACY_POLICY_URL (not PDF)"
        }
        check(controller.isNotBlank() && email.contains("@") && email.substringAfter("@").contains(".")) {
            "Release blocked: set real PRIVACY_CONTROLLER_NAME and PRIVACY_CONTACT_EMAIL"
        }
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(verifyProductionConfig)
}
