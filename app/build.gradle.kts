import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// The same key as the 0.5 catalog, from the git-ignored keystore.properties at the top of the repo. Without it a release
// build is debug-signed: good for a look, but Parcel cannot update the phone with it.
val keystoreFile = rootProject.file("../keystore.properties")
val keystoreProps = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) } }

android {
    namespace = "com.muthukumar.weave2.demo"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.muthukumar.weave2.demo"
        minSdk = 26
        targetSdk = 37
        // CI passes both when it publishes.
        versionCode = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 1
        versionName = System.getenv("VERSION_NAME")?.takeIf { it.isNotBlank() } ?: "2.0-local"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    if (keystoreFile.exists()) {
        signingConfigs.create("release") {
            storeFile = keystoreFile.resolveSibling(keystoreProps.getProperty("storeFile"))
            storePassword = keystoreProps.getProperty("storePassword")
            keyAlias = keystoreProps.getProperty("keyAlias")
            keyPassword = keystoreProps.getProperty("keyPassword")
        }
    }
    buildTypes {
        // Judge motion on this build: a debuggable Compose app stutters on its own.
        release {
            isMinifyEnabled = true
            signingConfig = signingConfigs.getByName(if (keystoreFile.exists()) "release" else "debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

dependencies {
    implementation(project(":weave"))
    implementation(libs.androidx.activity.compose)
}
