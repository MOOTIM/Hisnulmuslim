import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

/*
 * Release signing (the Google Play "upload key").
 *
 * The key is never stored in this repository. It is read from, in order:
 *  1. environment variables (used by the GitHub workflow, filled from repository secrets):
 *       HISN_KEYSTORE_PATH, HISN_KEYSTORE_PASSWORD, HISN_KEY_ALIAS, HISN_KEY_PASSWORD
 *  2. a local, git-ignored `keystore.properties` file in the project root with
 *       storeFile, storePassword, keyAlias, keyPassword
 * If neither is present, release builds fall back to the debug key so they still install
 * for testing. Such a build must NOT be uploaded to Google Play.
 */
val localSigning = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun signingValue(env: String, prop: String): String? =
    System.getenv(env)?.takeIf { it.isNotBlank() } ?: localSigning.getProperty(prop)?.takeIf { it.isNotBlank() }

val uploadStoreFile = signingValue("HISN_KEYSTORE_PATH", "storeFile")
val hasUploadKey = uploadStoreFile != null && file(uploadStoreFile).exists()

android {
    namespace = "com.hisnulmuslim.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.hisnulmuslim.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "2.2.0"
    }

    signingConfigs {
        if (hasUploadKey) {
            create("upload") {
                storeFile = file(uploadStoreFile!!)
                storePassword = signingValue("HISN_KEYSTORE_PASSWORD", "storePassword")
                keyAlias = signingValue("HISN_KEY_ALIAS", "keyAlias")
                keyPassword = signingValue("HISN_KEY_PASSWORD", "keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasUploadKey) signingConfigs.getByName("upload") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Lets the release APK use the precompiled (baseline) profiles that Compose and AndroidX ship,
    // so the first launch and first scroll run compiled code instead of being interpreted.
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")

    // Prayer times and Qibla, calculated on the device (MIT licence, no transitive dependencies).
    implementation("com.batoulapps.adhan:adhan:1.2.1")
}
