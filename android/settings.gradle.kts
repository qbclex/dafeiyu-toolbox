pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // 三个 com.github.* 组件（Snap-Scaffold / KvColorPalette / KvColorPicker）只在 JitPack 发布
        maven("https://jitpack.io")
    }
}
rootProject.name = "dafeiyu-toolbox"
include(":app")
