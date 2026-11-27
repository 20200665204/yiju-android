package com.yiju.app.data

import kotlin.math.roundToInt

/**
 * 实拍图片部位枚举（保留以无损兼容历史数据）
 */
enum class PhotoZone(val label: String, val hint: String, val emoji: String) {
    DOWNSTAIRS("楼下/外观", "门牌·巷口", "🏢"),
    ROOM("房间内部", "卧室·客厅", "🛏️"),
    BATHROOM("卫生间", "淋浴·地漏", "🚿"),
    OTHER("其他区域", "厨房·阳台", "🍳");

    companion object {
        fun fromNameOrDefault(value: String?): PhotoZone =
            entries.firstOrNull { it.name == value } ?: ROOM
    }
}

enum class QuestionZone(val title: String, val defaultVisibleCount: Int) {
    DOWNSTAIRS("楼下周边", 1),
    ROOM("房间家电", 1),
    BATHROOM("厨卫水压", 1),
    COST("水电杂费", 1),
    CONTRACT("签约退租", 1);

    companion object {
        fun fromNameOrDefault(value: String?): QuestionZone =
            entries.firstOrNull { it.name == value } ?: COST
    }
}

enum class QuestionMarkState(val label: String) {
    UNASKED("待问"),
    OK("没坑"),
    PITFALL("有坑");

    companion object {
        fun fromNameOrDefault(value: String?): QuestionMarkState =
            entries.firstOrNull { it.name == value } ?: UNASKED
    }
}

enum class FirstRating(val label: String, val emoji: String, val scoreWeight: Int) {
    LOVE("很心动", "😍", 30),
    BACKUP("可备选", "🤔", 20),
    PASS("直接PASS", "❌", 0);

    companion object {
        fun fromNameOrDefault(value: String?): FirstRating =
            entries.firstOrNull { it.name == value } ?: BACKUP
    }
}

enum class SecondRating(val label: String, val emoji: String, val scoreWeight: Int) {
    PENDING("待商议", "⏳", 15),
    TOP_PICK("晋级首选", "🏆", 60),
    HESITANT("纠结待定", "⚖️", 35),
    REJECTED("商议劝退", "🗑️", 0);

    companion object {
        fun fromNameOrDefault(value: String?): SecondRating =
            entries.firstOrNull { it.name == value } ?: PENDING
    }
}

enum class FinalRating(val label: String, val emoji: String, val scoreWeight: Int) {
    NONE("未进终轮", "—", 0),
    TO_REVISIT("待夜看/砍价", "🌙", 75),
    READY_SIGN("谈妥拟签", "🔥", 100),
    LOST("谈崩/已租走", "💔", -50);

    companion object {
        fun fromNameOrDefault(value: String?): FinalRating =
            entries.firstOrNull { it.name == value } ?: NONE
    }
}

enum class UtilityWarningLevel {
    UNVERIFIED,
    GOOD,
    MODERATE,
    ASSASSIN
}

data class PitfallQuestion(
    val id: String,
    val zone: QuestionZone,
    val weight: Int,
    val badge: String,
    val question: String,
    val subTip: String,
    val isCustom: Boolean = false
)

/**
 * 房源实拍照片记录（v2.1 新增 caption 单图短备注与 sortOrder 封面排序）
 */
