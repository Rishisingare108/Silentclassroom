plugins {
    // ----------------- FIX -----------------
    // Replaced 'alias(libs.plugins.android.application)' with the standard ID
    id("com.android.application")
    // ---------------------------------------
}

android {
    namespace = "com.example.silentclassroom"
    compileSdk = 34 // Updated to a modern SDK

    defaultConfig {
        applicationId = "com.example.silentclassroom"
        minSdk = 26 // Setting minSdk to 26 (Android 8.0) is good for modern apps
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    // Enable viewBinding (optional but recommended)
    buildFeatures {
        viewBinding = true
    }
}

dependencies {

    // --- ADD THESE LIBRARIES ---
    implementation("com.google.android.material:material:1.12.0") // For Material Design (Switch, FAB, Cards)
    implementation("androidx.cardview:cardview:1.0.0") // For CardView
    implementation("com.google.code.gson:gson:2.10.1") // Already using, but ensure it's here

    // ----------------- FIX -----------------
    // Replaced all 'libs.androidx...' with the full dependency names
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    // ---------------------------------------
}