plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.shearinnick.dailyquest"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.shearinnick.dailyquest"
        minSdk = 26
        targetSdk = 36
        // Each cloud build gets a higher number, so it installs as an update.
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toInt() ?: 1
        versionName = "0.2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        // A fixed test key, so new builds install over old ones. Never use it for a store release.
        getByName("debug") {
            storeFile = rootProject.file("signing/debug.p12")
            storeType = "pkcs12"
            storePassword = "android"
            keyAlias = "dailyquest-debug"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            // Keeps test builds separate from a future store release.
            applicationIdSuffix = ".debug"
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.glance:glance-appwidget:1.2.0")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
