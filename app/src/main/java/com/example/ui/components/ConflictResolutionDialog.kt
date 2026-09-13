package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.SnippetEntity
import com.example.ui.components.icon.AppIcons
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandRose
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics

/**
 * 冲突裁决弹窗 (ConflictResolutionDialog)
 * 专为小屏打造，支持像 Git diff 一样清晰展示两端变动，并提供小屏直观的三选一裁决：
 * 1. 【保留本地修改】：用手机本地内容强推覆盖远端；
 * 2. 【采用远端版本】：自动为本地存快照，并以远端内容刷新本地；
 * 3. 【两者兼留】：本地不改动，同时以远端内容新建副本，互不覆盖。
 */
@Composable
fun ConflictResolutionDialog(
    snippet: SnippetEntity,
    onDismiss: () -> Unit,
    onKeepLocal: () -> Unit,
    onUseRemote: () -> Unit,
    onKeepBoth: () -> Unit
) {
    val haptics = rememberAppHaptics()
    var selectedTab by remember { mutableIntStateOf(0) }
    val remoteContent = remember(snippet) { snippet.conflictContent ?: "// 云端最新内容为空" }
    val localContent = remember(snippet) { snippet.content }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(24.dp))
                .border(0.8.dp, Color(0x22FFFFFF), RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                // 1. 顶部标题栏与警示标识
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandAmber.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.State.Warning,
                            contentDescription = "冲突警示",
                            tint = BrandAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "检测到版本冲突",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "远端与手机端同时发生修改，已安全拦截自动覆盖",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2. 标签切换栏：Git Diff 对比 | 手机本地 | 云端最新
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    contentColor = BrandBlue,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = BrandBlue,
                            height = 3.dp
                        )
                    },
                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = {
                            haptics.tick()
                            selectedTab = 0
                        },
                        text = {
                            Text(
                                "Git Diff 对比",
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = {
                            haptics.tick()
                            selectedTab = 1
                        },
                        text = {
                            Text(
                                "手机本地",
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = {
                            haptics.tick()
                            selectedTab = 2
                        },
                        text = {
                            Text(
                                "云端最新",
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3. 内容对比视窗
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (selectedTab) {
                        0 -> {
                            GitDiffViewer(
                                oldText = remoteContent,
                                newText = localContent,
                                oldLabel = "云端修改 (-)",
                                newLabel = "本地修改 (+)"
                            )
                        }
                        1 -> {
                            RawCodeBox(content = localContent, label = "手机端本地内容")
                        }
                        2 -> {
                            RawCodeBox(content = remoteContent, label = "GitHub 云端最新内容")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4. 三选一裁决操作区
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 🅰️ 保留本地 (坚实卡扣轻震 confirm)
                        FilledTonalButton(
                            onClick = {
                                haptics.confirm()
                                onKeepLocal()
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = BrandEmerald.copy(alpha = 0.16f),
                                contentColor = BrandEmerald
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .bouncyPress()
                        ) {
                            Text("保留本地修改", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }

                        // 🅱️ 采用远端 (深沉阻尼 heavy 警示将替换本地)
                        Button(
                            onClick = {
                                haptics.heavy()
                                onUseRemote()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandBlue
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .bouncyPress()
                        ) {
                            Text("采用远端版本", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 🅲 两者兼留 (轻快双段上升触感 quickRise 提示创建副本)
                        OutlinedButton(
                            onClick = {
                                haptics.quickRise()
                                onKeepBoth()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .bouncyPress()
                        ) {
                            Text("两者兼留 (另存副本)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // 取消/稍后处理
                        TextButton(
                            onClick = {
                                haptics.tick()
                                onDismiss()
                            },
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Text("稍后处理", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/**
 * 原始单版本代码全景框
 */
@Composable
private fun RawCodeBox(content: String, label: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0F141C))
            .padding(12.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color(0xFF94A3B8),
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = content,
                color = Color(0xFFE2E8F0),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 18.sp
            )
        }
    }
}
