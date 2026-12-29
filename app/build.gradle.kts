import org.jetbrains.kotlin.gradle.dsl.JvmTarget

val baselineProfileVersionCodeOffset = 1_000_000
val semanticVersionPattern = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)([-+].*)?$")

fun computeVersionCode(versionName: String): Int {
    val clean = versionName.trim().removePrefix("v").removePrefix("V")
    val match = requireNotNull(semanticVersionPattern.matchEntire(clean)) {
        "Version must use semantic version syntax: $versionName"
    }
    val (major, minor, patch) = match.destructured
    val minorNumber = minor.toInt()
    val patchNumber = patch.toInt()
    require(minorNumber in 0..99 && patchNumber in 0..99) {
        "Minor and patch versions must be between 0 and 99: $versionName"
    }
    val prerelease = clean.substringBefore('+').substringAfter('-', "").ifBlank { null }
    val base = Math.addExact(
        Math.addExact(Math.multiplyExact(major.toInt(), 10_000_000), minorNumber * 100_000),
        patchNumber * 1_000
    )
    val stage = if (prerelease == null) {
        999
    } else {
        val preMatch = Regex("""(?i)(alpha|beta|rc)[.-]?(\d+)?""").find(prerelease)
        val channel = when (preMatch?.groupValues?.get(1)?.lowercase()) {
            "alpha" -> 1
            "beta" -> 2
            "rc" -> 3
            else -> 0
        }
        val sequence = preMatch?.groupValues?.get(2)?.toIntOrNull() ?: 0
        channel * 100 + sequence.coerceIn(0, 99)
    }
    return Math.addExact(base, stage).coerceIn(1, 2_100_000_000)
}

fun normalizeVersionName(versionName: String): String =
    versionName.trim().removePrefix("v").removePrefix("V").also(::computeVersionCode)

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.androidx.baselineprofile)
    id("io.gitlab.arturbosch.detekt")
    kotlin("plugin.serialization") version "2.5.0"
    alias(libs.plugins.aboutLibraries)
}

android {
    namespace = "com.rerokutosei.chimera"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    val appVersionName = normalizeVersionName(
        project.findProperty("appVerName")?.toString() ?: "1.0.0"
    )
    val isGeneratingBaselineProfile = gradle.startParameter.taskNames.any {
        it.contains("generate", ignoreCase = true) &&
            it.contains("BaselineProfile", ignoreCase = true)
    }
    val appVersionCode = project.findProperty("appVerCode")
        ?.toString()
        ?.toIntOrNull()
        ?: computeVersionCode(appVersionName) + if (isGeneratingBaselineProfile) {
            baselineProfileVersionCodeOffset
        } else {
            0
        }

    defaultConfig {
        applicationId = "com.rerokutosei.chimera"
        minSdk = 29
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.benchmark.junit4.AndroidBenchmarkRunner"
        testInstrumentationRunnerArguments["androidx.benchmark.suppressErrors"] = "EMULATOR"
    }

    // 配置ABI分包
    splits {
        abi {
            isEnable = false
            reset()
            include("arm64-v8a", "x86_64")
            isUniversalApk = true
        }
    }

    lint {
        disable += "MissingTranslation" // 禁用翻译资源文本检查
    }

    signingConfigs {
        create("release") {
            // 优先从环境变量读取，其次从本地gradle.properties读取
            val keystorePath =
                System.getenv("KEYSTORE_PATH") ?: project.findProperty("KEYSTORE_PATH") as? String
                ?: "../keystore/Chimera.jks"
            storeFile = file(keystorePath)
            storePassword = System.getenv("KEYSTORE_PASSWORD")
                ?: project.findProperty("KEYSTORE_PASSWORD") as? String ?: ""
            keyAlias =
                System.getenv("KEY_ALIAS") ?: project.findProperty("KEY_ALIAS") as? String ?: ""
            keyPassword =
                System.getenv("KEY_PASSWORD") ?: project.findProperty("KEY_PASSWORD") as? String
                    ?: ""

            enableV1Signing = false
            enableV2Signing = false
            enableV3Signing = true
            enableV4Signing = true
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }

        release {
            isMinifyEnabled = true          // 启用代码混淆和压缩
            isShrinkResources = true        // 启用资源压缩
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // 仅在keystore文件存在时应用签名配置
            signingConfig = if (signingConfigs.getByName("release").storeFile?.exists() == true) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }

        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            isDebuggable = false
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }
    testBuildType = "benchmark"
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }
    buildFeatures {
        compose = true
    }
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

val versioningChecksPassed = listOf(
    normalizeVersionName("v1.6.0") == "1.6.0",
    normalizeVersionName("v1.2.1-alpha.1") == "1.2.1-alpha.1",
    computeVersionCode("1.6.0") == 10_600_999,
    computeVersionCode("v2.3.4-beta.1") == 20_304_201,
    computeVersionCode("v2.3.4-beta.1") < computeVersionCode("v2.3.4-rc.1"),
    computeVersionCode("v2.3.4-rc.1") < computeVersionCode("v2.3.4"),
    runCatching { computeVersionCode("release-1.6") }.isFailure,
    runCatching { computeVersionCode("1.100.0") }.isFailure
).all { it }

tasks.register("testVersioning") {
    group = "verification"
    description = "Tests Android version name normalization and version code generation."
    inputs.property("checksPassed", versioningChecksPassed)
    doLast {
        check(inputs.properties["checksPassed"] == true)
    }
}

// AboutLibraries配置
aboutLibraries {
    collect {
        // 启用平台依赖收集
        includePlatform = true
    }
    export {
        // 定义输出文件路径到res/raw目录
        outputFile = file("src/main/res/raw/aboutlibraries.json")
        prettyPrint = true
    }
}

// 注册生成AboutLibraries JSON文件的任务
tasks.register("generateAboutLibraries") {
    dependsOn("exportLibraryDefinitions")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    // 直接指定使用带 Expressive 功能的 Material 3 alpha 版本
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.exifinterface)
    // 添加DataStore数据存储库
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.animation.core)

    // 添加SubsamplingScaleImageView库用于大图显示
    implementation(libs.subsampling.scale.image.view)

    // 添加ImageToolbox组件库
    implementation(project(":t8rin:fancy-slider-library"))
    implementation(project(":t8rin:embedded-picker-library"))
    implementation(project(":t8rin:image-reorder-carousel-library"))

    // Color picker compose library
    implementation(libs.colorpicker.compose)

    // Serialization
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.tracing)

    // AboutLibraries 核心库
    implementation(libs.aboutlibraries.core)
    add("baselineProfile", project(":baselineprofile"))

    // 用于调试和Compose预览功能
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.junit4)
    androidTestImplementation(libs.androidx.benchmark.junit4)
    add("benchmarkImplementation", libs.androidx.benchmark.common)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}

detekt {
    config.setFrom("$rootDir/config/detekt/detekt.yml")
    baseline = file("$rootDir/config/detekt/baseline.xml")
    buildUponDefaultConfig = true
}

tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
    jvmTarget = "21"
    reports {
        html.required.set(true)
        xml.required.set(true)
        txt.required.set(true)
        sarif.required.set(true)
    }
}
