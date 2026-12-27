import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

data class AbiTarget(
    val abi: String,
    val rustTarget: String,
    val clangPrefix: String,
)

val knownAbis = mapOf(
    "arm64-v8a" to AbiTarget("arm64-v8a", "aarch64-linux-android", "aarch64-linux-android"),
    "armeabi-v7a" to AbiTarget("armeabi-v7a", "armv7-linux-androideabi", "armv7a-linux-androideabi"),
    "x86_64" to AbiTarget("x86_64", "x86_64-linux-android", "x86_64-linux-android"),
    "x86" to AbiTarget("x86", "i686-linux-android", "i686-linux-android"),
)

fun resolveAndroidSdkDir(): File {
    val localProps = rootProject.file("local.properties")
    if (localProps.exists()) {
        val properties = Properties()
        localProps.inputStream().use(properties::load)
        properties.getProperty("sdk.dir")?.takeIf { it.isNotBlank() }?.let { return File(it) }
    }
    val env = System.getenv("ANDROID_HOME")
        ?: System.getenv("ANDROID_SDK_ROOT")
        ?: error("Android SDK not found. Set sdk.dir in local.properties or ANDROID_HOME.")
    return File(env)
}

val requestedAbis: List<String>? = (project.findProperty("nuru.abis") as String?)
    ?.split(",")
    ?.map { it.trim() }
    ?.filter { it.isNotEmpty() }

val targetAbis: List<String> = requestedAbis ?: listOf("arm64-v8a", "x86_64")
val unknownAbis = targetAbis.filterNot { it in knownAbis.keys }
require(unknownAbis.isEmpty()) { "Unsupported ABI(s): ${unknownAbis.joinToString()}. Supported: ${knownAbis.keys.joinToString()}" }

val ndkVersionToUse = "27.2.12479018"
val androidApiLevel = 26
val rustCoreDir = rootProject.layout.projectDirectory.dir("rust-core").asFile
val ndkDir = resolveAndroidSdkDir().resolve("ndk/$ndkVersionToUse")
val ndkToolchainBin = ndkDir.resolve("toolchains/llvm/prebuilt/linux-x86_64/bin")

