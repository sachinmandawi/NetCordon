plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val persistentKeystorePath = System.getenv("NETCORDON_KEYSTORE_FILE")
val persistentKeystorePassword = System.getenv("NETCORDON_KEYSTORE_PASSWORD")
val persistentKeyAlias = System.getenv("NETCORDON_KEY_ALIAS")
val persistentKeyPassword = System.getenv("NETCORDON_KEY_PASSWORD")
val hasPersistentSigning = !persistentKeystorePath.isNullOrBlank() &&
    file(persistentKeystorePath).exists() &&
    !persistentKeystorePassword.isNullOrBlank() &&
    !persistentKeyAlias.isNullOrBlank() &&
    !persistentKeyPassword.isNullOrBlank()

android {
    namespace = "com.sachinmandawi.netcordon"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sachinmandawi.netcordon"
        minSdk = 26
        targetSdk = 35
        versionCode = System.getenv("ANDROID_VERSION_CODE")?.toIntOrNull()?.coerceAtLeast(1) ?: 15
        versionName = System.getenv("ANDROID_VERSION_NAME")?.takeIf { it.isNotBlank() } ?: "1.6.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    if (hasPersistentSigning) {
        signingConfigs {
            create("persistent") {
                storeFile = file(persistentKeystorePath!!)
                storePassword = persistentKeystorePassword
                keyAlias = persistentKeyAlias
                keyPassword = persistentKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            if (hasPersistentSigning) {
                signingConfig = signingConfigs.getByName("persistent")
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasPersistentSigning) {
                signingConfig = signingConfigs.getByName("persistent")
            }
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
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.biometric:biometric:1.2.0-alpha05")
    implementation("androidx.appcompat:appcompat:1.7.0")

    // Shizuku API
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    // Unit Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
