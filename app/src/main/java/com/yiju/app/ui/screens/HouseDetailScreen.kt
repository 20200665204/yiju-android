package com.yiju.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.yiju.app.data.FinalRating
import com.yiju.app.data.FirstRating
import com.yiju.app.data.HousePhoto
import com.yiju.app.data.HouseRecord
import com.yiju.app.data.HouseRepository
import com.yiju.app.data.PhotoZone
import com.yiju.app.data.PitfallQuestionBank
import com.yiju.app.data.QuestionMarkState
import com.yiju.app.data.SecondRating
import com.yiju.app.data.UtilityWarningLevel
import com.yiju.app.service.AudioRecordManager
import com.yiju.app.ui.components.AudioArchiveSection
import com.yiju.app.ui.components.FloatingRecordingBanner
import com.yiju.app.ui.components.ThreeStageRatingPanel
import com.yiju.app.ui.components.ZoomablePhotoViewerDialog
import com.yiju.app.ui.theme.DangerRed
import com.yiju.app.ui.theme.DangerRedSoft
import com.yiju.app.ui.theme.SuccessGreen
import com.yiju.app.ui.theme.SuccessGreenSoft
import com.yiju.app.ui.theme.YiJuPrimary
import com.yiju.app.util.AudioPlayerController
import com.yiju.app.util.NavigationAndContactHelper
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HouseDetailScreen(
    houseId: Long,
    repository: HouseRepository,
    onEditClick: (Long) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val allHouses by repository.houses.collectAsState()
    val customQuestions by repository.customQuestions.collectAsState()
    val recordingState by AudioRecordManager.state.collectAsState()

    val house: HouseRecord? = remember(allHouses, houseId) {
        allHouses.firstOrNull { it.id == houseId }
    }

    val audioPlayer = remember { AudioPlayerController() }
    val playbackState by audioPlayer.state.collectAsState()
    DisposableEffect(Unit) {
        onDispose { audioPlayer.release() }
    }

    var previewPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // 详情页免跳转直接调整三阶评级与商议备注
    var localFirstRating by remember { mutableStateOf(FirstRating.BACKUP) }
    var localSecondRating by remember { mutableStateOf(SecondRating.PENDING) }
    var localDiscussNote by remember { mutableStateOf("") }
    var localFinalRating by remember { mutableStateOf(FinalRating.NONE) }
    var localBargainPriceText by remember { mutableStateOf("") }
    var localBargainTerms by remember { mutableStateOf("") }

    LaunchedEffect(house?.id, house?.updatedAt) {
        house?.let { h ->
            localFirstRating = h.firstRating
            localSecondRating = h.secondRating
            localDiscussNote = h.discussNote
            localFinalRating = h.finalRating
            localBargainPriceText = h.finalBargainPrice?.takeIf { it > 0 }?.toString().orEmpty()
            localBargainTerms = h.finalBargainTerms
        }
    }

    fun persistQuickRatingChanges(
        f1: FirstRating = localFirstRating,
        f2: SecondRating = localSecondRating,
        note: String = localDiscussNote,
        f3: FinalRating = localFinalRating,
        priceTxt: String = localBargainPriceText,
        terms: String = localBargainTerms
    ) {
        val currentHouse = house ?: return
        scope.launch {
            repository.updateRatingsQuickly(
                houseId = currentHouse.id,
                firstRating = f1,
                secondRating = f2,
                discussNote = note,
                finalRating = f3,
                finalBargainPrice = priceTxt.toIntOrNull(),
                finalBargainTerms = terms
            )
        }
    }

    // 详情页也支持补录复看/电话沟通录音并直接归档到本套房源
    val recordPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { res ->
        if (res[Manifest.permission.RECORD_AUDIO] == true) {
            AudioRecordManager.startRecording(context, "复看/电话沟通")
        } else {
            Toast.makeText(context, "需要麦克风权限才能开启录音", Toast.LENGTH_SHORT).show()
        }
    }

    fun startFollowUpRecording() {
        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (ok) {
            AudioRecordManager.startRecording(context, "复看/电话沟通")
        } else {
            val perms = buildList {
                add(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            recordPermLauncher.launch(perms)
        }
    }

    fun stopAndSaveFollowUpAudio() {
        val currentHouse = house ?: return
        val newAudio = AudioRecordManager.stopAndFinalize(context, currentHouse.audios.size) ?: return
        scope.launch {
            repository.saveHouse(currentHouse.copy(audios = currentHouse.audios + newAudio))
            Toast.makeText(context, "已归档录音：${newAudio.title}", Toast.LENGTH_SHORT).show()
        }
    }

    if (house == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("房源不存在或已被删除")
        }
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "房源详情与复盘商议",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { onEditClick(house.id) }) {
                        Icon(Icons.Default.Edit, contentDescription = "编辑房源", tint = YiJuPrimary)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "删除房源", tint = DangerRed)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            Surface(color = Color.White, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { NavigationAndContactHelper.openMapNavigation(context, house) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, tint = YiJuPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("导航去这里", fontWeight = FontWeight.Bold, color = YiJuPrimary, fontSize = 13.sp)
                    }

                    if (house.landlordWechat.isNotBlank() || house.landlordPhone.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                val wx = house.landlordWechat.ifBlank { house.landlordPhone }
                                NavigationAndContactHelper.copyToClipboard(context, "微信号/电话", wx)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.9f),
                            contentPadding = PaddingValues(vertical = 11.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("复制微信", fontSize = 13.sp)
                        }
                    }

                    Button(
                        onClick = { NavigationAndContactHelper.dialPhoneNumber(context, house.landlordPhone) },
                        colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("拨打房东", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            FloatingRecordingBanner(
                recordingState = recordingState,
                onTogglePause = { AudioRecordManager.togglePause() },
                onStopAndSave = { stopAndSaveFollowUpAudio() }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. 顶部地址与费用总账卡片
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = house.displayTitle,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (house.gpsAddress.isNotBlank() && house.gpsAddress != house.addressDetail) {
                            Text(
                                text = "📍 定位参考：${house.gpsAddress}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = if (house.effectiveMonthlyRent > 0) "¥${house.effectiveMonthlyRent}" else "租金待填",
                                color = DangerRed,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = " /月（${house.depositWay}）",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                            if (house.finalBargainPrice != null && house.finalBargainPrice > 0 && house.monthlyRent != house.finalBargainPrice) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "原报价¥${house.monthlyRent}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textDecoration = TextDecoration.LineThrough,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }
                        }

                        if (house.finalBargainTerms.isNotBlank()) {
                            Text(
                                text = "🤝 谈妥条件：${house.finalBargainTerms}",
                                fontSize = 12.5.sp,
                                color = YiJuPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 每月固定支出 + 水电强高亮明细框
                        Surface(
                            color = if (house.utilityWarningLevel == UtilityWarningLevel.UNVERIFIED || house.utilityWarningLevel == UtilityWarningLevel.ASSASSIN) {
                                DangerRedSoft.copy(alpha = 0.65f)
                            } else {
                                Color(0xFFF8FAFC)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (!house.isUtilityVerified) DangerRed.copy(alpha = 0.5f) else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "📊 月固定支出（租金+管理+网费）：¥${house.monthlyFixedTotal} /月",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                                Text(
                                    text = "⚡ 电费：${house.electricPrice?.let { "${HouseRecord.formatDecimal(it)} 元/度" } ?: "❗尚未问清记录"}    💧 水费：${
                                        when {
                                            house.waterPrice != null -> "${HouseRecord.formatDecimal(house.waterPrice)} 元/吨"
                                            house.waterFixedNote.isNotBlank() -> house.waterFixedNote
                                            else -> "❗尚未问清记录"
                                        }
                                    }",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (!house.isUtilityVerified || house.utilityWarningLevel == UtilityWarningLevel.ASSASSIN) DangerRed else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "🏢 户型楼层：${house.rentWay}  ·  ${if (house.hasElevator) "电梯" else "步梯"} ${house.floorNumber} 楼  ·  管理费 ¥${house.managementFee}  ·  网费 ¥${house.internetFee}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "👤 联系人：${house.landlordRole}  ${house.landlordPhone.ifBlank { "未填电话" }}  ${if (house.landlordWechat.isNotBlank()) "（微信：${house.landlordWechat}）" else ""}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (house.prosConsTags.isNotEmpty() || house.freeNote.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                house.prosConsTags.forEach { tag ->
                                    val isCon = tag.startsWith("🧱") || tag.startsWith("📢") || tag.startsWith("💧") ||
                                        tag.startsWith("🪜") || tag.startsWith("🌑") || tag.startsWith("⚡") ||
                                        tag.startsWith("📶") || tag.startsWith("🪵")
                                    Surface(
                                        color = if (isCon) DangerRedSoft else SuccessGreenSoft,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = tag,
                                            fontSize = 11.5.sp,
                                            color = if (isCon) DangerRed else SuccessGreen,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            if (house.freeNote.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "📝 现场备注：${house.freeNote}",
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                )
                            }
                        }

                        val recordTimeStr = remember(house.createdAt) {
                            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(house.createdAt))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "首次扫楼时间：$recordTimeStr",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 2. 交互式三阶演进评级面板（边和朋友商量边点选，自动实时存档！）
                ThreeStageRatingPanel(
                    firstRating = localFirstRating,
                    secondRating = localSecondRating,
                    discussNote = localDiscussNote,
                    finalRating = localFinalRating,
                    finalBargainPriceText = localBargainPriceText,
                    finalBargainTerms = localBargainTerms,
                    expandLaterStagesByDefault = true,
                    onFirstRatingChange = {
                        localFirstRating = it
                        persistQuickRatingChanges(f1 = it)
                    },
                    onSecondRatingChange = {
                        localSecondRating = it
                        persistQuickRatingChanges(f2 = it)
                    },
                    onDiscussNoteChange = {
                        localDiscussNote = it
                        persistQuickRatingChanges(note = it)
                    },
                    onFinalRatingChange = {
                        localFinalRating = it
                        persistQuickRatingChanges(f3 = it)
                    },
                    onFinalBargainPriceChange = {
                        localBargainPriceText = it
                        persistQuickRatingChanges(priceTxt = it)
                    },
                    onFinalBargainTermsChange = {
                        localBargainTerms = it
                        persistQuickRatingChanges(terms = it)
                    }
                )

                // 3. 现场看房录音复盘与导出维权专区
                AudioArchiveSection(
                    audios = house.audios,
                    playbackState = playbackState,
                    isRecording = recordingState.isRecording,
                    onStartNewRecord = { startFollowUpRecording() },
                    onStopRecording = { stopAndSaveFollowUpAudio() },
                    onTogglePlay = { audio -> audioPlayer.togglePlay(audio.filePath, audio.durationMs) },
                    onSeekFraction = { audio, frac -> audioPlayer.seekToFraction(audio.filePath, frac) },
                    onRenameAudio = { audio, newTitle ->
                        scope.launch { repository.renameAudio(audio.id, newTitle) }
                    },
                    onShareAudio = { audio ->
                        NavigationAndContactHelper.shareAudioFile(context, audio.filePath, audio.title)
                    }
                )

                // 4. 分部位高清实拍照片墙（点击双指放大）
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "📷 分部位实拍照片（共 ${house.photos.size} 张 · 点击可双指放大）",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        if (house.photos.isEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "暂未拍摄照片，可点击右上角「编辑」补充拍摄。",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            PhotoZone.entries.forEach { zone ->
                                val zonePhotos = house.photos.filter { it.zone == zone }
                                if (zonePhotos.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "${zone.emoji} ${zone.label} (${zonePhotos.size}张)",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(zonePhotos) { p ->
                                            AsyncImage(
                                                model = File(p.filePath),
                                                contentDescription = zone.label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(width = 148.dp, height = 112.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        previewPhotoIndex = house.photos.indexOf(p).takeIf { it >= 0 }
                                                    }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. 本套房已核对的防坑问题清单汇总
                val allQuestionsMap = remember(customQuestions) {
                    (PitfallQuestionBank.builtInQuestions + customQuestions).associateBy { it.id }
                }
                val markedEntries = house.questionMarks.entries.filter { it.value != QuestionMarkState.UNASKED }

                if (markedEntries.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "📋 现场提问核对记录（${markedEntries.size}项）",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            markedEntries
                                .sortedByDescending { if (it.value == QuestionMarkState.PITFALL) 1 else 0 }
                                .forEachIndexed { index, (qId, state) ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            color = Color(0xFFF1F5F9),
                                            modifier = Modifier.padding(vertical = 6.dp)
                                        )
                                    }
                                    val qText = allQuestionsMap[qId]?.question ?: qId
                                    val isPit = state == QuestionMarkState.PITFALL
                                    Row(verticalAlignment = Alignment.Top) {
                                        Surface(
                                            color = if (isPit) DangerRedSoft else SuccessGreenSoft,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (isPit) "⚠️ 有坑" else "✅ 没坑",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isPit) DangerRed else SuccessGreen,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = qText,
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (previewPhotoIndex != null) {
        ZoomablePhotoViewerDialog(
            photos = house.photos,
            initialIndex = previewPhotoIndex ?: 0,
            onDismiss = { previewPhotoIndex = null }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除这套房源？") },
            text = { Text("删除后将同时清理本套房源关联的 ${house.photos.size} 张实拍照片与 ${house.audios.size} 段现场录音，不可恢复。") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        audioPlayer.stopPlayback()
                        scope.launch {
                            repository.deleteHouse(house.id)
                            onNavigateBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("确认删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }
}
