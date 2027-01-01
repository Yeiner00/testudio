plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
}

android {
  namespace = "io.github.yeiner00.testudio"
  compileSdk { version = release(37) { minorApiLevel = 2 } }

  defaultConfig {
    applicationId = "io.github.yeiner00.testudio"
    minSdk = 24
    targetSdk = 36
    versionCode = 3
    versionName = "1.0"
  }

  val releaseKeystore = System.getenv("TESTUDIO_STORE")?.let { file(it) }?.takeIf { it.exists() }
  signingConfigs {
    if (releaseKeystore != null) {
      create("release") {
        storeFile = releaseKeystore
        storePassword = System.getenv("TESTUDIO_PASSWORD")
        keyAlias = "testudio-upload"
        keyPassword = System.getenv("TESTUDIO_PASSWORD")
      }
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      // R8: shrinks, optimizes and obfuscates. Compose runs much faster with it, and it strips
      // the unused material-icons-extended icons from the APK.
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      if (releaseKeystore != null) {
        signingConfig = signingConfigs.getByName("release")
      }
    }
    debug {
      applicationIdSuffix = ".debug"
    }
    // Same optimized sources as Play, signed with the local test certificate.
    create("prueba") {
      initWith(getByName("release"))
      applicationIdSuffix = ".prueba"
      signingConfig = signingConfigs.getByName("debug")
      matchingFallbacks += "release"
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.kotlinx.coroutines.android)
  // Only Moshi's Map/List adapters are used, so the core artifact is enough: moshi-kotlin pulls
  // in kotlin-reflect and the codegen processor had nothing to generate.
  implementation(libs.moshi)
  // Installs the baseline profile (src/main/baseline-prof.txt) on sideloaded installs too, so
  // the app code is AOT-compiled instead of running interpreted/JIT on the first launches.
  implementation(libs.androidx.profileinstaller)
  testImplementation(platform(libs.androidx.compose.bom))
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.test.core)
  testImplementation(libs.junit)
  testImplementation(libs.robolectric)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  ksp(libs.androidx.room.compiler)
}
