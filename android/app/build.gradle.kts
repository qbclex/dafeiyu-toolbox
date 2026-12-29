// 应用模块构建脚本
// 依赖坐标统一维护在 gradle/libs.versions.toml。
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.dafeiyu.toolsapp"
    compileSdk = 37

    // 正式签名：自有 keystore（课程项目自签名证书，仅用于标识同一发布者）。
    // 注意：签名与旧版 debug 包不同，已安装旧版的用户需先卸载再安装。
    signingConfigs {
        create("release") {
            storeFile = file("keystore/dafeiyu-release.jks")
            storePassword = "dafeiyu2026"
            keyAlias = "dafeiyu"
            keyPassword = "dafeiyu2026"
        }
    }

    defaultConfig {
        applicationId = "com.dafeiyu.toolbox"
        minSdk = 26
        targetSdk = 36
        versionCode = 62
        versionName = "1.12.10"
        // 展示版跳过 GitHub 点星门槛；正式包保持原逻辑
        buildConfigField("boolean", "STAR_GATE_ENABLED", "true")
        // FongMi QuickJS 只出 arm64-v8a / armeabi-v7a，x86_64 模拟器走 arm64 转译
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources { noCompress += listOf("arsc", "jpg", "png", "so") }
    packaging { jniLibs { useLegacyPackaging = false } }
    // 离线环境没有 lint 依赖；release 打包不做 lint 阻塞
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    // debug：不裁剪，方便定位问题；release：R8 裁剪 + 混淆 + 资源压缩
    buildTypes {
        debug {
            isMinifyEnabled = false
            isShrinkResources = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // 正式签名：使用自有 release keystore，不再沿用 debug 签名
            signingConfig = signingConfigs.getByName("release")
        }
        // 展示版：与 1.7.0 同一套代码，仅去掉肥鱼小屋的 GitHub Star 门槛。
        // 独立包名，可与正式包同时安装；应用名/入口文案标注展示版。
        create("showcase") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".showcase"
            versionNameSuffix = "-showcase"
            buildConfigField("boolean", "STAR_GATE_ENABLED", "false")
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}

// Compose 分组映射产物只用于 R8 的 mapping 报告，不影响应用内容；
// 离线/内网环境拉不到 compose-group-mapping 时会卡住 release 构建，这里直接跳过整条任务链。
tasks.matching { it.name.contains("ComposeMapping") }.configureEach { enabled = false }
run {
    val f = layout.buildDirectory
        .file("intermediates/compose_mapping/release/compose-mapping-errors.txt").get().asFile
    if (!f.exists()) {
        f.parentFile?.mkdirs()
        f.writeText("")
    }
}

dependencies {
    // Legado 书源规则引擎：本地锁定依赖，避免依赖源波动影响构建
    implementation(fileTree("libs") { include("*.jar") })
    // legado 原版阅读引擎依赖的原生 View 组件（appcompat / constraintlayout / fragment）
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.constraintlayout:constraintlayout:2.1.0")
    implementation("androidx.fragment:fragment:1.5.4")
    implementation(libs.androidx.compose.material.material.android)
    implementation(libs.androidx.compose.material.material.icons.extended.android)
    implementation(libs.androidx.compose.material3.adaptive.adaptive.navigation.android)
    implementation(libs.androidx.compose.material3.material3.adaptive.navigation.suite.android)
    implementation(libs.androidx.compose.material3.material3.window.size.cls.android)
    implementation(libs.androidx.core.core.splashscreen)
    implementation(libs.androidx.legacy.legacy.support.v4)
    implementation(libs.androidx.navigation.navigation.common.android)
    implementation(libs.androidx.navigation.navigation.compose.android)
    implementation(libs.androidx.navigation.navigation.runtime.android)
    implementation(libs.androidx.navigationevent.navigationevent.compose.android)
    implementation(libs.androidx.palette.palette.ktx)
    implementation(libs.androidx.security.security.crypto)
    implementation(libs.ch.obermuhlner.big.math)
    implementation(libs.cn.six.tail.lunar)
    implementation(libs.com.amap.api.location)
    implementation(libs.com.baidu.mobstat.mtj.sdk)
    implementation(libs.com.caverock.androidsvg.aar)
    implementation(libs.com.github.eudycontreras.snap.scaffold)
    implementation(libs.com.github.kvcolorpalette.kvcolorpalette.android)
    implementation(libs.com.github.kvcolorpalette.kvcolorpicker.android)
    implementation(libs.com.google.android.gms.play.services.location)
    implementation(libs.com.google.zxing.core)
    implementation(libs.com.materialkolor.material.kolor.android)
    implementation(libs.com.mocharealm.accompanist.lyrics.ui.android)
    implementation(libs.com.mohamedrejeb.richeditor.richeditor.compose.android)
    implementation(libs.com.patrykandpatrick.vico.compose.m3.android)
    implementation(libs.com.squareup.okhttp3.okhttp.android)
    implementation(libs.com.tom.roush.pdfbox.android)
    implementation(libs.io.coil.kt.coil3.coil.compose.android)
    implementation(libs.io.coil.kt.coil3.coil.gif)
    implementation(libs.io.coil.kt.coil3.coil.network.okhttp.android) {
        // 原包用 okhttp-android 5.5.0；coil 的 POM 仍指向 okhttp 4.12.0，排除以免类重复
        exclude(group = "com.squareup.okhttp3", module = "okhttp")
    }
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.io.coil.kt.coil3.coil.video)
    implementation(libs.io.github.densermeerkat.hyphen.android)
    implementation(libs.io.github.kyant0.capsule)
    implementation(libs.io.github.oikvpqya.compose.fastscroller.fastscroller.material3.android)
    implementation(libs.jp.co.cyberagent.android.gpuimage)
    implementation(libs.org.apache.commons.commons.math3)
    implementation(libs.tech.units.indriya)
    // legado 原版排版引擎兼容层直接 import com.google.gson（必须在 compile classpath 上）
    implementation("com.google.code.gson:gson:2.14.0")
    // profileinstaller/concurrent-futures 运行时需要 guava 的 ListenableFuture 类
    implementation("com.google.guava:guava:33.3.1-android")
    implementation("com.google.guava:failureaccess:1.0.2")
    // 应用内播放（影视 m3u8 / 音乐直链）
    implementation("androidx.media3:media3-exoplayer:1.11.0")
    implementation("androidx.media3:media3-exoplayer-hls:1.11.0")
    implementation("androidx.media3:media3-ui:1.11.0")
    implementation("androidx.media3:media3-datasource:1.11.0")
    // 音乐后台播放：MediaSession + MediaSessionService（系统媒体胶囊 / 流体云识别）
    implementation("androidx.media3:media3-session:1.11.0")
    // QuickJS 引擎：完整 ES2020 + ES Module + CommonJS + Promise，用于跑 TVBox drpy 蜘蛛与 MusicFree/洛雪音源
    implementation("io.github.taoweiji.quickjs:quickjs-android:1.4.6")
    // FongMi QuickJS（CatVod 同款）：drain Promise 微任务，跑洛雪/MusicFree async 音源
    implementation(files("libs/fongmi-quickjs-runtime.aar"))

    // ===== 精确锁定：把全部运行时坐标（含传递依赖）固定到统一版本 =====
    // 目的：固定传递依赖版本，避免依赖漂移导致 API 不匹配。
    constraints {
        implementation("androidx.activity:activity:1.13.0")
        implementation("androidx.activity:activity-compose:1.13.0")
        implementation("androidx.activity:activity-ktx:1.13.0")
        implementation("androidx.annotation:annotation-experimental:1.5.1")
        implementation("androidx.annotation:annotation-jvm:1.10.0")
        implementation("androidx.appcompat:appcompat:1.7.1")
        implementation("androidx.appcompat:appcompat-resources:1.7.1")
        implementation("androidx.arch.core:core-common:2.2.0")
        implementation("androidx.arch.core:core-runtime:2.2.0")
        implementation("androidx.asynclayoutinflater:asynclayoutinflater:1.0.0")
        implementation("androidx.autofill:autofill:1.0.0")
        implementation("androidx.cardview:cardview:1.0.0")
        implementation("androidx.collection:collection-jvm:1.5.0")
        implementation("androidx.collection:collection-ktx:1.5.0")
        implementation("androidx.compose.animation:animation-android:1.12.0")
        implementation("androidx.compose.animation:animation-core-android:1.12.0")
        implementation("androidx.compose.foundation:foundation-android:1.12.0")
        implementation("androidx.compose.foundation:foundation-layout-android:1.12.0")
        implementation("androidx.compose.material:material-android:1.12.0")
        implementation("androidx.compose.material:material-icons-core-android:1.7.8")
        implementation("androidx.compose.material:material-icons-extended-android:1.7.8")
        implementation("androidx.compose.material:material-ripple-android:1.12.0")
        implementation("androidx.compose.material3:material3-adaptive-navigation-suite-android:1.5.0-alpha26")
        implementation("androidx.compose.material3:material3-android:1.5.0-alpha26")
        implementation("androidx.compose.material3:material3-ripple-android:1.5.0-alpha26")
        implementation("androidx.compose.material3:material3-window-size-class-android:1.5.0-alpha26")
        implementation("androidx.compose.material3.adaptive:adaptive-android:1.3.0")
        implementation("androidx.compose.material3.adaptive:adaptive-layout-android:1.3.0")
        implementation("androidx.compose.material3.adaptive:adaptive-navigation-android:1.3.0")
        implementation("androidx.compose.runtime:runtime-android:1.12.0")
        implementation("androidx.compose.runtime:runtime-annotation-android:1.12.0")
        implementation("androidx.compose.runtime:runtime-retain-android:1.12.0")
        implementation("androidx.compose.runtime:runtime-saveable-android:1.12.0")
        implementation("androidx.compose.ui:ui-android:1.12.0")
        implementation("androidx.compose.ui:ui-geometry-android:1.12.0")
        implementation("androidx.compose.ui:ui-graphics-android:1.12.0")
        implementation("androidx.compose.ui:ui-text-android:1.12.0")
        implementation("androidx.compose.ui:ui-tooling-preview-android:1.12.0")
        implementation("androidx.compose.ui:ui-unit-android:1.12.0")
        implementation("androidx.compose.ui:ui-util-android:1.12.0")
        implementation("androidx.concurrent:concurrent-futures:1.2.0")
        implementation("androidx.constraintlayout:constraintlayout:2.1.0")
        implementation("androidx.constraintlayout:constraintlayout-core:1.0.0")
        implementation("androidx.coordinatorlayout:coordinatorlayout:1.1.0")
        implementation("androidx.core:core:1.19.0")
        implementation("androidx.core:core-ktx:1.19.0")
        implementation("androidx.core:core-splashscreen:1.2.0")
        implementation("androidx.core:core-viewtree:1.0.0")
        implementation("androidx.cursoradapter:cursoradapter:1.0.0")
        implementation("androidx.customview:customview:1.1.0")
        implementation("androidx.customview:customview-poolingcontainer:1.0.0")
        implementation("androidx.documentfile:documentfile:1.0.0")
        implementation("androidx.drawerlayout:drawerlayout:1.1.1")
        implementation("androidx.dynamicanimation:dynamicanimation:1.1.0")
        implementation("androidx.emoji2:emoji2:1.4.0")
        implementation("androidx.emoji2:emoji2-views-helper:1.4.0")
        implementation("androidx.exifinterface:exifinterface:1.4.2")
        implementation("androidx.fragment:fragment:1.5.4")
        implementation("androidx.graphics:graphics-path:1.0.1")
        implementation("androidx.graphics:graphics-shapes-android:1.1.0")
        implementation("androidx.interpolator:interpolator:1.0.0")
        implementation("androidx.legacy:legacy-support-core-ui:1.0.0")
        implementation("androidx.legacy:legacy-support-core-utils:1.0.0")
        implementation("androidx.legacy:legacy-support-v4:1.0.0")
        implementation("androidx.lifecycle:lifecycle-common-java8:2.11.0")
        implementation("androidx.lifecycle:lifecycle-common-jvm:2.11.0")
        implementation("androidx.lifecycle:lifecycle-livedata:2.11.0")
        implementation("androidx.lifecycle:lifecycle-livedata-core:2.11.0")
        implementation("androidx.lifecycle:lifecycle-livedata-core-ktx:2.11.0")
        implementation("androidx.lifecycle:lifecycle-process:2.11.0")
        implementation("androidx.lifecycle:lifecycle-runtime-android:2.11.0")
        implementation("androidx.lifecycle:lifecycle-runtime-compose-android:2.11.0")
        implementation("androidx.lifecycle:lifecycle-runtime-ktx-android:2.11.0")
        implementation("androidx.lifecycle:lifecycle-service:2.11.0")
        implementation("androidx.lifecycle:lifecycle-viewmodel:2.11.0")
        implementation("androidx.lifecycle:lifecycle-viewmodel-android:2.11.0")
        implementation("androidx.lifecycle:lifecycle-viewmodel-compose-android:2.11.0")
        implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.11.0")
        implementation("androidx.lifecycle:lifecycle-viewmodel-savedstate-android:2.11.0")
        implementation("androidx.loader:loader:1.0.0")
        implementation("androidx.localbroadcastmanager:localbroadcastmanager:1.0.0")
        implementation("androidx.media:media:1.7.0")
        implementation("androidx.media3:media3-common:1.11.0")
        implementation("androidx.media3:media3-container:1.11.0")
        implementation("androidx.media3:media3-database:1.11.0")
        implementation("androidx.media3:media3-datasource:1.11.0")
            implementation("androidx.media3:media3-decoder:1.11.0")
        implementation("androidx.media3:media3-exoplayer:1.11.0")
        implementation("androidx.media3:media3-exoplayer-dash:1.11.0")
        implementation("androidx.media3:media3-exoplayer-hls:1.11.0")
        implementation("androidx.media3:media3-exoplayer-smoothstreaming:1.11.0")
        implementation("androidx.media3:media3-extractor:1.11.0")
        implementation("androidx.media3:media3-session:1.11.0")
        implementation("androidx.media3:media3-ui:1.11.0")
        implementation("androidx.navigation:navigation-common-android:2.9.8")
        implementation("androidx.navigation:navigation-compose-android:2.9.8")
        implementation("androidx.navigation:navigation-runtime-android:2.9.8")
        implementation("androidx.navigationevent:navigationevent-android:1.0.0")
        implementation("androidx.navigationevent:navigationevent-compose-android:1.0.0")
        implementation("androidx.palette:palette:1.0.0")
        implementation("androidx.palette:palette-ktx:1.0.0")
        implementation("androidx.print:print:1.0.0")
        implementation("androidx.profileinstaller:profileinstaller:1.4.1")
        implementation("androidx.recyclerview:recyclerview:1.3.0")
        implementation("androidx.resourceinspection:resourceinspection-annotation:1.0.1")
        implementation("androidx.savedstate:savedstate-android:1.4.0")
        implementation("androidx.savedstate:savedstate-compose-android:1.4.0")
        implementation("androidx.savedstate:savedstate-ktx:1.4.0")
        implementation("androidx.security:security-crypto:1.1.0")
        implementation("androidx.slidingpanelayout:slidingpanelayout:1.0.0")
        implementation("androidx.startup:startup-runtime:1.2.0")
        implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.0.0")
        implementation("androidx.tracing:tracing:1.2.0")
        implementation("androidx.transition:transition:1.5.0")
        implementation("androidx.vectordrawable:vectordrawable:1.2.0")
        implementation("androidx.vectordrawable:vectordrawable-animated:1.2.0")
        implementation("androidx.versionedparcelable:versionedparcelable:1.1.1")
        implementation("androidx.viewpager:viewpager:1.0.0")
        implementation("androidx.viewpager2:viewpager2:1.0.0")
        implementation("androidx.window:window:1.5.1")
        implementation("androidx.window:window-core-android:1.5.1")
        implementation("ch.obermuhlner:big-math:2.3.2")
        implementation("cn.6tail:lunar:1.7.7")
        implementation("com.amap.api:location:6.5.1")
        implementation("com.baidu.mobstat:mtj-sdk:4.0.7.6")
        implementation("com.caverock:androidsvg-aar:1.4")
        implementation("com.github.EudyContreras:Snap-Scaffold:1.0.3-beta")
        implementation("com.github.KvColorPalette:KvColorPalette-Android:3.2.0")
        implementation("com.github.KvColorPalette:KvColorPicker-Android:3.0.1")
        implementation("com.github.ajalt.colormath:colormath-jvm:3.6.1")
        implementation("com.google.accompanist:accompanist-drawablepainter:0.37.3")
        implementation("com.google.android.gms:play-services-base:18.9.0")
        implementation("com.google.android.gms:play-services-basement:18.9.0")
        implementation("com.google.android.gms:play-services-location:21.4.0")
        implementation("com.google.android.gms:play-services-tasks:18.4.0")
        implementation("com.google.android.material:material:1.13.0")
        implementation("com.google.code.gson:gson:2.14.0")
        implementation("com.google.crypto.tink:tink-android:1.8.0")
        implementation("com.google.errorprone:error_prone_annotations:2.48.0")
        implementation("com.google.guava:failureaccess:1.0.2")
    // 应用内播放（影视 m3u8 / 音乐直链）
    implementation("androidx.media3:media3-exoplayer:1.11.0")
    implementation("androidx.media3:media3-exoplayer-hls:1.11.0")
    implementation("androidx.media3:media3-ui:1.11.0")
    implementation("androidx.media3:media3-datasource:1.11.0")
        implementation("com.google.guava:guava:33.3.1-android")
        implementation("com.google.guava:listenablefuture:9999.0-empty-to-avoid-conflict-with-guava")
        implementation("com.google.zxing:core:3.5.3")
        implementation("com.materialkolor:material-color-utilities-android:5.0.0")
        implementation("com.materialkolor:material-kolor-android:5.0.0")
        implementation("com.mocharealm.accompanist:lyrics-core-jvm:0.4.5")
        implementation("com.mocharealm.accompanist:lyrics-ui-android:1.0.19")
        implementation("com.mocharealm.gaze:capsule-android:2.1.1-patch2")
        implementation("com.mohamedrejeb.ksoup:ksoup-entities-jvm:0.6.0")
        implementation("com.mohamedrejeb.ksoup:ksoup-html-jvm:0.6.0")
        implementation("com.mohamedrejeb.richeditor:richeditor-compose-android:1.1.0")
        implementation("com.patrykandpatrick.vico:compose-android:3.3.0")
        implementation("com.patrykandpatrick.vico:compose-m3-android:3.3.0")
        implementation("com.squareup.okhttp3:okhttp-android:5.5.0")
        implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.10.0")
        implementation("com.squareup.okio:okio-jvm:3.18.1")
        implementation("com.tom-roush:pdfbox-android:2.0.27.0")
        implementation("dev.drewhamilton.poko:poko-annotations-jvm:0.23.1")
        implementation("io.coil-kt.coil3:coil-android:3.4.0")
        implementation("io.coil-kt.coil3:coil-compose-android:3.4.0")
        implementation("io.coil-kt.coil3:coil-compose-core-android:3.4.0")
        implementation("io.coil-kt.coil3:coil-core-android:3.4.0")
        implementation("io.coil-kt.coil3:coil-gif:3.4.0")
        implementation("io.coil-kt.coil3:coil-network-core-android:3.4.0")
        implementation("io.coil-kt.coil3:coil-network-okhttp-android:3.4.0")
        implementation("io.coil-kt.coil3:coil-video:3.4.0")
        implementation("io.github.densermeerkat:hyphen-android:0.6.0-alpha05")
        implementation("io.github.kyant0:capsule:2.1.3")
        implementation("io.github.oikvpqya.compose.fastscroller:fastscroller-core-android:0.3.2")
        implementation("io.github.oikvpqya.compose.fastscroller:fastscroller-material3-android:0.3.2")
        implementation("jakarta.inject:jakarta.inject-api:2.0.1")
        implementation("javax.measure:unit-api:2.2")
        implementation("jp.co.cyberagent.android:gpuimage:2.1.0")
        implementation("org.apache.commons:commons-math3:3.6.1")
        implementation("org.apiguardian:apiguardian-api:1.1.2")
        implementation("org.bouncycastle:bcpkix-jdk15to18:1.87")
        implementation("org.bouncycastle:bcprov-jdk15to18:1.87")
        implementation("org.bouncycastle:bcutil-jdk15to18:1.87")
        implementation("org.jetbrains:annotations:23.0.0")
        implementation("org.jetbrains:markdown-jvm:0.7.8")
        implementation("org.jetbrains.compose.components:components-resources-android:1.10.2")
        implementation("org.jetbrains.compose.components:components-ui-tooling-preview-android:1.10.2")
        implementation("org.jetbrains.kotlin:kotlin-stdlib:2.4.10")
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.11.0")
        implementation("org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.10.0")
        implementation("org.jetbrains.kotlinx:kotlinx-serialization-json-jvm:1.10.0")
        implementation("org.jsoup:jsoup:1.23.1")
        implementation("org.jspecify:jspecify:1.0.0")
        implementation("tech.units:indriya:2.2")
        implementation("tech.uom.lib:uom-lib-common:2.2")
    }
}
