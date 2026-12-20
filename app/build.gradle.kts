import org.gradle.api.file.Directory
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Provider

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val crocSourceDir = rootProject.layout.projectDirectory.dir("third_party/croc-src")
val crocLegacySourceDir = rootProject.layout.projectDirectory.dir("third_party/croc-src-legacy")
val crocArm64JniLibsRootDir = layout.buildDirectory.dir("generated/jniLibs/croc")
val crocArm64OutputDir = crocArm64JniLibsRootDir.map { it.dir("arm64-v8a") }
val crocArm64OutputFile = crocArm64OutputDir.map { it.file("libcroc.so") }
val crocLegacyArm64OutputFile = crocArm64OutputDir.map { it.file("libcroc_legacy.so") }

val crocArmv7JniLibsRootDir = layout.buildDirectory.dir("generated/jniLibs/croc-armv7")
val crocArmv7OutputDir = crocArmv7JniLibsRootDir.map { it.dir("armeabi-v7a") }
val crocArmv7OutputFile = crocArmv7OutputDir.map { it.file("libcroc.so") }
val crocLegacyArmv7OutputFile = crocArmv7OutputDir.map { it.file("libcroc_legacy.so") }

val enableAbiSplits = providers.gradleProperty("crocEnableAbiSplits")
    .map { it.equals("true", ignoreCase = true) }
    .getOrElse(false)
val targetAbi = providers.gradleProperty("crocTargetAbi")
    .orNull
    ?.trim()
    ?.takeIf { it.isNotEmpty() }
check(targetAbi == null || targetAbi == "arm64-v8a" || targetAbi == "armeabi-v7a") {
    "Unsupported crocTargetAbi '$targetAbi'. Expected 'arm64-v8a' or 'armeabi-v7a'."
}
val includeArm64 = enableAbiSplits || targetAbi == null || targetAbi == "arm64-v8a"
val includeArmv7 = enableAbiSplits || targetAbi == "armeabi-v7a"
val enableTvAllFiles = providers.gradleProperty("crocEnableTvAllFiles")
    .map { it.equals("true", ignoreCase = true) }
    .getOrElse(targetAbi == "armeabi-v7a")

val goTelemetryDir = rootProject.layout.buildDirectory.dir("go/telemetry")
val goCacheDir = rootProject.layout.buildDirectory.dir("go/cache")
val goModCacheDir = rootProject.layout.buildDirectory.dir("go/mod-cache")
val fdroidGoExecutable = rootProject.layout.projectDirectory.file(".fdroid-go/bin/go").asFile
val goExecutable = providers.gradleProperty("crocGoExecutable")
    .orElse(providers.environmentVariable("CROC_GO"))
    .orElse(if (fdroidGoExecutable.exists()) fdroidGoExecutable.absolutePath else "go")

fun registerCrocBuildTask(
    taskName: String,
    taskDescription: String,
    sourceDir: Directory,
    outputDir: Provider<Directory>,
    outputFile: Provider<RegularFile>,
    goOs: String,
    goArch: String,
    goArm: String? = null,
    goArm64: String? = null
) = tasks.register(taskName, Exec::class.java) {
    group = "build"
    description = taskDescription
    workingDir = sourceDir.asFile

    inputs.files(
        fileTree(sourceDir) {
            exclude(".git/**")
            exclude("build/**")
        }
    )
    outputs.file(outputFile)

    doFirst {
        val vendorDir = sourceDir.dir("vendor").asFile
        check(vendorDir.exists()) {
            "Vendored croc dependencies are missing at ${vendorDir.absolutePath}. Run `go mod vendor` in ${sourceDir.asFile.name}."
        }

        outputDir.get().asFile.mkdirs()
        goTelemetryDir.get().asFile.mkdirs()
        goCacheDir.get().asFile.mkdirs()
        goModCacheDir.get().asFile.mkdirs()
    }

    environment("GOENV", "off")
    environment("GOWORK", "off")
    environment("GOTELEMETRY", "off")
    environment("GOTELEMETRYDIR", goTelemetryDir.get().asFile.absolutePath)
    environment("GOCACHE", goCacheDir.get().asFile.absolutePath)
    environment("GOMODCACHE", goModCacheDir.get().asFile.absolutePath)
    environment("GOOS", goOs)
    environment("GOARCH", goArch)
    if (goArm != null) environment("GOARM", goArm)
    if (goArm64 != null) environment("GOARM64", goArm64)
    environment("CGO_ENABLED", "0")

    commandLine(
        goExecutable.get(),
        "build",
        "-mod=vendor",
        "-trimpath",
        "-buildvcs=false",
        "-ldflags=-s -w -buildid=",
        "-o",
        outputFile.get().asFile.absolutePath,
        "."
    )
}

