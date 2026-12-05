package com.aistudio.snippetstudio.ui.components.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aistudio.snippetstudio.ui.components.GitDiffViewer
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics

/**
 * =========================================================================================
 * 架构分层：UI 组件层 (UI Presentation Component)
 * 模块定位：AI 代码优化建议行级差异审阅弹窗 (AI Diff Review Dialog)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 悬浮微晶浮岛架构 (Floating Detached Island)：
 *    - 严格遵循 Xiaomi 17 屏幕几何规范，弹窗四角采用 `RoundedCornerShape(28.dp)` 闭合大圆角；
 *    - 左右外边距保持 `16dp`，杜绝边缘误触并完全避开屏幕左右下角强裁切危险区。
 * 2. 代码审查直观化与防覆盖保护：
 *    - 复用项目内部轻量级高效行级差异视窗 [GitDiffViewer]；
 *    - 用户可直观比对当前编辑器中的原始代码与 AI 重构优化后的代码增删情况（翠绿新增 / 洋红删除）；
 *    - 只有当用户主动点击「采纳此建议」时才正式覆盖，彻底消除自动化生成的破坏性风险。
 * =========================================================================================
 *
 * @param originalCode 编辑器当前原始代码文本
 * @param aiOptimizedCode AI 重构优化后生成的目标代码文本
 * @param onDismiss 关闭弹窗回调（放弃修改）
 * @param onApplyAccept 确认采纳 AI 变更回调
 */
@Composable
fun AiDiffReviewDialog(
    originalCode: String,
    aiOptimizedCode: String,
    onDismiss: () -> Unit,
    onApplyAccept: (acceptedCode: String) -> Unit
) {
    val haptics = rememberAppHaptics()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val dialogBg = if (isDark) Color(0xFF0C111C) else Color(0xFFFFFFFF)
    val specularBorderBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.08f),
                    Color(0x15FFFFFF),
                    Color(0x05000000)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White,
                    Color(0xFFE2E8F0),
                    Color(0xFFCBD5E1)
                )
            )
        }
    }

    Dialog(
        onDismissRequest = {
            haptics.tick()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(horizontal = 16.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .heightIn(min = 360.dp, max = 640.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(
                        width = 1.dp,
                        brush = specularBorderBrush,
                        shape = RoundedCornerShape(28.dp)
                    ),
                color = dialogBg,
                shadowElevation = 24.dp,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // 1. 顶部标题栏与差异状态总结
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(BrandBlue.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AppIcons.Cloud.Sync.outlined,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column {
                                Text(
                                    text = "AI 修改建议差异审查",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "审阅比对变更行，确认无误后采纳",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                haptics.tick()
                                onDismiss()
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.Close,
                                contentDescription = "关闭",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 2. 差异比对画布核心区（复用 GitDiffViewer）
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    ) {
                        GitDiffViewer(
                            oldText = originalCode,
                            newText = aiOptimizedCode,
                            oldLabel = "当前原始代码",
                            newLabel = "AI 优化建议",
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3. 底部决策操作栏（紧凑微晶质感，防折行排版）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptics.tick()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(38.dp)
                                .bouncyPress(scaleDown = 0.94f)
                        ) {
                            Text("放弃变更", fontSize = 13.sp, maxLines = 1, softWrap = false)
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        FilledTonalButton(
                            onClick = {
                                haptics.confirm()
                                onApplyAccept(aiOptimizedCode)
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = BrandBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .height(38.dp)
                                .bouncyPress(scaleDown = 0.94f)
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.Check,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("采纳此建议", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}
