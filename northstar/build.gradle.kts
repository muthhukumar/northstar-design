plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    `maven-publish`
}

group = "com.muthukumar.northstar"
version = providers.gradleProperty("design.version").get()

android {
    namespace = "com.muthukumar.northstar.design"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
    sourceSets.named("test") { kotlin.directories.add("../testing") } // what both modules' tests share
    publishing { singleVariant("release") { withSourcesJar() } }
}

kotlin {
    explicitApi()
    compilerOptions { allWarningsAsErrors.set(true) }
}

dependencies {
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.animation)
    implementation(libs.androidx.activity.compose) // the Back button, for sheets and dialogs
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.compose.ui.test.manifest)
}

// com.muthukumar.northstar:northstar-design, in this repo's GitHub Packages. CI does it: see "As a package" in the README.
publishing {
    publications {
        register<MavenPublication>("release") {
            artifactId = "northstar-design"
            afterEvaluate { from(components["release"]) }
        }
    }
    repositories {
        maven("https://maven.pkg.github.com/muthhukumar/northstar-design") {
            name = "GitHubPackages"
            credentials {
                username = System.getenv("GITHUB_ACTOR")
                password = System.getenv("GITHUB_TOKEN")
            }
        }
    }
}

// Robolectric's newest Android needs Java 21; the build itself stays on 17.
tasks.withType<Test>().configureEach {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
}
