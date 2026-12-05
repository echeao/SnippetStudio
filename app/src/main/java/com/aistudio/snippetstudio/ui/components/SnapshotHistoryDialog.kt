package com.aistudio.snippetstudio.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.data.model.SnippetSnapshotEntity
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 本地版本快照时光机对话框 (SnapshotHistoryDialog)
 *
 * 【架构设计与现代 Android 教学定位】
 * 作为移动端轻量级本地版本控制中枢，本组件为关键代码资产提供了安全的“后悔药”机制：
 * 1. **LRU 滚动历史快照队列**：
 *    - 每次覆盖保存或云端同步接管前，自动为当前状态创建快照 [SnippetSnapshotEntity]；
 *    - 底层 DAO 严格维持最近版本滚动淘汰（如保留最近 2~5 个关键节点），防止 SQLite 存储无序膨胀；
 * 2. **直观的红绿代码版本 Diff**：
 *    - 自动计算选中的历史快照与当前编辑代码之间的增删差异；
 *    - 采用翠绿与洋红背景做视觉高亮标注；
 * 3. **原子一键还原 (Atomic Rollback)**：
 *    - 用户选定历史快照并点击还原后，通过 Room 数据库事务原子回滚，
 *      同时安全更新本地物理文件与内存 UI 状态。
 *
 * @param snippet 当前处于检视状态的代码实体
 * @param snapshots 属于该代码实体的历史快照有序列表（按创建时间倒序排列）
 * @param onDismiss 对话框关闭回调
 * @param onRestoreSnapshot 确认将代码回滚至指定快照回调
 */
@Composable
fun SnapshotHistoryDialog(
    snippet: SnippetEntity,
    snapshots: List<SnippetSnapshotEntity>,
    onDismiss: () -> Unit,
    onRestoreSnapshot: (SnippetSnapshotEntity) -> Unit
) {
    // 注入触觉反馈调度器：支持快照切换的 tick 刻度反馈与还原确认的 confirm 反馈
    val haptics = rememberAppHaptics()
    // 跟踪用户当前选中的快照索引，默认选中第 0 项（最新快照）
    var selectedIndex by remember { mutableIntStateOf(0) }
    // 缓存日期格式化器：避免在每次重组时重复分配 SimpleDateFormat 实例
    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()) }

    // 步骤一：创建无系统默认宽度约束的全屏/半模态 Dialog 容器
    Dialog(
        onDismissRequest = onDismiss,
        // 配置自定义弹窗属性：禁用平台默认宽度 (usePlatformDefaultWidth=false)，
        // 允许子布局通过 fillMaxWidth 自适应计算，提升窄边框设备上的视窗利用率
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        // 步骤二：弹窗内容主卡片，96% 屏幕宽 + 86% 屏幕高，兼顾悬浮层次与大视野
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.86f)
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
                // 步骤三：顶部标题与关闭栏
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // 标题装饰图标徽章：蓝色时光机历史图标
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(BrandBlue.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.State.History,
                                contentDescription = "历史快照",
                                tint = BrandBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // 标题主副文本说明
                        Column {
                            Text(
                                text = "本地历史快照 (最近 2 次)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "防误触时光机：支持 Diff 差异比对与一键还原",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 快速关闭按钮
                    TextButton(onClick = onDismiss) {
                        Text("关闭", fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 步骤四：快照列表视图 —— 空状态判断
                if (snapshots.isEmpty()) {
                    // 当不存在历史快照时，展示友好空状态提示说明
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "暂无历史快照备份\n编辑并退出后将自动生成快照",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    // 步骤五：快照卡片水平选择器（并行展示至多两条快照便于点击快速对比）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        snapshots.forEachIndexed { index, snap ->
                            // 计算当前卡片是否处于激活选中状态
                            val isSelected = (index == selectedIndex)
                            val timeStr = dateFormat.format(Date(snap.savedAt))

                            // 独立快照选项卡片
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) BrandBlue.copy(alpha = 0.15f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.5.dp,
                                        color = if (isSelected) BrandBlue else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        // 触发轻微 tick 刻度反馈，强化物理卡片选中真实感
                                        haptics.tick()
                                        selectedIndex = index
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (index == 0) "最新备份" else "前一次备份",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) BrandBlue else MaterialTheme.colorScheme.onSurface
                                        )
                                        // 选中状态指示圆点
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) BrandBlue else Color.Gray)
                                        )
                                    }
                                    // 快照生成时间戳展示
                                    Text(
                                        text = timeStr,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    // 快照生成触发原因标签（例如：编辑保存前备份、云端拉取前备份）
                                    Text(
                                        text = snap.reason,
                                        fontSize = 10.sp,
                                        color = if (isSelected) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 步骤六：Git 级行间 Diff 差异视窗（将选中的快照作为旧版本 Old，当前实时代码作为新版本 New）
                    val currentSelectedSnapshot = snapshots.getOrNull(selectedIndex) ?: snapshots[0]
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        GitDiffViewer(
                            oldText = currentSelectedSnapshot.content,
                            newText = snippet.content,
                            oldLabel = "快照备份 (-)",
                            newLabel = "当前代码 (+)"
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 步骤七：底部还原与撤销操作栏
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 风险告知说明文本
                        Text(
                            text = "还原后将自动覆盖当前代码并创建新快照",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // 确认还原核心按钮：使用安全翡翠绿 (BrandEmerald) 与弹性下压微动效
                        Button(
                            onClick = {
                                // 触发确认操作触感，并将选中的快照实体向上透传执行数据库还原
                                haptics.confirm()
                                onRestoreSnapshot(currentSelectedSnapshot)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandEmerald),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .bouncyPress()
                        ) {
                            Text("还原到此版本", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
