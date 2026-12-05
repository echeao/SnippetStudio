# === SnippetStudio R8 混淆与裁剪规则 (AGP 9 / R8 full mode) ===
# 核心原则：只保留“运行时反射/动态查找”无法被静态分析追踪的入口，
# 其余全部交给 R8 剥离、混淆、内联 —— 这是与 HyperOS 原生应用缩小启动与滚动差距的关键层。

# ---------------------------------------------------------------------------
# 1. 调试与回溯：保留行号便于 Crashlytics 反混淆 (retrace)
# ---------------------------------------------------------------------------
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# 注解与签名（Moshi/Room/Retrofit 反射读取依赖）
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,InnerClasses

# ---------------------------------------------------------------------------
# 2. Moshi (JSON 序列化 / 反序列化)
#    代码生成适配器以 "类型名 + JsonAdapter" 规则通过 Class.forName 反射查找，
#    必须保留模型类名与生成的适配器类名；KotlinJsonAdapterFactory 回退路径
#    依赖 Kotlin 属性反射名，需保留字段名与 Kotlin 元数据。
# ---------------------------------------------------------------------------
-keepnames @com.squareup.moshi.JsonClass class *
-keepnames class **JsonAdapter
-keep @com.squareup.moshi.JsonClass class * { <fields>; }
-keep class kotlin.Metadata { *; }
-keepnames @com.squareup.moshi.JsonQualifier class *

# ---------------------------------------------------------------------------
# 3. WebView JS 双向通讯桥
#    JS 层按方法名字符串反射调用原生 @JavascriptInterface 方法，必须整链保留。
# ---------------------------------------------------------------------------
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class com.aistudio.snippetstudio.ui.components.PreviewJsBridge { public *; }

# ---------------------------------------------------------------------------
# 4. Sora Editor 代码编辑器引擎
#    sora-editor 内部使用 ServiceLoader / 动态语言挂载机制，保守保留完整 API 面，
#    防止 TextMate 语法引擎在混淆后被破坏。
# ---------------------------------------------------------------------------
-keep class io.github.rosemoe.sora.** { *; }

# ---------------------------------------------------------------------------
# 5. Retrofit / OkHttp (Git 云端同步网络栈)
#    自带 consumer 规则，此处仅补充接口签名与泛型反射保险栓。
# ---------------------------------------------------------------------------
-keepattributes Exceptions
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# ---------------------------------------------------------------------------
# 6. 通用开箱保护
# ---------------------------------------------------------------------------
# 保留 Activity 空参构造（框架反射实例化入口；AGP 清单 keep 亦会覆盖此场景）
-keepclassmembers class * extends android.app.Activity {
  public <init>(...);
}
-dontwarn kotlinx.coroutines.**
-dontwarn kotlin.Cloneable$DefaultImpls
