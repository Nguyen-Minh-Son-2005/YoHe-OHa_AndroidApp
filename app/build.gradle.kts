import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URI
import javax.inject.Inject

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

abstract class AdbReverseTask : DefaultTask() {
    @get:Internal
    abstract val adbExecutable: RegularFileProperty

    @get:Input
    abstract val port: Property<Int>

    @get:Inject
    abstract val execOperations: ExecOperations

    init {
        outputs.upToDateWhen { false }
    }

    @TaskAction
    fun run() {
        val adb = adbExecutable.orNull?.asFile?.takeIf { it.exists() } ?: return
        val out = ByteArrayOutputStream()
        val listResult = execOperations.exec {
            executable = adb.absolutePath
            args("devices")
            standardOutput = out
            isIgnoreExitValue = true
        }
        if (listResult.exitValue != 0) return

        val serials = out.toString(Charsets.UTF_8.name())
            .lineSequence()
            .drop(1)
            .mapNotNull { line ->
                val parts = line.trim().split(Regex("\\s+"))
                if (parts.size >= 2 && parts[1] == "device") parts[0] else null
            }
            .toList()

        val targetPort = port.get()
        for (serial in serials) {
            val res = execOperations.exec {
                executable = adb.absolutePath
                args("-s", serial, "reverse", "tcp:$targetPort", "tcp:$targetPort")
                isIgnoreExitValue = true
            }
            if (res.exitValue == 0) {
                logger.lifecycle("Configured adb reverse tcp:$targetPort -> tcp:$targetPort on $serial")
            }
        }
    }
}

val debugBaseUrl = (project.findProperty("YOHE_DEBUG_BASE_URL") as? String)
    ?: "http://127.0.0.1:3000/api/v1/"
val debugUriForReverse = runCatching { URI.create(debugBaseUrl) }.getOrNull()
val isDebugLoopback = debugUriForReverse?.host == "127.0.0.1" || debugUriForReverse?.host == "localhost"
val debugReversePort = debugUriForReverse?.port?.takeIf { it > 0 } ?: 3000

val debugFallbackBaseUrls: String = if (isDebugLoopback) {
    val hostIps = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .map { it.hostAddress }
            .filter { !it.startsWith("169.254.") }
            .distinct()
            .sortedBy { ip ->
                when {
                    ip.startsWith("192.168.") -> 0
                    ip.startsWith("10.") -> 1
                    else -> 2
                }
            }
    }.getOrDefault(emptyList())
    hostIps.joinToString(",") { "http://$it:$debugReversePort/api/v1/" }
} else {
    ""
}

android {
    namespace = "com.nguyenminhson.yoheoha"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.nguyenminhson.yoheoha"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val releaseBaseUrl = (project.findProperty("YOHE_RELEASE_BASE_URL") as? String)
        ?: "https://api.yoheoha.example.com/api/v1/"

    buildTypes {
        debug {
            buildConfigField("String", "BASE_URL", "\"$debugBaseUrl\"")
            buildConfigField("String", "FALLBACK_BASE_URLS", "\"$debugFallbackBaseUrls\"")
        }
        release {
            buildConfigField("String", "BASE_URL", "\"$releaseBaseUrl\"")
            buildConfigField("String", "FALLBACK_BASE_URLS", "\"\"")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

if (isDebugLoopback) {
    val adbReverseDebugPort = tasks.register<AdbReverseTask>("adbReverseDebugPort") {
        adbExecutable.set(androidComponents.sdkComponents.adb)
        port.set(debugReversePort)
    }

    tasks.matching { it.name == "assembleDebug" || it.name == "installDebug" }.configureEach {
        dependsOn(adbReverseDebugPort)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Room Database
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Retrofit & OkHttp
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
