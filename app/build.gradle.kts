import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Properties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
  alias(libs.plugins.androidx.baselineprofile)
}

// 自动版本管理规则：读取/回写根目录 version.properties
val versionPropsFile = rootProject.file("version.properties")
val versionProps = Properties()
if (versionPropsFile.exists()) {
  FileInputStream(versionPropsFile).use { versionProps.load(it) }
} else {
  versionProps["major"] = "1"
  versionProps["minor"] = "0"
  versionProps["patch"] = "0"
  versionProps["build"] = "1"
}

val major = versionProps.getProperty("major", "1").toInt()
val minor = versionProps.getProperty("minor", "0").toInt()
val patch = versionProps.getProperty("patch", "0").toInt()
var buildNumber = versionProps.getProperty("build", "1").toInt()

// 仅在明确执行构建/组装/打包任务时自动自增 build 编号
val startTasks = gradle.startParameter.taskNames
val isPackagingTask = startTasks.any { task ->
  val lower = task.lowercase()
  lower.contains("assemble") || lower.contains("package") || lower.contains("bundle")
}

if (isPackagingTask) {
  buildNumber += 1
  versionProps["build"] = buildNumber.toString()
  FileOutputStream(versionPropsFile).use {
    versionProps.store(it, "Auto-incremented build count on assemble")
  }
}

val computedVersionCode = major * 10000 + minor * 1000 + patch * 100 + buildNumber
val timeStamp = SimpleDateFormat("MMdd-HHmm", Locale.getDefault()).format(Date())
val computedVersionName = "$major.$minor.$patch (build $buildNumber · $timeStamp)"

android {
  namespace = "com.example"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "com.aistudio.snippetstudio.cdev"
    minSdk = 24
    targetSdk = 36
    versionCode = computedVersionCode
    versionName = computedVersionName

    buildConfigField("String", "APP_VERSION_NAME", "\"$computedVersionName\"")
    buildConfigField("int", "APP_BUILD_NUMBER", "$buildNumber")

    // 🌟 资源体积收敛：仅保留中文简体与英文，剔除其余全部区域性资源（APK 体积与冷启动类加载提速）
    androidResources {
      localeFilters += listOf("zh-rCN", "en")
    }

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    val customDebugKeystore = file("${rootDir}/debug.keystore")
    if (customDebugKeystore.exists()) {
      create("debugConfig") {
        storeFile = customDebugKeystore
        storePassword = "android"
        keyAlias = "androiddebugkey"
        keyPassword = "android"
      }
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      signingConfigs.findByName("debugConfig")?.let { customDebugConfig ->
        signingConfig = customDebugConfig
      }
      // 支持通过 -PcoexistLite=true 或独立 liteDebug 变体与原版并存安装
      if (project.findProperty("coexistLite")?.toString()?.toBoolean() == true) {
        applicationIdSuffix = ".hypernote"
        resValue("string", "app_name", "SnippetStudio 轻享")
      }
    }
    create("liteDebug") {
      initWith(getByName("debug"))
      applicationIdSuffix = ".hypernote"
      resValue("string", "app_name", "SnippetStudio 轻享")
      matchingFallbacks += listOf("debug")
    }
  }
  compileOptions {
    isCoreLibraryDesugaringEnabled = true
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    buildConfig = true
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

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  coreLibraryDesugaring(libs.desugar.jdk.libs)
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // 🌟 Baseline Profile 运行时安装器：保证云端/手动 profile 能在本机安装生效
  implementation(libs.androidx.profileinstaller)
  // 🌟 系统 SplashScreen API：由系统接管冷启动第一帧，消除 Compose 应用启动白屏断崖感
  implementation(libs.androidx.core.splashscreen)
  // 🌟 Baseline Profile 生产模块（手持小米 17 连接后执行 :app:generateReleaseBaselineProfile）
  baselineProfile(project(":baselineprofile"))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.documentfile)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  implementation(libs.retrofit)
  implementation(libs.sora.editor)
  implementation(libs.sora.language.textmate)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}
