package com.yiju.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.yiju.app.data.FinalRating
import com.yiju.app.data.FirstRating
import com.yiju.app.data.HouseAudio
import com.yiju.app.data.HousePhoto
import com.yiju.app.data.HouseRecord
import com.yiju.app.data.HouseRepository
import com.yiju.app.data.PhotoZone
import com.yiju.app.data.PitfallQuestionBank
import com.yiju.app.data.PresetOptions
import com.yiju.app.data.QuestionMarkState
import com.yiju.app.data.QuestionZone
import com.yiju.app.data.SecondRating
import com.yiju.app.service.AudioRecordManager
import com.yiju.app.ui.components.AudioArchiveSection
import com.yiju.app.ui.components.FloatingRecordingBanner
import com.yiju.app.ui.components.PhotoZoneCard
import com.yiju.app.ui.components.PitfallPromptSection
import com.yiju.app.ui.components.ThreeStageRatingPanel
import com.yiju.app.ui.components.ZoomablePhotoViewerDialog
import com.yiju.app.ui.theme.DangerRed
import com.yiju.app.ui.theme.DangerRedSoft
import com.yiju.app.ui.theme.SuccessGreen
import com.yiju.app.ui.theme.SuccessGreenSoft
import com.yiju.app.ui.theme.WarningAmber
import com.yiju.app.ui.theme.WarningAmberSoft
import com.yiju.app.ui.theme.YiJuPrimary
import com.yiju.app.ui.theme.YiJuPrimarySoft
import com.yiju.app.util.AudioPlayerController
import com.yiju.app.util.ImageStorageHelper
import com.yiju.app.util.LocationHelper
import com.yiju.app.util.NavigationAndContactHelper
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HouseEditScreen(
    houseId: Long,
    repository: HouseRepository,
    onSaved: (Long) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEditing = houseId > 0L

    val customQuestions by repository.customQuestions.collectAsState()
    val recordingState by AudioRecordManager.state.collectAsState()

    val audioPlayer = remember { AudioPlayerController() }
    val playbackState by audioPlayer.state.collectAsState()
    DisposableEffect(Unit) {
        onDispose { audioPlayer.release() }
    }

    // 表单各字段状态
    var loadedExisting by rememberSaveable { mutableStateOf(false) }
    var createdAt by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }

    var addressDetail by rememberSaveable { mutableStateOf("") }
    var gpsAddress by rememberSaveable { mutableStateOf("") }
    var wgsLat by rememberSaveable { mutableStateOf<Double?>(null) }
    var wgsLng by rememberSaveable { mutableStateOf<Double?>(null) }
    var gcjLat by rememberSaveable { mutableStateOf<Double?>(null) }
    var gcjLng by rememberSaveable { mutableStateOf<Double?>(null) }
    var isFetchingGps by remember { mutableStateOf(false) }

    var monthlyRentText by rememberSaveable { mutableStateOf("") }
    var rentWay by rememberSaveable { mutableStateOf("一室一厅") }
    var depositWay by rememberSaveable { mutableStateOf("押一付一") }
    var electricPriceText by rememberSaveable { mutableStateOf("") }
    var waterPriceText by rememberSaveable { mutableStateOf("") }
    var waterFixedNote by rememberSaveable { mutableStateOf("") }
    var managementFeeText by rememberSaveable { mutableStateOf("") }
    var internetFeeText by rememberSaveable { mutableStateOf("") }
    var hasElevator by rememberSaveable { mutableStateOf(true) }
    var floorNumberText by rememberSaveable { mutableStateOf("3") }

    var landlordPhone by rememberSaveable { mutableStateOf("") }
    var landlordWechat by rememberSaveable { mutableStateOf("") }
    var landlordRole by rememberSaveable { mutableStateOf("一手房东") }

    var firstRatingName by rememberSaveable { mutableStateOf(FirstRating.BACKUP.name) }
    var secondRatingName by rememberSaveable { mutableStateOf(SecondRating.PENDING.name) }
    var discussNote by rememberSaveable { mutableStateOf("") }
    var finalRatingName by rememberSaveable { mutableStateOf(FinalRating.NONE.name) }
    var finalBargainPriceText by rememberSaveable { mutableStateOf("") }
    var finalBargainTerms by rememberSaveable { mutableStateOf("") }
    var freeNote by rememberSaveable { mutableStateOf("") }

    val photos = remember { mutableStateListOf<HousePhoto>() }
    val audios = remember { mutableStateListOf<HouseAudio>() }
    val selectedTags = remember { mutableStateListOf<String>() }
    val questionMarks = remember { mutableStateMapOf<String, QuestionMarkState>() }

    // 单套房源看房期间刷掉的不感兴趣问题集合（新建下一套房时自动重新为空，从最高权重 Top 1 开始）
    var dismissedIdsForCurrentSession by remember { mutableStateOf(setOf<String>()) }

    var previewPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var showUtilityMissingDialog by remember { mutableStateOf(false) }
    var showDiscardConfirmDialog by remember { mutableStateOf(false) }
    var hasUnsavedChanges by rememberSaveable { mutableStateOf(false) }

    val electricFocusRequester = remember { FocusRequester() }

    // 编辑已有房源时回填数据
    LaunchedEffect(houseId) {
        if (isEditing && !loadedExisting) {
            repository.getHouseById(houseId)?.let { h ->
                createdAt = h.createdAt
                addressDetail = h.addressDetail
                gpsAddress = h.gpsAddress
                wgsLat = h.wgsLat
                wgsLng = h.wgsLng
                gcjLat = h.gcjLat
                gcjLng = h.gcjLng
                monthlyRentText = h.monthlyRent.takeIf { it > 0 }?.toString().orEmpty()
                rentWay = h.rentWay
                depositWay = h.depositWay
                electricPriceText = h.electricPrice?.let { HouseRecord.formatDecimal(it) }.orEmpty()
                waterPriceText = h.waterPrice?.let { HouseRecord.formatDecimal(it) }.orEmpty()
                waterFixedNote = h.waterFixedNote
                managementFeeText = h.managementFee.takeIf { it > 0 }?.toString().orEmpty()
                internetFeeText = h.internetFee.takeIf { it > 0 }?.toString().orEmpty()
                hasElevator = h.hasElevator
                floorNumberText = h.floorNumber.toString()
                landlordPhone = h.landlordPhone
                landlordWechat = h.landlordWechat
                landlordRole = h.landlordRole
                firstRatingName = h.firstRating.name
                secondRatingName = h.secondRating.name
                discussNote = h.discussNote
                finalRatingName = h.finalRating.name
                finalBargainPriceText = h.finalBargainPrice?.takeIf { it > 0 }?.toString().orEmpty()
                finalBargainTerms = h.finalBargainTerms
                freeNote = h.freeNote

                photos.clear()
                photos.addAll(h.photos)
                audios.clear()
                audios.addAll(h.audios)
                selectedTags.clear()
                selectedTags.addAll(h.prosConsTags)
                questionMarks.clear()
                questionMarks.putAll(h.questionMarks)
            }
            loadedExisting = true
        }
    }

    // ==================== 相机与相册处理 ====================
    var pendingPhotoZone by remember { mutableStateOf(PhotoZone.ROOM) }
    var pendingTempPath by rememberSaveable { mutableStateOf("") }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingTempPath.isNotBlank()) {
            val capturedZone = pendingPhotoZone
            val tempFile = File(pendingTempPath)
            scope.launch {
                val savedPath = ImageStorageHelper.persistCapturedFile(context, tempFile)
                if (savedPath != null) {
                    photos.add(HousePhoto(zone = capturedZone, filePath = savedPath))
                    hasUnsavedChanges = true
                } else {
                    Toast.makeText(context, "照片保存失败，请重试", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(context, "需要相机权限才能直接拍摄看房照片", Toast.LENGTH_SHORT).show()
        }
    }

    fun triggerCameraForZone(zone: PhotoZone) {
        pendingPhotoZone = zone
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            val cap = ImageStorageHelper.createTempCameraCapture(context)
            pendingTempPath = cap.file.absolutePath
            takePictureLauncher.launch(cap.uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val pickGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 9)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val targetZone = pendingPhotoZone
            scope.launch {
                uris.forEach { uri ->
                    val savedPath = ImageStorageHelper.persistGalleryUri(context, uri)
                    if (savedPath != null) {
                        photos.add(HousePhoto(zone = targetZone, filePath = savedPath))
                        hasUnsavedChanges = true
                    }
                }
            }
        }
    }

    // ==================== GPS 一键定位处理 ====================
    fun runLocationCapture() {
        if (isFetchingGps) return
        isFetchingGps = true
        scope.launch {
            val res = LocationHelper.fetchCurrentLocation(context)
            isFetchingGps = false
            res.onSuccess { loc ->
                wgsLat = loc.wgsLat
                wgsLng = loc.wgsLng
                gcjLat = loc.gcjLat
                gcjLng = loc.gcjLng
                if (loc.streetAddress.isNotBlank()) {
                    gpsAddress = loc.streetAddress
                    if (addressDetail.isBlank()) {
                        addressDetail = loc.streetAddress
                    }
                }
                hasUnsavedChanges = true
                Toast.makeText(
                    context,
                    "已记录精准坐标（已纠偏高德/百度）${if (loc.streetAddress.isNotBlank()) "：${loc.streetAddress}" else ""}",
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure { err ->
                Toast.makeText(context, err.message ?: "定位失败", Toast.LENGTH_LONG).show()
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val ok = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            runLocationCapture()
        } else {
            Toast.makeText(context, "未授予定位权限，您仍可直接手动输入门牌地址", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestGpsLocation() {
        val fineOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarseOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (fineOk || coarseOk) {
            runLocationCapture()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // 新建房源若已有定位权限，贴心自动静默抓一次初始定位
    LaunchedEffect(Unit) {
        if (!isEditing) {
            val fineOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
            if (fineOk && wgsLat == null) {
                runLocationCapture()
            }
        }
    }

    // ==================== 现场录音开关处理 ====================
    var pendingRecordZoneLabel by remember { mutableStateOf("看房沟通") }

    fun doStartRecording(zoneLabel: String) {
        AudioRecordManager.startRecording(context, zoneLabel).onSuccess {
            hasUnsavedChanges = true
            Toast.makeText(context, "🎙️ 已开启现场录音留证（拍照或锁屏均不断录）", Toast.LENGTH_SHORT).show()
        }.onFailure { e ->
            Toast.makeText(context, "无法启动录音：${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.RECORD_AUDIO] == true) {
            doStartRecording(pendingRecordZoneLabel)
        } else {
            Toast.makeText(context, "需要麦克风权限才能录制看房留证音频", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestStartRecording(zoneLabel: String) {
        pendingRecordZoneLabel = zoneLabel
        val audioGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (audioGranted) {
            doStartRecording(zoneLabel)
        } else {
            val perms = buildList {
                add(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            recordPermissionLauncher.launch(perms)
        }
    }

    fun stopAndAppendAudio() {
        val savedAudio = AudioRecordManager.stopAndFinalize(context, audios.size)
        if (savedAudio != null) {
            audios.add(savedAudio)
            hasUnsavedChanges = true
            Toast.makeText(context, "已保存录音：${savedAudio.title}", Toast.LENGTH_SHORT).show()
        }
    }

    // ==================== 保存与水电必问拦截 ====================
    fun performSaveHouse() {
        // 如果保存瞬间还在录音，自动安全封存当前录音归档到本套房源
        if (recordingState.isRecording) {
            AudioRecordManager.stopAndFinalize(context, audios.size)?.let { audios.add(it) }
        }
        audioPlayer.stopPlayback()

        val record = HouseRecord(
            id = if (isEditing) houseId else 0L,
            addressDetail = addressDetail.trim(),
            gpsAddress = gpsAddress.trim(),
            wgsLat = wgsLat,
            wgsLng = wgsLng,
            gcjLat = gcjLat,
            gcjLng = gcjLng,
            monthlyRent = monthlyRentText.toIntOrNull() ?: 0,
            rentWay = rentWay,
            depositWay = depositWay,
            waterPrice = waterPriceText.toDoubleOrNull(),
            electricPrice = electricPriceText.toDoubleOrNull(),
            waterFixedNote = waterFixedNote.trim(),
            managementFee = managementFeeText.toIntOrNull() ?: 0,
            internetFee = internetFeeText.toIntOrNull() ?: 0,
            hasElevator = hasElevator,
            floorNumber = floorNumberText.toIntOrNull() ?: 1,
            landlordPhone = landlordPhone.trim(),
            landlordWechat = landlordWechat.trim(),
            landlordRole = landlordRole,
            firstRating = FirstRating.fromNameOrDefault(firstRatingName),
            secondRating = SecondRating.fromNameOrDefault(secondRatingName),
            discussNote = discussNote.trim(),
            finalRating = FinalRating.fromNameOrDefault(finalRatingName),
            finalBargainPrice = finalBargainPriceText.toIntOrNull(),
            finalBargainTerms = finalBargainTerms.trim(),
            prosConsTags = selectedTags.toList(),
            questionMarks = questionMarks.toMap(),
            freeNote = freeNote.trim(),
            photos = photos.toList(),
            audios = audios.toList(),
            createdAt = createdAt
        )

        scope.launch {
            val savedId = repository.saveHouse(record)
            Toast.makeText(context, "✅ 房源已离线保存", Toast.LENGTH_SHORT).show()
            onSaved(savedId)
        }
    }

    fun checkAndSave() {
        val elecFilled = electricPriceText.toDoubleOrNull() != null
        val waterFilled = waterPriceText.toDoubleOrNull() != null || waterFixedNote.isNotBlank()
        if (!elecFilled || !waterFilled) {
            showUtilityMissingDialog = true
        } else {
            performSaveHouse()
        }
    }

    fun handleBackAttempt() {
        if (hasUnsavedChanges || recordingState.isRecording || photos.isNotEmpty() && !isEditing) {
            showDiscardConfirmDialog = true
        } else {
            onNavigateBack()
        }
    }

    BackHandler { handleBackAttempt() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "编辑看房记录" else "新建看房记录",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { handleBackAttempt() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(onClick = { checkAndSave() }) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = YiJuPrimary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("保存", fontWeight = FontWeight.Bold, color = YiJuPrimary, fontSize = 15.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val rentVal = monthlyRentText.toIntOrNull() ?: 0
                        val fixedExtra = (managementFeeText.toIntOrNull() ?: 0) + (internetFeeText.toIntOrNull() ?: 0)
                        Text(
                            text = if (rentVal > 0) "月固定总计 ¥${rentVal + fixedExtra}" else "填完信息后点右侧保存",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (rentVal > 0) DangerRed else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "已拍 ${photos.size} 张图 · 录音 ${audios.size} 段",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { checkAndSave() },
                        colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("保存房源", fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
            // 录音中顶部常驻红色实况提示条
            FloatingRecordingBanner(
                recordingState = recordingState,
                onTogglePause = { AudioRecordManager.togglePause() },
                onStopAndSave = { stopAndAppendAudio() }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ==================== 分区 1：分部位拍照格 + 对应位置必问提示卡 ====================

                // 1A. 楼下/外观拍照格 + 楼下周边必问提示卡
                val downstairsPhotos = photos.filter { it.zone == PhotoZone.DOWNSTAIRS }
                PhotoZoneCard(
                    zone = PhotoZone.DOWNSTAIRS,
                    photos = downstairsPhotos,
                    onTakePhotoClick = { triggerCameraForZone(PhotoZone.DOWNSTAIRS) },
                    onPickGalleryClick = {
                        pendingPhotoZone = PhotoZone.DOWNSTAIRS
                        pickGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onPreviewPhoto = { p -> previewPhotoIndex = photos.indexOf(p).takeIf { it >= 0 } },
                    onRemovePhoto = { p -> photos.remove(p); hasUnsavedChanges = true }
                )
                PitfallPromptSection(
                    zone = QuestionZone.DOWNSTAIRS,
                    allSortedQuestions = PitfallQuestionBank.getSortedQuestionsForZone(QuestionZone.DOWNSTAIRS, customQuestions),
                    dismissedIdsForCurrentHouse = dismissedIdsForCurrentSession,
                    questionMarks = questionMarks,
                    isRecording = recordingState.isRecording,
                    onDismissQuestionForSession = { id -> dismissedIdsForCurrentSession = dismissedIdsForCurrentSession + id },
                    onResetDismissedForZone = { z ->
                        val zoneIds = PitfallQuestionBank.getSortedQuestionsForZone(z, customQuestions).map { it.id }.toSet()
                        dismissedIdsForCurrentSession = dismissedIdsForCurrentSession - zoneIds
                    },
                    onMarkQuestionState = { id, st -> questionMarks[id] = st; hasUnsavedChanges = true },
                    onStartRecording = { label -> requestStartRecording(label) },
                    onStopRecording = { stopAndAppendAudio() },
                    onAddCustomQuestion = { z, q, tip -> scope.launch { repository.addCustomQuestion(z, q, tip) } },
                    onDeleteCustomQuestion = { qId -> scope.launch { repository.deleteCustomQuestion(qId) } }
                )

                // 1B. 房间内部拍照格 + 房间家电必问提示卡
                val roomPhotos = photos.filter { it.zone == PhotoZone.ROOM }
                PhotoZoneCard(
                    zone = PhotoZone.ROOM,
                    photos = roomPhotos,
                    onTakePhotoClick = { triggerCameraForZone(PhotoZone.ROOM) },
                    onPickGalleryClick = {
                        pendingPhotoZone = PhotoZone.ROOM
                        pickGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onPreviewPhoto = { p -> previewPhotoIndex = photos.indexOf(p).takeIf { it >= 0 } },
                    onRemovePhoto = { p -> photos.remove(p); hasUnsavedChanges = true }
                )
                PitfallPromptSection(
                    zone = QuestionZone.ROOM,
                    allSortedQuestions = PitfallQuestionBank.getSortedQuestionsForZone(QuestionZone.ROOM, customQuestions),
                    dismissedIdsForCurrentHouse = dismissedIdsForCurrentSession,
                    questionMarks = questionMarks,
                    isRecording = recordingState.isRecording,
                    onDismissQuestionForSession = { id -> dismissedIdsForCurrentSession = dismissedIdsForCurrentSession + id },
                    onResetDismissedForZone = { z ->
                        val zoneIds = PitfallQuestionBank.getSortedQuestionsForZone(z, customQuestions).map { it.id }.toSet()
                        dismissedIdsForCurrentSession = dismissedIdsForCurrentSession - zoneIds
                    },
                    onMarkQuestionState = { id, st -> questionMarks[id] = st; hasUnsavedChanges = true },
                    onStartRecording = { label -> requestStartRecording(label) },
                    onStopRecording = { stopAndAppendAudio() },
                    onAddCustomQuestion = { z, q, tip -> scope.launch { repository.addCustomQuestion(z, q, tip) } },
                    onDeleteCustomQuestion = { qId -> scope.launch { repository.deleteCustomQuestion(qId) } }
                )

                // 1C. 卫生间拍照格 + 其他区域拍照格 + 厨卫必问必试提示卡
                val bathPhotos = photos.filter { it.zone == PhotoZone.BATHROOM }
                PhotoZoneCard(
                    zone = PhotoZone.BATHROOM,
                    photos = bathPhotos,
                    onTakePhotoClick = { triggerCameraForZone(PhotoZone.BATHROOM) },
                    onPickGalleryClick = {
                        pendingPhotoZone = PhotoZone.BATHROOM
                        pickGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onPreviewPhoto = { p -> previewPhotoIndex = photos.indexOf(p).takeIf { it >= 0 } },
                    onRemovePhoto = { p -> photos.remove(p); hasUnsavedChanges = true }
                )

                val otherPhotos = photos.filter { it.zone == PhotoZone.OTHER }
                PhotoZoneCard(
                    zone = PhotoZone.OTHER,
                    photos = otherPhotos,
                    onTakePhotoClick = { triggerCameraForZone(PhotoZone.OTHER) },
                    onPickGalleryClick = {
                        pendingPhotoZone = PhotoZone.OTHER
                        pickGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onPreviewPhoto = { p -> previewPhotoIndex = photos.indexOf(p).takeIf { it >= 0 } },
                    onRemovePhoto = { p -> photos.remove(p); hasUnsavedChanges = true }
                )

                PitfallPromptSection(
                    zone = QuestionZone.BATHROOM,
                    allSortedQuestions = PitfallQuestionBank.getSortedQuestionsForZone(QuestionZone.BATHROOM, customQuestions),
                    dismissedIdsForCurrentHouse = dismissedIdsForCurrentSession,
                    questionMarks = questionMarks,
                    isRecording = recordingState.isRecording,
                    onDismissQuestionForSession = { id -> dismissedIdsForCurrentSession = dismissedIdsForCurrentSession + id },
                    onResetDismissedForZone = { z ->
                        val zoneIds = PitfallQuestionBank.getSortedQuestionsForZone(z, customQuestions).map { it.id }.toSet()
                        dismissedIdsForCurrentSession = dismissedIdsForCurrentSession - zoneIds
                    },
                    onMarkQuestionState = { id, st -> questionMarks[id] = st; hasUnsavedChanges = true },
                    onStartRecording = { label -> requestStartRecording(label) },
                    onStopRecording = { stopAndAppendAudio() },
                    onAddCustomQuestion = { z, q, tip -> scope.launch { repository.addCustomQuestion(z, q, tip) } },
                    onDeleteCustomQuestion = { qId -> scope.launch { repository.deleteCustomQuestion(qId) } }
                )

                // ==================== 分区 2：GPS定位与门牌地址 ====================
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = YiJuPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "位置定位与具体门牌",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { requestGpsLocation() },
                                enabled = !isFetchingGps,
                                colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                if (isFetchingGps) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("定位中…", fontSize = 12.sp)
                                } else {
                                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (gcjLat != null) "刷新定位" else "获取当前定位", fontSize = 12.sp)
                                }
                            }
                        }

                        if (gcjLat != null && gcjLng != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = SuccessGreenSoft,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "✅ 已锁定精准导航坐标${if (gpsAddress.isNotBlank()) "（附近：$gpsAddress）" else ""}",
                                    color = SuccessGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = addressDetail,
                            onValueChange = { addressDetail = it; hasUnsavedChanges = true },
                            label = { Text("村/小区 + 楼栋巷号 + 房号") },
                            placeholder = { Text("例如：棠下新村三巷12号 402室") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }

                // ==================== 分区 3：租金、楼层与【水电必问必记】强提示区 ====================
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "💰 租金、租住方式与楼层",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = monthlyRentText,
                            onValueChange = { v ->
                                monthlyRentText = v.filter { it.isDigit() }
                                hasUnsavedChanges = true
                            },
                            label = { Text("月租金（元/月）") },
                            placeholder = { Text("例如：1650") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Text("租住方式", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PresetOptions.rentWays.forEach { item ->
                                FilterChip(
                                    selected = rentWay == item,
                                    onClick = { rentWay = item; hasUnsavedChanges = true },
                                    label = { Text(item, fontSize = 12.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = YiJuPrimarySoft,
                                        selectedLabelColor = YiJuPrimary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("押付方式", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PresetOptions.depositWays.forEach { item ->
                                FilterChip(
                                    selected = depositWay == item,
                                    onClick = { depositWay = item; hasUnsavedChanges = true },
                                    label = { Text(item, fontSize = 12.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = YiJuPrimarySoft,
                                        selectedLabelColor = YiJuPrimary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilterChip(
                                selected = hasElevator,
                                onClick = { hasElevator = true; hasUnsavedChanges = true },
                                label = { Text("🛗 电梯房") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = YiJuPrimarySoft,
                                    selectedLabelColor = YiJuPrimary
                                )
                            )
                            FilterChip(
                                selected = !hasElevator,
                                onClick = { hasElevator = false; hasUnsavedChanges = true },
                                label = { Text("🪜 步梯房") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WarningAmberSoft,
                                    selectedLabelColor = WarningAmber
                                )
                            )
                            OutlinedTextField(
                                value = floorNumberText,
                                onValueChange = { v ->
                                    floorNumberText = v.filter { it.isDigit() }
                                    hasUnsavedChanges = true
                                },
                                label = { Text("第几层") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // ====== 🚨 水电单价必问必记强高亮专卡 ======
                        Surface(
                            color = Color(0xFFFFF7ED),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, Color(0xFFFB923C)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.WarningAmber,
                                        contentDescription = null,
                                        tint = DangerRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "水电单价（当面必问 · 必记项！）",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp,
                                        color = Color(0xFF9A3412)
                                    )
                                }
                                Text(
                                    text = "切勿漏问！直接开口问房东：“水多少钱一吨？电多少钱一度？”",
                                    fontSize = 12.sp,
                                    color = Color(0xFFC2410C),
                                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                                )

                                // 电费输入 + 快捷胶囊 + 实时刺客预警
                                OutlinedTextField(
                                    value = electricPriceText,
                                    onValueChange = { v ->
                                        electricPriceText = filterDecimalInput(v)
                                        hasUnsavedChanges = true
                                    },
                                    label = { Text("⚡ 电费单价（元/度）*必问") },
                                    placeholder = { Text("如 0.68 或 1.5") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(electricFocusRequester)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        "民电 0.65" to "0.65",
                                        "0.88元" to "0.88",
                                        "1.0元" to "1.0",
                                        "城中村 1.5" to "1.5"
                                    ).forEach { (lbl, value) ->
                                        OutlinedButton(
                                            onClick = { electricPriceText = value; hasUnsavedChanges = true },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Text(lbl, fontSize = 11.5.sp)
                                        }
                                    }
                                }

                                val elecVal = electricPriceText.toDoubleOrNull()
                                if (elecVal != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val (eBg, eFg, eMsg) = when {
                                        elecVal >= 1.3 -> Triple(
                                            DangerRedSoft,
                                            DangerRed,
                                            "🚨 电费刺客预警（${elecVal}元/度）！夏天开空调每月电费可能高达 300~500 元，务必确认空调是一级变频！"
                                        )
                                        elecVal <= 0.85 -> Triple(
                                            SuccessGreenSoft,
                                            SuccessGreen,
                                            "✅ 良心民电水平（${elecVal}元/度），夏天放心开空调"
                                        )
                                        else -> Triple(
                                            WarningAmberSoft,
                                            WarningAmber,
                                            "⚠️ 商用电水平（${elecVal}元/度），留意是否有公摊电费"
                                        )
                                    }
                                    Surface(color = eBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = eMsg,
                                            color = eFg,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // 水费输入 + 快捷胶囊 + 实时预警
                                OutlinedTextField(
                                    value = waterPriceText,
                                    onValueChange = { v ->
                                        waterPriceText = filterDecimalInput(v)
                                        if (waterPriceText.isNotBlank()) waterFixedNote = ""
                                        hasUnsavedChanges = true
                                    },
                                    label = { Text("💧 水费单价（元/吨）*必问") },
                                    placeholder = { Text("如 3.5 或 5.0") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        "民水 3.5" to "3.5",
                                        "5.0元/吨" to "5.0",
                                        "6.0元/吨" to "6.0"
                                    ).forEach { (lbl, value) ->
                                        OutlinedButton(
                                            onClick = {
                                                waterPriceText = value
                                                waterFixedNote = ""
                                                hasUnsavedChanges = true
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Text(lbl, fontSize = 11.5.sp)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            waterPriceText = ""
                                            waterFixedNote = "包月水30元"
                                            hasUnsavedChanges = true
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text(
                                            text = if (waterFixedNote.isNotBlank()) "✅ $waterFixedNote" else "包月固定水费",
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }

                                val waterVal = waterPriceText.toDoubleOrNull()
                                if (waterVal != null && waterVal > 5.0) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Surface(color = DangerRedSoft, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "🚨 水费偏高（${waterVal}元/吨）！紧接着追问一句：有没有“最低保底5吨水”？",
                                            color = DangerRed,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = managementFeeText,
                                onValueChange = { v ->
                                    managementFeeText = v.filter { it.isDigit() }
                                    hasUnsavedChanges = true
                                },
                                label = { Text("管理/卫生费(元/月)") },
                                placeholder = { Text("无填0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = internetFeeText,
                                onValueChange = { v ->
                                    internetFeeText = v.filter { it.isDigit() }
                                    hasUnsavedChanges = true
                                },
                                label = { Text("宽带网费(元/月)") },
                                placeholder = { Text("无填0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 费用与隐形消费对应提示卡（带固定水电必问横幅 + 录音开关）
                PitfallPromptSection(
                    zone = QuestionZone.COST,
                    allSortedQuestions = PitfallQuestionBank.getSortedQuestionsForZone(QuestionZone.COST, customQuestions),
                    dismissedIdsForCurrentHouse = dismissedIdsForCurrentSession,
                    questionMarks = questionMarks,
                    isRecording = recordingState.isRecording,
                    pinnedMandatoryBanner = "📢 开口必问核实：水多少钱一吨？电多少钱一度？是看独立水电表按实收，还是有最低保底消费/公摊电费？",
                    onDismissQuestionForSession = { id -> dismissedIdsForCurrentSession = dismissedIdsForCurrentSession + id },
                    onResetDismissedForZone = { z ->
                        val zoneIds = PitfallQuestionBank.getSortedQuestionsForZone(z, customQuestions).map { it.id }.toSet()
                        dismissedIdsForCurrentSession = dismissedIdsForCurrentSession - zoneIds
                    },
                    onMarkQuestionState = { id, st -> questionMarks[id] = st; hasUnsavedChanges = true },
                    onStartRecording = { label -> requestStartRecording(label) },
                    onStopRecording = { stopAndAppendAudio() },
                    onAddCustomQuestion = { z, q, tip -> scope.launch { repository.addCustomQuestion(z, q, tip) } },
                    onDeleteCustomQuestion = { qId -> scope.launch { repository.deleteCustomQuestion(qId) } }
                )

                // ==================== 分区 4：房东联系方式 + 签约退租提示卡 ====================
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "📞 房东联系方式与身份",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = landlordPhone,
                            onValueChange = { landlordPhone = it; hasUnsavedChanges = true },
                            label = { Text("房东/管家联系电话") },
                            placeholder = { Text("输入手机号或座机") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = landlordWechat,
                                onValueChange = { landlordWechat = it; hasUnsavedChanges = true },
                                label = { Text("微信号（选填）") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (landlordPhone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        landlordWechat = landlordPhone
                                        hasUnsavedChanges = true
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("同手机", fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("对方身份", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PresetOptions.landlordRoles.forEach { role ->
                                FilterChip(
                                    selected = landlordRole == role,
                                    onClick = { landlordRole = role; hasUnsavedChanges = true },
                                    label = { Text(role, fontSize = 12.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = YiJuPrimarySoft,
                                        selectedLabelColor = YiJuPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                PitfallPromptSection(
                    zone = QuestionZone.CONTRACT,
                    allSortedQuestions = PitfallQuestionBank.getSortedQuestionsForZone(QuestionZone.CONTRACT, customQuestions),
                    dismissedIdsForCurrentHouse = dismissedIdsForCurrentSession,
                    questionMarks = questionMarks,
                    isRecording = recordingState.isRecording,
                    onDismissQuestionForSession = { id -> dismissedIdsForCurrentSession = dismissedIdsForCurrentSession + id },
                    onResetDismissedForZone = { z ->
                        val zoneIds = PitfallQuestionBank.getSortedQuestionsForZone(z, customQuestions).map { it.id }.toSet()
                        dismissedIdsForCurrentSession = dismissedIdsForCurrentSession - zoneIds
                    },
                    onMarkQuestionState = { id, st -> questionMarks[id] = st; hasUnsavedChanges = true },
                    onStartRecording = { label -> requestStartRecording(label) },
                    onStopRecording = { stopAndAppendAudio() },
                    onAddCustomQuestion = { z, q, tip -> scope.launch { repository.addCustomQuestion(z, q, tip) } },
                    onDeleteCustomQuestion = { qId -> scope.launch { repository.deleteCustomQuestion(qId) } }
                )

                // ==================== 分区 5：录音存档夹 + 三阶演进评级 + 优缺点备注 ====================
                AudioArchiveSection(
                    audios = audios,
                    playbackState = playbackState,
                    isRecording = recordingState.isRecording,
                    onStartNewRecord = { requestStartRecording("补充录音") },
                    onStopRecording = { stopAndAppendAudio() },
                    onTogglePlay = { audio -> audioPlayer.togglePlay(audio.filePath, audio.durationMs) },
                    onSeekFraction = { audio, frac -> audioPlayer.seekToFraction(audio.filePath, frac) },
                    onRenameAudio = { audio, newTitle ->
                        val idx = audios.indexOf(audio)
                        if (idx >= 0) {
                            audios[idx] = audio.copy(title = newTitle)
                            hasUnsavedChanges = true
                        }
                    },
                    onShareAudio = { audio ->
                        NavigationAndContactHelper.shareAudioFile(context, audio.filePath, audio.title)
                    },
                    onDeleteAudio = { audio ->
                        if (playbackState.playingPath == audio.filePath) {
                            audioPlayer.stopPlayback()
                        }
                        audios.remove(audio)
                        hasUnsavedChanges = true
                    }
                )

                ThreeStageRatingPanel(
                    firstRating = FirstRating.fromNameOrDefault(firstRatingName),
                    secondRating = SecondRating.fromNameOrDefault(secondRatingName),
                    discussNote = discussNote,
                    finalRating = FinalRating.fromNameOrDefault(finalRatingName),
                    finalBargainPriceText = finalBargainPriceText,
                    finalBargainTerms = finalBargainTerms,
                    expandLaterStagesByDefault = isEditing,
                    onFirstRatingChange = { firstRatingName = it.name; hasUnsavedChanges = true },
                    onSecondRatingChange = { secondRatingName = it.name; hasUnsavedChanges = true },
                    onDiscussNoteChange = { discussNote = it; hasUnsavedChanges = true },
                    onFinalRatingChange = { finalRatingName = it.name; hasUnsavedChanges = true },
                    onFinalBargainPriceChange = { finalBargainPriceText = it; hasUnsavedChanges = true },
                    onFinalBargainTermsChange = { finalBargainTerms = it; hasUnsavedChanges = true }
                )

                // 优缺点快捷标签 + 自由备注
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "🏷️ 优缺点快捷标签 & 自由备注",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("加分项（点击点亮）", fontSize = 12.sp, color = SuccessGreen, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PresetOptions.prosTags.forEach { tag ->
                                val selected = tag in selectedTags
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (selected) selectedTags.remove(tag) else selectedTags.add(tag)
                                        hasUnsavedChanges = true
                                    },
                                    label = { Text(tag, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SuccessGreenSoft,
                                        selectedLabelColor = SuccessGreen
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("减分项 / 雷点（点击点亮）", fontSize = 12.sp, color = DangerRed, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PresetOptions.consTags.forEach { tag ->
                                val selected = tag in selectedTags
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (selected) selectedTags.remove(tag) else selectedTags.add(tag)
                                        hasUnsavedChanges = true
                                    },
                                    label = { Text(tag, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DangerRedSoft,
                                        selectedLabelColor = DangerRed
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = freeNote,
                            onValueChange = { freeNote = it; hasUnsavedChanges = true },
                            label = { Text("其他看房备注") },
                            placeholder = { Text("如：房东说这周末定可少50元、配全新床垫…") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 4
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // 全屏图片查看器
    if (previewPhotoIndex != null) {
        ZoomablePhotoViewerDialog(
            photos = photos,
            initialIndex = previewPhotoIndex ?: 0,
            onDismiss = { previewPhotoIndex = null }
        )
    }

    // 🚨 水电单价未问清保存前强拦截提醒弹窗
    if (showUtilityMissingDialog) {
        val missingParts = buildList {
            if (electricPriceText.toDoubleOrNull() == null) add("电费(元/度)")
            if (waterPriceText.toDoubleOrNull() == null && waterFixedNote.isBlank()) add("水费(元/吨)")
        }.joinToString("、")

        AlertDialog(
            onDismissRequest = { showUtilityMissingDialog = false },
            icon = {
                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = DangerRed, modifier = Modifier.size(32.dp))
            },
            title = { Text("水电单价还没问/没记！", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "当前还缺少：$missingParts。\n\n城中村和公寓最容易暗藏「水5电1.5」高价刺客！如果房东还在旁边，建议马上开口问清并填入。",
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUtilityMissingDialog = false
                        runCatching { electricFocusRequester.requestFocus() }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary)
                ) {
                    Text("马上问房东并补填")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showUtilityMissingDialog = false
                        performSaveHouse()
                    }
                ) {
                    Text("暂未告知，标“待核实”先保存", color = DangerRed)
                }
            }
        )
    }

    // 返回防丢数据确认弹窗
    if (showDiscardConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirmDialog = false },
            title = { Text("放弃当前修改？") },
            text = {
                Text(
                    if (recordingState.isRecording) {
                        "当前正在进行现场录音且修改尚未保存，直接退出将丢弃未保存的照片和当前录音。是否先保存房源？"
                    } else {
                        "当前填写的房源记录尚未保存，是否放弃并返回？"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardConfirmDialog = false
                        checkAndSave()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary)
                ) {
                    Text("去保存")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirmDialog = false
                        AudioRecordManager.cancelAndDiscard(context)
                        audioPlayer.stopPlayback()
                        onNavigateBack()
                    }
                ) {
                    Text("放弃退出", color = DangerRed)
                }
            }
        )
    }
}

private fun filterDecimalInput(raw: String): String {
    val sb = StringBuilder()
    var hasDot = false
    for (ch in raw) {
        if (ch.isDigit()) {
            sb.append(ch)
        } else if (ch == '.' && !hasDot) {
            if (sb.isEmpty()) sb.append('0')
            sb.append('.')
            hasDot = true
        }
    }
    return sb.toString()
}
