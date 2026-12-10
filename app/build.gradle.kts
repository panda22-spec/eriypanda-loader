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

        buildConfigField(
            "String",
            "CDN_BASE_URL",
            "\"https://panda22-spec.github.io/eriypanda-loader/release/\""
        )
        buildConfigField(
            "String",
            "RELEASE_ZIP_NAME",
            "\"AppProjects.zip\""
        )
        buildConfigField(
            "String",
            "GAME_VERSION",
            "\"v4.7.0.21747\""
        )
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
        resources.excludes += setOf(
            "META-INF/AL2.0",
            "META-INF/LGPL2.1"
        )
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    
    // Rikka & Shizuku
    implementation("moe.shizuku.api:shizuku-api:4.0.2")
    implementation("moe.shizuku.api:shizuku-provider:4.0.2")
}
