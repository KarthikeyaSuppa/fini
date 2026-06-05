plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.fini"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.fini"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        multiDexEnabled = true

        ndk {
            // x86_64 removed: no llama.cpp .so for x86_64 in jniLibs
            abiFilters += listOf("arm64-v8a")
        }

        externalNativeBuild {
            cmake {
                cppFlags += "-std=c++17"
                arguments += "-DANDROID_STL=c++_shared"
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        jniLibs {
            // Extract native libs to the on-disk nativeLibraryDir. REQUIRED: ggml's
            // dynamic CPU backend (libggml-cpu-android_*.so) is registered via
            // ggml_backend_load_all_from_path(), which does a real filesystem dlopen —
            // it can't see libs that are only mmap'd from inside the APK.
            useLegacyPackaging = true

            // Keep first copy when multiple sources provide the same .so
            pickFirsts += setOf(
                "lib/arm64-v8a/libsqlcipher.so",
                "lib/x86_64/libsqlcipher.so",
                // llama.cpp b9482 runtime libraries (only the ones we actually ship)
                "lib/arm64-v8a/libggml-base.so",
                "lib/arm64-v8a/libggml.so",
                "lib/arm64-v8a/libllama.so",
                // CPU backend variants
                "lib/arm64-v8a/libggml-cpu-android_armv8.0_1.so",
                "lib/arm64-v8a/libggml-cpu-android_armv8.2_1.so",
                "lib/arm64-v8a/libggml-cpu-android_armv8.2_2.so",
                "lib/arm64-v8a/libggml-cpu-android_armv8.6_1.so",
                "lib/arm64-v8a/libggml-cpu-android_armv9.0_1.so",
                "lib/arm64-v8a/libggml-cpu-android_armv9.2_1.so",
                "lib/arm64-v8a/libggml-cpu-android_armv9.2_2.so",
            )
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            isDebuggable = true
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
        arg("room.incremental", "true")
    }
}

dependencies {
    // Compose BOM
    val composeBom = platform(libs.compose.bom)
    implementation(composeBom)
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.foundation)
    implementation(libs.compose.runtime)
    implementation(libs.activity.compose)
    implementation(libs.navigation.compose)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.compose.ui.tooling.preview)

    // Lifecycle
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.process)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.hilt.work)
    ksp(libs.hilt.work.compiler)

    // Room + SQLCipher
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.sqlcipher.android)
    implementation(libs.sqlite.ktx)

    // Coroutines
    implementation(libs.coroutines.android)

    // Security
    implementation(libs.biometric)
    implementation(libs.security.crypto)
    implementation(libs.appcompat)

    // WorkManager
    implementation(libs.work.runtime.ktx)

    // Glance (home-screen balance widget)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)

    // Charts
    implementation(libs.vico.compose)
    implementation(libs.vico.compose.m3)

    // JSON (LLM response parsing)
    implementation(libs.kotlinx.serialization.json)

    // Preferences
    implementation(libs.datastore.preferences)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    androidTestImplementation(libs.junit.ext)
    androidTestImplementation(libs.espresso)
    androidTestImplementation(composeBom)
}
