plugins {
  alias(libs.plugins.android.test)
  alias(libs.plugins.androidx.baselineprofile)
}

android {
  namespace = "com.aistudio.snippetstudio.baselineprofile"

  compileSdk { version = release(37) { minorApiLevel = 0 } }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  defaultConfig {
    minSdk = 28
    targetSdk = 36
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  targetProjectPath = ":app"

  // 该测试模块自聚合自插桩 (self-instrumenting)，自身即 Baseline Profile 生成器 APK
  experimentalProperties["android.experimental.self-instrumenting"] = true
}

baselineProfile {
  // 支持两种生成方式：物理真机（小米 17 通过 USB 连接）或 Gradle 管理虚拟设备 (GMD)
  useConnectedDevices = true
}

dependencies {
  implementation(libs.androidx.benchmark.macro)
  implementation(libs.androidx.test.core)
  implementation(libs.androidx.test.espresso.core)
  implementation(libs.androidx.test.ext)
  implementation(libs.androidx.test.rules)
  implementation(libs.androidx.test.runner)
  implementation(libs.androidx.test.uiautomator)
}
