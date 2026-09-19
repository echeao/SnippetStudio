package com.example.ui.components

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
import com.example.data.model.SnippetEntity
import com.example.data.model.SnippetSnapshotEntity
import com.example.ui.components.icon.AppIcons
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandEmerald
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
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
    val haptics = rememberAppHaptics()
    var selectedIndex by remember { mutableIntStateOf(0) }
    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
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
                // 1. 顶部标题
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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

                    TextButton(onClick = onDismiss) {
                        Text("关闭", fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2. 快照选择器（最多 2 条）
                if (snapshots.isEmpty()) {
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        snapshots.forEachIndexed { index, snap ->
                            val isSelected = (index == selectedIndex)
                            val timeStr = dateFormat.format(Date(snap.savedAt))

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
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) BrandBlue else Color.Gray)
                                        )
                                    }
                                    Text(
                                        text = timeStr,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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

                    // 3. Diff 视窗：将选中的快照作为 Old，当前最新代码作为 New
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

                    // 4. 底部还原操作栏
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "还原后将自动覆盖当前代码并创建新快照",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = {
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
