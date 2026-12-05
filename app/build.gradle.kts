import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.io.File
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

// 导出 Room 数据库历史 Schema 至 app/schemas 目录，便于版本对比与自动化迁移回归测试
ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

// 避免 Debug/Release/liteDebug 多变体并行执行 KSP 时同时读写同一 Room Schema JSON 引发竞争
tasks.matching { it.name == "kspReleaseKotlin" || it.name == "kspLiteDebugKotlin" }.configureEach {
  mustRunAfter("kspDebugKotlin")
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

/**
 * 构建产物 APK 自动双轨归档任务（兼容 Gradle Configuration Cache）：
 * 1. 自动拷贝带精确时间戳的 APK 至本地仓库 `docs/` 目录；
 * 2. 若本机已挂载云盘同步目录（默认 `J:\我的云端硬盘\shareCode\SnippetStudio\apks`，支持通过
 *    `-PapkSyncDir=...` 或环境变量 `SNIPPETSTUDIO_APK_SYNC_DIR` 覆盖），则同步拷贝一份至云盘；
 *    在 CI 或未挂载云盘的环境中优雅跳过，不阻断构建。
 */
abstract class ArchiveAndSyncApkTask : DefaultTask() {
  @get:Internal
  abstract val apkOutputDir: DirectoryProperty

  @get:Internal
  abstract val localDocsDir: DirectoryProperty

  @get:Input
  abstract val cloudSyncDirPath: Property<String>

  @TaskAction
  fun archive() {
    val outDir = apkOutputDir.asFile.get()
    if (!outDir.exists()) {
      logger.warn("[APK归档] 未找到构建产物目录：${outDir.absolutePath}")
      return
    }
    val apkFiles = outDir.listFiles { f -> f.isFile && f.extension.equals("apk", ignoreCase = true) }
      ?.sortedByDescending { it.lastModified() }
      .orEmpty()
    if (apkFiles.isEmpty()) {
      logger.warn("[APK归档] 目录中未找到 APK 文件：${outDir.absolutePath}")
      return
    }

    val ts = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.getDefault()).format(Date())
    val docsDir = localDocsDir.asFile.get().apply { mkdirs() }
    val cloudPathRaw = cloudSyncDirPath.get().trim()
    val cloudDir = if (cloudPathRaw.isNotEmpty()) File(cloudPathRaw) else null
    // 仅当云盘目标目录或其父目录已存在（云盘已挂载）时执行同步，避免离线或 CI 环境报错
    val syncTargetDir = cloudDir?.takeIf { it.exists() || it.parentFile?.exists() == true }
    if (syncTargetDir != null) {
      syncTargetDir.mkdirs()
    } else if (cloudDir != null) {
      logger.lifecycle("[APK归档] 云盘目录未挂载，已跳过云盘同步：${cloudDir.absolutePath}")
    }

    apkFiles.forEach { apk ->
      val archivedName = "${apk.nameWithoutExtension}-$ts.apk"
      val localTarget = File(docsDir, archivedName)
      apk.copyTo(localTarget, overwrite = true)
      logger.lifecycle("[APK归档] 已归档至本地 docs：${localTarget.absolutePath}")

      if (syncTargetDir != null) {
        val cloudTarget = File(syncTargetDir, archivedName)
        apk.copyTo(cloudTarget, overwrite = true)
        logger.lifecycle("[APK归档] 已同步至云盘 apks：${cloudTarget.absolutePath}")
      }
    }
  }
}

// 为各构建变体的 assemble 任务自动挂载双轨归档终结任务
val resolvedApkSyncDir = providers.gradleProperty("apkSyncDir")
  .orElse(providers.environmentVariable("SNIPPETSTUDIO_APK_SYNC_DIR"))
  .orElse("""J:\我的云端硬盘\shareCode\SnippetStudio\apks""")

listOf("debug", "liteDebug", "release").forEach { variant ->
  val capVariant = variant.replaceFirstChar { it.uppercaseChar() }
  val archiveTask = tasks.register<ArchiveAndSyncApkTask>("archiveAndSync${capVariant}Apk") {
    group = "distribution"
    description = "将 $variant 变体构建生成的 APK 自动归档至 docs/ 并同步至云盘 apks/ 目录"
    apkOutputDir.set(layout.buildDirectory.dir("outputs/apk/$variant"))
    localDocsDir.set(rootProject.layout.projectDirectory.dir("docs"))
    cloudSyncDirPath.set(resolvedApkSyncDir)
    outputs.upToDateWhen { false }
  }
  tasks.matching { it.name == "assemble$capVariant" }.configureEach {
    finalizedBy(archiveTask)
  }
}
