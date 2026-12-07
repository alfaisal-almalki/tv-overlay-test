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
        targetSdk = 34
        versionCode = 6
        versionName = "0.6"
    }

    signingConfigs {
        create("persistent") {
            storeFile = rootProject.file("hakeeha-signing.p12")
            storePassword = System.getenv("HAKEEHA_SIGNING_PASSWORD")
            keyAlias = System.getenv("HAKEEHA_SIGNING_ALIAS")
            keyPassword = System.getenv("HAKEEHA_SIGNING_PASSWORD")
            storeType = "PKCS12"
        }
    }
    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("persistent")
        }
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

dependencies {
    implementation("com.google.zxing:core:3.5.3")
}
