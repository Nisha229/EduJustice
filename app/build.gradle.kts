import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
    id("org.jetbrains.kotlin.plugin.serialization") version libs.versions.kotlin.get()
}

android {
    namespace = "com.example.edujusticeai"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.edujusticeai"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Load API key from local.properties (add GEMINI_API_KEY there)
        val props = Properties().apply {
            val f = rootProject.file("local.properties")
            if (f.exists()) f.inputStream().use { this.load(it) }
        }
        buildConfigField("String", "GEMINI_API_KEY", "\"${props.getProperty("GEMINI_API_KEY", "")}\"")
        buildConfigField("String", "VOICE_API_URL", "\"${props.getProperty("VOICE_API_URL", "")}\"")
        buildConfigField("String", "VOICE_API_KEY", "\"${props.getProperty("VOICE_API_KEY", "")}\"")
        buildConfigField("String", "IMAGE_API_URL", "\"${props.getProperty("IMAGE_API_URL", "")}\"")
        buildConfigField("String", "IMAGE_API_KEY", "\"${props.getProperty("IMAGE_API_KEY", "")}\"")
        buildConfigField("String", "AID_API_URL", "\"${props.getProperty("AID_API_URL", "")}\"")
        buildConfigField("String", "TEXT_API_URL", "\"${props.getProperty("TEXT_API_URL", "")}\"")
        buildConfigField("String", "TEXT_API_KEY", "\"${props.getProperty("TEXT_API_KEY", "")}\"")
        buildConfigField("String", "OCR_API_URL", "\"${props.getProperty("OCR_API_URL", "")}\"")
        buildConfigField("String", "OCR_API_KEY", "\"${props.getProperty("OCR_API_KEY", "")}\"")
        buildConfigField("String", "LOCALAI_BASE_URL", "\"${props.getProperty("LOCALAI_BASE_URL", "")}\"")
        buildConfigField("String", "LOCALAI_API_KEY", "\"${props.getProperty("LOCALAI_API_KEY", "")}\"")
        buildConfigField("String", "VOICE_MODE", "\"${props.getProperty("VOICE_MODE", "")}\"")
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
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)

    // Navigation & image loading
    implementation(libs.androidx.navigation.compose)
    implementation(libs.coil.compose)
    implementation(libs.okhttp3)
    implementation(libs.okhttp3.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.play.services.auth)
    // Maps (OSMDroid)
    implementation(libs.osmdroid.android)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.storage)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}