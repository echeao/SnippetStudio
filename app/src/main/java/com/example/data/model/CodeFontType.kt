package com.example.data.model

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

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
     * 严格遵守依赖克制原则，纯使用系统 Native Typeface 引擎，零 APK 体积膨胀
     */
    fun toAndroidTypeface(context: Context): Typeface {
        return when (this) {
            SYSTEM_MONOSPACE -> Typeface.MONOSPACE
            SYSTEM_SANS_SERIF -> Typeface.SANS_SERIF
            SYSTEM_SERIF -> Typeface.SERIF
            MONOSPACE_BOLD -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }

    companion object {
        fun fromId(id: String?): CodeFontType {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SYSTEM_MONOSPACE
        }
    }
}
