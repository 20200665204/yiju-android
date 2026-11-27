package com.yiju.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.yiju.app.ui.components.FloorSliderSelector
import com.yiju.app.ui.components.SessionRecordingTopBar
import com.yiju.app.ui.components.SingleQuestionPromptCard
import com.yiju.app.ui.components.UnifiedPhotoStrip
import com.yiju.app.ui.components.ZoomablePhotoViewerDialog
import com.yiju.app.ui.theme.DangerRed
import com.yiju.app.ui.theme.SuccessGreen
import com.yiju.app.ui.theme.YiJuPrimary
import com.yiju.app.ui.theme.YiJuPrimarySoft
import com.yiju.app.util.ImageStorageHelper
import com.yiju.app.util.LocationHelper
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
    var extraFixedFeeText by rememberSaveable { mutableStateOf("") }
    var savedInternetFee by rememberSaveable { mutableIntStateOf(0) }
    var rentWay by rememberSaveable { mutableStateOf("一室一厅") }
    var depositWay by rememberSaveable { mutableStateOf("押一付一") }

    var electricPriceText by rememberSaveable { mutableStateOf("") }
    var waterPriceText by rememberSaveable { mutableStateOf("") }
    var waterFixedNote by rememberSaveable { mutableStateOf("") }

    var hasElevator by rememberSaveable { mutableStateOf(true) }
    var floorNumber by rememberSaveable { mutableIntStateOf(3) }

    var landlordPhone by rememberSaveable { mutableStateOf("") }
    var landlordWechat by rememberSaveable { mutableStateOf("") }
    var landlordRole by rememberSaveable { mutableStateOf("房东直租") }
    var landlordGroupId by rememberSaveable { mutableStateOf("") }
    var landlordGroupName by rememberSaveable { mutableStateOf("") }

    var firstRatingName by rememberSaveable { mutableStateOf(FirstRating.BACKUP.name) }
    // 保留已有二评/终评数据，不在编辑保存时丢失
    var secondRatingName by rememberSaveable { mutableStateOf(SecondRating.PENDING.name) }
    var discussNote by rememberSaveable { mutableStateOf("") }
    var finalRatingName by rememberSaveable { mutableStateOf(FinalRating.NONE.name) }
    var finalBargainPrice by rememberSaveable { mutableStateOf<Int?>(null) }
    var finalBargainTerms by rememberSaveable { mutableStateOf("") }
    var freeNote by rememberSaveable { mutableStateOf("") }

    val photos = remember { mutableStateListOf<HousePhoto>() }
    val audios = remember { mutableStateListOf<HouseAudio>() }
    val preservedTags = remember { mutableStateListOf<String>() }
    val questionMarks = remember { mutableStateMapOf<String, QuestionMarkState>() }

    // 当前这套房看房期间刷过的题目（看下一套新房自动清空回第 1 题）
    var dismissedQuestionIds by remember { mutableStateOf(setOf<String>()) }

    var previewPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var showUtilityMissingDialog by remember { mutableStateOf(false) }
    var showDiscardConfirmDialog by remember { mutableStateOf(false) }
    var hasUnsavedChanges by rememberSaveable { mutableStateOf(false) }

    val electricFocusRequester = remember { FocusRequester() }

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
                val combinedExtra = h.managementFee + h.internetFee
                extraFixedFeeText = combinedExtra.takeIf { it > 0 }?.toString().orEmpty()
                savedInternetFee = 0
                rentWay = h.rentWay
                depositWay = h.depositWay
                electricPriceText = h.electricPrice?.let { HouseRecord.formatDecimal(it) }.orEmpty()
                waterPriceText = h.waterPrice?.let { HouseRecord.formatDecimal(it) }.orEmpty()
                waterFixedNote = h.waterFixedNote
                hasElevator = h.hasElevator
                floorNumber = h.floorNumber.coerceAtLeast(1)
                landlordPhone = h.landlordPhone
                landlordWechat = h.landlordWechat
                landlordRole = h.landlordRole
                landlordGroupId = h.landlordGroupId
                landlordGroupName = h.landlordGroupName
                firstRatingName = h.firstRating.name
                secondRatingName = h.secondRating.name
                discussNote = h.discussNote
                finalRatingName = h.finalRating.name
                finalBargainPrice = h.finalBargainPrice
                finalBargainTerms = h.finalBargainTerms
                freeNote = h.freeNote

                photos.clear()
                photos.addAll(h.photos)
                audios.clear()
                audios.addAll(h.audios)
                preservedTags.clear()
                preservedTags.addAll(h.prosConsTags)
                questionMarks.clear()
                questionMarks.putAll(h.questionMarks)
            }
            loadedExisting = true
        }
    }

    // ==================== 统一相机拍照与相册补选 ====================
    var pendingTempPath by rememberSaveable { mutableStateOf("") }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingTempPath.isNotBlank()) {
            val tempFile = File(pendingTempPath)
            scope.launch {
                val savedPath = ImageStorageHelper.persistCapturedFile(context, tempFile)
                if (savedPath != null) {
                    photos.add(HousePhoto(zone = PhotoZone.ROOM, filePath = savedPath))
                    hasUnsavedChanges = true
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
            Toast.makeText(context, "需要相机权限才能拍照", Toast.LENGTH_SHORT).show()
        }
    }

    fun triggerCamera() {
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
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                uris.forEach { uri ->
                    ImageStorageHelper.persistGalleryUri(context, uri)?.let { savedPath ->
                        photos.add(HousePhoto(zone = PhotoZone.ROOM, filePath = savedPath))
                        hasUnsavedChanges = true
                    }
                }
            }
        }
    }

    // ==================== GPS 定位 ====================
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
                    if (addressDetail.isBlank()) addressDetail = loc.streetAddress
                }
                hasUnsavedChanges = true
                Toast.makeText(context, "已获取当前定位", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(context, err.message ?: "定位失败", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            runLocationCapture()
        }
    }

    fun requestGpsLocation() {
        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (ok) {
            runLocationCapture()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    LaunchedEffect(Unit) {
        if (!isEditing && ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED && wgsLat == null
        ) {
            runLocationCapture()
        }
    }

    // ==================== 全程单开关录音 ====================
    fun doStartSessionRecording() {
        AudioRecordManager.startRecording(context, "全程看房录音").onSuccess {
            hasUnsavedChanges = true
        }.onFailure { e ->
            Toast.makeText(context, "录音启动失败：${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.RECORD_AUDIO] == true) {
            doStartSessionRecording()
        } else {
            Toast.makeText(context, "需要麦克风权限才能开启全程录音", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestSessionRecording() {
        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (ok) {
            doStartSessionRecording()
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

    fun finishSessionRecording() {
        AudioRecordManager.stopAndFinalize(context, audios.size)?.let { saved ->
            audios.add(saved)
            hasUnsavedChanges = true
            Toast.makeText(context, "看房录音已存档", Toast.LENGTH_SHORT).show()
        }
    }

    // ==================== 保存与水电必问提醒 ====================
    fun performSaveHouse() {
        if (recordingState.isRecording) {
            AudioRecordManager.stopAndFinalize(context, audios.size)?.let { audios.add(it) }
        }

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
            managementFee = extraFixedFeeText.toIntOrNull() ?: 0,
            internetFee = savedInternetFee,
            hasElevator = hasElevator,
            floorNumber = floorNumber,
            landlordPhone = landlordPhone.trim(),
            landlordWechat = landlordWechat.trim(),
            landlordRole = landlordRole,
            landlordGroupId = landlordGroupId,
            landlordGroupName = landlordGroupName,
            firstRating = FirstRating.fromNameOrDefault(firstRatingName),
            secondRating = SecondRating.fromNameOrDefault(secondRatingName),
            discussNote = discussNote.trim(),
            finalRating = FinalRating.fromNameOrDefault(finalRatingName),
            finalBargainPrice = finalBargainPrice,
            finalBargainTerms = finalBargainTerms,
            prosConsTags = preservedTags.toList(),
            questionMarks = questionMarks.toMap(),
            freeNote = freeNote.trim(),
            photos = photos.toList(),
            audios = audios.toList(),
            createdAt = createdAt
        )

        scope.launch {
            val savedId = repository.saveHouse(record)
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
        if (hasUnsavedChanges || recordingState.isRecording || (photos.isNotEmpty() && !isEditing)) {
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
                        text = if (isEditing) "编辑房源" else "新增看房",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { handleBackAttempt() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            Surface(color = Color.White, shadowElevation = 6.dp) {
                Button(
                    onClick = { checkAndSave() },
                    colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (recordingState.isRecording) "结束录音并保存房源" else "保存这套房源",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp
                    )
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
            // ① 顶部唯一的全程看房录音开关栏
            SessionRecordingTopBar(
                recordingState = recordingState,
                savedAudioCount = audios.size,
                onStartRecording = { requestSessionRecording() },
                onTogglePause = { AudioRecordManager.togglePause() },
                onFinishRecording = { finishSessionRecording() }
            )

            // ② 实拍照片（统一在一处连拍多张） + 定位地址
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    UnifiedPhotoStrip(
                        photos = photos,
                        onTakePhotoClick = { triggerCamera() },
                        onPickGalleryClick = {
                            pickGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPreviewPhoto = { idx -> previewPhotoIndex = idx },
                        onRemovePhoto = { p -> photos.remove(p); hasUnsavedChanges = true }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = addressDetail,
                            onValueChange = { addressDetail = it; hasUnsavedChanges = true },
                            label = { Text(if (gcjLat != null) "地址门牌（✅已带定位）" else "地址 / 小区楼栋门牌") },
                            placeholder = { Text("如：棠下三巷12号 402") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { requestGpsLocation() },
                            enabled = !isFetchingGps,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                        ) {
                            if (isFetchingGps) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(
                                    Icons.Default.MyLocation,
                                    contentDescription = "定位",
                                    tint = if (gcjLat != null) SuccessGreen else YiJuPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (gcjLat != null) "已定位" else "定位",
                                    fontSize = 13.sp,
                                    color = if (gcjLat != null) SuccessGreen else YiJuPrimary
                                )
                            }
                        }
                    }
                }
            }

            // ③ 租金、水电单价（必问）与电梯/步梯数字滑块
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 租金 + 固定杂费
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = monthlyRentText,
                            onValueChange = { monthlyRentText = it.filter(Char::isDigit); hasUnsavedChanges = true },
                            label = { Text("月租金(元)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = extraFixedFeeText,
                            onValueChange = { extraFixedFeeText = it.filter(Char::isDigit); hasUnsavedChanges = true },
                            label = { Text("管理+网费(元)") },
                            placeholder = { Text("选填") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // 水电单价必问并排输入 + 极简快填胶囊
                    Column {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = electricPriceText,
                                onValueChange = { electricPriceText = filterDecimalInput(it); hasUnsavedChanges = true },
                                label = { Text("⚡电费(元/度)*必问") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(electricFocusRequester)
                            )
                            OutlinedTextField(
                                value = waterPriceText,
                                onValueChange = {
                                    waterPriceText = filterDecimalInput(it)
                                    if (waterPriceText.isNotBlank()) waterFixedNote = ""
                                    hasUnsavedChanges = true
                                },
                                label = { Text("💧水费(元/吨)*必问") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("民电0.65" to "0.65", "电1.0" to "1.0", "电1.5" to "1.5").forEach { (lbl, v) ->
                                OutlinedButton(
                                    onClick = { electricPriceText = v; hasUnsavedChanges = true },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.height(28.dp)
                                ) { Text(lbl, fontSize = 11.5.sp) }
                            }
                            listOf("民水3.5" to "3.5", "水5.0" to "5.0").forEach { (lbl, v) ->
                                OutlinedButton(
                                    onClick = { waterPriceText = v; waterFixedNote = ""; hasUnsavedChanges = true },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.height(28.dp)
                                ) { Text(lbl, fontSize = 11.5.sp) }
                            }
                        }

                        val elec = electricPriceText.toDoubleOrNull()
                        val water = waterPriceText.toDoubleOrNull()
                        if ((elec != null && elec >= 1.3) || (water != null && water > 5.0)) {
                            Text(
                                text = "⚠️ 高价水电刺客：务必确认无最低保底吨数，且空调为新变频",
                                color = DangerRed,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }

                    // 户型与押付点选
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        PresetOptions.rentWays.forEach { item ->
                            FilterChip(
                                selected = rentWay == item,
                                onClick = { rentWay = item; hasUnsavedChanges = true },
                                label = { Text(item, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = YiJuPrimarySoft,
                                    selectedLabelColor = YiJuPrimary
                                )
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        PresetOptions.depositWays.forEach { item ->
                            FilterChip(
                                selected = depositWay == item,
                                onClick = { depositWay = item; hasUnsavedChanges = true },
                                label = { Text(item, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = YiJuPrimarySoft,
                                    selectedLabelColor = YiJuPrimary
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF1F5F9))

                    // 电梯/步梯 + 纯滑块选楼层（零键盘弹出）
                    FloorSliderSelector(
                        hasElevator = hasElevator,
                        floorNumber = floorNumber,
                        onElevatorChange = { hasElevator = it; hasUnsavedChanges = true },
                        onFloorChange = { floorNumber = it; hasUnsavedChanges = true }
                    )
                }
            }

            // ④ 全页唯一的「单题极简提示卡」（每次仅显1个问题，点换一题切换）
            SingleQuestionPromptCard(
                allSortedQuestions = PitfallQuestionBank.getAllSortedQuestions(customQuestions),
                dismissedIdsForCurrentHouse = dismissedQuestionIds,
                questionMarks = questionMarks,
                onNextQuestion = { qId -> dismissedQuestionIds = dismissedQuestionIds + qId },
                onResetQuestions = { dismissedQuestionIds = emptySet() },
                onMarkQuestionState = { qId, st -> questionMarks[qId] = st; hasUnsavedChanges = true },
                onAddCustomQuestion = { text ->
                    scope.launch { repository.addCustomQuestion(QuestionZone.COST, text, "") }
                },
                onDeleteCustomQuestion = { qId ->
                    scope.launch { repository.deleteCustomQuestion(qId) }
                }
            )

            // ⑤ 房东电话与现场初评
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = landlordPhone,
                            onValueChange = { landlordPhone = it; hasUnsavedChanges = true },
                            label = { Text("房东电话") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = landlordWechat,
                            onValueChange = { landlordWechat = it; hasUnsavedChanges = true },
                            label = { Text("微信号(选填)") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    // 现场初评三选一（二评与终评收在详情复盘页）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("初评：", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        FirstRating.entries.forEach { opt ->
                            FilterChip(
                                selected = firstRatingName == opt.name,
                                onClick = { firstRatingName = opt.name; hasUnsavedChanges = true },
                                label = { Text("${opt.emoji} ${opt.label}", fontSize = 12.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = YiJuPrimarySoft,
                                    selectedLabelColor = YiJuPrimary
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = freeNote,
                        onValueChange = { freeNote = it; hasUnsavedChanges = true },
                        label = { Text("简短备注（选填）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (previewPhotoIndex != null) {
        ZoomablePhotoViewerDialog(
            photos = photos,
            initialIndex = previewPhotoIndex ?: 0,
            onDismiss = { previewPhotoIndex = null },
            onPhotosModified = { updated ->
                photos.clear()
                photos.addAll(updated)
                hasUnsavedChanges = true
            }
        )
    }

    // 水电单价未填保存前简洁提醒
    if (showUtilityMissingDialog) {
        AlertDialog(
            onDismissRequest = { showUtilityMissingDialog = false },
            icon = { Icon(Icons.Default.WarningAmber, contentDescription = null, tint = DangerRed) },
            title = { Text("水电单价还没记！") },
            text = { Text("趁房东在旁，建议先问清「水多少钱一吨、电多少钱一度」再保存。") },
            confirmButton = {
                Button(
                    onClick = {
                        showUtilityMissingDialog = false
                        runCatching { electricFocusRequester.requestFocus() }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary)
                ) { Text("去补填水电") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showUtilityMissingDialog = false
                    performSaveHouse()
                }) { Text("暂未问到，先保存", color = DangerRed) }
            }
        )
    }

    if (showDiscardConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirmDialog = false },
            title = { Text("放弃当前记录？") },
            text = { Text("退出将丢弃当前未保存的内容与正在录制的音频。") },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardConfirmDialog = false
                        checkAndSave()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary)
                ) { Text("去保存") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDiscardConfirmDialog = false
                    AudioRecordManager.cancelAndDiscard(context)
                    onNavigateBack()
                }) { Text("放弃退出", color = DangerRed) }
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
