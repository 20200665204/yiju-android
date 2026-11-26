package com.yiju.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.yiju.app.data.FinalRating
import com.yiju.app.data.FirstRating
import com.yiju.app.data.HousePhoto
import com.yiju.app.data.SecondRating
import com.yiju.app.ui.theme.PurpleAccent
import com.yiju.app.ui.theme.PurpleAccentSoft
import com.yiju.app.ui.theme.SuccessGreen
import com.yiju.app.ui.theme.SuccessGreenSoft
import com.yiju.app.ui.theme.WarningAmber
import com.yiju.app.ui.theme.WarningAmberSoft
import com.yiju.app.ui.theme.YiJuPrimary
import com.yiju.app.ui.theme.YiJuPrimarySoft
import java.io.File
import kotlin.math.roundToInt

/**
 * v2.0 极简版：合并为一处的「看房实拍」横向连拍画廊（不再拆分楼下/房间/卫生间格子）
 */
@Composable
fun UnifiedPhotoStrip(
    photos: List<HousePhoto>,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onPreviewPhoto: (Int) -> Unit,
    onRemovePhoto: (HousePhoto) -> Unit,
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
            // 首位常驻拍照大入口，随手多拍几张（楼下、卧室、厨卫排在一起）
            item {
                Surface(
                    onClick = onTakePhotoClick,
                    color = YiJuPrimarySoft.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, YiJuPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.size(width = if (photos.isEmpty()) 160.dp else 94.dp, height = 94.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Icon(
                            Icons.Default.AddAPhoto,
                            contentDescription = null,
                            tint = YiJuPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (photos.isEmpty()) "点此连拍看房照" else "再拍一张",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = YiJuPrimary
                        )
                    }
                }
            }

            itemsIndexed(photos) { index, photo ->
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

/**
 * v2.0 极简版：电梯/步梯切换 + 免弹键盘的纯滑块楼层选择器
 * 选步梯自动聚焦 1~9 楼（一拉即准），选电梯自动切换 1~35 楼，附带 [-][+] 精准微调键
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
 * 详情复盘页专属的三阶演进评级面板（初评 -> 二评朋友商议 -> 终评砍价）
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

            // 1. 现场初评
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

            // 2. 朋友商议二评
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

            // 3. 终评砍价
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
 * 全屏双指缩放 + 左右滑动看图器
 */
@Composable
fun ZoomablePhotoViewerDialog(
    photos: List<HousePhoto>,
    initialIndex: Int,
    onDismiss: () -> Unit
) {
    if (photos.isEmpty()) return

    val safeIndex = initialIndex.coerceIn(0, photos.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeIndex, pageCount = { photos.size })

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
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val photo = photos[page]
                var scale by remember(page) { mutableFloatStateOf(1f) }
                var offset by remember(page) { mutableStateOf(Offset.Zero) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(page) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.5f
                                    }
                                },
                                onTap = {
                                    if (scale <= 1.05f) onDismiss()
                                }
                            )
                        }
                        .pointerInput(page) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 4.5f)
                                scale = newScale
                                if (newScale <= 1.02f) offset = Offset.Zero else offset += pan
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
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
                }
            }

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
                        text = "${pagerState.currentPage + 1} / ${photos.size}",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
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

            Text(
                text = "左右滑动翻页 · 双指或双击缩放",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 11.5.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
            )
        }
    }
}
