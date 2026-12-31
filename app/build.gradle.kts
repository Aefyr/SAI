import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.androidx.room)
    alias(libs.plugins.legacy.kapt)
}

android {
    namespace = "com.aefyr.sai"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.aefyr.sai"
        // apksig 的 v1 签名使用 java.util.Base64（Android 8.0 / API 26 起可用）
        minSdk = 26
        targetSdk = 35
        versionCode = 60
        versionName = "4.5"
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    flavorDimensions += "version"
    productFlavors {
        create("normal") {
            dimension = "version"
            buildConfigField("int", "DEFAULT_THEME", "0")
            buildConfigField("int", "DEFAULT_DARK_THEME", "1")
            buildConfigField("boolean", "HIDE_DONATE_BUTTON", "false")
        }

        create("fdroid") {
            dimension = "version"
            applicationId = "com.aefyr.sai.fdroid"
            buildConfigField("int", "DEFAULT_THEME", "6")
            buildConfigField("int", "DEFAULT_DARK_THEME", "11")
            buildConfigField("boolean", "HIDE_DONATE_BUTTON", "false")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar", "*.aar"))))

    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core)
    implementation(libs.androidx.documentfile)

    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.lifecycle.livedata)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.runtime)

    implementation(libs.androidx.preference)
    implementation(libs.androidx.recyclerview)
    implementation(libs.material)

    implementation(libs.glide)
    implementation(libs.flexbox)
    implementation(libs.tooltips)
    implementation(libs.gson)
    implementation(libs.shimmer)
    implementation(libs.flexfilter) {
        exclude(group = "android.arch.lifecycle", module = "common-java8")
        exclude(group = "com.google.android", module = "flexbox")
    }
    implementation(libs.apksig)

    implementation(libs.androidx.room.runtime)
    kapt(libs.androidx.room.compiler)
    kapt(libs.kotlin.metadata.jvm)

    // Google services
    "normalImplementation"(libs.firebase.analytics)
    "normalImplementation"(libs.firebase.crashlytics)
    "normalImplementation"(libs.billing)

    // Shizuku/Sui
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)

    debugImplementation(libs.leakcanary.android)
}

if (gradle.startParameter.taskRequests.toString().contains("Normal")) {
    println("Google Play build detected, applying Google Services and Crashlytics plugins")
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

room {
    schemaDirectory("$projectDir/schemas")
}

kapt {
    arguments {
        arg("room.schemaLocation", "$projectDir/schemas")
    }
}