data class HousePhoto(
    val id: Long = 0L,
    val houseId: Long = 0L,
    val zone: PhotoZone = PhotoZone.ROOM,
    val filePath: String,
    val caption: String = "",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class HouseAudio(
    val id: Long = 0L,
    val houseId: Long = 0L,
    val zoneLabel: String,
    val title: String,
    val filePath: String,
    val durationMs: Long,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 同一房东合并归组时的共享计价与联系参数
 */
data class SharedLandlordInfo(
    val groupId: String,
    val groupName: String,
    val electricPrice: Double?,
    val waterPrice: Double?,
    val waterFixedNote: String = "",
    val managementFee: Int = 0,
    val depositWay: String = "押一付一",
    val landlordPhone: String = "",
    val landlordWechat: String = ""
)

/**
 * 完整房源记录模型（v2.1 新增 landlordGroupId 与 landlordGroupName 支持同房东汇总与随时拆散）
 */
data class HouseRecord(
    val id: Long = 0L,
    val addressDetail: String = "",
    val gpsAddress: String = "",
    val wgsLat: Double? = null,
    val wgsLng: Double? = null,
    val gcjLat: Double? = null,
    val gcjLng: Double? = null,

    val monthlyRent: Int = 0,
    val rentWay: String = "一室一厅",
    val depositWay: String = "押一付一",
    val waterPrice: Double? = null,
    val electricPrice: Double? = null,
    val waterFixedNote: String = "",
    val managementFee: Int = 0,
    val internetFee: Int = 0,
    val hasElevator: Boolean = true,
    val floorNumber: Int = 3,

    val landlordPhone: String = "",
    val landlordWechat: String = "",
    val landlordRole: String = "房东直租",
    val landlordGroupId: String = "",      // 非空表示已归入某个同房东汇总组；空串表示独立房源
    val landlordGroupName: String = "",    // 同房东汇总显示名称（如：王房东·棠下片区）

    val firstRating: FirstRating = FirstRating.BACKUP,
    val secondRating: SecondRating = SecondRating.PENDING,
    val discussNote: String = "",
    val finalRating: FinalRating = FinalRating.NONE,
    val finalBargainPrice: Int? = null,
    val finalBargainTerms: String = "",

    val prosConsTags: List<String> = emptyList(),
    val questionMarks: Map<String, QuestionMarkState> = emptyMap(),
    val freeNote: String = "",

    val photos: List<HousePhoto> = emptyList(),
    val audios: List<HouseAudio> = emptyList(),

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val displayTitle: String
        get() = when {
            addressDetail.isNotBlank() -> addressDetail.trim()
            gpsAddress.isNotBlank() -> gpsAddress.trim()
            else -> "未填门牌房源 #${if (id > 0) id else "新"}"
        }

    val effectiveMonthlyRent: Int
        get() = finalBargainPrice?.takeIf { it > 0 } ?: monthlyRent

    val monthlyFixedTotal: Int
        get() = effectiveMonthlyRent + managementFee + internetFee

    val isUtilityVerified: Boolean
        get() = electricPrice != null && (waterPrice != null || waterFixedNote.isNotBlank())

    val utilityWarningLevel: UtilityWarningLevel
        get() {
            if (!isUtilityVerified) return UtilityWarningLevel.UNVERIFIED
            val e = electricPrice ?: 0.0
            val w = waterPrice ?: 3.5
            return when {
                e >= 1.3 || w > 5.0 -> UtilityWarningLevel.ASSASSIN
                e <= 0.85 && w <= 4.2 -> UtilityWarningLevel.GOOD
                else -> UtilityWarningLevel.MODERATE
            }
        }

    val utilitySummaryBadge: String
        get() {
            if (!isUtilityVerified) {
                val missing = buildList {
                    if (electricPrice == null) add("电")
                    if (waterPrice == null && waterFixedNote.isBlank()) add("水")
                }.joinToString("")
                return "❗${missing}费未填"
            }
            val eStr = formatDecimal(electricPrice ?: 0.0)
            val wStr = if (waterPrice != null) "${formatDecimal(waterPrice)}/吨" else waterFixedNote
            return when (utilityWarningLevel) {
                UtilityWarningLevel.GOOD -> "✅ 民电$eStr · 水$wStr"
                UtilityWarningLevel.ASSASSIN -> "🚨 电$eStr/度 · 水$wStr"
                else -> "⚡电$eStr · 💧水$wStr"
            }
        }

    val isEliminated: Boolean
        get() = firstRating == FirstRating.PASS ||
            secondRating == SecondRating.REJECTED ||
            finalRating == FinalRating.LOST

    val needsFriendDiscussion: Boolean
        get() = firstRating != FirstRating.PASS &&
            secondRating == SecondRating.PENDING &&
            finalRating != FinalRating.LOST

    val recommendationScore: Int
        get() {
            if (isEliminated) return -100
            return finalRating.scoreWeight + secondRating.scoreWeight + firstRating.scoreWeight
        }

    val coverPhotoPath: String?
        get() = photos.firstOrNull()?.filePath

    val pitfallCount: Int
        get() = questionMarks.values.count { it == QuestionMarkState.PITFALL }

    companion object {
        fun formatDecimal(v: Double): String {
            val rounded = (v * 100.0).roundToInt() / 100.0
            return if (rounded % 1.0 == 0.0) {
                rounded.toInt().toString()
            } else {
                rounded.toString().trimEnd('0').trimEnd('.')
            }
        }
    }
}

object PresetOptions {
    val rentWays = listOf("单间", "一室一厅", "两室一厅", "合租", "公寓")
    val depositWays = listOf("押一付一", "押二付一", "押一付三", "可短租")
    val landlordRoles = listOf("房东直租", "二房东/管家", "中介")
}
