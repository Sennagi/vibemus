import java.util.Properties

// 签名与服务器地址等敏感配置一律从 local.properties 读取（该文件不入库）：
//   mg.store.file / mg.store.password / mg.key.alias / mg.key.password / mg.cloud.base.url
// 2026-10-28：仓库转公开后，原先硬编码的签名密码与服务器 IP 已随历史暴露，
// 当前树不再保留任何明文（历史清理与更换 keystore 由仓库所有者另行决定）。
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

// 2026-12-19：`mg.cloud.base.url` 缺失时必须让构建直接失败。
// 它经 buildConfigField 编进 APK，是云同步「网盘 JSON 拉不到 + 无缓存」时的兜底地址；
// 缺了它 CLOUD_SYNC_BASE_URL 就是空串，CloudEndpoint.currentBaseUrl() 返回空，
// cloudApiCandidates() 返回空列表，cloudPull 在发请求之前就静默 return null ——
// 既没有请求也没有任何日志，表现为「登录正常、网络正常、收藏和听歌记录永远拉不下来」。
// release 包 90000 正是这样编出来的（local.properties 被清掉了这个键）。
val cloudBaseUrl = localProps.getProperty("mg.cloud.base.url")?.trim().orEmpty()
require(cloudBaseUrl.startsWith("http://") || cloudBaseUrl.startsWith("https://")) {
    "local.properties 缺少 mg.cloud.base.url（或不是 http(s) 地址）：云同步兜底地址不能为空，详见 app/build.gradle.kts"
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.sennagiapp.mgaide"
    // 0.9.5 的 miuix-material / miuix-core 要求 compileSdk >= 37.2。
    // AGP 9.2 的 compileSdk 整数写法会被解析成 37.0，故用带 minor 的字符串形式。
    // compileSdkVersion(String) 在 AGP 10 才移除，当前 9.2.1 可用。
    @Suppress("DEPRECATION")
    compileSdkVersion("android-37.2")

    defaultConfig {
        applicationId = "com.sennagi.mgaide"
        minSdk = 30
        targetSdk = 37
        // versionCode 单调递增（覆盖安装依赖它，不能回退）。
        // 2026-12-19 用户指定首发 versionCode = 90000（比此前内测的 900001 小，
        // 属于刻意回退：内测包需卸载重装，线上从 90000 起重新单调递增）。
        // 版本变更记录见根目录 CHANGELOG.md —— 此处不再堆版本流水。
        versionCode = 90000
        versionName = "9.0.000"
        buildConfigField(
            "String",
            "CLOUD_SYNC_BASE_URL",
            "\"$cloudBaseUrl\""
        )

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    signingConfigs {
        create("release") {
            storeFile = file(localProps.getProperty("mg.store.file") ?: "../../Key/key_mgaide")
            storePassword = localProps.getProperty("mg.store.password") ?: ""
            keyAlias = localProps.getProperty("mg.key.alias") ?: "key_mgaide"
            keyPassword = localProps.getProperty("mg.key.password") ?: ""
        }
    }

    buildTypes {
        // 2026-11-25 用户要求「设定两个包名，release 用现在这个，debug 用另外一个新的，
        // 这样就不用卸载重装」：
        // debug 的 applicationId 变成 com.sennagi.mgaide.debug —— 与正式包是两个独立 App，
        // 可以同时装着、互不覆盖（正式包的数据也不会被 debug 覆盖）。
        // ⚠️ 独立包 = 独立数据目录：debug 包是全新一份（设置/曲库/权限/登录态都要重新来一遍），
        //    这是并存必须付的代价，不是 bug。
        // 另外 BuildConfig.APPLICATION_ID 会跟着变成 ...debug，AppIntegrity 里
        // `context.packageName != BuildConfig.APPLICATION_ID` 那条自检仍然成立。
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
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
        buildConfig = true
        // debug 分支要用 resValue 覆盖 app_name（见 debug{} 里的说明）
        resValues = true
    }
}

dependencies {

    // Apple 样式歌词：直接用 MeiloX 同款官方库，动效与上游完全一致（2026-10-27 用户确认）
    // lyrics-core 是官方数据模型（SyncedLyrics/KaraokeLine），lyrics-ui 只把它作为
    // runtime 依赖发布，编译期需要显式声明
    implementation(libs.lyrics.core)
    implementation(libs.lyrics.ui)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.google.material)
    implementation(libs.androidx.material.icons.extended)

    // Media3 (ExoPlayer)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.common)
    implementation(libs.androidx.media3.session)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    // Networking
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.jsoup)

    // Image Loading
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)

    // Location
    implementation(libs.play.services.location)

    // Palette
    implementation(libs.androidx.palette.ktx)

    // QR / Camera
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.barcode.scanning)
    implementation(libs.zxing.core)

    implementation(libs.reorderable)

    // MCP HTTP Server
    implementation(libs.nanohttpd)

    // Room (SQLite ORM)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // WorkManager
    implementation(libs.androidx.work.runtime.ktx)

    // MIUIX official components (version managed in gradle/libs.versions.toml)
    implementation(libs.miuix.ui)
    implementation(libs.miuix.preference)
    implementation(libs.miuix.icons)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.squircle)
    implementation(libs.miuix.glass)
    implementation(libs.miuix.material)
    // miuix-glass-icons 已于 rc03 并入 miuix-icons-symbol，不再单独依赖

    // MIUIX navigation (predictive back, single-Activity Compose nav)
    implementation(project(":miuix-nav"))
    implementation(libs.androidx.navigationevent.compose)
    implementation(libs.kotlinx.serialization.json)

    // Backdrop blur library (Maven published, backdrop 2.0.0 + shapes 1.2.0)
    implementation(libs.backdrop)
    implementation(libs.shapes)

    // 连底弹窗直接使用本地 fork 的 NexioUI AAR（公开 BlurBottomSheet 材质 API）与 SoftGlass
    //
    // ⚠️ Version Catalog 不支持 file 依赖，所以路径这里是字面量。
    // 但**版本号不能在这里出现第二遍** —— 它已经在 gradle/libs.versions.toml 的
    // `nexioui` 里定义，这里从 Catalog 取，改版本只需改 Catalog 一处。
    // （2026-11-28 体检发现：Catalog 里写了 0.1.1，build 脚本里又写了一遍 0.1.1，
    //  两处不同步就会「Catalog 显示 0.1.1、实际打进包的是旧 AAR」。）
    implementation(files("libs/nexioui-fork-${libs.versions.nexioui.get()}.aar"))
    implementation(libs.softglass)
}
