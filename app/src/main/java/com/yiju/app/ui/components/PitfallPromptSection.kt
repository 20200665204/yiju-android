package com.yiju.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yiju.app.data.PitfallQuestion
import com.yiju.app.data.QuestionMarkState
import com.yiju.app.data.QuestionZone
import com.yiju.app.ui.theme.DangerRed
import com.yiju.app.ui.theme.DangerRedSoft
import com.yiju.app.ui.theme.SuccessGreen
import com.yiju.app.ui.theme.SuccessGreenSoft
import com.yiju.app.ui.theme.WarningAmber
import com.yiju.app.ui.theme.WarningAmberSoft

/**
 * 嵌入在每个对应看房位置的「防坑权重动态提示卡」
 * 特性：
 * 1. 按小白踩坑权重从高到低排，默认仅展示当前未刷掉的 Top 2~3 条，界面清爽不压迫。
 * 2. 右上角直接配备醒目的「点此录音留证」大开关。
 * 3. 对不感兴趣的问题点「换一条」即刻刷走并自动递补下一条；看下一套房时自动重新从 Top 1 开始。
 * 4. 支持一键标记「没坑 / 有坑」记入本套房档案，以及新增个人专属必问问题。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PitfallPromptSection(
    zone: QuestionZone,
    allSortedQuestions: List<PitfallQuestion>,
    dismissedIdsForCurrentHouse: Set<String>,
    questionMarks: Map<String, QuestionMarkState>,
    isRecording: Boolean,
    pinnedMandatoryBanner: String? = null,
    onDismissQuestionForSession: (String) -> Unit,
    onResetDismissedForZone: (QuestionZone) -> Unit,
    onMarkQuestionState: (String, QuestionMarkState) -> Unit,
    onStartRecording: (String) -> Unit,
    onStopRecording: () -> Unit,
    onAddCustomQuestion: (QuestionZone, String, String) -> Unit,
    onDeleteCustomQuestion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var customQText by remember { mutableStateOf("") }
    var customTipText by remember { mutableStateOf("") }

    val availablePool = remember(allSortedQuestions, dismissedIdsForCurrentHouse) {
        allSortedQuestions.filterNot { it.id in dismissedIdsForCurrentHouse }
    }
    val visibleCards = remember(availablePool, zone.defaultVisibleCount) {
        availablePool.take(zone.defaultVisibleCount)
    }
    val hiddenRemainingCount = (availablePool.size - visibleCards.size).coerceAtLeast(0)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color(0xFFFFFBEB),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFFFDE68A))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // 顶部栏：区域防坑标题 + 醒目录音开关
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "💬 ${zone.title}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFF92400E)
                    )
                    Text(
                        text = "按小白易踩坑权重高→低排 · 不关心可点「换一条」",
                        fontSize = 11.sp,
                        color = Color(0xFFB45309)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                ProminentRecordSwitchButton(
                    isRecording = isRecording,
                    zoneLabel = zone.title,
                    onStartRecord = onStartRecording,
                    onStopAndSave = onStopRecording
                )
            }

            // 若有焊死首行必问（如水电区必问口播），高亮呈现
            if (!pinnedMandatoryBanner.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = DangerRedSoft,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = pinnedMandatoryBanner,
                        color = Color(0xFF991B1B),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (visibleCards.isEmpty()) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "本区 ${allSortedQuestions.size} 条提示已全部看过（看下一套房会自动恢复）",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onResetDismissedForZone(zone) }) {
                            Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("重看本区", fontSize = 12.sp)
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visibleCards.forEach { item ->
                        val mark = questionMarks[item.id] ?: QuestionMarkState.UNASKED
                        SinglePromptCard(
                            item = item,
                            mark = mark,
                            canSwapMore = availablePool.size > 1,
                            onMarkChange = { newState -> onMarkQuestionState(item.id, newState) },
                            onSwapNext = { onDismissQuestionForSession(item.id) },
                            onDeleteCustom = if (item.isCustom) {
                                { onDeleteCustomQuestion(item.id) }
                            } else null
                        )
                    }
                }
            }

            // 底部轻量操作栏：剩余递补题数提示 / 重置本区 / 新增专属问题
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (hiddenRemainingCount > 0) {
                            "题池还有 $hiddenRemainingCount 条递补问题"
                        } else if (dismissedIdsForCurrentHouse.isNotEmpty()) {
                            "已到底部题库"
                        } else {
                            "共 ${allSortedQuestions.size} 条防坑提示"
                        },
                        fontSize = 11.sp,
                        color = Color(0xFF92400E),
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                    if (dismissedIdsForCurrentHouse.any { id -> allSortedQuestions.any { it.id == id } }) {
                        TextButton(
                            onClick = { onResetDismissedForZone(zone) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("恢复已刷掉", fontSize = 11.sp)
                        }
                    }
                }

                TextButton(
                    onClick = { showAddDialog = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("加我想问的", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("添加「${zone.title}」专属问题") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "添加后将排在最高权重位置，后续看每一套房都会在此区域提醒你。",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = customQText,
                        onValueChange = { customQText = it },
                        label = { Text("你要问房东的话（必填）") },
                        placeholder = { Text("例如：能养一只已绝育的猫吗？") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customTipText,
                        onValueChange = { customTipText = it },
                        label = { Text("防坑备注提示（选填）") },
                        placeholder = { Text("例如：要求写进合同补充条款") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customQText.isNotBlank()) {
                            onAddCustomQuestion(zone, customQText, customTipText)
                            customQText = ""
                            customTipText = ""
                            showAddDialog = false
                        }
                    }
                ) {
                    Text("添加")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun onStopRecordAndSaveCompat(action: () -> Unit): () -> Unit = action

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SinglePromptCard(
    item: PitfallQuestion,
    mark: QuestionMarkState,
    canSwapMore: Boolean,
    onMarkChange: (QuestionMarkState) -> Unit,
    onSwapNext: () -> Unit,
    onDeleteCustom: (() -> Unit)?
) {
    val borderColor = when (mark) {
        QuestionMarkState.OK -> SuccessGreen.copy(alpha = 0.5f)
        QuestionMarkState.PITFALL -> DangerRed.copy(alpha = 0.6f)
        QuestionMarkState.UNASKED -> Color(0xFFE2E8F0)
    }
    val cardBg = when (mark) {
        QuestionMarkState.OK -> Color(0xFFF0FDF4)
        QuestionMarkState.PITFALL -> Color(0xFFFEF2F2)
        QuestionMarkState.UNASKED -> Color.White
    }

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = WarningAmberSoft,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = item.badge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarningAmber,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (onDeleteCustom != null) {
                    IconButton(
                        onClick = onDeleteCustom,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "删除自定义问题",
                            tint = DangerRed,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = item.question,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = item.subTip,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))
            // 适配窄屏手机：使用 FlowRow 避免三个按钮在窄屏大字体下挤压变形
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val isOk = mark == QuestionMarkState.OK
                OutlinedButton(
                    onClick = {
                        onMarkChange(if (isOk) QuestionMarkState.UNASKED else QuestionMarkState.OK)
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isOk) SuccessGreen else Color(0xFFCBD5E1)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isOk) SuccessGreenSoft else Color.Transparent,
                        contentColor = if (isOk) SuccessGreen else MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isOk) "已问·没坑" else "没坑", fontSize = 12.sp)
                }

                val isPitfall = mark == QuestionMarkState.PITFALL
                OutlinedButton(
                    onClick = {
                        onMarkChange(if (isPitfall) QuestionMarkState.UNASKED else QuestionMarkState.PITFALL)
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isPitfall) DangerRed else Color(0xFFCBD5E1)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isPitfall) DangerRedSoft else Color.Transparent,
                        contentColor = if (isPitfall) DangerRed else MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isPitfall) "已记·有坑!" else "有坑", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onSwapNext,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFFFFFBEB),
                        contentColor = Color(0xFFB45309)
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (canSwapMore) "不关心·换一条" else "跳过本条", fontSize = 12.sp)
                }
            }
        }
    }
}
