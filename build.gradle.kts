plugins {
  alias(libs.plugins.androidApplication) apply false
  alias(libs.plugins.kotlinCompose) apply false
  alias(libs.plugins.kotlinSerialization) apply false
  alias(libs.plugins.ksp) apply false
  alias(libs.plugins.hilt) apply false
  alias(libs.plugins.detekt) apply false
  alias(libs.plugins.roborazzi) apply false
  alias(libs.plugins.spotless)
}

spotless {
  kotlin {
    ktfmt()
    target("app/src/**/*.kt")
  }
  kotlinGradle {
    ktfmt()
    target("*.gradle.kts", "app/*.gradle.kts")
  }
}
