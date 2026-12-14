plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.pocketbuddy.twod"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.pocketbuddy.twod"
        minSdk = 26
        targetSdk = 32
        versionCode = 3
        versionName = "2.0"
    }
}
