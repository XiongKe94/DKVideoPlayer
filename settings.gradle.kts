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
        maven("https://jitpack.io")
    }
}

rootProject.name = "DKVideoPlayer"

include(":dkplayer-sample")
include(":dkplayer-core")
include(":dkplayer-java")
include(":dkplayer-ui")
include(":dkplayer-compose")
include(":dkplayer-players:ijk")
include(":dkplayer-players:media3Exo")
