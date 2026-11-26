package com.yiju.app.data

import kotlin.math.roundToInt

/**
 * 实拍图片部位分类（对应传统表单的 4 个独立拍照格子）
 */
enum class PhotoZone(val label: String, val hint: String, val emoji: String) {
    DOWNSTAIRS("楼下/外观", "拍门牌·巷口·招租牌", "🏢"),
    ROOM("房间内部", "拍卧室·客厅·空调贴纸", "🛏️"),
    BATHROOM("卫生间", "拍花洒·马桶·地漏", "🚿"),
    OTHER("其他区域", "拍厨房·阳台·走廊", "🍳");

    companion object {
        fun fromNameOrDefault(value: String?): PhotoZone =
            entries.firstOrNull { it.name == value } ?: OTHER
    }
}

/**
 * 现场必问提示卡的五大嵌入位置
 */
enum class QuestionZone(val title: String, val defaultVisibleCount: Int) {
    DOWNSTAIRS("楼下与周边防坑必问", 2),
    ROOM("房间与家电防坑必问", 3),
    BATHROOM("厨卫与水压当场必试", 2),
    COST("水电与隐形杂费必问", 3),
    CONTRACT("签约与退租防扯皮必问", 3);

    companion object {
        fun fromNameOrDefault(value: String?): QuestionZone =
            entries.firstOrNull { it.name == value } ?: ROOM
    }
}

/**
 * 单条防坑问题的现场核对状态
 */
enum class QuestionMarkState(val label: String) {
    UNASKED("待问"),
    OK("没坑"),
    PITFALL("有坑");

    fun next(): QuestionMarkState = when (this) {
        UNASKED -> OK
        OK -> PITFALL
        PITFALL -> UNASKED
    }

    companion object {
        fun fromNameOrDefault(value: String?): QuestionMarkState =
            entries.firstOrNull { it.name == value } ?: UNASKED
    }
}

/**
 * 一评：看房现场第一直觉评级
 */
enum class FirstRating(val label: String, val emoji: String, val scoreWeight: Int) {
    LOVE("很心动", "😍", 30),
    BACKUP("可备选", "🤔", 20),
    PASS("直接PASS", "❌", 0);

    companion object {
        fun fromNameOrDefault(value: String?): FirstRating =
            entries.firstOrNull { it.name == value } ?: BACKUP
    }
}

/**
 * 二评：回家冷静算总账 & 和朋友/家人商量后的复评
 */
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

/**
 * 终评：针对晋级房源的复看（夜看噪音等）与砍价定夺决胜轮
 */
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

/**
 * 水电单价预警等级
 */
enum class UtilityWarningLevel {
    UNVERIFIED, // 水或电未问清（红标强提醒）
    GOOD,       // 民水民电良心价
    MODERATE,   // 常规公寓商水电
    ASSASSIN    // 水电刺客预警（电≥1.3 或 水>5.0）
}

/**
 * 防坑问题提示卡实体
 */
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
 * 房源实拍照片记录
 */
