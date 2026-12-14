// 根构建脚本。AGP 9.2.1 / Kotlin 2.4.10 取自 APK 的 app-metadata 与 kotlin-stdlib 坐标。
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
