package com.yiju.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Check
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
 * v2.0 极简版：全页仅此 1 张、每次只展示 1 个简短问题的提示卡
 * 按小白踩坑权重高 -> 低依次呈现，点「换一题」切下一条；看下一套房时自动重新从第 1 题开始。
 */
@Composable
fun SingleQuestionPromptCard(
    allSortedQuestions: List<PitfallQuestion>,
    dismissedIdsForCurrentHouse: Set<String>,
    questionMarks: Map<String, QuestionMarkState>,
    onNextQuestion: (String) -> Unit,
    onResetQuestions: () -> Unit,
    onMarkQuestionState: (String, QuestionMarkState) -> Unit,
    onAddCustomQuestion: (String) -> Unit,
    onDeleteCustomQuestion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var customText by remember { mutableStateOf("") }

    val availableList = remember(allSortedQuestions, dismissedIdsForCurrentHouse) {
        allSortedQuestions.filterNot { it.id in dismissedIdsForCurrentHouse }
    }
    val currentQuestion = availableList.firstOrNull()
    val currentIndex = allSortedQuestions.size - availableList.size + 1

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color(0xFFFFFBEB),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFFFDE68A))
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
            if (currentQuestion == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "💡 ${allSortedQuestions.size} 个必问问题已过完",
                        fontSize = 13.5.sp,
                        color = Color(0xFF92400E),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onResetQuestions) {
                        Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("从头重看")
                    }
                }
            } else {
                val mark = questionMarks[currentQuestion.id] ?: QuestionMarkState.UNASKED

                // 第一行：极简进度标签 + 新增自定问题小按钮
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = WarningAmberSoft,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${currentQuestion.badge} ($currentIndex/${allSortedQuestions.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = WarningAmber,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (currentQuestion.isCustom) {
                        IconButton(
                            onClick = { onDeleteCustomQuestion(currentQuestion.id) },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "删除",
                                tint = DangerRed,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    TextButton(
                        onClick = { showAddDialog = true },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text("自定", fontSize = 11.5.sp)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 第二行：单一句精炼大字问题（一眼看清）
                Text(
                    text = currentQuestion.question,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 第三行：干净操作栏（没坑 / 有坑 / 换一题）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isOk = mark == QuestionMarkState.OK
                    OutlinedButton(
                        onClick = {
                            onMarkQuestionState(
                                currentQuestion.id,
                                if (isOk) QuestionMarkState.UNASKED else QuestionMarkState.OK
                            )
                            if (!isOk) onNextQuestion(currentQuestion.id)
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isOk) SuccessGreen else Color(0xFFCBD5E1)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isOk) SuccessGreenSoft else Color.White,
                            contentColor = if (isOk) SuccessGreen else MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("已问没坑", fontSize = 12.sp)
                    }

                    val isPit = mark == QuestionMarkState.PITFALL
                    OutlinedButton(
                        onClick = {
                            onMarkQuestionState(
                                currentQuestion.id,
                                if (isPit) QuestionMarkState.UNASKED else QuestionMarkState.PITFALL
                            )
                            if (!isPit) onNextQuestion(currentQuestion.id)
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isPit) DangerRed else Color(0xFFCBD5E1)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isPit) DangerRedSoft else Color.White,
                            contentColor = if (isPit) DangerRed else MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("记有坑", fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = { onNextQuestion(currentQuestion.id) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD97706),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("换一题", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("添加自定义必问") },
            text = {
                OutlinedTextField(
                    value = customText,
                    onValueChange = { customText = it },
                    placeholder = { Text("例如：能养猫吗？") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (customText.isNotBlank()) {
                        onAddCustomQuestion(customText.trim())
                        customText = ""
                        showAddDialog = false
                    }
                }) { Text("添加") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("取消") }
            }
        )
    }
}

@Suppress("unused")
private val keepZoneRef = QuestionZone.COST
