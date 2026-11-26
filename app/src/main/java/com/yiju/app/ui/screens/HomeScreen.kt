package com.yiju.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.yiju.app.data.FinalRating
import com.yiju.app.data.FirstRating
import com.yiju.app.data.HouseRecord
import com.yiju.app.data.HouseRepository
import com.yiju.app.data.SecondRating
import com.yiju.app.data.UtilityWarningLevel
import com.yiju.app.ui.theme.DangerRed
import com.yiju.app.ui.theme.DangerRedSoft
import com.yiju.app.ui.theme.PurpleAccent
import com.yiju.app.ui.theme.PurpleAccentSoft
import com.yiju.app.ui.theme.SuccessGreen
import com.yiju.app.ui.theme.SuccessGreenSoft
import com.yiju.app.ui.theme.WarningAmber
import com.yiju.app.ui.theme.WarningAmberSoft
import com.yiju.app.ui.theme.YiJuPrimary
import com.yiju.app.ui.theme.YiJuPrimarySoft
import com.yiju.app.util.NavigationAndContactHelper
import java.io.File

private enum class QuickFilter(val label: String) {
    ALL("全部"),
    NEEDS_DISCUSS("👀 待商量"),
    TOP_PICK("🏆 二评首选"),
    FINAL_SIGN("🔥 终评决胜"),
    UTILITY_MISSING("❗ 水电未填"),
    ELIMINATED("已淘汰")
}

private enum class SortMode(val label: String) {
    LATEST("最新看房"),
    RECOMMENDED("意向最高"),
    RENT_ASC("租金最低"),
    TOTAL_ASC("含杂费最低")
}

