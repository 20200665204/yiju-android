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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.yiju.app.data.PhotoZone
import com.yiju.app.data.SecondRating
import com.yiju.app.ui.theme.PurpleAccent
import com.yiju.app.ui.theme.PurpleAccentSoft
import com.yiju.app.ui.theme.SuccessGreen
import com.yiju.app.ui.theme.SuccessGreenSoft
import com.yiju.app.ui.theme.YiJuPrimary
import com.yiju.app.ui.theme.YiJuPrimarySoft
import java.io.File

/**
 * 传统表单模式的独立部位拍照格子（支持连拍多张、相册补选、点击全屏放大、单张删除）
 */
@Composable
fun PhotoZoneCard(
    zone: PhotoZone,
    photos: List<HousePhoto>,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onPreviewPhoto: (HousePhoto) -> Unit,
    onRemovePhoto: (HousePhoto) -> Unit,
    modifier: Modifier = Modifier
) {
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${zone.emoji} ${zone.label}（已拍 ${photos.size} 张）",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = zone.hint,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onPickGalleryClick,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("相册", fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onTakePhotoClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("拍照", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (photos.isEmpty()) {
                // 空态大触控格：点击整块区域直接打开相机拍摄该部位
                Surface(
                    onClick = onTakePhotoClick,
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddAPhoto,
                            contentDescription = null,
                            tint = YiJuPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "点此拍摄「${zone.label}」（支持系统相机广角）",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(photos) { _, photo ->
                        Box(
                            modifier = Modifier
                                .size(104.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPreviewPhoto(photo) }
                        ) {
                            AsyncImage(
                                model = File(photo.filePath),
                                contentDescription = zone.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                onClick = { onRemovePhoto(photo) },
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.62f),
                                contentColor = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "移除照片",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 末尾快捷继续加拍格
                    item {
                        Surface(
                            onClick = onTakePhotoClick,
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                            modifier = Modifier.size(104.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = YiJuPrimary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("再拍一张", fontSize = 12.sp, color = YiJuPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 三阶决策漏斗评级组件（初评现场直觉 -> 二评朋友商议 -> 终评复看砍价）
 * 在现场新建表单时可默认折叠二评/终评减轻干扰；在详情页与朋友复盘时默认全部展开随手点选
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
    expandLaterStagesByDefault: Boolean,
    onFirstRatingChange: (FirstRating) -> Unit,
    onSecondRatingChange: (SecondRating) -> Unit,
    onDiscussNoteChange: (String) -> Unit,
    onFinalRatingChange: (FinalRating) -> Unit,
    onFinalBargainPriceChange: (String) -> Unit,
    onFinalBargainTermsChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdvancedStages by remember {
        mutableStateOf(
            expandLaterStagesByDefault ||
                secondRating != SecondRating.PENDING ||
                finalRating != FinalRating.NONE ||
                discussNote.isNotBlank()
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "🎯 多轮意向定级（决策漏斗）",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "现场先给第一眼直觉初评；回家和朋友算完总账再做二评与砍价终评",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 阶段一：现场直觉初评
            Text(
                text = "① 一评 · 看房现场直觉",
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                color = YiJuPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FirstRating.entries.forEach { option ->
                    val selected = firstRating == option
                    FilterChip(
                        selected = selected,
                        onClick = { onFirstRatingChange(option) },
                        label = {
                            Text(
                                text = "${option.emoji} ${option.label}",
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = YiJuPrimarySoft,
                            selectedLabelColor = YiJuPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (!showAdvancedStages) {
                TextButton(
                    onClick = { showAdvancedStages = true },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.ExpandMore, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("展开「② 朋友商议二评 & ③ 复看砍价终评」")
                }
            } else {
                if (!expandLaterStagesByDefault) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAdvancedStages = false }) {
                            Icon(Icons.Default.ExpandLess, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("收起后续评级", fontSize = 12.sp)
                        }
                    }
                }

                // 阶段二：回家与朋友/家人商议复评
                Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "② 二评 · 回家算总账 & 和朋友商量结论",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = SuccessGreen
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SecondRating.entries.forEach { option ->
                                val selected = secondRating == option
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSecondRatingChange(option) },
                                    label = {
                                        Text(
                                            text = "${option.emoji} ${option.label}",
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SuccessGreenSoft,
                                        selectedLabelColor = SuccessGreen
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = discussNote,
                            onValueChange = onDiscussNoteChange,
                            label = { Text("💬 朋友/家人参谋意见 & 纠结点") },
                            placeholder = { Text("如：朋友提醒1.5电费夏天太贵；或算完总价性价比第一！") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 1,
                            maxLines = 3
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 阶段三：决胜轮（夜看复查 + 砍价定夺）
                Surface(
                    color = Color(0xFFFAF5FF),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "③ 终评 · 复看(夜看噪音) & 砍价定夺决胜轮",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = PurpleAccent
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FinalRating.entries.forEach { option ->
                                val selected = finalRating == option
                                FilterChip(
                                    selected = selected,
                                    onClick = { onFinalRatingChange(option) },
                                    label = {
                                        Text(
                                            text = "${option.emoji} ${option.label}",
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PurpleAccentSoft,
                                        selectedLabelColor = PurpleAccent
                                    )
                                )
                            }
                        }

                        if (finalRating == FinalRating.TO_REVISIT || finalRating == FinalRating.READY_SIGN) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = finalBargainPriceText,
                                    onValueChange = { v -> onFinalBargainPriceChange(v.filter { it.isDigit() }) },
                                    label = { Text("砍后底价(元/月)") },
                                    placeholder = { Text("如 1650") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(0.42f)
                                )
                                OutlinedTextField(
                                    value = finalBargainTerms,
                                    onValueChange = onFinalBargainTermsChange,
                                    label = { Text("谈妥条件") },
                                    placeholder = { Text("如 包管理费+免租3天") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.58f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 全屏双指缩放 + 左右滑动看图器（方便放大看清招租牌电话、空调能效贴纸、墙角霉点）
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
                                if (newScale <= 1.02f) {
                                    offset = Offset.Zero
                                } else {
                                    offset += pan
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = File(photo.filePath),
                        contentDescription = photo.zone.label,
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

            // 顶部返回与部位指示栏
            val currentPhoto = photos[pagerState.currentPage]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "${currentPhoto.zone.emoji} ${currentPhoto.zone.label}  ·  ${pagerState.currentPage + 1} / ${photos.size}",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.6f),
                    contentColor = Color.White,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, contentDescription = "关闭")
                    }
                }
            }

            // 底部提示
            Text(
                text = "左右滑动切换照片 · 双击或双指捏合放大看细节",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
            )
        }
    }
}
