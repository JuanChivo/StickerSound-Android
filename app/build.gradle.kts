plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
 namespace = "py.stickersound.test"
 compileSdk = 35
 defaultConfig { ndk { abiFilters += listOf("arm64-v8a") } }
 defaultConfig { applicationId = "py.stickersound.studio"; minSdk = 28; targetSdk = 34; versionCode = 3; versionName = "0.3" }
 androidResources { noCompress += listOf("webp", "opus", "png") }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}

dependencies { implementation("dev.ffmpegkit-maintained:ffmpeg-kit-full:8.1.7") }
