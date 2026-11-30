plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "app.gametranslator.tvtest"
    compileSdk = 34

    defaultConfig {
        applicationId = "app.gametranslator.tvtest"
        minSdk = 26
        // 33 عمداً: يتجنب شروط نوع الخدمة الأمامية في أندرويد 14 أثناء التجربة
        targetSdk = 33
        versionCode = 1
        versionName = "0.1"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
