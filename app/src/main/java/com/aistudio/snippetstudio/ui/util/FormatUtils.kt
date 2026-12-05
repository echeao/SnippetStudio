package com.aistudio.snippetstudio.ui.util

import java.util.Locale

/**
 * 人性化文件与代码规格格式化工具函数
 *
 * 遵循现代开发者工程感知习惯，自动对字节大小进行人性化阶梯换算：
 * - 小于 1024 字节：直接展示原始字节（如 "512 B"）
 * - 小于 1 MB：换算为千字节并保留一位小数（如 "12.2 KB"、"40.9 KB"）
 * - 大于等于 1 MB：换算为兆字节并保留一位小数（如 "2.4 MB"）
 */
fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 0L -> "0 B"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> {
            val kb = bytes / 1024.0
            String.format(Locale.US, "%.1f KB", kb)
        }
        else -> {
            val mb = bytes / (1024.0 * 1024.0)
            String.format(Locale.US, "%.1f MB", mb)
        }
    }
}

/**
 * 整型重载便利方法
 */
fun formatFileSize(bytes: Int): String = formatFileSize(bytes.toLong())
