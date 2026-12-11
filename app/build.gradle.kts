plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
 namespace = "py.stickersound.test"
 compileSdk = 35
 defaultConfig { applicationId = "py.stickersound.test"; minSdk = 23; targetSdk = 34; versionCode = 1; versionName = "0.1" }
 androidResources { noCompress += listOf("webp", "opus", "png") }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
