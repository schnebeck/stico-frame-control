// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.aboutlibraries)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "de.schnebeck.photoframe.companion"
    compileSdk = 37

    defaultConfig {
        applicationId = "de.schnebeck.photoframe.companion"
        minSdk = 24
        targetSdk = 36
        // The frame and its companion carry the same version, because they speak the same protocol
        versionCode = 16
        versionName = "1.1.0"
    }

    androidResources {
        // Libraries bring further languages, which would keep a device from its second choice
        localeFilters += listOf("en", "de")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // java.time is part of the platform only from API 26 on
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        // Lets the log calls of the tested code pass
        unitTests.isReturnDefaultValues = true
        unitTests.all { it.useJUnitPlatform() }
    }

    lint {
        // Frame and companion have the same target
        disable += "OldTargetApi"
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

// The packages carry the name of the project and the version
base.archivesName = "stico-frame-control-${android.defaultConfig.versionName}"

aboutLibraries {
    // Libraries and licences of the release for the page about the app, and the entry of the app itself
    collect {
        configPath = rootProject.file(providers.gradleProperty("photoframe.core").getOrElse("core")).resolve("aboutlibraries")
        filterVariants.addAll("release")
        includePlatform = false
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(project(":core"))
    implementation(libs.androidx.media3.effect)
    implementation(libs.androidx.media3.transformer)
    implementation(libs.androidx.work.runtime)
    implementation(libs.coil.compose)

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
}
