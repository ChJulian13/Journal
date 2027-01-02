plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.chjulian.journal.resources"
    compileSdk {
        version = release(libs.versions.app.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.app.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        minSdk = libs.versions.app.minSdk.get().toInt()
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
