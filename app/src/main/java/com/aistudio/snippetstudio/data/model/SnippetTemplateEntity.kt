package com.aistudio.snippetstudio.data.model

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 快捷代码模板实体类
 * 
 * 用于存储用户自定义与系统内置的快捷代码模板，支持在首页快速调用生成代码片段。
 * 
 * @property id 模板主键自增 ID
 * @property title 模板显示标题（例如 "Kotlin 协程", "React Hook"）
 * @property description 模板简要描述（例如 "Android 异步并发样板"）
 * @property languageName 对应编程语言名称（对应 CodeLanguage.displayName）
 * @property templateContent 预置的代码/文本样板内容
 * @property iconKey 图标标识键（例如 "code", "terminal", "article", "prompt", "web", "database"）
 * @property colorHex 徽章与弥散柔光场的十六进制颜色值（例如 "#8B5CF6"）
 * @property isPreset 是否为系统初始内置模板（内置模板支持重置还原）
 * @property sortOrder 排序权重，数值越小越靠前
 * @property createdAt 模板创建时间戳
 */
@Immutable
@Entity(tableName = "snippet_templates")
data class SnippetTemplateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "description")
    val description: String,

    @ColumnInfo(name = "language_name")
    val languageName: String,

    @ColumnInfo(name = "template_content")
    val templateContent: String,

    @ColumnInfo(name = "icon_key")
    val iconKey: String = "code",

    @ColumnInfo(name = "color_hex")
    val colorHex: String = "#8B5CF6",

    @ColumnInfo(name = "is_preset")
    val isPreset: Boolean = false,

    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
