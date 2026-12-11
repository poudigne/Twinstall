plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "io.github.poudigne.twinstall"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.poudigne.twinstall"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        // Published catalog feed (catalog-sync spec). A copy is also bundled in the APK.
        // Local testing can point at another branch: ./gradlew assembleDebug -Ptwinstall.catalogUrl=<url>
        val catalogUrl = providers.gradleProperty("twinstall.catalogUrl")
            .orElse("https://raw.githubusercontent.com/poudigne/Twinstall/main/catalog/catalog.json")
            .get()
        buildConfigField("String", "CATALOG_URL", "\"$catalogUrl\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
