package com.aistudio.snippetstudio.data.model

import android.content.Context
import android.graphics.Typeface
import androidx.annotation.FontRes
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import com.aistudio.snippetstudio.R
import java.util.concurrent.ConcurrentHashMap

/**
 * 代码展示与编辑字体类型枚举 (CodeFontType)
 * 支持用户在设置中自由切换代码查看与编辑时的字体排版风格，
 * 同时提供 Compose FontFamily 与 Android 原生 Typeface 的双向统一映射，
 * 确保 Jetpack Compose 界面与底层 Sora Editor 原生视图的字体完全同步。
 */
enum class CodeFontType(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val previewCode: String = "val result = list.filter { it.isReady }.map { it.compute() }"
) {
    SYSTEM_MONOSPACE(
        id = "SYSTEM_MONOSPACE",
        displayName = "系统等宽 (Monospace)",
        subtitle = "经典等宽字形，严格对齐，代码缩进与符号边界极度清晰"
    ),
    JETBRAINS_MONO(
        id = "JETBRAINS_MONO",
        displayName = "JetBrains Mono",
        subtitle = "官方 IDE 旗舰代码字体，高辨识度与大 x-height，极度护眼工整",
        previewCode = "val flow = list.filter { it.isReady }.map { it.compute() }"
    ),
    MAPLE_MONO(
        id = "MAPLE_MONO",
        displayName = "Maple Mono (圆角等宽)",
        subtitle = "开源圆角连字等宽字体，中英文排版协调，现代感与代码美学兼备",
        previewCode = "fn parse<T>(val: &T) -> Result<(), Error> => ok"
    ),
    SYSTEM_SANS_SERIF(
        id = "SYSTEM_SANS_SERIF",
        displayName = "现代无衬线 (Sans-Serif)",
        subtitle = "平滑通透现代排版，适合兼顾 Markdown 笔记与代码混排"
    ),
    SYSTEM_SERIF(
        id = "SYSTEM_SERIF",
        displayName = "典雅衬线 (Serif)",
        subtitle = "古典印刷文学质感，线条起伏柔和，提供沉浸式阅读审美"
    ),
    MONOSPACE_BOLD(
        id = "MONOSPACE_BOLD",
        displayName = "加粗等宽 (Bold Monospace)",
        subtitle = "加重字重轮廓，弱光环境与户外高光下代码结构更具冲击力"
    );

    /**
     * 转换为 Jetpack Compose 所需的 FontFamily
     */
    fun toFontFamily(): FontFamily {
        return when (this) {
            SYSTEM_MONOSPACE -> FontFamily.Monospace
            JETBRAINS_MONO -> jetbrainsMonoFamily
            MAPLE_MONO -> mapleMonoFamily
            SYSTEM_SANS_SERIF -> FontFamily.SansSerif
            SYSTEM_SERIF -> FontFamily.Serif
            MONOSPACE_BOLD -> FontFamily.Monospace
        }
    }

    /**
     * 获取 Compose 渲染时的字重配合
     */
    fun toFontWeight(): FontWeight {
        return when (this) {
            MONOSPACE_BOLD -> FontWeight.Bold
            else -> FontWeight.Normal
        }
    }

    /**
     * 转换为 Android 原生 View（Sora CodeEditor）所需的 Typeface
     * 针对 Xiaomi 17 遵循零频繁 GC 规范，通过全局单例池缓存已加载的 Typeface
     */
    fun toAndroidTypeface(context: Context): Typeface {
        return when (this) {
            SYSTEM_MONOSPACE -> Typeface.MONOSPACE
            JETBRAINS_MONO -> getCachedTypeface(context, R.font.jetbrains_mono_regular)
            MAPLE_MONO -> getCachedTypeface(context, R.font.maple_mono_regular)
            SYSTEM_SANS_SERIF -> Typeface.SANS_SERIF
            SYSTEM_SERIF -> Typeface.SERIF
            MONOSPACE_BOLD -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }

    companion object {
        /**
         * Compose FontFamily 静态单例，避免多次分配
         */
        private val jetbrainsMonoFamily by lazy { FontFamily(Font(R.font.jetbrains_mono_regular)) }
        private val mapleMonoFamily by lazy { FontFamily(Font(R.font.maple_mono_regular)) }

        /**
         * 原生 Typeface 线程安全静态缓存池，杜绝 120Hz 高刷界面滑动与重组时反复 I/O 读取字体
         */
        private val typefaceCache = ConcurrentHashMap<Int, Typeface>()

        private fun getCachedTypeface(context: Context, @FontRes fontResId: Int): Typeface {
            return typefaceCache.getOrPut(fontResId) {
                ResourcesCompat.getFont(context.applicationContext, fontResId) ?: Typeface.MONOSPACE
            }
        }

        fun fromId(id: String?): CodeFontType {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SYSTEM_MONOSPACE
        }
    }
}
