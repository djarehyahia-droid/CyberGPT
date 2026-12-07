plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.djarahe.panl"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.djarahe.panl"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}
