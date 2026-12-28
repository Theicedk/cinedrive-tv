import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun localProp(key: String): String =
    localProps.getProperty(key, "").replace("\\", "\\\\").replace("\"", "\\\"")

android {
    namespace = "com.cinedrive.tv"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.cinedrive.tv"
        minSdk = 24
        targetSdk = 35
        versionCode = 8
        versionName = "2.0.0"

        buildConfigField("String", "DEFAULT_GOOGLE_CLIENT_ID", "\"${localProp("cinedrive.google.client_id")}\"")
        buildConfigField("String", "DEFAULT_GOOGLE_CLIENT_SECRET", "\"${localProp("cinedrive.google.client_secret")}\"")
        buildConfigField("String", "DEFAULT_TMDB_API_KEY", "\"${localProp("cinedrive.tmdb.api_key")}\"")

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.01.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.10.0")

    // Compose UI & Material 3 + Icons
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // AndroidX TV Material
    implementation("androidx.tv:tv-material:1.0.0")

    // Media3 ExoPlayer (4K UHD / HDR10 / Dolby Vision / HEVC / AV1 / MKV)
    val media3Version = "1.5.0"
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-datasource-okhttp:$media3Version")
    implementation("androidx.media3:media3-ui:$media3Version")
    implementation("androidx.media3:media3-common:$media3Version")
    // Prebuilt FFmpeg Audio Decoder for MKV (AC-3, E-AC-3, DTS, DTS-HD, TrueHD, FLAC, Vorbis, Opus)
    implementation("org.jellyfin.media3:media3-ffmpeg-decoder:1.5.0+1")

    // Room local library cache
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // DataStore Preferences
    implementation("androidx.datastore:datastore-preferences:1.1.2")

    // Networking & JSON
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Image loading (TMDB posters/backdrops + Drive thumbnails)
    implementation("io.coil-kt:coil-compose:2.7.0")

    // QR Code generator for TV Wi-Fi setup portal
    implementation("com.google.zxing:core:3.5.3")
}
