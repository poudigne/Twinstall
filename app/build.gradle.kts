plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Release version (app-release spec). versionCode = (MAJOR*10000 + MINOR*100 + PATCH) * 1000 + S,
// S = 999 for a release, so every later release has a higher code. The release workflow checks the
// pushed tag is "v" + versionName.
val versionMajor = 1
val versionMinor = 1
val versionPatch = 1

// Nightly builds (nightly.yml): -Ptwinstall.nightly=N -Ptwinstall.nightlyBase=X.Y.Z give versionName
// "X.Y.Z-nightly.N" and S = min(N, 998), so a nightly sits above the release before it and below
// release X.Y.Z. Without them it's a release build.
val nightlyNumber = providers.gradleProperty("twinstall.nightly").orNull?.takeIf { it.isNotBlank() }?.toInt()
val versionBase: List<Int> = providers.gradleProperty("twinstall.nightlyBase").orNull?.takeIf { nightlyNumber != null && it.isNotBlank() }
    ?.split('.')?.map { it.toInt() }?.also { require(it.size == 3) { "twinstall.nightlyBase must be X.Y.Z" } }
    ?: listOf(versionMajor, versionMinor, versionPatch)
val appVersionCode = (versionBase[0] * 10000 + versionBase[1] * 100 + versionBase[2]) * 1000 +
    (if (nightlyNumber != null) minOf(nightlyNumber, 998) else 999)
val appVersionName = versionBase.joinToString(".") + (nightlyNumber?.let { "-nightly.$it" } ?: "")

// Release signing from the environment (or -Ptwinstall.* Gradle properties); never committed.
// Without all four, the release build is unsigned.
fun signingValue(env: String, property: String): String? =
    providers.environmentVariable(env).orElse(providers.gradleProperty(property)).orNull?.takeIf { it.isNotBlank() }

val releaseKeystore = signingValue("TWINSTALL_KEYSTORE", "twinstall.keystore")
val releaseKeystorePassword = signingValue("TWINSTALL_KEYSTORE_PASSWORD", "twinstall.keystorePassword")
val releaseKeyAlias = signingValue("TWINSTALL_KEY_ALIAS", "twinstall.keyAlias")
val releaseKeyPassword = signingValue("TWINSTALL_KEY_PASSWORD", "twinstall.keyPassword")
val canSignRelease = listOf(releaseKeystore, releaseKeystorePassword, releaseKeyAlias, releaseKeyPassword).all { it != null }

android {
    namespace = "io.github.poudigne.twinstall"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.poudigne.twinstall"
        minSdk = 29
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName

        // Published catalog feed (catalog-sync spec). A copy is also bundled in the APK.
        // Local testing can point at another branch: ./gradlew assembleDebug -Ptwinstall.catalogUrl=<url>
        val catalogUrl = providers.gradleProperty("twinstall.catalogUrl")
            .orElse("https://raw.githubusercontent.com/poudigne/Twinstall/main/catalog/catalog.json")
            .get()
        buildConfigField("String", "CATALOG_URL", "\"$catalogUrl\"")
    }

    signingConfigs {
        if (canSignRelease) {
            create("release") {
                storeFile = file(releaseKeystore!!)
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        // Debug builds install beside the release (own package, "Twinstall Dev", DEV icon).
        debug {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        release {
            // R8 stays off for v1: kotlinx.serialization and Room keep rules need their own checks.
            isMinifyEnabled = false
            if (canSignRelease) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        // Robolectric needs merged Android resources for Compose UI tests.
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            // CatalogFileTest parses the real feed with the app's parser.
            it.systemProperty("twinstall.catalogFile", rootProject.file("catalog/catalog.json").absolutePath)
            it.inputs.file(rootProject.file("catalog/catalog.json"))
            // PlatformTest checks the app's platform list against the schema's.
            it.systemProperty("twinstall.schemaFile", rootProject.file("catalog/schema.json").absolutePath)
            it.inputs.file(rootProject.file("catalog/schema.json"))
        }
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
    }
}

/**
 * Copies `catalog/catalog.json` into generated assets as `catalog/catalog.json`, so every build
 * ships the catalog as of its commit and works offline on first launch (catalog-sync spec).
 */
abstract class BundleCatalogTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val catalog: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val target = outputDir.get().asFile.resolve("catalog")
        target.deleteRecursively()
        target.mkdirs()
        catalog.get().asFile.copyTo(target.resolve("catalog.json"), overwrite = true)
    }
}

val bundleCatalog = tasks.register<BundleCatalogTask>("bundleCatalog") {
    catalog.set(rootProject.layout.projectDirectory.file("catalog/catalog.json"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(bundleCatalog, BundleCatalogTask::outputDir)
    }
}

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.coil.svg)
    implementation(libs.markdown.renderer.m3)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.androidx.room.testing)
    testImplementation(composeBom)
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
