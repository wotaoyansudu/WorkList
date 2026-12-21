pluginManagement {
    repositories {
        // 本地 Maven 仓库：离线环境补齐缺失的插件 marker pom 与少量工件。
        // 联网环境可以删掉 local-maven 目录与这一行。
        maven(url = uri("${rootDir}/local-maven"))
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven(url = uri("${rootDir}/local-maven"))
        google()
        mavenCentral()
    }
}

rootProject.name = "WorkList"
include(":app")