data class HousePhoto(
    val id: Long = 0L,
    val houseId: Long = 0L,
    val zone: PhotoZone,
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 房源看房现场录音存档记录
 */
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
 * 完整房源记录模型
 */
data class HouseRecord(
    val id: Long = 0L,
    val addressDetail: String = "",        // 手填楼栋门牌（如：棠下村三巷12号 402）
    val gpsAddress: String = "",           // GPS解析的参考街道地址
    val wgsLat: Double? = null,            // 原始GPS纬度（WGS-84）
    val wgsLng: Double? = null,            // 原始GPS经度（WGS-84）
    val gcjLat: Double? = null,            // 纠偏后火星纬度（GCJ-02，供高德/腾讯精准导航）
    val gcjLng: Double? = null,            // 纠偏后火星经度（GCJ-02）

    // 租金、租务与隐形开销
    val monthlyRent: Int = 0,              // 月租金（元/月）
    val rentWay: String = "一室一厅",       // 租住方式
    val depositWay: String = "押一付一",    // 押付方式
    val waterPrice: Double? = null,        // 水费（元/吨），null代表尚未问清记录
    val electricPrice: Double? = null,     // 电费（元/度），null代表尚未问清记录
    val waterFixedNote: String = "",       // 特殊水电说明（如：包月水30元）
    val managementFee: Int = 0,            // 管理费/卫生费（元/月）
    val internetFee: Int = 0,              // 网费（元/月）
    val hasElevator: Boolean = true,       // true=电梯房, false=步梯房
    val floorNumber: Int = 3,              // 所在楼层

    // 房东联系方式
    val landlordPhone: String = "",
    val landlordWechat: String = "",
    val landlordRole: String = "一手房东",

    // 三阶决策漏斗评级
    val firstRating: FirstRating = FirstRating.BACKUP,
    val secondRating: SecondRating = SecondRating.PENDING,
    val discussNote: String = "",          // 朋友/家人商议意见备注
    val finalRating: FinalRating = FinalRating.NONE,
    val finalBargainPrice: Int? = null,    // 终轮砍后底价（元/月）
    val finalBargainTerms: String = "",    // 谈妥附加条件（如：包管理费+免租3天）

    // 标签、问答核对记录与自由备注
    val prosConsTags: List<String> = emptyList(),
    val questionMarks: Map<String, QuestionMarkState> = emptyMap(),
    val freeNote: String = "",

    // 关联多媒体
    val photos: List<HousePhoto> = emptyList(),
    val audios: List<HouseAudio> = emptyList(),

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /** 展示主标题：优先门牌详情，否则GPS街道，否则未命名房源 */
    val displayTitle: String
        get() = when {
            addressDetail.isNotBlank() -> addressDetail.trim()
            gpsAddress.isNotBlank() -> gpsAddress.trim()
            else -> "未填门牌房源 #${if (id > 0) id else "新"}"
        }

    /** 有效月租（若终轮砍出了底价则采用砍后价计算固定总成本） */
    val effectiveMonthlyRent: Int
        get() = finalBargainPrice?.takeIf { it > 0 } ?: monthlyRent

    /** 每月固定总支出 = 有效月租 + 管理卫生费 + 固定网费（不含浮动水电） */
    val monthlyFixedTotal: Int
        get() = effectiveMonthlyRent + managementFee + internetFee

    /** 水电单价是否已完整过问并记录 */
    val isUtilityVerified: Boolean
        get() = electricPrice != null && (waterPrice != null || waterFixedNote.isNotBlank())

    /** 水电防坑等级判定 */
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

    /** 首页卡片展示的水电精简摘要 */
    val utilitySummaryBadge: String
        get() {
            if (!isUtilityVerified) {
                val missing = buildList {
                    if (electricPrice == null) add("电")
                    if (waterPrice == null && waterFixedNote.isBlank()) add("水")
                }.joinToString("")
                return "❗${missing}费未问清"
            }
            val eStr = formatDecimal(electricPrice ?: 0.0)
            val wStr = if (waterPrice != null) "${formatDecimal(waterPrice)}/吨" else waterFixedNote
            return when (utilityWarningLevel) {
                UtilityWarningLevel.GOOD -> "✅ 民电$eStr · 水$wStr"
                UtilityWarningLevel.ASSASSIN -> "🚨 电$eStr/度 · 水$wStr"
                else -> "⚡电$eStr · 💧水$wStr"
            }
        }

    /** 是否已被任一阶段淘汰或错失 */
    val isEliminated: Boolean
        get() = firstRating == FirstRating.PASS ||
            secondRating == SecondRating.REJECTED ||
            finalRating == FinalRating.LOST

    /** 是否属于「待和朋友商量」（初评未PASS，且二评仍处于待商议，且未淘汰） */
    val needsFriendDiscussion: Boolean
        get() = firstRating != FirstRating.PASS &&
            secondRating == SecondRating.PENDING &&
            finalRating != FinalRating.LOST

    /** 综合推荐排序得分（终评 > 二评 > 初评） */
    val recommendationScore: Int
        get() {
            if (isEliminated) return -100
            return finalRating.scoreWeight + secondRating.scoreWeight + firstRating.scoreWeight
        }

    /** 封面首图：优先房间内部 -> 楼下外观 -> 任意照片 */
    val coverPhotoPath: String?
        get() = photos.firstOrNull { it.zone == PhotoZone.ROOM }?.filePath
            ?: photos.firstOrNull { it.zone == PhotoZone.DOWNSTAIRS }?.filePath
            ?: photos.firstOrNull()?.filePath

    /** 已标记「有坑」的问题数量 */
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

/**
 * 表单预设高频点选胶囊常量
 */
object PresetOptions {
    val rentWays = listOf("单间(独卫)", "一室一厅", "两室一厅", "合租主卧", "合租次卧", "电梯公寓", "三室及以上")
    val depositWays = listOf("押一付一", "押二付一", "押一付三", "半年付", "可短租/月付")
    val landlordRoles = listOf("一手房东", "二房东/包租", "公寓管家", "中介(有中介费)")

    val prosTags = listOf(
        "☀️ 采光通透",
        "🤫 安静不临街",
        "🚇 近地铁/公交",
        "❄️ 一级变频空调",
        "🧺 家电齐全",
        "🍳 可明火做饭",
        "🛵 楼下好停车充电",
        "🛡️ 门禁监控规范"
    )

    val consTags = listOf(
        "🧱 握手楼挡光",
        "📢 临街/夜宵吵",
        "💧 偏潮湿/异味",
        "🪜 步梯爬楼累",
        "🌑 城中村巷子深",
        "⚡ 水电刺客偏贵",
        "📶 屋里信号弱",
        "🪵 疑似隔断房"
    )
}
