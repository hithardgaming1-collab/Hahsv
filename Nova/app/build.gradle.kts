plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Signing: if the build machine provides a keystore (the GitHub workflow does this from your repository
// secrets), release builds are signed with it, so every build is an update of the same app.
// Otherwise release builds are left unsigned and the debug build (signed with the debug key) is used.
val keystorePath: String? = System.getenv("NOVA_KEYSTORE")
val haveKeystore = keystorePath != null && File(keystorePath).exists()

// Optional default VirusTotal key for Dragon Shield, baked in at build time (GitHub secret VT_API_KEY).
// Anyone who gets the APK can pull the key out of it, so typing the key into the app is safer.
val vtKey: String = (System.getenv("VT_API_KEY") ?: "").filter { it.isLetterOrDigit() }

android {
    namespace = "com.example.nova"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.nova"
        minSdk = 26
        // Targeting 33 keeps foreground-service behaviour identical on Android 11-13,
        // which is what the Narzo 50A Prime runs.
        targetSdk = 33
        versionCode = 2
        versionName = "1.1"

        // The Narzo 50A Prime (Unisoc T612) is 64-bit ARM. Keep 32-bit ARM as a fallback.
        ndk {
            abiFilters.addAll(listOf("arm64-v8a", "armeabi-v7a"))
        }

        buildConfigField("String", "VT_API_KEY", "\"$vtKey\"")
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        if (haveKeystore) {
            create("nova") {
                storeFile = File(keystorePath!!)
                storePassword = System.getenv("NOVA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("NOVA_KEY_ALIAS")
                keyPassword = System.getenv("NOVA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (haveKeystore) signingConfig = signingConfigs.getByName("nova")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    // Offline speech recognition (runs fully on the phone).
    implementation("net.java.dev.jna:jna:5.13.0@aar")
    implementation("com.alphacephei:vosk-android:0.3.47")

    testImplementation("junit:junit:4.13.2")
}