val releaseKeystorePath: String? = System.getenv("ANDROID_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
val releaseKeystorePassword: String? = System.getenv("ANDROID_KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
val releaseKeyAlias: String? = System.getenv("ANDROID_KEY_ALIAS")?.takeIf { it.isNotBlank() }
val releaseKeyPassword: String? = System.getenv("ANDROID_KEY_PASSWORD")?.takeIf { it.isNotBlank() }
val hasReleaseSigning = releaseKeystorePath != null
    && releaseKeystorePassword != null
    && releaseKeyAlias != null
    && releaseKeyPassword != null

android {
    namespace = "com.nuru.app"
    compileSdk = 35
    ndkVersion = ndkVersionToUse

    defaultConfig {
        applicationId = "com.nuru.app"
        minSdk = androidApiLevel
        targetSdk = 35
        versionCode = 2
        versionCode = 1
        versionName = "1.0.0"

        vectorDrawables {
            useSupportLibrary = true
        }

        ndk {
            abiFilters += targetAbis
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseKeystorePath!!)
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf("-Xjvm-default=all")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets {
        getByName("debug").jniLibs.srcDir("build/generated/rustJniLibs/debug")
        getByName("release").jniLibs.srcDir("build/generated/rustJniLibs/release")
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
            )
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

/**
 * Optional local fallback for aarch64 hosts where the x86_64 NDK clang cannot
 * execute. Pass -Pnuru.hostClang=true and provide host clang/clang++ (with the
 * NDK sysroot and compiler runtime libs) to generate target wrapper scripts.
 * GitHub Actions and x86_64 hosts always use the NDK clang wrappers directly.
 */
val useHostClang: Boolean =
    (project.findProperty("nuru.hostClang") as String?)?.toBoolean() == true
val ndkPrebuiltDir = ndkToolchainBin.parentFile
val ndkClangResourceDir = ndkPrebuiltDir.resolve("lib/clang")
    .listFiles()
    ?.filter { it.isDirectory }
    ?.maxByOrNull { it.name }
val hostClangArchDir = mapOf(
    "aarch64-linux-android" to "aarch64",
    "x86_64-linux-android" to "x86_64",
    "armv7-linux-androideabi" to "arm",
    "i686-linux-android" to "i386",
)

fun hostClangWrapper(target: AbiTarget, cxx: Boolean): File {
    val dir = layout.buildDirectory.dir("hostClangWrappers").get().asFile
    dir.mkdirs()
    val suffix = if (cxx) "clang++" else "clang"
    val wrapper = File(dir, "${target.rustTarget}-$suffix")
    val hostCompiler = if (cxx) "clang++" else "clang"
    val sysroot = ndkPrebuiltDir.resolve("sysroot")
    val apiLibDir = sysroot.resolve("usr/lib/${target.rustTarget}/$androidApiLevel")
    val resourceLibDir = ndkClangResourceDir?.resolve("lib/linux/${hostClangArchDir.getValue(target.rustTarget)}")
    val script = buildString {
        appendLine("#!/bin/sh")
        append("exec $hostCompiler --target=${target.clangPrefix}$androidApiLevel --sysroot=$sysroot")
        if (resourceLibDir != null) append(" -L$resourceLibDir")
        append(" -L$apiLibDir \"\$@\"")
        appendLine()
    }
    wrapper.writeText(script)
    wrapper.setExecutable(true)
    return wrapper
}

/**
 * Builds the Rust core with Cargo directly, using the NDK's clang wrappers as
 * linkers/compilers for each Android target. No extra cargo-ndk install needed.
 */
fun registerRustVariant(variantName: String, cargoProfile: String) {
    val variantCap = variantName.replaceFirstChar { it.uppercase() }
    val profileDir = if (cargoProfile == "release") "release" else "debug"
    val profileArgs = if (cargoProfile == "release") listOf("--release") else emptyList()

    val cargoTasks = targetAbis.map { abi ->
        val target = knownAbis.getValue(abi)
        val abiCap = abi.split("-").joinToString("") { part -> part.replaceFirstChar { it.uppercase() } }
        val taskName = "cargoBuild$variantCap$abiCap"
        val clang = if (useHostClang) {
            hostClangWrapper(target, cxx = false)
        } else {
            ndkToolchainBin.resolve("${target.clangPrefix}$androidApiLevel-clang")
        }
        val clangxx = if (useHostClang) {
            hostClangWrapper(target, cxx = true)
        } else {
            ndkToolchainBin.resolve("${target.clangPrefix}$androidApiLevel-clang++")
        }
        val llvmAr = if (useHostClang) File("/usr/bin/ar") else ndkToolchainBin.resolve("llvm-ar")
        val ccTarget = target.rustTarget.replace('-', '_')
        val cargoTargetEnv = target.rustTarget.uppercase().replace('-', '_')

        tasks.register<Exec>(taskName) {
            group = "rust"
            description = "Builds libnuru_core.so for $abi ($variantName)"
            workingDir(rustCoreDir)
            environment("ANDROID_NDK_HOME", ndkDir.absolutePath)
            environment("CARGO_TARGET_${cargoTargetEnv}_LINKER", clang.absolutePath)
            environment("CC_$ccTarget", clang.absolutePath)
            environment("CXX_$ccTarget", clangxx.absolutePath)
            environment("AR_$ccTarget", llvmAr.absolutePath)
            environment("RUSTFLAGS", "-C link-arg=-Wl,-z,max-page-size=16384")
            commandLine(
                listOf(
                    "cargo",
                    "build",
                    "--manifest-path",
                    File(rustCoreDir, "Cargo.toml").absolutePath,
                    "--target",
                    target.rustTarget,
                    "--locked",
                ) + profileArgs,
            )
        }
    }

    val syncTaskName = "syncRustLibs$variantCap"
    val syncTask = tasks.register<Sync>(syncTaskName) {
        group = "rust"
        description = "Copies built libnuru_core.so files into the $variantName jniLibs directory"
        dependsOn(cargoTasks)
        into(layout.buildDirectory.dir("generated/rustJniLibs/$variantName"))
        targetAbis.forEach { abi ->
            val target = knownAbis.getValue(abi)
            from(File(rustCoreDir, "target/${target.rustTarget}/$profileDir/libnuru_core.so")) {
                into(abi)
            }
        }
    }

    tasks.matching { it.name == "pre${variantCap}Build" }.configureEach {
        dependsOn(syncTask)
    }
}

registerRustVariant("debug", "debug")
registerRustVariant("release", "release")

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    val composeBom = platform(libs.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.coil.compose)
    implementation(libs.okhttp)
    implementation(libs.jsoup)
    implementation(libs.rxjava)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.test.core.ktx)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
