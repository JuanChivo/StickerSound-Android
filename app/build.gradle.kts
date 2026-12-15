plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
 namespace = "py.stickersound.test"
 compileSdk = 35
 defaultConfig { ndk { abiFilters += listOf(providers.gradleProperty("studioAbi").orElse("arm64-v8a").get()) } }
 defaultConfig { applicationId = "py.stickersound.studio.trial11"; minSdk = 28; targetSdk = 34; versionCode = 11; versionName = "0.11-editor-maqueta"; testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
 buildFeatures { buildConfig = true }
 androidResources { noCompress += listOf("webp", "opus", "png") }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}

dependencies { implementation("dev.ffmpegkit-maintained:ffmpeg-kit-full:8.1.7"); implementation("com.arthenica:smart-exception-java:0.2.1"); implementation("com.arthenica:smart-exception-common:0.2.1") ; androidTestImplementation("androidx.test:runner:1.6.2"); androidTestImplementation("androidx.test.ext:junit:1.2.1") }
