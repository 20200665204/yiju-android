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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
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
import com.yiju.app.ui.theme.YiJuPrimaryDark
import com.yiju.app.ui.theme.YiJuPrimarySoft
import com.yiju.app.util.NavigationAndContactHelper
import java.io.File

private enum class FunnelFilter(val label: String) {
    ALL("全部房源"),
    NEEDS_DISCUSS("👀 待商量"),
    SECOND_TOP("🏆 二评首选"),
    FINAL_STAGE("🔥 终评决胜"),
    FIRST_LOVE("😍 初评心动"),
    UTILITY_MISSING("❗ 水电待问"),
    ELIMINATED("🗑️ 已淘汰")
}

private enum class RentWayFilter(val label: String) {
    ALL("全部户型"),
    SINGLE("单间"),
    ONE_BED("一室一厅"),
    TWO_PLUS("两室及以上"),
    SHARED("合租")
}

private enum class HouseSortOrder(val label: String) {
    LATEST("最新看房"),
    RECOMMENDED("意向最高优先"),
    RENT_ASC("月租从低到高"),
    TOTAL_COST_ASC("月固定总成本最低")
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
    var funnelFilterName by rememberSaveable { mutableStateOf(FunnelFilter.ALL.name) }
    var rentWayFilterName by rememberSaveable { mutableStateOf(RentWayFilter.ALL.name) }
    var sortOrderName by rememberSaveable { mutableStateOf(HouseSortOrder.LATEST.name) }
    var showSortMenu by remember { mutableStateOf(false) }

    val funnelFilter = FunnelFilter.entries.firstOrNull { it.name == funnelFilterName } ?: FunnelFilter.ALL
    val rentWayFilter = RentWayFilter.entries.firstOrNull { it.name == rentWayFilterName } ?: RentWayFilter.ALL
    val sortOrder = HouseSortOrder.entries.firstOrNull { it.name == sortOrderName } ?: HouseSortOrder.LATEST

    val filteredHouses = remember(allHouses, searchQuery, funnelFilter, rentWayFilter, sortOrder) {
        val q = searchQuery.trim().lowercase()
        allHouses
            .filter { h ->
                if (q.isNotEmpty()) {
                    val textPool = buildString {
                        append(h.addressDetail).append(' ')
                        append(h.gpsAddress).append(' ')
                        append(h.rentWay).append(' ')
                        append(h.landlordPhone).append(' ')
                        append(h.discussNote).append(' ')
                        append(h.freeNote).append(' ')
                        append(h.prosConsTags.joinToString(" "))
                    }.lowercase()
                    if (!textPool.contains(q)) return@filter false
                }

                val matchFunnel = when (funnelFilter) {
                    FunnelFilter.ALL -> true
                    FunnelFilter.NEEDS_DISCUSS -> h.needsFriendDiscussion
                    FunnelFilter.SECOND_TOP -> h.secondRating == SecondRating.TOP_PICK && !h.isEliminated
                    FunnelFilter.FINAL_STAGE -> h.finalRating == FinalRating.TO_REVISIT || h.finalRating == FinalRating.READY_SIGN
                    FunnelFilter.FIRST_LOVE -> h.firstRating == FirstRating.LOVE && !h.isEliminated
                    FunnelFilter.UTILITY_MISSING -> !h.isUtilityVerified
                    FunnelFilter.ELIMINATED -> h.isEliminated
                }
                if (!matchFunnel) return@filter false

                when (rentWayFilter) {
                    RentWayFilter.ALL -> true
                    RentWayFilter.SINGLE -> h.rentWay.contains("单间") || h.rentWay.contains("公寓")
                    RentWayFilter.ONE_BED -> h.rentWay.contains("一室")
                    RentWayFilter.TWO_PLUS -> h.rentWay.contains("两室") || h.rentWay.contains("三室")
                    RentWayFilter.SHARED -> h.rentWay.contains("合租")
                }
            }
            .let { list ->
                when (sortOrder) {
                    HouseSortOrder.LATEST -> list.sortedByDescending { it.createdAt }
                    HouseSortOrder.RECOMMENDED -> list.sortedWith(
                        compareByDescending<HouseRecord> { it.recommendationScore }
                            .thenBy { it.monthlyFixedTotal.takeIf { c -> c > 0 } ?: Int.MAX_VALUE }
                    )
                    HouseSortOrder.RENT_ASC -> list.sortedBy {
                        it.effectiveMonthlyRent.takeIf { r -> r > 0 } ?: Int.MAX_VALUE
                    }
                    HouseSortOrder.TOTAL_COST_ASC -> list.sortedBy {
                        it.monthlyFixedTotal.takeIf { c -> c > 0 } ?: Int.MAX_VALUE
                    }
                }
            }
    }

