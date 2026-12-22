import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// ── Release signing ─────────────────────────────────────────────────────────
// Resolved from (in order of precedence): a keystore.properties file at the
// repo root, then Gradle/project properties (-Pandroid.release.<key>=... or
// gradle.properties), then environment variables. Expected keystore.properties
// keys (standard Java KeyStore file):
//   storeFile=/absolute/or/repo-relative/path/to/release.keystore
//   storePassword=...
//   keyAlias=...
//   keyPassword=...
// None of this is required today: if any piece is missing, or the referenced
// keystore file doesn't actually exist on disk, `hasReleaseSigning` is false
// and the release build type is left unsigned so `assembleRelease` still
// succeeds (e.g. for a checkout with no keystore). Play upload signing can be
// switched on later purely by dropping a keystore.properties into place, or
// setting the env vars, in CI — no build script changes needed.
fun releaseSigningProp(propKey: String, envKey: String): String? {
    val keystoreProps = Properties().apply {
        val f = rootProject.file("keystore.properties")
        if (f.exists()) FileInputStream(f).use { load(it) }
    }
    return keystoreProps.getProperty(propKey)
        ?: (findProperty("android.release.$propKey") as String?)
        ?: System.getenv(envKey)
}

val releaseStoreFilePath = releaseSigningProp("storeFile", "ANDROID_RELEASE_STORE_FILE")
val releaseStorePassword = releaseSigningProp("storePassword", "ANDROID_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = releaseSigningProp("keyAlias", "ANDROID_RELEASE_KEY_ALIAS")
val releaseKeyPassword = releaseSigningProp("keyPassword", "ANDROID_RELEASE_KEY_PASSWORD")
val releaseKeystoreFile = releaseStoreFilePath?.let { rootProject.file(it) }

val hasReleaseSigning = releaseKeystoreFile?.exists() == true &&
    releaseStorePassword != null && releaseKeyAlias != null && releaseKeyPassword != null

// Google Play rejects an unsigned upload, so say so rather than failing silently
// when a keystore.properties file is there but can't be used.
if (!hasReleaseSigning && rootProject.file("keystore.properties").exists()) {
    logger.warn(
        "WARNING: keystore.properties was found, but a value is missing or its storeFile " +
            "does not exist. Release builds will be UNSIGNED and Google Play will reject them."
    )
}

android {
    namespace = "com.astrotarot"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.astrotarot"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            // AGP 9 DSL: a single toggle turns on both R8 code shrinking/
            // obfuscation and (coupled) resource shrinking - there's no
            // separate isMinifyEnabled/isShrinkResources pair in this DSL
            // shape. Keep rules are picked up automatically by convention
            // from src/main/keepRules/*.keep (see rules.keep) - no
            // proguardFiles() wiring needed/available with this DSL.
            optimization {
                enable = true
            }
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            // else: release stays unsigned (assembleRelease still succeeds;
            // the artifact just can't be installed/uploaded until signed).
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.play.services.location)
    implementation(libs.play.billing)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(project(":engine"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}