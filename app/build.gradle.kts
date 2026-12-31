import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kover)
    alias(libs.plugins.ktlint)
}

android {
    namespace = "io.github.alexandrucostea.sheltty"
    ndkVersion = "28.2.13676358"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "io.github.alexandrucostea.sheltty"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
    }

    // Release signing is optional: without keystore.properties (F-Droid) the APK stays unsigned.
    val keystoreFile = rootProject.file("keystore.properties")
    if (keystoreFile.exists()) {
        val keys = Properties().apply { keystoreFile.inputStream().use(::load) }
        signingConfigs.create("release") {
            storeFile = rootProject.file(keys.getProperty("storeFile"))
            storePassword = keys.getProperty("storePassword")
            keyAlias = keys.getProperty("keyAlias")
            keyPassword = keys.getProperty("keyPassword")
        }
    }

    // Google's encrypted dependency blob and the commit hash would differ between builders.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            vcsInfo.include = false
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    buildFeatures {
        compose = true
    }

    sourceSets.getByName("main") {
        jniLibs.directories.add("build/rustJniLibs")
        kotlin.directories.add("build/generated/uniffi/kotlin")
        assets.directories.add("../themes")
        assets.directories.add("../config")
        assets.directories.add("../sprites")
        assets.directories.add("../legal")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ktlint {
    filter {
        exclude { it.file.path.contains("/build/generated/") }
    }
}

val rustDirectory = rootProject.layout.projectDirectory.dir("rust")
val rustInputs = fileTree(rustDirectory) {
    include(
        "**/src/**",
        "**/Cargo.toml",
        "Cargo.lock",
        "**/uniffi.toml",
        "rust-toolchain.toml",
        "**/build.rs",
        ".cargo/**"
    )
    exclude("target/**")
}

val buildRustAndroid by tasks.registering(BuildRustAndroid::class) {
    rustDir.set(rustDirectory)
    rustSources.from(rustInputs)
    outputDir.set(layout.buildDirectory.dir("rustJniLibs"))
    ndkDir.set(androidComponents.sdkComponents.ndkDirectory.map { it.asFile.path })
    repoDir.set(rootProject.projectDir.canonicalPath)
    cargoHome.set(
        providers.environmentVariable("CARGO_HOME")
            .orElse(providers.systemProperty("user.home").map { "$it/.cargo" })
    )
}

val generateUniffiKotlin by tasks.registering(GenerateUniffiKotlin::class) {
    rustDir.set(rustDirectory)
    rustSources.from(rustInputs)
    outputDir.set(layout.buildDirectory.dir("generated/uniffi/kotlin"))
    val isMac = System.getProperty("os.name").startsWith("Mac")
    hostLibName.set(if (isMac) "libsheltty_core.dylib" else "libsheltty_core.so")
}

tasks.named("preBuild") {
    dependsOn(buildRustAndroid, generateUniffiKotlin)
}

dependencies {
    implementation(libs.jna) { artifact { type = "aar" } }

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // The plain JNA jar loads the host libsheltty_core.so in unit tests; the @aar above is Android-only.
    testImplementation(libs.jna)
}

// Unit tests run the real Rust core: the UniFFI task builds the host library first.
val hostLibraryDir = rustDirectory.dir("target/debug").asFile.path
tasks.withType<Test>().configureEach {
    dependsOn(generateUniffiKotlin)
    // A Rust change that leaves the generated Kotlin the same must still rerun the tests.
    inputs.files(rustInputs)
        .withPropertyName("rustSources")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("jna.library.path", hostLibraryDir)
}

// Logic only: ui/ is checked on the phone, and platform/ needs a device.
kover {
    reports {
        filters {
            excludes {
                classes(
                    "*.ui.*",
                    "*.platform.*",
                    "*.core.*",
                    "*.MainActivity*",
                    "*.R",
                    "*.R$*",
                    "*.BuildConfig"
                )
            }
        }
        variant("debug") {
            verify {
                rule {
                    minBound(100)
                }
            }
        }
    }
}
