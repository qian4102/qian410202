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
        versionCode = 3
        versionName = "2.1"
    }

    // 固定签名：保证每次云端编译出的 APK 签名一致，可覆盖安装不丢数据
    signingConfigs {
        create("release") {
            storeFile = file("../signing/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("release")
        }
        release {
            isMinifyEnabled = false
            isDebuggable = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