val buildCrocAndroidArm64 = registerCrocBuildTask(
    taskName = "buildCrocAndroidArm64",
    taskDescription = "Build croc v11.7.4 for Android arm64 from vendored source.",
    sourceDir = crocSourceDir,
    outputDir = crocArm64OutputDir,
    outputFile = crocArm64OutputFile,
    goOs = "android",
    goArch = "arm64",
    goArm64 = "v8.0"
)

val buildCrocLegacyAndroidArm64 = registerCrocBuildTask(
    taskName = "buildCrocLegacyAndroidArm64",
    taskDescription = "Build croc v11.7.4 for Android arm64 from vendored source.",
    sourceDir = crocLegacySourceDir,
    outputDir = crocArm64OutputDir,
    outputFile = crocLegacyArm64OutputFile,
    goOs = "android",
    goArch = "arm64",
    goArm64 = "v8.0"
)

// Go requires cgo for GOOS=android/arm, so armv7 uses a static Linux ARMv7 binary (CGO_ENABLED=0).
val buildCrocAndroidArmv7 = registerCrocBuildTask(
    taskName = "buildCrocAndroidArmv7",
    taskDescription = "Build croc v11.7.2 for Android armeabi-v7a from vendored source.",
    sourceDir = crocSourceDir,
    outputDir = crocArmv7OutputDir,
    outputFile = crocArmv7OutputFile,
    goOs = "linux",
    goArch = "arm",
    goArm = "7"
)

val buildCrocLegacyAndroidArmv7 = registerCrocBuildTask(
    taskName = "buildCrocLegacyAndroidArmv7",
    taskDescription = "Build croc v10.6.0 for Android armeabi-v7a from vendored source.",
    sourceDir = crocLegacySourceDir,
    outputDir = crocArmv7OutputDir,
    outputFile = crocLegacyArmv7OutputFile,
    goOs = "linux",
    goArch = "arm",
    goArm = "7"
)

tasks.configureEach {
    if (
        name.contains("ArtProfile", ignoreCase = true) ||
        name.contains("BaselineProfile", ignoreCase = true)
    ) {
        enabled = false
    }
}

android {
    namespace = "com.dking.crocapp"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dking.crocapp"
        minSdk = 26
        targetSdk = 35
        versionCode = 12
        versionName = "6.7.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    if (enableAbiSplits) {
        splits {
            abi {
                isEnable = true
                reset()
                include("arm64-v8a", "armeabi-v7a")
                isUniversalApk = false
            }
        }
    }
    sourceSets {
        getByName("main") {
            if (includeArm64) {
                jniLibs.srcDir(crocArm64JniLibsRootDir)
            }
            if (includeArmv7) {
                jniLibs.srcDir(crocArmv7JniLibsRootDir)
            }
        }
        if (enableTvAllFiles) {
            getByName("debug").manifest.srcFile("src/tvStorage/AndroidManifest.xml")
            getByName("release").manifest.srcFile("src/tvStorage/AndroidManifest.xml")
        }
    }
    packaging {
        jniLibs {
            keepDebugSymbols += "**/libcroc.so"
            keepDebugSymbols += "**/libcroc_legacy.so"
        }
    }
}

tasks.matching { it.name == "preBuild" }.configureEach {
    if (includeArm64) {
        dependsOn(buildCrocAndroidArm64, buildCrocLegacyAndroidArm64)
    }
    if (includeArmv7) {
        dependsOn(buildCrocAndroidArmv7, buildCrocLegacyAndroidArmv7)
    }
}

dependencies {
    // Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)

    // Compose UI
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.animation:animation")

    // Activity & Lifecycle
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.8.5")

    // Room Database
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // DataStore Preferences
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // DocumentFile (SAF tree operations)
    implementation("androidx.documentfile:documentfile:1.0.1")

    // CameraX (for QR scanning)
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")

    // ZXing for QR Generation
    implementation("com.google.zxing:core:3.5.3")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Splash Screen
    implementation("androidx.core:core-splashscreen:1.0.1")

    // Testing
    testImplementation("junit:junit:4.13.2")

    // Debug
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
