plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val stableKeystore: String? = System.getenv("LINA_KEYSTORE")
val appToken: String = System.getenv("LINA_APP_TOKEN") ?: ""

android {
    namespace = "com.lina.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.lina.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 10
        versionName = "0.8.0"

        buildConfigField("String", "LINA_API_URL", "\"https://lina-api.hanyezzataziz.workers.dev\"")
        buildConfigField("String", "LINA_APP_TOKEN", "\"$appToken\"")
    }

    signingConfigs {
        if (stableKeystore != null) {
            create("stable") {
                storeFile = file(stableKeystore)
                storePassword = System.getenv("LINA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("LINA_KEY_ALIAS")
                keyPassword = System.getenv("LINA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            if (stableKeystore != null) {
                signingConfig = signingConfigs.getByName("stable")
            }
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

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
