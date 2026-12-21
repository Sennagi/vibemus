plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "top.yukonga.miuix.kmp.nav"
    // 0.9.5 的 miuix-material / miuix-core 要求 compileSdk >= 37.2。
    // AGP 9.2 的 compileSdk 整数写法会被解析成 37.0，故用带 minor 的字符串形式。
    // compileSdkVersion(String) 在 AGP 10 才移除，当前 9.2.1 可用。
    @Suppress("DEPRECATION")
    compileSdkVersion("android-37.2")

    defaultConfig {
        minSdk = 30
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))

    // Compose
    implementation(libs.androidx.ui)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.runtime)

    // Lifecycle
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // MIUIX squircle (absoluteSquircleClip)
    implementation(libs.miuix.squircle)

    // Navigation event (predictive back dispatch)
    implementation(libs.androidx.navigationevent.compose)

    // BackHandler fallback when predictive back is toggled off
    implementation(libs.androidx.activity.compose)

    // Serialization (NavBackStack persistence)
    implementation(libs.kotlinx.serialization.json)
}
