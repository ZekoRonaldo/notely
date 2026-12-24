import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// local.properties holds the OAuth web client id; it is gitignored and never committed.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
// The OAuth Web client ID is not a secret: it has to be inside every APK to work at all, it is
// readable in the dex of any build that can sign in, and it is useless without the matching
// Android client and signing certificate. It lives here so CI and a local build cannot diverge;
// local.properties can still override it for an experiment.
val defaultWebClientId = "520474529163-4vnglfabfue3e6kptrs9c4j199rpe8g7.apps.googleusercontent.com"
val webClientId: String = localProperties.getProperty("notely.webClientId") ?: defaultWebClientId

val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val hasReleaseSigning = keystoreProperties.getProperty("storeFile") != null

android {
    namespace = "com.example.notely"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.example.notely"
        minSdk = 26
        targetSdk = 35
        // CI passes the run number so the version inside the APK matches the release tag.
        versionCode = (project.findProperty("versionCodeOverride") as String?)?.toIntOrNull() ?: 29
        versionName = (project.findProperty("versionNameOverride") as String?) ?: "0.29"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "WEB_CLIENT_ID", "\"$webClientId\"")
        buildConfigField("String", "DRIVE_APP_DATA_SCOPE", "\"https://www.googleapis.com/auth/drive.appdata\"")
    }

    signingConfigs {
        // The debug build is signed with the keystore committed in this repository, so every
        // machine and every CI run produces an APK with the same certificate and updates
        // install over the top. A clean runner would otherwise mint a new debug key every run.
        getByName("debug") {
            storeFile = rootProject.file("keystore/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8 cannot finish on this 2 GB machine; the local release APK is built unshrunk.
            // The committed default keeps both on, so CI still produces a shrunk release.
            val skipShrink = (findProperty("notely.skipShrink") as String?) == "true"
            isMinifyEnabled = !skipShrink
            isShrinkResources = !skipShrink
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/LICENSE*"
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
        unitTests.all {
            it.maxHeapSize = "1200m"
            it.maxParallelForks = 1
            it.systemProperty("robolectric.logging.enabled", "false")
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)

    // Sync: WorkManager for the periodic job, Credential Manager and Google Identity for the
    // sign-in, and the Drive REST API over the Retrofit stack that is already here.
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
    implementation(libs.play.services.auth)



    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.room.testing)
}

// A release build with no client id would ship with sync silently switched off, which is exactly
// what happened once. Fail the build instead.
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    doFirst {
        check(webClientId.isNotBlank()) {
            "WEB_CLIENT_ID is empty, so sync would ship switched off. Set notely.webClientId or keep the committed default."
        }
    }
}
