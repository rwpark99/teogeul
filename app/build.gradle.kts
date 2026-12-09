plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "io.github.lens0021.teogeul"
    compileSdk = 34

    defaultConfig {
        applicationId = "io.github.lens0021.teogeul"
        minSdk = 26
        targetSdk = 34

        val versionString = "1.2.0" // x-release-please-version
        // rwpark99 fork: 한/영 전환 수정판 (upstream 1.2.0 기반)
        val forkSuffix = "-rw11"
        val forkBuild = 11
        versionName = versionString + forkSuffix

        // Auto-calculate versionCode from versionName (e.g., 1.2.3 -> 10203), plus fork build
        val parts = versionString.split(".")
        versionCode = parts[0].toInt() * 10000 + parts[1].toInt() * 100 + parts[2].toInt() + forkBuild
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
        kotlinCompilerExtensionVersion = "1.5.10"
    }

    signingConfigs {
        create("release") {
            System.getenv("TEOGEUL_KEYSTORE")?.let { storeFile = file(it) }
            storePassword = System.getenv("TEOGEUL_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("TEOGEUL_KEY_ALIAS") ?: "teogeul"
            keyPassword = System.getenv("TEOGEUL_KEY_PASSWORD") ?: System.getenv("TEOGEUL_KEYSTORE_PASSWORD")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android.txt"), "proguard-rules.txt")
            // Use debug signing config for development/testing releases,
            // unless a release keystore is provided via environment variables.
            signingConfig =
                if (System.getenv("TEOGEUL_KEYSTORE") != null) {
                    signingConfigs.getByName("release")
                } else {
                    signingConfigs.getByName("debug")
                }
        }
    }

    applicationVariants.all {
        outputs.all {
            val outputImpl = this as com.android.build.gradle.internal.api.BaseVariantOutputImpl
            val buildType = buildType.name
            val version = versionName
            outputImpl.outputFileName = "teogeul-$buildType-$version.apk"
        }
    }

    lint {
        checkAllWarnings = true
        disable += setOf("MissingTranslation", "ObsoleteLintCustomCheck")
        error += setOf("MissingPrefix", "StringFormatInvalid")
    }
}

repositories {
    google()
    mavenCentral()
}

configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "com.squareup" && requested.name == "javapoet") {
            useVersion(libs.versions.javapoet.get())
        }
    }
}

dependencies {
    implementation(libs.kotlin.stdlib)
    implementation(libs.coroutines.android)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)

    // Compose BOM
    val composeBom = platform(libs.compose.bom)
    implementation(composeBom)

    // Compose
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.navigation.compose)
    implementation(libs.datastore.preferences)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    debugImplementation(libs.compose.ui.tooling)
}
