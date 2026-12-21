plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "xyz.doikki.videoplayer.exo"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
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
    implementation(project(":dkplayer-java"))
    api(libs.exoplayer.core)
    api(libs.exoplayer.dash)
    api(libs.exoplayer.hls)
    api(libs.exoplayer.rtsp)
    api(libs.exoplayer.rtmp)
    api(libs.androidx.annotation)
}

extra["PUBLISH_ARTIFACT_ID"] = "player-exo"
apply(from = rootProject.file("gradle/publish.gradle.kts"))
