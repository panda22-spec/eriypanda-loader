plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.eriypanda.loader"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.eriypanda.loader"
        minSdk = 24
        targetSdk = 34
        versionCode = 5
        versionName = "1.3.1"

        // Repo publik loader; jsDelivr menyajikan folder release/ pada branch main.
        buildConfigField(
            "String",
            "CDN_BASE_URL",
            "\"https://cdn.jsdelivr.net/gh/panda22-spec/eriypanda-loader@main/release\""
        )
        buildConfigField(
            "String",
            "RELEASE_ZIP_NAME",
            "\"AppProjects.zip\""
        )
        buildConfigField(
            "String",
            "GAME_VERSION",
            "\"4.7.0.21747\""
        )
        // Isi dengan tautan perolehan kunci bila tersedia; kosongkan agar tombol
        // GET KEY menampilkan instruksi hubungi pemilik.
        buildConfigField(
            "String",
            "GET_KEY_URL",
            "\"\""
        )
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
            // Memakai debug signing supaya APK release langsung bisa dipasang.
            // Untuk distribusi resmi, ganti dengan keystore pribadi.
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    packaging {
        resources.excludes += setOf("META-INF/AL2.0", "META-INF/LGPL2.1", "META-INF/DEPENDENCIES")
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")

    // Shizuku: status binder, izin, dan shell non-root untuk menulis ke folder data game.
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:aidl:13.1.5")
}
