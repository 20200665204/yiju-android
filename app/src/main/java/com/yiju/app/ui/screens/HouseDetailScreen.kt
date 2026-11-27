package com.yiju.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LinkOff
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.yiju.app.data.FinalRating
import com.yiju.app.data.FirstRating
import com.yiju.app.data.HousePhoto
import com.yiju.app.data.HouseRecord
import com.yiju.app.data.HouseRepository
import com.yiju.app.data.PhotoZone
import com.yiju.app.data.PitfallQuestionBank
import com.yiju.app.data.QuestionMarkState
import com.yiju.app.data.SecondRating
import com.yiju.app.ui.components.AudioArchiveSection
import com.yiju.app.ui.components.ThreeStageRatingPanel
import com.yiju.app.ui.components.UnifiedPhotoStrip
import com.yiju.app.ui.components.ZoomablePhotoViewerDialog
import com.yiju.app.ui.theme.DangerRed
import com.yiju.app.ui.theme.DangerRedSoft
import com.yiju.app.ui.theme.SuccessGreen
import com.yiju.app.ui.theme.SuccessGreenSoft
import com.yiju.app.ui.theme.YiJuPrimary
import com.yiju.app.ui.theme.YiJuPrimarySoft
import com.yiju.app.util.AudioPlayerController
import com.yiju.app.util.ImageStorageHelper
import com.yiju.app.util.NavigationAndContactHelper
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HouseDetailScreen(
    houseId: Long,
    repository: HouseRepository,
    onEditClick: (Long) -> Unit,
    onSwitchHouse: (Long) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val allHouses by repository.houses.collectAsState()
    val customQuestions by repository.customQuestions.collectAsState()
    val house: HouseRecord? = remember(allHouses, houseId) {
        allHouses.firstOrNull { it.id == houseId }
    }

    val siblingHouses: List<HouseRecord> = remember(allHouses, house?.landlordGroupId, houseId) {
        val gid = house?.landlordGroupId.orEmpty()
        if (gid.isBlank()) emptyList()
        else allHouses.filter { it.landlordGroupId == gid && it.id != houseId }
    }

    val audioPlayer = remember { AudioPlayerController() }
    val playbackState by audioPlayer.state.collectAsState()
    DisposableEffect(Unit) {
        onDispose { audioPlayer.release() }
    }

    var previewPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // 支持在详情页直接补拍或从相册补选照片
    var pendingTempPath by rememberSaveable { mutableStateOf("") }
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val cur = house
        if (success && pendingTempPath.isNotBlank() && cur != null) {
            scope.launch {
                val savedPath = ImageStorageHelper.persistCapturedFile(context, File(pendingTempPath))
                if (savedPath != null) {
                    val added = HousePhoto(houseId = cur.id, zone = PhotoZone.ROOM, filePath = savedPath)
                    repository.replaceHousePhotos(cur.id, cur.photos + added)
                }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val cap = ImageStorageHelper.createTempCameraCapture(context)
            pendingTempPath = cap.file.absolutePath
            takePictureLauncher.launch(cap.uri)
        } else {
            Toast.makeText(context, "需要相机权限才能补拍照片", Toast.LENGTH_SHORT).show()
        }
    }

    fun triggerDetailCamera() {
        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (ok) {
            val cap = ImageStorageHelper.createTempCameraCapture(context)
            pendingTempPath = cap.file.absolutePath
            takePictureLauncher.launch(cap.uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val pickGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris ->
        val cur = house
        if (uris.isNotEmpty() && cur != null) {
            scope.launch {
                val newPhotos = mutableListOf<HousePhoto>()
                uris.forEach { u ->
                    ImageStorageHelper.persistGalleryUri(context, u)?.let { path ->
                        newPhotos.add(HousePhoto(houseId = cur.id, zone = PhotoZone.ROOM, filePath = path))
                    }
                }
                if (newPhotos.isNotEmpty()) {
                    repository.replaceHousePhotos(cur.id, cur.photos + newPhotos)
                }
            }
        }
    }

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

    if (house == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("房源不存在")
        }
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("房源详情", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { onEditClick(house.id) }) {
                        Icon(Icons.Default.Edit, contentDescription = "编辑", tint = YiJuPrimary)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "删除", tint = DangerRed)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            Surface(color = Color.White, shadowElevation = 6.dp) {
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
                        Icon(Icons.Default.Navigation, contentDescription = null, tint = YiJuPrimary, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("导航", fontWeight = FontWeight.Bold, color = YiJuPrimary)
                    }

                    if (house.landlordWechat.isNotBlank() || house.landlordPhone.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                val wx = house.landlordWechat.ifBlank { house.landlordPhone }
                                NavigationAndContactHelper.copyToClipboard(context, "微信号/电话", wx)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 11.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("复制微信")
                        }
                    }

                    Button(
                        onClick = { NavigationAndContactHelper.dialPhoneNumber(context, house.landlordPhone) },
                        colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("打电话", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. 实拍照片与后续编辑/补拍卡
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    UnifiedPhotoStrip(
                        photos = house.photos,
                        onTakePhotoClick = { triggerDetailCamera() },
                        onPickGalleryClick = {
                            pickGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPreviewPhoto = { idx -> previewPhotoIndex = idx }
                    )
                    if (house.photos.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "点开照片可双指缩放、边缘滑动切下一张，或设封面/旋转/圈重点",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 2. 核心信息与水电总账卡
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(house.displayTitle, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (house.effectiveMonthlyRent > 0) "¥${house.effectiveMonthlyRent}/月" else "租金未填",
                            color = DangerRed,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${house.depositWay} · 含杂费共 ¥${house.monthlyFixedTotal}/月",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                        if (house.finalBargainPrice != null && house.finalBargainPrice > 0 && house.monthlyRent != house.finalBargainPrice) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "原¥${house.monthlyRent}",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF1F5F9))

                    Text(
                        text = "⚡ 电费：${house.electricPrice?.let { "${HouseRecord.formatDecimal(it)} 元/度" } ?: "❗未记"}    💧 水费：${
                            when {
                                house.waterPrice != null -> "${HouseRecord.formatDecimal(house.waterPrice)} 元/吨"
                                house.waterFixedNote.isNotBlank() -> house.waterFixedNote
                                else -> "❗未记"
                            }
                        }",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (!house.isUtilityVerified) DangerRed else MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "🏢 ${house.rentWay}  ·  ${if (house.hasElevator) "电梯" else "步梯"} ${house.floorNumber} 楼",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (house.landlordPhone.isNotBlank() || house.landlordWechat.isNotBlank()) {
                        Text(
                            text = "📞 ${house.landlordPhone}  ${if (house.landlordWechat.isNotBlank()) "· 微信 ${house.landlordWechat}" else ""}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (house.freeNote.isNotBlank()) {
                        Text(text = "📝 ${house.freeNote}", fontSize = 13.sp)
                    }
                }
            }

            // 3. 若已归入「同一房东汇总组」，展示同组其他房源互跳对比 + 一键移出防点错
            if (house.landlordGroupId.isNotBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, YiJuPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = YiJuPrimarySoft, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "同房东汇总：${house.landlordGroupName.ifBlank { "同一房东" }}",
                                    color = YiJuPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        repository.removeHouseFromLandlordGroup(house.id)
                                        Toast.makeText(context, "已移出该房东组，恢复独立", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("移出此组", fontSize = 12.sp)
                            }
                        }

                        siblingHouses.forEach { sib ->
                            Surface(
                                color = Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSwitchHouse(sib.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = sib.displayTitle,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${sib.rentWay} · ¥${sib.effectiveMonthlyRent}/月 →",
                                        fontSize = 12.sp,
                                        color = YiJuPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. 看房录音回放与导出留证
            AudioArchiveSection(
                audios = house.audios,
                playbackState = playbackState,
                onTogglePlay = { audio -> audioPlayer.togglePlay(audio.filePath, audio.durationMs) },
                onSeekFraction = { audio, frac -> audioPlayer.seekToFraction(audio.filePath, frac) },
                onRenameAudio = { audio, newTitle ->
                    scope.launch { repository.renameAudio(audio.id, newTitle) }
                },
                onShareAudio = { audio ->
                    NavigationAndContactHelper.shareAudioFile(context, audio.filePath, audio.title)
                }
            )

            // 5. 多轮意向评级
            ThreeStageRatingPanel(
                firstRating = localFirstRating,
                secondRating = localSecondRating,
                discussNote = localDiscussNote,
                finalRating = localFinalRating,
                finalBargainPriceText = localBargainPriceText,
                finalBargainTerms = localBargainTerms,
                onFirstRatingChange = { localFirstRating = it; persistQuickRatingChanges(f1 = it) },
                onSecondRatingChange = { localSecondRating = it; persistQuickRatingChanges(f2 = it) },
                onDiscussNoteChange = { localDiscussNote = it; persistQuickRatingChanges(note = it) },
                onFinalRatingChange = { localFinalRating = it; persistQuickRatingChanges(f3 = it) },
                onFinalBargainPriceChange = { localBargainPriceText = it; persistQuickRatingChanges(priceTxt = it) },
                onFinalBargainTermsChange = { localBargainTerms = it; persistQuickRatingChanges(terms = it) }
            )

            // 6. 问答标记记录
            val allQuestionsMap = remember(customQuestions) {
                PitfallQuestionBank.getAllSortedQuestions(customQuestions).associateBy { it.id }
            }
            val marked = house.questionMarks.entries.filter { it.value != QuestionMarkState.UNASKED }
            if (marked.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("问答标记", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        marked.sortedByDescending { if (it.value == QuestionMarkState.PITFALL) 1 else 0 }
                            .forEach { (qId, st) ->
                                val isPit = st == QuestionMarkState.PITFALL
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = if (isPit) DangerRedSoft else SuccessGreenSoft,
                                        shape = RoundedCornerShape(5.dp)
                                    ) {
                                        Text(
                                            text = if (isPit) "有坑" else "没坑",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isPit) DangerRed else SuccessGreen,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = allQuestionsMap[qId]?.question ?: qId,
                                        fontSize = 12.5.sp
                                    )
                                }
                            }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (previewPhotoIndex != null) {
        ZoomablePhotoViewerDialog(
            photos = house.photos,
            initialIndex = previewPhotoIndex ?: 0,
            onDismiss = { previewPhotoIndex = null },
            onPhotosModified = { newPhotos ->
                scope.launch {
                    repository.replaceHousePhotos(house.id, newPhotos)
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除这套房源？") },
            text = { Text("关联照片与录音将一并清理。") },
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
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            }
        )
    }
}
