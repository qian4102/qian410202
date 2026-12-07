plugins {
    id("com.android.application") version "8.5.2"
}

android {
    namespace = "com.zhangdawang.everyday"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.zhangdawang.everyday"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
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
