package com.yiju.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.yiju.app.data.FinalRating
import com.yiju.app.data.FirstRating
import com.yiju.app.data.HousePhoto
import com.yiju.app.data.SecondRating
import com.yiju.app.ui.theme.DangerRed
import com.yiju.app.ui.theme.PurpleAccent
import com.yiju.app.ui.theme.PurpleAccentSoft
import com.yiju.app.ui.theme.SuccessGreen
import com.yiju.app.ui.theme.SuccessGreenSoft
import com.yiju.app.ui.theme.WarningAmber
import com.yiju.app.ui.theme.WarningAmberSoft
import com.yiju.app.ui.theme.YiJuPrimary
import com.yiju.app.ui.theme.YiJuPrimarySoft
import com.yiju.app.util.ImageStorageHelper
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 统一「看房实拍」横向连拍画廊（支持显示封面标识与单图备注）
 */
@Composable
fun UnifiedPhotoStrip(
    photos: List<HousePhoto>,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onPreviewPhoto: (Int) -> Unit,
    onRemovePhoto: ((HousePhoto) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "📷 看房实拍（${photos.size}张）",
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onPickGalleryClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("从相册选", fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Surface(
                    onClick = onTakePhotoClick,
                    color = YiJuPrimarySoft.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, YiJuPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.size(width = if (photos.isEmpty()) 156.dp else 94.dp, height = 94.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = YiJuPrimary, modifier = Modifier.size(25.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (photos.isEmpty()) "点此连拍看房照" else "补拍",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = YiJuPrimary
                        )
                    }
                }
            }

            itemsIndexed(photos, key = { _, p -> p.filePath + p.caption }) { index, photo ->
                Box(
                    modifier = Modifier
                        .size(94.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPreviewPhoto(index) }
                ) {
                    AsyncImage(
                        model = File(photo.filePath),
                        contentDescription = "看房照片",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (index == 0 && photos.size > 1) {
                        Surface(
                            color = YiJuPrimary.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(bottomEnd = 8.dp),
                            modifier = Modifier.align(Alignment.TopStart)
                        ) {
                            Text(
                                text = "封面",
                                color = Color.White,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }

                    if (photo.caption.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.58f))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = photo.caption,
                                color = Color.White,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (onRemovePhoto != null) {
                        Surface(
                            onClick = { onRemovePhoto(photo) },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.6f),
                            contentColor = Color.White,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Close, contentDescription = "删除", modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 电梯/步梯切换 + 免弹键盘的纯滑块楼层选择器
 */
@Composable
fun FloorSliderSelector(
    hasElevator: Boolean,
    floorNumber: Int,
    onElevatorChange: (Boolean) -> Unit,
    onFloorChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val maxFloor = if (hasElevator) 35 else 9
    val clampedFloor = floorNumber.coerceIn(1, maxFloor)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = hasElevator,
                onClick = { onElevatorChange(true) },
                label = { Text("🛗 电梯", fontSize = 13.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = YiJuPrimarySoft,
                    selectedLabelColor = YiJuPrimary
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
            FilterChip(
                selected = !hasElevator,
                onClick = {
                    onElevatorChange(false)
                    if (floorNumber > 9) onFloorChange(6)
                },
                label = { Text("🪜 步梯", fontSize = 13.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = WarningAmberSoft,
                    selectedLabelColor = WarningAmber
                )
            )
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                color = if (!hasElevator && clampedFloor >= 5) WarningAmberSoft else YiJuPrimarySoft,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "${if (hasElevator) "电梯" else "步梯"} $clampedFloor 楼",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = if (!hasElevator && clampedFloor >= 5) WarningAmber else YiJuPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedIconButton(
                onClick = { if (clampedFloor > 1) onFloorChange(clampedFloor - 1) },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Default.Remove, contentDescription = "减一层", modifier = Modifier.size(16.dp))
            }

            Slider(
                value = clampedFloor.toFloat(),
                onValueChange = { v -> onFloorChange(v.roundToInt().coerceIn(1, maxFloor)) },
                valueRange = 1f..maxFloor.toFloat(),
                steps = (maxFloor - 2).coerceAtLeast(0),
                colors = SliderDefaults.colors(
                    thumbColor = YiJuPrimary,
                    activeTrackColor = YiJuPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )

            OutlinedIconButton(
                onClick = { if (clampedFloor < maxFloor) onFloorChange(clampedFloor + 1) },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "加一层", modifier = Modifier.size(16.dp))
            }
        }
    }
}

/**
 * 详情复盘页专属的三阶演进评级面板
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeStageRatingPanel(
    firstRating: FirstRating,
    secondRating: SecondRating,
    discussNote: String,
    finalRating: FinalRating,
    finalBargainPriceText: String,
    finalBargainTerms: String,
    onFirstRatingChange: (FirstRating) -> Unit,
    onSecondRatingChange: (SecondRating) -> Unit,
    onDiscussNoteChange: (String) -> Unit,
    onFinalRatingChange: (FinalRating) -> Unit,
    onFinalBargainPriceChange: (String) -> Unit,
    onFinalBargainTermsChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "🎯 多轮评级（点击即自动存档）",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Column {
                Text("① 现场初评", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FirstRating.entries.forEach { opt ->
                        FilterChip(
                            selected = firstRating == opt,
                            onClick = { onFirstRatingChange(opt) },
                            label = { Text("${opt.emoji} ${opt.label}", fontSize = 12.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = YiJuPrimarySoft,
                                selectedLabelColor = YiJuPrimary
                            )
                        )
                    }
                }
            }

            Column {
                Text("② 朋友商量二次评级", fontSize = 12.sp, color = SuccessGreen, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondRating.entries.forEach { opt ->
                        FilterChip(
                            selected = secondRating == opt,
                            onClick = { onSecondRatingChange(opt) },
                            label = { Text("${opt.emoji} ${opt.label}", fontSize = 12.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SuccessGreenSoft,
                                selectedLabelColor = SuccessGreen
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = discussNote,
                    onValueChange = onDiscussNoteChange,
                    placeholder = { Text("商量意见（如：水电太贵劝退 / 性价比最高）", fontSize = 12.5.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column {
                Text("③ 复看与砍价终评", fontSize = 12.sp, color = PurpleAccent, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FinalRating.entries.forEach { opt ->
                        FilterChip(
                            selected = finalRating == opt,
                            onClick = { onFinalRatingChange(opt) },
                            label = { Text("${opt.emoji} ${opt.label}", fontSize = 12.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PurpleAccentSoft,
                                selectedLabelColor = PurpleAccent
                            )
                        )
                    }
                }
                if (finalRating == FinalRating.TO_REVISIT || finalRating == FinalRating.READY_SIGN) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = finalBargainPriceText,
                            onValueChange = { v -> onFinalBargainPriceChange(v.filter { it.isDigit() }) },
                            label = { Text("砍后价(元)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.4f)
                        )
                        OutlinedTextField(
                            value = finalBargainTerms,
                            onValueChange = onFinalBargainTermsChange,
                            label = { Text("谈妥条件") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 系统相册级全屏看图与直接编辑组件
 * 1. 支持双指捏合 / 双击缩放（1x ~ 4.5x）。
 * 2. 放大状态下拖到当前图片左/右真实显示边缘后继续滑动，事件无缝移交给外层 HorizontalPager 直接切换上/下一张！
 * 3. 支持在看图页直接执行后续编辑：设为封面、顺时针旋转 90°、红笔涂鸦圈重点、单图备注、直接删除。
 */
@Composable
fun ZoomablePhotoViewerDialog(
    photos: List<HousePhoto>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    onPhotosModified: ((List<HousePhoto>) -> Unit)? = null
) {
    if (photos.isEmpty()) {
        onDismiss()
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val safeIndex = initialIndex.coerceIn(0, photos.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeIndex, pageCount = { photos.size })

    var isDrawingMode by remember { mutableStateOf(false) }
    val completedStrokes = remember { mutableStateListOf<List<Pair<Float, Float>>>() }
    val activeStrokePoints = remember { mutableStateListOf<Pair<Float, Float>>() }
    var isProcessingEdit by remember { mutableStateOf(false) }

    var showCaptionDialog by remember { mutableStateOf(false) }
    var captionInput by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // 切换页面时退出涂鸦草稿
    LaunchedEffect(pagerState.settledPage) {
        isDrawingMode = false
        completedStrokes.clear()
        activeStrokePoints.clear()
    }

    val currentIdx = pagerState.currentPage.coerceIn(0, photos.lastIndex)
    val currentPhoto = photos[currentIdx]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isDrawingMode,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val photo = photos[page]
                var scale by remember(page, photo.filePath) { mutableFloatStateOf(1f) }
                var offset by remember(page, photo.filePath) { mutableStateOf(Offset.Zero) }
                var containerSize by remember { mutableStateOf(IntSize.Zero) }

                // 当翻到别的照片后，自动将离开视野的本页复位为 1x，确保往回翻时干净整洁
                LaunchedEffect(pagerState.settledPage) {
                    if (pagerState.settledPage != page && scale != 1f) {
                        scale = 1f
                        offset = Offset.Zero
                    }
                }

                // 读取图片宽高比，用于精确计算放大后的左右真实边缘以及涂鸦坐标映射
                val imgAspect = remember(photo.filePath) {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(photo.filePath, opts)
                    if (opts.outWidth > 0 && opts.outHeight > 0) {
                        opts.outWidth.toFloat() / opts.outHeight.toFloat()
                    } else 0.75f
                }

                // 计算 ContentScale.Fit 在当前容器中实际渲染出来的图像宽高（1x 基准）
                val fittedRect = remember(containerSize, imgAspect) {
                    if (containerSize.width <= 0 || containerSize.height <= 0) {
                        0f to 0f
                    } else {
                        val cw = containerSize.width.toFloat()
                        val ch = containerSize.height.toFloat()
                        if (cw / ch > imgAspect) {
                            (ch * imgAspect) to ch
                        } else {
                            cw to (cw / imgAspect)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { containerSize = it }
                        .pointerInput(page, photo.filePath, isDrawingMode) {
                            if (isDrawingMode) return@pointerInput
                            detectTapGestures(
                                onDoubleTap = { tapPos ->
                                    if (scale > 1.15f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        val targetScale = 2.6f
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val baseW = fittedRect.first.takeIf { it > 0f } ?: size.width.toFloat()
                                        val baseH = fittedRect.second.takeIf { it > 0f } ?: size.height.toFloat()
                                        val maxX = ((baseW * targetScale - size.width) / 2f).coerceAtLeast(0f)
                                        val maxY = ((baseH * targetScale - size.height) / 2f).coerceAtLeast(0f)
                                        scale = targetScale
                                        offset = Offset(
                                            x = ((cx - tapPos.x) * (targetScale - 1f)).coerceIn(-maxX, maxX),
                                            y = ((cy - tapPos.y) * (targetScale - 1f)).coerceIn(-maxY, maxY)
                                        )
                                    }
                                },
                                onTap = {
                                    if (scale <= 1.05f && onPhotosModified == null) onDismiss()
                                }
                            )
                        }
                        .pointerInput(page, photo.filePath, isDrawingMode, fittedRect) {
                            if (isDrawingMode) return@pointerInput
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    val baseW = fittedRect.first.takeIf { it > 0f } ?: size.width.toFloat()
                                    val baseH = fittedRect.second.takeIf { it > 0f } ?: size.height.toFloat()

                                    if (pressedCount >= 2) {
                                        // 双指捏合缩放：完全接管
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        val newScale = (scale * zoomChange).coerceIn(1f, 4.5f)
                                        val maxX = ((baseW * newScale - size.width) / 2f).coerceAtLeast(0f)
                                        val maxY = ((baseH * newScale - size.height) / 2f).coerceAtLeast(0f)
                                        scale = newScale
                                        offset = if (newScale <= 1.02f) {
                                            Offset.Zero
                                        } else {
                                            Offset(
                                                x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                                y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                            )
                                        }
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    } else if (pressedCount == 1 && scale > 1.02f) {
                                        // 放大状态下拖动：未到边缘时平移看细节；一旦滑到左/右真实边缘继续滑，不消费事件直接移交给 HorizontalPager 无缝切下一张！
                                        val panChange = event.calculatePan()
                                        val maxX = ((baseW * scale - size.width) / 2f).coerceAtLeast(0f)
                                        val maxY = ((baseH * scale - size.height) / 2f).coerceAtLeast(0f)

                                        val atLeftEdgeSwipingRight =
                                            offset.x >= maxX - 2f && panChange.x > 0.5f && abs(panChange.x) >= abs(panChange.y) * 0.7f
                                        val atRightEdgeSwipingLeft =
                                            offset.x <= -maxX + 2f && panChange.x < -0.5f && abs(panChange.x) >= abs(panChange.y) * 0.7f

                                        if (!atLeftEdgeSwipingRight && !atRightEdgeSwipingLeft) {
                                            offset = Offset(
                                                x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                                y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                            )
                                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                                        } else {
                                            // 到达图片边缘，放行水平滑动事件给 HorizontalPager 直接切换相邻照片！
                                            offset = Offset(
                                                x = offset.x.coerceIn(-maxX, maxX),
                                                y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                            )
                                        }
                                    }
                                    // scale == 1f 单指滑动时：完全不拦截，HorizontalPager 100% 原生丝滑翻页
                                } while (event.changes.any { it.pressed })
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // 进入红笔涂鸦时自动恢复 1x 对齐真实像素画布
                    LaunchedEffect(isDrawingMode) {
                        if (isDrawingMode) {
                            scale = 1f
                            offset = Offset.Zero
                        }
                    }

                    AsyncImage(
                        model = File(photo.filePath),
                        contentDescription = "看房大图",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )

                    // 红笔涂鸦圈重点画布层
                    if (isDrawingMode && page == currentIdx && fittedRect.first > 0f && fittedRect.second > 0f) {
                        val imgLeft = (containerSize.width - fittedRect.first) / 2f
                        val imgTop = (containerSize.height - fittedRect.second) / 2f
                        val imgW = fittedRect.first
                        val imgH = fittedRect.second

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(photo.filePath) {
                                    detectDragGestures(
                                        onDragStart = { startOffset ->
                                            activeStrokePoints.clear()
                                            val nx = ((startOffset.x - imgLeft) / imgW).coerceIn(0f, 1f)
                                            val ny = ((startOffset.y - imgTop) / imgH).coerceIn(0f, 1f)
                                            activeStrokePoints.add(nx to ny)
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val nx = ((change.position.x - imgLeft) / imgW).coerceIn(0f, 1f)
                                            val ny = ((change.position.y - imgTop) / imgH).coerceIn(0f, 1f)
                                            activeStrokePoints.add(nx to ny)
                                        },
                                        onDragEnd = {
                                            if (activeStrokePoints.isNotEmpty()) {
                                                completedStrokes.add(activeStrokePoints.toList())
                                                activeStrokePoints.clear()
                                            }
                                        }
                                    )
                                }
                        ) {
                            val strokeWidthPx = (min(imgW, imgH) * 0.009f).coerceAtLeast(6f)
                            val strokeStyle = Stroke(
                                width = strokeWidthPx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )

                            fun drawNormalizedList(pts: List<Pair<Float, Float>>) {
                                if (pts.size >= 2) {
                                    val p = Path()
                                    p.moveTo(imgLeft + pts[0].first * imgW, imgTop + pts[0].second * imgH)
                                    for (i in 1 until pts.size) {
                                        p.lineTo(imgLeft + pts[i].first * imgW, imgTop + pts[i].second * imgH)
                                    }
                                    drawPath(p, color = DangerRed, style = strokeStyle)
                                }
                            }

                            completedStrokes.forEach { drawNormalizedList(it) }
                            drawNormalizedList(activeStrokePoints)
                        }
                    }
                }
            }

            // 顶部状态栏：页码 + 封面标识 + 关闭按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = buildString {
                            append("${currentIdx + 1} / ${photos.size}")
                            if (currentIdx == 0) append(" · 封面")
                            if (currentPhoto.caption.isNotBlank()) append(" · ${currentPhoto.caption}")
                        },
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.6f),
                    contentColor = Color.White,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, contentDescription = "关闭")
                    }
                }
            }

            // 底部：系统相册级直接编辑栏
            if (onPhotosModified != null) {
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    if (isDrawingMode) {
                        // 涂鸦标注子栏
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                onClick = {
                                    isDrawingMode = false
                                    completedStrokes.clear()
                                    activeStrokePoints.clear()
                                }
                            ) {
                                Text("取消", color = Color.White)
                            }

                            TextButton(
                                enabled = completedStrokes.isNotEmpty(),
                                onClick = {
                                    if (completedStrokes.isNotEmpty()) {
                                        completedStrokes.removeAt(completedStrokes.lastIndex)
                                    }
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("撤销", color = Color.White)
                            }

                            Button(
                                enabled = completedStrokes.isNotEmpty() && !isProcessingEdit,
                                onClick = {
                                    isProcessingEdit = true
                                    val strokesSnapshot = completedStrokes.toList()
                                    scope.launch {
                                        val newPath = ImageStorageHelper.burnAnnotationsOntoPhoto(
                                            context,
                                            currentPhoto.filePath,
                                            strokesSnapshot
                                        )
                                        isProcessingEdit = false
                                        if (newPath != null) {
                                            val updated = photos.toMutableList()
                                            updated[currentIdx] = currentPhoto.copy(filePath = newPath)
                                            onPhotosModified(updated)
                                        }
                                        isDrawingMode = false
                                        completedStrokes.clear()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("保存圈注")
                            }
                        }
                    } else {
                        // 常规看图编辑工具栏
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ViewerActionItem(
                                icon = if (currentIdx == 0) Icons.Default.Star else Icons.Default.StarBorder,
                                label = if (currentIdx == 0) "已是封面" else "设为封面",
                                tint = if (currentIdx == 0) Color(0xFFFBBF24) else Color.White,
                                onClick = {
                                    if (currentIdx > 0) {
                                        val updated = photos.toMutableList()
                                        val picked = updated.removeAt(currentIdx)
                                        updated.add(0, picked)
                                        onPhotosModified(updated)
                                        scope.launch { pagerState.scrollToPage(0) }
                                    }
                                }
                            )

                            ViewerActionItem(
                                icon = Icons.Default.RotateRight,
                                label = "旋转90°",
                                onClick = {
                                    if (!isProcessingEdit) {
                                        isProcessingEdit = true
                                        scope.launch {
                                            val rotatedPath = ImageStorageHelper.rotatePhoto90Degrees(
                                                context,
                                                currentPhoto.filePath
                                            )
                                            isProcessingEdit = false
                                            if (rotatedPath != null) {
                                                val updated = photos.toMutableList()
                                                updated[currentIdx] = currentPhoto.copy(filePath = rotatedPath)
                                                onPhotosModified(updated)
                                            }
                                        }
                                    }
                                }
                            )

                            ViewerActionItem(
                                icon = Icons.Default.Brush,
                                label = "圈重点",
                                onClick = {
                                    completedStrokes.clear()
                                    activeStrokePoints.clear()
                                    isDrawingMode = true
                                }
                            )

                            ViewerActionItem(
                                icon = Icons.Default.EditNote,
                                label = "图备注",
                                onClick = {
                                    captionInput = currentPhoto.caption
                                    showCaptionDialog = true
                                }
                            )

                            ViewerActionItem(
                                icon = Icons.Default.DeleteOutline,
                                label = "删除",
                                tint = Color(0xFFFCA5A5),
                                onClick = { showDeleteConfirm = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCaptionDialog) {
        AlertDialog(
            onDismissRequest = { showCaptionDialog = false },
            title = { Text("照片短备注") },
            text = {
                OutlinedTextField(
                    value = captionInput,
                    onValueChange = { captionInput = it },
                    placeholder = { Text("如：主卧朝南 / 空调能效 / 电表底数") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val updated = photos.toMutableList()
                    updated[currentIdx] = currentPhoto.copy(caption = captionInput.trim())
                    onPhotosModified?.invoke(updated)
                    showCaptionDialog = false
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showCaptionDialog = false }) { Text("取消") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除这张照片？") },
            text = { Text("删除后不可恢复。") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        val updated = photos.toMutableList()
                        updated.removeAt(currentIdx)
                        onPhotosModified?.invoke(updated)
                        if (updated.isEmpty()) onDismiss()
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

@Composable
private fun ViewerActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, color = tint, fontSize = 11.sp)
    }
}
