plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// 启动哪个 demo：true = Compose demo（ComposeMainActivity），false = 原来的 View demo（MainActivity）。
// 两套代码都会打进包里，这里只决定桌面图标打开哪一个。
val useComposeDemo = true

android {
    namespace = "xyz.doikki.dkplayer"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "xyz.doikki.dkplayer"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = libs.versions.dkplayerCode.get().toInt()
        versionName = libs.versions.dkplayer.get()
        multiDexEnabled = true
        manifestPlaceholders["launcherActivity"] =
            if (useComposeDemo) "xyz.doikki.dkplayer.compose.ComposeMainActivity"
            else "xyz.doikki.dkplayer.activity.MainActivity"
        ndk {
            // abiFilters += "arm64-v8a"
        }
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("devlin.jks")
            storePassword = providers.gradleProperty("KEYSTORE_PWD").get()
            keyAlias = providers.gradleProperty("KEY_ALIAS").get()
            keyPassword = providers.gradleProperty("KEY_PWD").get()
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// 输出 apk 名：dkplayer-<版本>-<buildType>.apk
base {
    archivesName.set("dkplayer-${libs.versions.dkplayer.get()}")
}

dependencies {
    implementation(libs.androidx.multidex)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.viewpager2)
    implementation(libs.material)
    implementation(libs.glide)
    implementation(libs.dfm)
    implementation(libs.ndkbitmap.armv7a)
    implementation(libs.gson)

    // Compose demo
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.androidx.activity.compose)

    implementation(project(":dkplayer-java"))
    implementation(project(":dkplayer-ui"))
    implementation(project(":dkplayer-compose"))
    implementation(project(":dkplayer-players:ijk"))
    implementation(project(":dkplayer-players:media3Exo"))
}
