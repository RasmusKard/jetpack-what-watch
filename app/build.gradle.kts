plugins {
  alias(libs.plugins.androidApplication)
  alias(libs.plugins.kotlinCompose)
  alias(libs.plugins.kotlinSerialization)
  alias(libs.plugins.ksp)
  alias(libs.plugins.hilt)
  alias(libs.plugins.detekt)
}

android {
  namespace = "com.rasmuskard.whatwatch"
  compileSdk { version = release(37) { minorApiLevel = 2 } }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  defaultConfig {
    applicationId = "com.rasmuskard.whatwatch"
    minSdk = 26
    targetSdk = 37
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "com.rasmuskard.whatwatch.HiltTestRunner"

    buildConfigField("String", "API_BASE_URL", "\"https://api.rkard.ee\"")
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(
          getDefaultProguardFile("proguard-android-optimize.txt"),
          "proguard-rules.pro",
      )
    }
  }
  buildFeatures {
    buildConfig = true
    compose = true
  }
  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
  testOptions {
    unitTests.isIncludeAndroidResources = true
    unitTests.all { it.systemProperty("liveApi", providers.gradleProperty("liveApi").isPresent) }
  }
}

detekt {
  buildUponDefaultConfig = true
  source.from("src/debug/java")
  config.setFrom("$rootDir/config/detekt/detekt.yml")
}

dependencies {
  implementation(libs.core.ktx)
  implementation(platform(libs.compose.bom))
  implementation(libs.compose.ui.tooling.preview)
  implementation(libs.activity.compose)
  implementation(libs.lifecycle.runtime.compose)
  implementation(libs.lifecycle.viewmodel.navigation3)
  implementation(libs.tv.material)
  implementation(libs.coil.compose)
  implementation(libs.coil.network.okhttp)
  implementation(libs.navigation3.runtime)
  implementation(libs.navigation3.ui)
  implementation(libs.kotlinx.serialization.core)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.okhttp)
  implementation(libs.hilt.android)
  implementation(libs.hilt.lifecycle.viewmodel.compose)
  ksp(libs.hilt.compiler)
  debugImplementation(libs.compose.ui.tooling)
  debugImplementation(libs.compose.ui.test.manifest)

  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.androidx.test.ext.junit)
  testImplementation(libs.robolectric)
  testImplementation(libs.compose.ui.test.junit4)
  testImplementation(libs.coil.test)
  testImplementation(libs.okhttp.mockwebserver)

  androidTestImplementation(platform(libs.compose.bom))
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.compose.ui.test.junit4)
  androidTestImplementation(libs.hilt.android.testing)
  androidTestImplementation(libs.coil.test)
  kspAndroidTest(libs.hilt.compiler)

  detektPlugins(libs.compose.detekt.rules)
}
