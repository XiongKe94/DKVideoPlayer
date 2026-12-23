plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "xyz.doikki.videoplayer"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

dependencies {
    // 内核抽象、系统 MediaPlayer、日志，对外传递
    api(project(":dkplayer-core"))
    compileOnly(libs.androidx.annotation)
}

extra["PUBLISH_ARTIFACT_ID"] = "dkplayer-java"
apply(from = rootProject.file("gradle/publish.gradle.kts"))
