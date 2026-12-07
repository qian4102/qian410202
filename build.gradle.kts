plugins {
    id("com.android.application")
}

android {
    namespace = "com.zhangdawang.everyday"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.zhangdawang.everyday"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "2.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isDebuggable = false
        }
        debug {
            isDebuggable = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
