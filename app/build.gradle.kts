import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

/** A Gradle property, or the environment variable with the same name. */
fun setting(name: String): String? =
    (findProperty(name) as String? ?: System.getenv(name))?.takeIf { it.isNotBlank() }

val versionProperties = Properties().apply {
    rootProject.file("version.properties").inputStream().use(::load)
}

// Google's public test ads, used until real AdMob IDs are supplied.
val testAds = mapOf(
    "ADMOB_APP_ID" to "ca-app-pub-3940256099942544~3347511713",
    "ADMOB_BANNER_ID" to "ca-app-pub-3940256099942544/9214589741",
    "ADMOB_INTERSTITIAL_ID" to "ca-app-pub-3940256099942544/1033173712",
    "ADMOB_REWARDED_ID" to "ca-app-pub-3940256099942544/5224354917",
)

android {
    namespace = "io.github.tester947.colorflow"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "io.github.tester947.colorflow"
        minSdk = 26
        targetSdk = 36
        versionCode = setting("VERSION_CODE")?.toInt() ?: 1
        versionName = setting("VERSION_NAME") ?: "${versionProperties["versionName"]}-local"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    fun com.android.build.api.dsl.VariantDimension.ads(id: (String) -> String) {
        manifestPlaceholders["admobAppId"] = id("ADMOB_APP_ID")
        testAds.keys.forEach { buildConfigField("String", it, "\"${id(it)}\"") }
    }

    // Set by CI from encrypted secrets, or by a developer from the private credentials folder.
    val keystore = setting("KEYSTORE_FILE")
    signingConfigs {
        if (keystore != null) {
            create("release") {
                storeFile = file(keystore)
                storePassword = setting("KEYSTORE_PASSWORD")
                keyAlias = setting("KEY_ALIAS")
                keyPassword = setting("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            ads(testAds::getValue)
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
            ads { setting(it) ?: testAds.getValue(it) }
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
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "3g"
            it.systemProperty("robolectric.graphicsMode", "NATIVE")
            it.systemProperty("store.dir", layout.buildDirectory.dir("store-listing").get().asFile.path)
            it.inputs.dir(rootProject.file("store"))
            it.outputs.dir(layout.buildDirectory.dir("store-listing"))
        }
    }
    lint {
        abortOnError = true
        // Dependency bumps are a choice, not a defect.
        disable += setOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable", "OldTargetApi")
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

configurations.configureEach {
    // The Next-Gen ads SDK replaces these, and both together do not link.
    exclude(group = "com.google.android.gms", module = "play-services-ads")
    exclude(group = "com.google.android.gms", module = "play-services-ads-lite")
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.core.ktx)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.coroutines.android)
    implementation(libs.ads)
    implementation(libs.ump)
    implementation(libs.billing)
    ksp(libs.room.compiler)

    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext)
    androidTestImplementation(libs.androidx.test.runner)
}