    val pendingDiscussCount = remember(allHouses) { allHouses.count { it.needsFriendDiscussion } }
    val topPickCount = remember(allHouses) {
        allHouses.count { (it.secondRating == SecondRating.TOP_PICK || it.finalRating == FinalRating.READY_SIGN) && !it.isEliminated }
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
                text = { Text("新增看房", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // 顶部渐变沉浸式头图与漏斗概览
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(YiJuPrimaryDark, YiJuPrimary)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "意居 · 实地扫楼助手",
                                color = Color.White,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "共扫 ${allHouses.size} 套  ·  待商量 $pendingDiscussCount 套  ·  晋级首选 $topPickCount 套",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 12.5.sp
                            )
                        }

                        Box {
                            Surface(
                                onClick = { showSortMenu = true },
                                color = Color.White.copy(alpha = 0.16f),
                                contentColor = Color.White,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(sortOrder.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                HouseSortOrder.entries.forEach { opt ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = opt.label,
                                                fontWeight = if (opt == sortOrder) FontWeight.Bold else FontWeight.Normal,
                                                color = if (opt == sortOrder) YiJuPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            sortOrderName = opt.name
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("搜小区/村名/路名/标签/朋友备注…", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "清空")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 第一行：多轮决策漏斗快捷筛选
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(FunnelFilter.entries) { item ->
                    val selected = funnelFilter == item
                    FilterChip(
                        selected = selected,
                        onClick = { funnelFilterName = item.name },
                        label = { Text(item.label, fontSize = 12.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = YiJuPrimarySoft,
                            selectedLabelColor = YiJuPrimary
                        )
                    )
                }
            }

            // 第二行：租住方式筛选
            LazyRow(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(RentWayFilter.entries) { item ->
                    val selected = rentWayFilter == item
                    FilterChip(
                        selected = selected,
                        onClick = { rentWayFilterName = item.name },
                        label = { Text(item.label, fontSize = 12.sp) }
                    )
                }
            }

            if (allHouses.isEmpty()) {
                EmptyWelcomeGuide(onAddHouseClick = onAddHouseClick)
            } else if (filteredHouses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("当前筛选条件下没有匹配的房源", fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = {
                            searchQuery = ""
                            funnelFilterName = FunnelFilter.ALL.name
                            rentWayFilterName = RentWayFilter.ALL.name
                        }) {
                            Text("重置全部筛选")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredHouses, key = { it.id }) { house ->
                        HouseSummaryCard(
                            house = house,
                            onClick = { onHouseClick(house.id) },
                            onNavigateClick = { NavigationAndContactHelper.openMapNavigation(context, house) },
                            onDialClick = { NavigationAndContactHelper.dialPhoneNumber(context, house.landlordPhone) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HouseSummaryCard(
    house: HouseRecord,
    onClick: () -> Unit,
    onNavigateClick: () -> Unit,
    onDialClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // 左侧封面缩略图 + 照片/录音角标
                Box(
                    modifier = Modifier
                        .size(106.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF1F5F9)),
                    contentAlignment = Alignment.Center
                ) {
                    val cover = house.coverPhotoPath
                    if (cover != null) {
                        AsyncImage(
                            model = File(cover),
                            contentDescription = house.displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.PhotoCamera,
                                contentDescription = null,
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(28.dp)
                            )
                            Text("未拍照片", fontSize = 11.sp, color = Color(0xFF94A3B8))
                        }
                    }

                    // 左下角照片数
                    if (house.photos.isNotEmpty()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(4.dp)
                        ) {
                            Text(
                                text = "📷 ${house.photos.size}张",
                                color = Color.White,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // 右上角录音存档标记
                    if (house.audios.isNotEmpty()) {
                        Surface(
                            color = DangerRed.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = "${house.audios.size}段",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // 右侧房源核心对比要素
                Column(modifier = Modifier.weight(1f)) {
                    // 多轮评级演进徽章
                    RatingFunnelBadge(house = house)

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = house.displayTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // 价格展示（含砍后底价对比 + 月固定总支出）
                    Row(verticalAlignment = Alignment.Bottom) {
                        val hasBargain = house.finalBargainPrice != null && house.finalBargainPrice > 0
                        Text(
                            text = if (house.effectiveMonthlyRent > 0) "¥${house.effectiveMonthlyRent}/月" else "租金未填",
                            color = DangerRed,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                        if (hasBargain && house.monthlyRent > 0 && house.monthlyRent != house.finalBargainPrice) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "原¥${house.monthlyRent}",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                        if (house.managementFee + house.internetFee > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "(含杂费¥${house.monthlyFixedTotal})",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // 水电刺客变色胶囊 + 户型楼层胶囊（自适应换行，窄屏绝不挤）
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        UtilityBadgeChip(house = house)

                        val elevatorStr = if (house.hasElevator) "电梯${house.floorNumber}F" else "步梯${house.floorNumber}F"
                        Surface(
                            color = if (!house.hasElevator && house.floorNumber >= 5) WarningAmberSoft else Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${house.rentWay} · $elevatorStr",
                                fontSize = 11.sp,
                                color = if (!house.hasElevator && house.floorNumber >= 5) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        if (house.pitfallCount > 0) {
                            Surface(color = DangerRedSoft, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "⚠️ ${house.pitfallCount}处坑点",
                                    fontSize = 11.sp,
                                    color = DangerRed,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (house.discussNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "💬 商议意见：${house.discussNote}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(6.dp))

            // 底部快捷动作栏：导航复看 & 拨打房东
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${house.depositWay} · ${house.landlordRole}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onNavigateClick,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(14.dp), tint = YiJuPrimary)
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("导航", fontSize = 12.sp, color = YiJuPrimary)
                }
                if (house.landlordPhone.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onDialClick,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("拨号", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun RatingFunnelBadge(house: HouseRecord) {
    val (bg, fg, text) = when {
        house.finalRating == FinalRating.READY_SIGN -> Triple(
            PurpleAccentSoft,
            PurpleAccent,
            "🔥 终评：谈妥拟签"
        )
        house.finalRating == FinalRating.TO_REVISIT -> Triple(
            PurpleAccentSoft,
            PurpleAccent,
            "🌙 终评：待夜看/砍价"
        )
        house.finalRating == FinalRating.LOST -> Triple(
            Color(0xFFF1F5F9),
            Color(0xFF64748B),
            "💔 终评：谈崩/已租走"
        )
        house.secondRating == SecondRating.TOP_PICK -> Triple(
            SuccessGreenSoft,
            SuccessGreen,
            "${house.firstRating.emoji}${house.firstRating.label} ➔ 🏆二评首选"
        )
        house.secondRating == SecondRating.HESITANT -> Triple(
            WarningAmberSoft,
            WarningAmber,
            "${house.firstRating.emoji}${house.firstRating.label} ➔ ⚖️二评待定"
        )
        house.secondRating == SecondRating.REJECTED -> Triple(
            Color(0xFFF1F5F9),
            Color(0xFF64748B),
            "${house.firstRating.emoji}${house.firstRating.label} ➔ 🗑️商议劝退"
        )
        house.firstRating == FirstRating.PASS -> Triple(
            Color(0xFFF1F5F9),
            Color(0xFF64748B),
            "❌ 初评直接PASS"
        )
        else -> Triple(
            YiJuPrimarySoft,
            YiJuPrimary,
            "初评:${house.firstRating.emoji}${house.firstRating.label} · ⏳待商量"
        )
    }

    Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun UtilityBadgeChip(house: HouseRecord) {
    val (bg, fg, border) = when (house.utilityWarningLevel) {
        UtilityWarningLevel.UNVERIFIED -> Triple(DangerRedSoft, DangerRed, DangerRed.copy(alpha = 0.5f))
        UtilityWarningLevel.ASSASSIN -> Triple(DangerRedSoft, DangerRed, Color.Transparent)
        UtilityWarningLevel.GOOD -> Triple(SuccessGreenSoft, SuccessGreen, Color.Transparent)
        UtilityWarningLevel.MODERATE -> Triple(Color(0xFFF1F5F9), MaterialTheme.colorScheme.onSurfaceVariant, Color.Transparent)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = if (border != Color.Transparent) BorderStroke(1.dp, border) else null
    ) {
        Text(
            text = house.utilitySummaryBadge,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun EmptyWelcomeGuide(onAddHouseClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            color = YiJuPrimarySoft,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.size(76.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Apartment,
                    contentDescription = null,
                    tint = YiJuPrimary,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "还没有记录看过的房子",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "实地扫楼时点击下方「新增看房」：\n① 分部位拍楼下、房间、卫生间，绝不串台\n② 自动抓定位 + 提醒必问水电单价与退租潜规则\n③ 随手开启录音留证，回家与朋友二次评级筛出好房",
            fontSize = 13.5.sp,
            lineHeight = 21.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = onAddHouseClick,
            colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("开始记录第一套房", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}
