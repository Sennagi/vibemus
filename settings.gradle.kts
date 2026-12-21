pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // 2026-11-23 用户要求「用它的连底弹窗替换掉我们的，我们的完全删掉」：
        // NexioUI 的连底弹窗依赖独立的柔光玻璃材质库 SoftGlass（HaoZai000/SoftGlass），
        // 它只发布在 JitPack。这里限定 group 前缀，避免 JitPack 兜住其他依赖拖慢解析。
        maven("https://jitpack.io") {
            content {
                includeGroupByRegex("com\\.github\\.HaoZai000.*")
            }
        }
    }
}

rootProject.name = "MG Aide"
include(":app")
include(":miuix-nav")
