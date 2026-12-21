// 发布到 Maven Central 的公共脚本：在库模块里先设置 extra["PUBLISH_ARTIFACT_ID"]，再 apply(from = ...)
import java.util.Properties

apply(plugin = "maven-publish")
apply(plugin = "signing")

val publishGroupId = "xyz.doikki.android.dkplayer"
val publishVersion: String = rootProject.extensions
    .getByType<VersionCatalogsExtension>().named("libs")
    .findVersion("dkplayer").get().requiredVersion
val publishArtifactId = extra["PUBLISH_ARTIFACT_ID"] as String

// 签名与 Sonatype 账号从 local.properties 读取（不入库）
val secrets = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
secrets.forEach { (k, v) -> extra[k.toString()] = v }
fun secret(name: String): String = secrets.getProperty(name, "")

afterEvaluate {
    configure<PublishingExtension> {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                groupId = publishGroupId
                artifactId = publishArtifactId
                version = publishVersion
                pom {
                    name.set(publishArtifactId)
                    description.set("A video player for Android.")
                    url.set("https://github.com/Doikki/DKVideoPlayer")
                    licenses {
                        license {
                            name.set("The Apache License, Version 2.0")
                            url.set("http://www.apache.org/licenses/LICENSE-2.0.txt")
                        }
                    }
                    developers {
                        developer {
                            id.set("Doikki")
                            name.set("Doikki")
                            email.set("xinyunjian1995@gmail.com")
                        }
                    }
                    scm {
                        connection.set("scm:git:github.com/Doikki/DKVideoPlayer.git")
                        developerConnection.set("scm:git:ssh://github.com/Doikki/DKVideoPlayer.git")
                        url.set("https://github.com/Doikki/DKVideoPlayer/tree/master")
                    }
                }
            }
        }
        repositories {
            maven {
                name = "mavenCentral"
                val releasesRepoUrl = "https://s01.oss.sonatype.org/service/local/staging/deploy/maven2/"
                val snapshotsRepoUrl = "https://s01.oss.sonatype.org/content/repositories/snapshots/"
                url = uri(if (publishVersion.endsWith("SNAPSHOT")) snapshotsRepoUrl else releasesRepoUrl)
                credentials {
                    username = secret("ossrhUsername")
                    password = secret("ossrhPassword")
                }
            }
        }
    }
    // 只有配置了签名信息才签名，避免本地 publishToMavenLocal 失败
    if (secret("signing.keyId").isNotEmpty()) {
        configure<SigningExtension> {
            sign(the<PublishingExtension>().publications)
        }
    }
}
