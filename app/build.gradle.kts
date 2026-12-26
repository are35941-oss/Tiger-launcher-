import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

val aerixVersion = Properties()
rootProject.file("version.properties").inputStream().use { aerixVersion.load(it) }
val aerixVersionName = aerixVersion.getProperty("versionName") ?: "2.6.1"
val versionParts = aerixVersionName.split(".").map { it.toInt() }
val aerixVersionCode = versionParts[0] * 10000 + versionParts[1] * 100 + versionParts[2]

val curseforgeApiKey = System.getenv("CURSEFORGE_API_KEY")?.trim()?.takeIf { it.isNotEmpty() } ?: "DUMMY"

android {
  namespace = "net.kdt.pojavlaunch"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "net.al.aerixlauncher"
    minSdk = 24
    targetSdk = 37
    versionCode = aerixVersionCode
    versionName = aerixVersionName
    multiDexEnabled = false

    resValue("string", "curseforge_api_key", curseforgeApiKey)
    resValue("string", "app_name", "Tiger Launcher")
    resValue("string", "aerix_app_label", "Tiger Launcher")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      resValue("string", "application_package", "net.al.aerixlauncher")
      resValue("string", "storageProviderAuthorities", "net.al.aerixlauncher.scoped.gamefolder")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      applicationIdSuffix = ".debug"
      isMinifyEnabled = false
      isShrinkResources = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      resValue("string", "application_package", "net.al.aerixlauncher.debug")
      resValue("string", "storageProviderAuthorities", "net.al.aerixlauncher.scoped.gamefolder.debug")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }

  androidResources {
    noCompress += listOf("webm", "mp4")
  }

  lint {
    abortOnError = false
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }

  buildFeatures {
    compose = true
    buildConfig = true
    aidl = true
    resValues = true
  }

  testOptions { unitTests { isIncludeAndroidResources = true } }

  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)

  // Aerix / PojavLauncher dependencies
  implementation("androidx.documentfile:documentfile:1.1.0")
  implementation("androidx.preference:preference:1.2.1")
  implementation("androidx.drawerlayout:drawerlayout:1.2.0")
  implementation("androidx.viewpager2:viewpager2:1.1.0")
  implementation("androidx.annotation:annotation:1.10.0")
  implementation("androidx.constraintlayout:constraintlayout:2.2.1")
  implementation("com.squareup.okhttp3:okhttp:4.12.0")
  implementation("javax.annotation:javax.annotation-api:1.3.2")
  implementation("commons-codec:commons-codec:1.19.0")
  implementation("com.github.duanhong169:checkerboarddrawable:1.0.2")
  implementation("com.github.PojavLauncherTeam:portrait-sdp:ed33e89cbc")
  implementation("com.github.PojavLauncherTeam:portrait-ssp:6c02fd739b")
  implementation("com.github.Mathias-Boulay:ExtendedView:1.0.0")
  implementation("com.github.Mathias-Boulay:android_gamepad_remapper:2.0.3")
  implementation("com.github.Mathias-Boulay:virtual-joystick-android:1.14")
  implementation("org.tukaani:xz:1.10")
  implementation("net.sourceforge.htmlcleaner:htmlcleaner:2.29")
  implementation("com.bytedance:bytehook:1.1.1")
  implementation("com.github.MojoLauncher:alsoft-android-aar:f369161d5f")

  implementation(project(":glfw:jni_bindings"))
  implementation(project(":sdl:jni_bindings"))
  implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar", "*.aar"))))

  testImplementation(libs.junit)
  testImplementation("org.json:json:20240303")
  testImplementation(libs.robolectric)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
}
