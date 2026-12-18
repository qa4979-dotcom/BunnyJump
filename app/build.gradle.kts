import java.util.jar.Manifest
import java.util.jar.JarOutputStream
plugins {
    id("com.android.application") version "8.13.2"
    id("org.jetbrains.kotlin.android") version "2.2.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
}
android {
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    namespace = "com.moon.hop"
    compileSdk = 36
    defaultConfig {
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }
    buildFeatures { compose = true }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    testImplementation("junit:junit:4.13.2")
}

// AI 활용 · Windows JDK 17에서 한글 테스트 경로를 JAR의 URL로 전달한다.
if (System.getProperty("os.name").startsWith("Windows") && projectDir.path.any { it.code > 127 }) {
    tasks.withType<Test>().configureEach {
        doFirst {
            val (local, libraries) = classpath.files.partition { it.path.any { c -> c.code > 127 } }
            val paths = local.joinToString(" ") { it.toURI().toASCIIString() }
            val manifest = Manifest()
            manifest.mainAttributes.putValue("Manifest-Version", "1.0")
            manifest.mainAttributes.putValue("Class-Path", paths)
            val jar = File.createTempFile("moon-test-", ".jar")
            jar.deleteOnExit()
            JarOutputStream(jar.outputStream(), manifest).close()
            classpath = project.files(libraries,jar)
        }
    }
}

