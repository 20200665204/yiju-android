package com.yiju.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yiju.app.data.HouseAudio
import com.yiju.app.service.RecordingUiState
import com.yiju.app.ui.theme.DangerRed
import com.yiju.app.ui.theme.DangerRedSoft
import com.yiju.app.ui.theme.YiJuPrimary
import com.yiju.app.util.AudioPlaybackState
import com.yiju.app.util.ImageStorageHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * v2.0 极简版：全局唯一的「全程看房录音栏」（位于新建看房页最顶部）
 * 进门前点一次开始，全程后台保活跟录；看完房在最后点暂停或结束（或直接保存房源自动归档）。
 */
@Composable
fun SessionRecordingTopBar(
    recordingState: RecordingUiState,
    savedAudioCount: Int,
    onStartRecording: () -> Unit,
    onTogglePause: () -> Unit,
    onFinishRecording: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (recordingState.isRecording) {
        val infiniteTransition = rememberInfiniteTransition(label = "rec_pulse")
        val dotAlpha by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(650),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_alpha"
        )

        Surface(
            modifier = modifier.fillMaxWidth(),
            color = Color(0xFFB91C1C),
            contentColor = Color.White,
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .alpha(if (recordingState.isPaused) 0.45f else dotAlpha)
                        .background(Color(0xFFFCA5A5), CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (recordingState.isPaused) {
                            "录音已暂停  ${ImageStorageHelper.formatDuration(recordingState.elapsedMs)}"
                        } else {
                            "全程录音中  ${ImageStorageHelper.formatDuration(recordingState.elapsedMs)}"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    )
                    Text(
                        text = "拍照或锁屏均不断录 · 保存房源自动存档",
                        fontSize = 11.sp,
                        color = Color(0xFFFECACA),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onTogglePause,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White.copy(alpha = 0.2f),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (recordingState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(if (recordingState.isPaused) "继续" else "暂停", fontSize = 12.5.sp)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = onFinishRecording,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFFB91C1C)
                    ),
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("结束", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            }
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = Color.White,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = null,
                    tint = DangerRed,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (savedAudioCount > 0) "全程看房录音（已存 ${savedAudioCount} 段）" else "全程看房录音",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    )
                    Text(
                        text = "进门前开启，全程录完结束存档",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onStartRecording,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerRedSoft,
                        contentColor = DangerRed
                    ),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (savedAudioCount > 0) "继续加录" else "开始录音", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

/**
 * 录音存档回放列表（用于详情页复盘与导出防扯皮）
 */
@Composable
fun AudioArchiveSection(
    audios: List<HouseAudio>,
    playbackState: AudioPlaybackState,
    onTogglePlay: (HouseAudio) -> Unit,
    onSeekFraction: (HouseAudio, Float) -> Unit,
    onRenameAudio: (HouseAudio, String) -> Unit,
    onShareAudio: (HouseAudio) -> Unit,
    onDeleteAudio: ((HouseAudio) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (audios.isEmpty()) return

    var editingAudio by remember { mutableStateOf<HouseAudio?>(null) }
    var editingTitle by remember { mutableStateOf("") }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = DangerRed, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "看房录音存档 (${audios.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                audios.forEach { audio ->
                    val isThisActive = playbackState.playingPath == audio.filePath
                    val isThisPlaying = isThisActive && playbackState.isPlaying
                    val totalDur = if (isThisActive && playbackState.durationMs > 0) {
                        playbackState.durationMs
                    } else {
                        audio.durationMs.coerceAtLeast(1000L)
                    }
                    val currentPos = if (isThisActive) playbackState.currentPositionMs else 0L
                    val progress = (currentPos.toFloat() / totalDur.toFloat()).coerceIn(0f, 1f)
                    val dateText = remember(audio.createdAt) {
                        SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(audio.createdAt))
                    }

                    Surface(
                        color = if (isThisActive) Color(0xFFF0FDFA) else Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    onClick = { onTogglePlay(audio) },
                                    shape = CircleShape,
                                    color = YiJuPrimary,
                                    contentColor = Color.White,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isThisPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = "播放暂停",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = audio.title,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$dateText · ${ImageStorageHelper.formatDuration(totalDur)}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingAudio = audio
                                        editingTitle = audio.title
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "改名", modifier = Modifier.size(17.dp))
                                }
                                IconButton(
                                    onClick = { onShareAudio(audio) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "导出", tint = YiJuPrimary, modifier = Modifier.size(17.dp))
                                }
                                if (onDeleteAudio != null) {
                                    IconButton(
                                        onClick = { onDeleteAudio(audio) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "删除", tint = DangerRed, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ImageStorageHelper.formatDuration(currentPos), fontSize = 10.5.sp)
                                Slider(
                                    value = progress,
                                    onValueChange = { frac ->
                                        if (!isThisActive) onTogglePlay(audio)
                                        onSeekFraction(audio, frac)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 6.dp),
                                    colors = SliderDefaults.colors(
                                        thumbColor = YiJuPrimary,
                                        activeTrackColor = YiJuPrimary
                                    )
                                )
                                Text(ImageStorageHelper.formatDuration(totalDur), fontSize = 10.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingAudio != null) {
        AlertDialog(
            onDismissRequest = { editingAudio = null },
            title = { Text("修改录音备注") },
            text = {
                OutlinedTextField(
                    value = editingTitle,
                    onValueChange = { editingTitle = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val target = editingAudio
                    if (target != null && editingTitle.isNotBlank()) {
                        onRenameAudio(target, editingTitle.trim())
                    }
                    editingAudio = null
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { editingAudio = null }) { Text("取消") }
            }
        )
    }
}