@Composable
fun HomeScreen(
    repository: HouseRepository,
    onAddHouseClick: () -> Unit,
    onHouseClick: (Long) -> Unit
) {
    val context = LocalContext.current
    val allHouses by repository.houses.collectAsState()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf(QuickFilter.ALL.name) }
    var sortName by rememberSaveable { mutableStateOf(SortMode.LATEST.name) }
    var showSortMenu by remember { mutableStateOf(false) }

    val activeFilter = QuickFilter.entries.firstOrNull { it.name == filterName } ?: QuickFilter.ALL
    val activeSort = SortMode.entries.firstOrNull { it.name == sortName } ?: SortMode.LATEST

    val filteredHouses = remember(allHouses, searchQuery, activeFilter, activeSort) {
        val q = searchQuery.trim().lowercase()
        allHouses
            .filter { h ->
                if (q.isNotEmpty()) {
                    val pool = "${h.addressDetail} ${h.gpsAddress} ${h.rentWay} ${h.discussNote} ${h.freeNote}".lowercase()
                    if (!pool.contains(q)) return@filter false
                }
                when (activeFilter) {
                    QuickFilter.ALL -> true
                    QuickFilter.NEEDS_DISCUSS -> h.needsFriendDiscussion
                    QuickFilter.TOP_PICK -> h.secondRating == SecondRating.TOP_PICK && !h.isEliminated
                    QuickFilter.FINAL_SIGN -> h.finalRating == FinalRating.TO_REVISIT || h.finalRating == FinalRating.READY_SIGN
                    QuickFilter.UTILITY_MISSING -> !h.isUtilityVerified
                    QuickFilter.ELIMINATED -> h.isEliminated
                }
            }
            .let { list ->
                when (activeSort) {
                    SortMode.LATEST -> list.sortedByDescending { it.createdAt }
                    SortMode.RECOMMENDED -> list.sortedByDescending { it.recommendationScore }
                    SortMode.RENT_ASC -> list.sortedBy { it.effectiveMonthlyRent.takeIf { r -> r > 0 } ?: Int.MAX_VALUE }
                    SortMode.TOTAL_ASC -> list.sortedBy { it.monthlyFixedTotal.takeIf { c -> c > 0 } ?: Int.MAX_VALUE }
                }
            }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddHouseClick,
                containerColor = YiJuPrimary,
                contentColor = Color.White,
                modifier = Modifier.navigationBarsPadding(),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("新增看房", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // 极简清爽顶栏
            Surface(color = Color.White, shadowElevation = 1.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "意居",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = YiJuPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "已看 ${allHouses.size} 套",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )

                        Box {
                            Surface(
                                onClick = { showSortMenu = true },
                                color = Color(0xFFF1F5F9),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(activeSort.label, fontSize = 12.sp)
                                }
                            }
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                SortMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(mode.label) },
                                        onClick = { sortName = mode.name; showSortMenu = false }
                                    )
                                }
                            }
                        }
                    }

                    if (allHouses.size >= 2 || searchQuery.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("搜地址、户型或备注…", fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "清空", modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFFF8FAFC),
                                unfocusedContainerColor = Color(0xFFF8FAFC),
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (allHouses.isEmpty()) {
                EmptyMinimalState(onAddHouseClick = onAddHouseClick)
            } else {
                // 单排清爽筛选
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(QuickFilter.entries) { f ->
                        FilterChip(
                            selected = activeFilter == f,
                            onClick = { filterName = f.name },
                            label = { Text(f.label, fontSize = 12.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = YiJuPrimarySoft,
                                selectedLabelColor = YiJuPrimary
                            )
                        )
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredHouses, key = { it.id }) { house ->
                        MinimalHouseCard(
                            house = house,
                            onClick = { onHouseClick(house.id) },
                            onNavigate = { NavigationAndContactHelper.openMapNavigation(context, house) },
                            onDial = { NavigationAndContactHelper.dialPhoneNumber(context, house.landlordPhone) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MinimalHouseCard(
    house: HouseRecord,
    onClick: () -> Unit,
    onNavigate: () -> Unit,
    onDial: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 封面图
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF1F5F9)),
                contentAlignment = Alignment.Center
            ) {
                val cover = house.coverPhotoPath
                if (cover != null) {
                    AsyncImage(
                        model = File(cover),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = Color(0xFFCBD5E1))
                }

                if (house.photos.isNotEmpty()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.58f),
                        shape = RoundedCornerShape(5.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = "${house.photos.size}张",
                            color = Color.White,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }

                if (house.audios.isNotEmpty()) {
                    Surface(
                        color = DangerRed,
                        shape = RoundedCornerShape(5.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Mic,
                            contentDescription = "含录音",
                            tint = Color.White,
                            modifier = Modifier
                                .padding(2.dp)
                                .size(11.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // 右侧核心摘要
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = house.displayTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    CompactRatingTag(house)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (house.effectiveMonthlyRent > 0) "¥${house.effectiveMonthlyRent}/月" else "租金未填",
                        color = DangerRed,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                    if (house.finalBargainPrice != null && house.finalBargainPrice > 0 && house.monthlyRent != house.finalBargainPrice) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "¥${house.monthlyRent}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = onNavigate, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Navigation, contentDescription = "导航", tint = YiJuPrimary, modifier = Modifier.size(17.dp))
                    }
                    if (house.landlordPhone.isNotBlank()) {
                        IconButton(onClick = onDial, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.Phone, contentDescription = "电话", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val floorStr = "${if (house.hasElevator) "电梯" else "步梯"}${house.floorNumber}F"
                    Text(
                        text = "${house.rentWay} · $floorStr",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    UtilityCompactText(house)
                }
            }
        }
    }
}

@Composable
private fun CompactRatingTag(house: HouseRecord) {
    val (bg, fg, label) = when {
        house.finalRating == FinalRating.READY_SIGN -> Triple(PurpleAccentSoft, PurpleAccent, "🔥拟签")
        house.finalRating == FinalRating.TO_REVISIT -> Triple(PurpleAccentSoft, PurpleAccent, "🌙复看")
        house.isEliminated -> Triple(Color(0xFFF1F5F9), Color(0xFF64748B), "淘汰")
        house.secondRating == SecondRating.TOP_PICK -> Triple(SuccessGreenSoft, SuccessGreen, "🏆首选")
        house.secondRating == SecondRating.HESITANT -> Triple(WarningAmberSoft, WarningAmber, "⚖️待定")
        house.firstRating == FirstRating.LOVE -> Triple(YiJuPrimarySoft, YiJuPrimary, "😍心动")
        else -> Triple(Color(0xFFF1F5F9), MaterialTheme.colorScheme.onSurfaceVariant, "🤔备选")
    }
    Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun UtilityCompactText(house: HouseRecord) {
    val (bg, fg) = when (house.utilityWarningLevel) {
        UtilityWarningLevel.UNVERIFIED, UtilityWarningLevel.ASSASSIN -> DangerRedSoft to DangerRed
        UtilityWarningLevel.GOOD -> SuccessGreenSoft to SuccessGreen
        UtilityWarningLevel.MODERATE -> Color(0xFFF1F5F9) to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(5.dp),
        border = if (!house.isUtilityVerified) BorderStroke(0.5.dp, DangerRed) else null
    ) {
        Text(
            text = house.utilitySummaryBadge,
            color = fg,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun EmptyMinimalState(onAddHouseClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Apartment,
            contentDescription = null,
            tint = YiJuPrimary,
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text("开始扫楼记录", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "进门开启全程录音 · 连拍看房照 · 记录水电与评级",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onAddHouseClick,
            colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("新增第一套房")
        }
    }
}
