package com.yiju.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
 * 顶部常驻的醒目现场录音实况横幅（带呼吸灯动画、暂停/继续与一键保存该段录音）
 */
@Composable
fun FloatingRecordingBanner(
    recordingState: RecordingUiState,
    onTogglePause: () -> Unit,
    onStopAndSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!recordingState.isRecording) return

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
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        color = Color(0xFFB91C1C),
        contentColor = Color.White,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .alpha(if (recordingState.isPaused) 0.5f else dotAlpha)
                    .background(Color(0xFFFCA5A5), CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (recordingState.isPaused) {
                        "⏸ 录音已暂停 · ${ImageStorageHelper.formatDuration(recordingState.elapsedMs)}"
                    } else {
                        "🔴 现场录音留证中 · ${ImageStorageHelper.formatDuration(recordingState.elapsedMs)}"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${recordingState.zoneLabel} · 拍照或锁屏均不断录",
                    fontSize = 11.sp,
                    color = Color(0xFFFECACA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            FilledTonalButton(
                onClick = onTogglePause,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color.White.copy(alpha = 0.18f),
                    contentColor = Color.White
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = if (recordingState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(if (recordingState.isPaused) "继续" else "暂停", fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Button(
                onClick = onStopAndSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFFB91C1C)
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text("存一段", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

/**
 * 醒目录音快捷开关胶囊（嵌在每个提问区域右上角，大拇指一按即录）
 */
@Composable
fun ProminentRecordSwitchButton(
    isRecording: Boolean,
    zoneLabel: String,
    onStartRecord: (String) -> Unit,
    onStopAndSave: () -> Unit
) {
    if (isRecording) {
        Button(
            onClick = onStopAndSave,
            colors = ButtonDefaults.buttonColors(
                containerColor = DangerRed,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(50),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("录音中·点此存档", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    } else {
        Button(
            onClick = { onStartRecord(zoneLabel) },
            colors = ButtonDefaults.buttonColors(
                containerColor = DangerRedSoft,
                contentColor = DangerRed
            ),
            shape = RoundedCornerShape(50),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("点此录音留证", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * 本套房源看房录音存档区（支持可拖拽进度条复盘回放、改备注标题、导出原文件防扯皮、删除）
 */
@Composable
fun AudioArchiveSection(
    audios: List<HouseAudio>,
    playbackState: AudioPlaybackState,
    isRecording: Boolean,
    onStartNewRecord: () -> Unit,
    onStopRecording: () -> Unit,
    onTogglePlay: (HouseAudio) -> Unit,
    onSeekFraction: (HouseAudio, Float) -> Unit,
    onRenameAudio: (HouseAudio, String) -> Unit,
    onShareAudio: (HouseAudio) -> Unit,
    onDeleteAudio: ((HouseAudio) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var editingAudio by remember { mutableStateOf<HouseAudio?>(null) }
    var editingTitle by remember { mutableStateOf("") }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint = DangerRed,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "现场看房录音存档 (${audios.size}段)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "口头承诺包修家电、免费转租、退押金留证防扯皮",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ProminentRecordSwitchButton(
                    isRecording = isRecording,
                    zoneLabel = "综合沟通",
                    onStartRecord = { onStartNewRecord() },
                    onStopAndSave = onStopRecording
                )
            }

            if (audios.isEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "暂无录音存档。开口问房东水电、维修、转租前，随手点右上角「点此录音留证」即可录下原话。",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isThisActive) YiJuPrimary.copy(alpha = 0.4f) else Color(0xFFE2E8F0)
                            )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        onClick = { onTogglePlay(audio) },
                                        shape = CircleShape,
                                        color = YiJuPrimary,
                                        contentColor = Color.White,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isThisPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = "播放或暂停"
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = audio.title,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$dateText · ${audio.zoneLabel} · 时长 ${ImageStorageHelper.formatDuration(totalDur)}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            editingAudio = audio
                                            editingTitle = audio.title
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "改备注名",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onShareAudio(audio) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Share,
                                            contentDescription = "导出原声文件",
                                            tint = YiJuPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (onDeleteAudio != null) {
                                        IconButton(
                                            onClick = { onDeleteAudio(audio) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "删除录音",
                                                tint = DangerRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                // 可拖拽复听进度条
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ImageStorageHelper.formatDuration(currentPos),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Slider(
                                        value = progress,
                                        onValueChange = { frac ->
                                            if (!isThisActive) {
                                                onTogglePlay(audio)
                                            }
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
                                    Text(
                                        text = ImageStorageHelper.formatDuration(totalDur),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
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
            title = { Text("修改录音备注标题") },
            text = {
                OutlinedTextField(
                    value = editingTitle,
                    onValueChange = { editingTitle = it },
                    label = { Text("例如：承诺空调坏了包修+免费转租") },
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
                }) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingAudio = null }) {
                    Text("取消")
                }
            }
        )
    }
}
