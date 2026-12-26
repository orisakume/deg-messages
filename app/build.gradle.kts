import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.kapt)
    alias(libs.plugins.hilt)
}

val releaseSigningPropertiesFile = rootProject.file("keystore.properties")
val unsignedRelease = providers.gradleProperty("unsignedRelease").map(String::toBoolean).getOrElse(false)
val previewBuild = providers.gradleProperty("previewBuild").map(String::toBoolean).getOrElse(false)
val playBundle = providers.gradleProperty("playBundle").map(String::toBoolean).getOrElse(false)
require(!previewBuild || !playBundle) { "The isolated preview is a local APK, not a Play bundle." }
val hasReleaseSigning = !unsignedRelease && releaseSigningPropertiesFile.isFile
val releaseSigningProperties = Properties().apply {
    if (hasReleaseSigning) {
        releaseSigningPropertiesFile.inputStream().use(::load)
    }
}

android {
    namespace = "com.example.messages"
    compileSdk = 37
    if (!previewBuild) ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = if (playBundle) "io.github.orisakume.degmessages" else "com.example.messages"
        minSdk = 29
        targetSdk = 37
        // Follow the version numbering rule in docs/RELEASE_SIGNING.md when bumping these values.
        versionCode = 10
        versionName = "2.3.4"
        manifestPlaceholders["appLabel"] = "DEG Messages"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures { compose = true }

    if (!previewBuild) externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    splits {
        abi {
            isEnable = !playBundle
            reset()
            if (previewBuild) include("arm64-v8a") else include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
            isUniversalApk = !previewBuild
        }
    }

    buildTypes.named("debug") {
        applicationIdSuffix = if (previewBuild) ".preview" else ".debug"
        versionNameSuffix = if (previewBuild) "-preview" else "-debug"
        manifestPlaceholders["appLabel"] = if (previewBuild) "DEG Messages Preview" else "DEG Messages Debug"
    }

    buildTypes.named("release") {
        isMinifyEnabled = true
        isShrinkResources = true
        ndk.debugSymbolLevel = "SYMBOL_TABLE"
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
    }

    if (hasReleaseSigning) {
        signingConfigs {
            create("release") {
                storeFile = rootProject.file(requireNotNull(releaseSigningProperties.getProperty("storeFile")))
                storePassword = requireNotNull(releaseSigningProperties.getProperty("storePassword"))
                keyAlias = requireNotNull(releaseSigningProperties.getProperty("keyAlias"))
                keyPassword = requireNotNull(releaseSigningProperties.getProperty("keyPassword"))
            }
        }
        buildTypes.named("release") {
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions { jvmTarget = "17" }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        // Project-built copies come first and let the release build extract matching symbols.
        jniLibs.pickFirsts += setOf("**/libandroidx.graphics.path.so", "**/libdatastore_shared_counter.so")
    }
}

// The preview flag is deliberately debug-only; never create a release from native-toolchain opt-out.
androidComponents {
    beforeVariants(selector().withBuildType("release")) { variant ->
        if (previewBuild) variant.enable = false
    }
}

kapt { correctErrorTypes = true }

dependencies {
    constraints {
        implementation("androidx.graphics:graphics-path:1.0.1") { version { strictly("1.0.1") } }
        implementation("androidx.datastore:datastore-core-android:1.1.7") { version { strictly("1.1.7") } }
    }
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.work.runtime)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    kapt(libs.androidx.room.compiler)
    kapt(libs.hilt.compiler)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}
