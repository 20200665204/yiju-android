package com.yiju.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.yiju.app.data.FinalRating
import com.yiju.app.data.FirstRating
import com.yiju.app.data.HouseRecord
import com.yiju.app.data.HouseRepository
import com.yiju.app.data.PresetOptions
import com.yiju.app.data.SecondRating
import com.yiju.app.data.SharedLandlordInfo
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
import com.yiju.app.util.BackupHelper
import com.yiju.app.util.NavigationAndContactHelper
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

private sealed interface HomeFeedEntry {
    val sortKeyTime: Long
    val sortKeyScore: Int
    val sortKeyRent: Int
    val sortKeyTotal: Int

    data class Single(val house: HouseRecord) : HomeFeedEntry {
        override val sortKeyTime: Long get() = house.createdAt
        override val sortKeyScore: Int get() = house.recommendationScore
        override val sortKeyRent: Int get() = house.effectiveMonthlyRent.takeIf { it > 0 } ?: Int.MAX_VALUE
        override val sortKeyTotal: Int get() = house.monthlyFixedTotal.takeIf { it > 0 } ?: Int.MAX_VALUE
    }

    data class LandlordGroup(
        val groupId: String,
        val groupName: String,
        val houses: List<HouseRecord>
    ) : HomeFeedEntry {
        override val sortKeyTime: Long get() = houses.maxOfOrNull { it.createdAt } ?: 0L
        override val sortKeyScore: Int get() = houses.maxOfOrNull { it.recommendationScore } ?: -100
        override val sortKeyRent: Int
            get() = houses.mapNotNull { it.effectiveMonthlyRent.takeIf { r -> r > 0 } }.minOrNull() ?: Int.MAX_VALUE
        override val sortKeyTotal: Int
            get() = houses.mapNotNull { it.monthlyFixedTotal.takeIf { c -> c > 0 } }.minOrNull() ?: Int.MAX_VALUE
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    repository: HouseRepository,
    onAddHouseClick: () -> Unit,
    onHouseClick: (Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allHouses by repository.houses.collectAsState()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf(QuickFilter.ALL.name) }
    var sortName by rememberSaveable { mutableStateOf(SortMode.LATEST.name) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    // 同房东多选合并模式状态
    var isSelectionMode by rememberSaveable { mutableStateOf(false) }
    val selectedHouseIds = remember { mutableStateListOf<Long>() }
    var showMergeDialog by remember { mutableStateOf(false) }
    var editingGroupInfoTarget by remember { mutableStateOf<HomeFeedEntry.LandlordGroup?>(null) }
    var pendingDissolveGroup by remember { mutableStateOf<HomeFeedEntry.LandlordGroup?>(null) }

    // 记录同房东组卡片展开状态（默认展开方便直观对比）
    val groupExpandedMap = remember { mutableStateMapOf<String, Boolean>() }

    BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedHouseIds.clear()
    }

    // 全量备份导出与导入 Launcher
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                BackupHelper.exportBackupZip(context, allHouses, uri).onSuccess { count ->
                    Toast.makeText(context, "✅ 已完整备份 $count 套房源及全部照片录音", Toast.LENGTH_LONG).show()
                }.onFailure { err ->
                    Toast.makeText(context, "备份失败：${err.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                BackupHelper.importBackupZip(context, uri, repository).onSuccess { count ->
                    Toast.makeText(context, "✅ 已成功恢复导入 $count 套房源记录", Toast.LENGTH_LONG).show()
                }.onFailure { err ->
                    Toast.makeText(context, "恢复失败：${err.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val activeFilter = QuickFilter.entries.firstOrNull { it.name == filterName } ?: QuickFilter.ALL
    val activeSort = SortMode.entries.firstOrNull { it.name == sortName } ?: SortMode.LATEST

    val filteredHouses = remember(allHouses, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase()
        allHouses.filter { h ->
            if (q.isNotEmpty()) {
                val pool = "${h.addressDetail} ${h.gpsAddress} ${h.landlordGroupName} ${h.rentWay} ${h.discussNote} ${h.freeNote}".lowercase()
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
    }

    // 非多选模式下，将拥有相同 landlordGroupId（且至少 2 套）的房源聚合为「同房东汇总卡」
    val feedEntries: List<HomeFeedEntry> = remember(filteredHouses, activeSort, isSelectionMode) {
        if (isSelectionMode) {
            // 多选勾选模式下平铺展示每一套房，方便任意勾选或补加
            filteredHouses.sortedByDescending { it.createdAt }.map { HomeFeedEntry.Single(it) }
        } else {
            val grouped = filteredHouses.filter { it.landlordGroupId.isNotBlank() }
                .groupBy { it.landlordGroupId }
            val ungrouped = filteredHouses.filter { it.landlordGroupId.isBlank() }

            val rawEntries = mutableListOf<HomeFeedEntry>()
            ungrouped.forEach { rawEntries.add(HomeFeedEntry.Single(it)) }
            grouped.forEach { (gid, list) ->
                if (list.size >= 2) {
                    val gName = list.firstOrNull { it.landlordGroupName.isNotBlank() }?.landlordGroupName
                        ?: "同一房东汇总"
                    rawEntries.add(HomeFeedEntry.LandlordGroup(gid, gName, list.sortedBy { it.effectiveMonthlyRent }))
                } else {
                    list.forEach { rawEntries.add(HomeFeedEntry.Single(it)) }
                }
            }

            when (activeSort) {
                SortMode.LATEST -> rawEntries.sortedByDescending { it.sortKeyTime }
                SortMode.RECOMMENDED -> rawEntries.sortedByDescending { it.sortKeyScore }
                SortMode.RENT_ASC -> rawEntries.sortedBy { it.sortKeyRent }
                SortMode.TOTAL_ASC -> rawEntries.sortedBy { it.sortKeyTotal }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (!isSelectionMode) {
                ExtendedFloatingActionButton(
                    onClick = onAddHouseClick,
                    containerColor = YiJuPrimary,
                    contentColor = Color.White,
                    modifier = Modifier.navigationBarsPadding(),
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("新增看房", fontWeight = FontWeight.Bold) }
                )
            }
        },
        bottomBar = {
            if (isSelectionMode) {
                Surface(color = Color.White, shadowElevation = 8.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "已勾选 ${selectedHouseIds.size} 套房源",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp
                            )
                            Text(
                                text = "请勾选属于同一个房东的 2 套及以上房源",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            enabled = selectedHouseIds.size >= 2,
                            onClick = { showMergeDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("合并为同房东", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // 极简顶栏
            Surface(color = Color.White, shadowElevation = 1.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    if (isSelectionMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "选择同一房东的房子",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                isSelectionMode = false
                                selectedHouseIds.clear()
                            }) {
                                Text("取消", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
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

                            if (allHouses.size >= 2) {
                                Surface(
                                    onClick = {
                                        selectedHouseIds.clear()
                                        isSelectionMode = true
                                    },
                                    color = YiJuPrimarySoft,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.FolderCopy, contentDescription = null, tint = YiJuPrimary, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("同房东汇总", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = YiJuPrimary)
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }

                            Box {
                                Surface(
                                    onClick = { showSortMenu = true },
                                    color = Color(0xFFF1F5F9),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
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

                            Box {
                                IconButton(
                                    onClick = { showMoreMenu = true },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "备份菜单", modifier = Modifier.size(19.dp))
                                }
                                DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("📦 导出全量备份 (.zip)") },
                                        onClick = {
                                            showMoreMenu = false
                                            val day = SimpleDateFormat("yyyyMMdd_HHmm", Locale.CHINA).format(Date())
                                            exportBackupLauncher.launch("YiJu_Backup_$day.zip")
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("📥 从备份包恢复数据") },
                                        onClick = {
                                            showMoreMenu = false
                                            importBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                                        }
                                    )
                                }
                            }
                        }

                        if (allHouses.size >= 2 || searchQuery.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("搜地址、房东组名、户型或备注…", fontSize = 13.sp) },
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
            }

            if (allHouses.isEmpty()) {
                EmptyMinimalState(onAddHouseClick = onAddHouseClick)
            } else {
                if (!isSelectionMode) {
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
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                }

                LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = feedEntries,
                        key = { entry ->
                            when (entry) {
                                is HomeFeedEntry.Single -> "house_${entry.house.id}"
                                is HomeFeedEntry.LandlordGroup -> "group_${entry.groupId}"
                            }
                        }
                    ) { entry ->
                        when (entry) {
                            is HomeFeedEntry.Single -> {
                                val house = entry.house
                                val checked = house.id in selectedHouseIds
                                MinimalHouseCard(
                                    house = house,
                                    isSelectionMode = isSelectionMode,
                                    isSelected = checked,
                                    onClick = {
                                        if (isSelectionMode) {
                                            if (checked) selectedHouseIds.remove(house.id) else selectedHouseIds.add(house.id)
                                        } else {
                                            onHouseClick(house.id)
                                        }
                                    },
                                    onLongClick = {
                                        if (!isSelectionMode) {
                                            selectedHouseIds.clear()
                                            selectedHouseIds.add(house.id)
                                            isSelectionMode = true
                                        }
                                    },
                                    onNavigate = { NavigationAndContactHelper.openMapNavigation(context, house) },
                                    onDial = { NavigationAndContactHelper.dialPhoneNumber(context, house.landlordPhone) }
                                )
                            }

                            is HomeFeedEntry.LandlordGroup -> {
                                val expanded = groupExpandedMap[entry.groupId] ?: true
                                LandlordGroupCard(
                                    group = entry,
                                    expanded = expanded,
                                    onToggleExpand = { groupExpandedMap[entry.groupId] = !expanded },
                                    onEditSharedInfo = { editingGroupInfoTarget = entry },
                                    onDissolveGroup = { pendingDissolveGroup = entry },
                                    onHouseClick = onHouseClick,
                                    onDetachSingleHouse = { houseId ->
                                        scope.launch {
                                            repository.removeHouseFromLandlordGroup(houseId)
                                            Toast.makeText(context, "已移出该房东汇总组，恢复独立显示", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onDial = { phone -> NavigationAndContactHelper.dialPhoneNumber(context, phone) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 合并为同一房东（或编辑同房东统一水电）弹窗
    if (showMergeDialog || editingGroupInfoTarget != null) {
        val targetHouses = if (editingGroupInfoTarget != null) {
            editingGroupInfoTarget!!.houses
        } else {
            allHouses.filter { it.id in selectedHouseIds }
        }
        val existingGroupId = editingGroupInfoTarget?.groupId
            ?: targetHouses.firstOrNull { it.landlordGroupId.isNotBlank() }?.landlordGroupId
            ?: "grp_${System.currentTimeMillis()}"

        val defaultName = editingGroupInfoTarget?.groupName
            ?: targetHouses.firstOrNull { it.landlordGroupName.isNotBlank() }?.landlordGroupName
            ?: targetHouses.firstOrNull { it.addressDetail.isNotBlank() }?.addressDetail?.take(8)?.let { "$it·同房东" }
            ?: "同一房东房源"

        LandlordSharedConfigDialog(
            title = if (editingGroupInfoTarget != null) "修改该房东统一水电与电话" else "合并这 ${targetHouses.size} 套为同一房东",
            initialName = defaultName,
            initialElec = targetHouses.firstNotNullOfOrNull { it.electricPrice }?.let { HouseRecord.formatDecimal(it) }.orEmpty(),
            initialWater = targetHouses.firstNotNullOfOrNull { it.waterPrice }?.let { HouseRecord.formatDecimal(it) }.orEmpty(),
            initialExtraFee = targetHouses.firstOrNull { it.managementFee > 0 }?.managementFee?.toString().orEmpty(),
            initialDeposit = targetHouses.firstOrNull()?.depositWay ?: "押一付一",
            initialPhone = targetHouses.firstOrNull { it.landlordPhone.isNotBlank() }?.landlordPhone.orEmpty(),
            initialWechat = targetHouses.firstOrNull { it.landlordWechat.isNotBlank() }?.landlordWechat.orEmpty(),
            onDismiss = {
                showMergeDialog = false
                editingGroupInfoTarget = null
            },
            onConfirm = { sharedInfo ->
                val fullInfo = sharedInfo.copy(groupId = existingGroupId)
                scope.launch {
                    if (editingGroupInfoTarget != null) {
                        repository.updateLandlordGroupInfo(fullInfo)
                        Toast.makeText(context, "✅ 已同步更新该房东名下全部房源水电与电话", Toast.LENGTH_SHORT).show()
                    } else {
                        repository.mergeHousesIntoLandlordGroup(selectedHouseIds.toList(), fullInfo)
                        Toast.makeText(context, "✅ 已合并汇总，水电与电话已统一同步", Toast.LENGTH_SHORT).show()
                        isSelectionMode = false
                        selectedHouseIds.clear()
                    }
                    showMergeDialog = false
                    editingGroupInfoTarget = null
                }
            }
        )
    }

    // 拆散整组确认弹窗（防误触，强调不删房源只恢复独立卡片）
    if (pendingDissolveGroup != null) {
        val g = pendingDissolveGroup!!
        AlertDialog(
            onDismissRequest = { pendingDissolveGroup = null },
            title = { Text("拆散「${g.groupName}」汇总组？") },
            text = { Text("拆散后这 ${g.houses.size} 套房将恢复为各自独立的房源卡片，照片、录音与已填好的水电价格全部保留不丢失。") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDissolveGroup = null
                        scope.launch {
                            repository.dissolveLandlordGroup(g.groupId)
                            Toast.makeText(context, "已拆散分组，恢复为独立卡片", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary)
                ) { Text("确认拆开") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDissolveGroup = null }) { Text("取消") }
            }
        )
    }
}

/**
 * 同房东汇总聚合卡片（支持一键展开对比每套房子、统一改水电、单套移出纠错、整组拆散）
 */
@Composable
private fun LandlordGroupCard(
    group: HomeFeedEntry.LandlordGroup,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onEditSharedInfo: () -> Unit,
    onDissolveGroup: () -> Unit,
    onHouseClick: (Long) -> Unit,
    onDetachSingleHouse: (Long) -> Unit,
    onDial: (String) -> Unit
) {
    val sample = group.houses.first()
    val validRents = group.houses.mapNotNull { it.effectiveMonthlyRent.takeIf { r -> r > 0 } }
    val rentRangeStr = when {
        validRents.isEmpty() -> "租金待填"
        validRents.min() == validRents.max() -> "¥${validRents.min()}/月"
        else -> "¥${validRents.min()} ~ ¥${validRents.max()}/月"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.2.dp, YiJuPrimary.copy(alpha = 0.38f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // 组头部信息栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = YiJuPrimarySoft,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "同房东 ${group.houses.size} 套",
                        color = YiJuPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = group.groupName,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onEditSharedInfo, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "修改统一水电", tint = YiJuPrimary, modifier = Modifier.size(16.dp))
                }
                if (sample.landlordPhone.isNotBlank()) {
                    IconButton(onClick = { onDial(sample.landlordPhone) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Phone, contentDescription = "拨打房东", modifier = Modifier.size(16.dp))
                    }
                }
                IconButton(onClick = onDissolveGroup, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.AutoMirrored.Filled.CallSplit, contentDescription = "拆散分组", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 共享的水电与租金区间摘要
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = rentRangeStr,
                    color = DangerRed,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                UtilityCompactText(sample)
                if (sample.managementFee > 0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "杂费¥${sample.managementFee}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 展开对比组内每一套房源（每行支持点击看详情，以及点右侧「移出」防点错！）
            if (expanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    group.houses.forEach { h ->
                        Surface(
                            color = Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onHouseClick(h.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFE2E8F0)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val cover = h.coverPhotoPath
                                    if (cover != null) {
                                        AsyncImage(
                                            model = File(cover),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(20.dp))
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = h.displayTitle,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        CompactRatingTag(h)
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${if (h.effectiveMonthlyRent > 0) "¥${h.effectiveMonthlyRent}/月" else "租金未填"}  ·  ${h.rentWay}  ·  ${if (h.hasElevator) "电梯" else "步梯"}${h.floorNumber}F",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // 单套移出按钮（防点错随时分离）
                                IconButton(
                                    onClick = { onDetachSingleHouse(h.id) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Default.LinkOff,
                                        contentDescription = "移出此房东组",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun MinimalHouseCard(
    house: HouseRecord,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onNavigate: () -> Unit,
    onDial: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFF0FDFA) else Color.White
        ),
        border = if (isSelected) BorderStroke(1.5.dp, YiJuPrimary) else null,
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() }
                )
                Spacer(modifier = Modifier.width(6.dp))
            }

            Box(
                modifier = Modifier
                    .size(88.dp)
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

                if (isSelectionMode && house.landlordGroupName.isNotBlank()) {
                    Text(
                        text = "已归入：${house.landlordGroupName}",
                        fontSize = 11.sp,
                        color = YiJuPrimary
                    )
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
                    if (!isSelectionMode) {
                        IconButton(onClick = onNavigate, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.Navigation, contentDescription = "导航", tint = YiJuPrimary, modifier = Modifier.size(17.dp))
                        }
                        if (house.landlordPhone.isNotBlank()) {
                            IconButton(onClick = onDial, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Phone, contentDescription = "电话", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                            }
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

/**
 * 合并同一房东时的统一水电与联系方式确认弹窗
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LandlordSharedConfigDialog(
    title: String,
    initialName: String,
    initialElec: String,
    initialWater: String,
    initialExtraFee: String,
    initialDeposit: String,
    initialPhone: String,
    initialWechat: String,
    onDismiss: () -> Unit,
    onConfirm: (SharedLandlordInfo) -> Unit
) {
    var groupName by remember { mutableStateOf(initialName) }
    var elecText by remember { mutableStateOf(initialElec) }
    var waterText by remember { mutableStateOf(initialWater) }
    var extraFeeText by remember { mutableStateOf(initialExtraFee) }
    var depositWay by remember { mutableStateOf(initialDeposit) }
    var phone by remember { mutableStateOf(initialPhone) }
    var wechat by remember { mutableStateOf(initialWechat) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "确认后，组内房源将共享以下水电计价与房东联系方式（随时可单独移出或整组拆开）：",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text("汇总名称（如：王房东·棠下三巷）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = elecText,
                        onValueChange = { elecText = it },
                        label = { Text("⚡电费(元/度)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = waterText,
                        onValueChange = { waterText = it },
                        label = { Text("💧水费(元/吨)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = extraFeeText,
                    onValueChange = { extraFeeText = it.filter(Char::isDigit) },
                    label = { Text("管理+网费(元/月，选填)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PresetOptions.depositWays.forEach { d ->
                        FilterChip(
                            selected = depositWay == d,
                            onClick = { depositWay = d },
                            label = { Text(d, fontSize = 11.5.sp) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("房东电话") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = wechat,
                        onValueChange = { wechat = it },
                        label = { Text("微信(选填)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        SharedLandlordInfo(
                            groupId = "",
                            groupName = groupName.ifBlank { "同房东汇总" },
                            electricPrice = elecText.toDoubleOrNull(),
                            waterPrice = waterText.toDoubleOrNull(),
                            managementFee = extraFeeText.toIntOrNull() ?: 0,
                            depositWay = depositWay,
                            landlordPhone = phone,
                            landlordWechat = wechat
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = YiJuPrimary)
            ) {
                Text("确认汇总")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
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
            text = "进门开启全程录音 · 连拍看房照 · 连看后支持勾选同房东汇总",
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
