plugins {
  alias(libs.plugins.androidApplication)
  alias(libs.plugins.kotlinCompose)
  alias(libs.plugins.kotlinSerialization)
  alias(libs.plugins.ksp)
  alias(libs.plugins.hilt)
  alias(libs.plugins.detekt)
  alias(libs.plugins.roborazzi)
}

val versionNameProperty = providers.gradleProperty("versionName").orNull
val signing =
    listOf(
            "SIGNING_KEYSTORE_PATH",
            "SIGNING_STORE_PASSWORD",
            "SIGNING_KEY_ALIAS",
            "SIGNING_KEY_PASSWORD",
        )
        .associateWith { providers.environmentVariable(it).orNull.orEmpty() }
val demo = providers.gradleProperty("demo").isPresent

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
    versionCode = versionNameProperty?.let(::versionCodeOf) ?: 1
    versionName = versionNameProperty ?: "0.0.0"

    testInstrumentationRunner = "com.rasmuskard.whatwatch.HiltTestRunner"

    buildConfigField("String", "API_BASE_URL", "\"https://api.rkard.ee\"")
  }

  signingConfigs {
    if (signing.values.all { it.isNotEmpty() }) {
      create("release") {
        storeFile = file(signing.getValue("SIGNING_KEYSTORE_PATH"))
        storePassword = signing.getValue("SIGNING_STORE_PASSWORD")
        keyAlias = signing.getValue("SIGNING_KEY_ALIAS")
        keyPassword = signing.getValue("SIGNING_KEY_PASSWORD")
      }
    }
  }

  buildTypes {
    debug {
      buildConfigField(
          "String",
          "RELEASES_URL",
          "\"${providers.gradleProperty("releasesUrl").orNull.orEmpty()}\"",
      )
    }
    release {
      buildConfigField(
          "String",
          "RELEASES_URL",
          "\"https://api.github.com/repos/RasmusKard/jetpack-what-watch/releases\"",
      )
      signingConfig = signingConfigs.findByName("release")
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(
          getDefaultProguardFile("proguard-android-optimize.txt"),
          "proguard-rules.pro",
      )
    }
  }
  androidResources { generateLocaleConfig = true }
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
    unitTests.all {
      it.systemProperty("liveApi", providers.gradleProperty("liveApi").isPresent)
      it.systemProperty("demo", demo)
      it.systemProperty("roborazzi.test.record", demo)
      if (demo) it.maxHeapSize = "8g"
    }
  }
}

detekt {
  buildUponDefaultConfig = true
  source.from("src/debug/java")
  config.setFrom("$rootDir/config/detekt/detekt.yml")
}

dependencies {
  implementation(libs.core.ktx)
  implementation(libs.appcompat)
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
  implementation(libs.android.youtube.player)
  implementation(libs.hilt.android)
  implementation(libs.hilt.lifecycle.viewmodel.compose)
  ksp(libs.hilt.compiler)
  debugImplementation(libs.compose.ui.tooling)
  debugImplementation(libs.compose.ui.test.manifest)

  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.androidx.test.ext.junit)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.hilt.android.testing)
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
  kspTest(libs.hilt.compiler)

  detektPlugins(libs.compose.detekt.rules)
}

fun versionCodeOf(versionName: String): Int {
  val match =
      Regex("""(\d{1,3})\.(\d{1,3})\.(\d{1,3})""").matchEntire(versionName)
          ?: throw GradleException(
              "-PversionName must be X.Y.Z, three numbers from 0 to 999, but was '$versionName'",
          )
  val (major, minor, patch) = match.destructured.toList().map(String::toInt)
  return major * 1_000_000 + minor * 1_000 + patch
}
