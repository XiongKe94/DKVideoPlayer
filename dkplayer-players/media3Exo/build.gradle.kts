plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "xyz.doikki.videoplayer.media3"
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
    api(libs.media3.exoplayer)
    api(libs.media3.exoplayer.dash)
    api(libs.media3.exoplayer.hls)
    api(libs.media3.exoplayer.rtsp)
    api(libs.media3.datasource.rtmp)
}

extra["PUBLISH_ARTIFACT_ID"] = "player-media3-exo"
apply(from = rootProject.file("gradle/publish.gradle.kts"))
