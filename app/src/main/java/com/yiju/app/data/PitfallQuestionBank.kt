package com.yiju.app.data

/**
 * v2.0 极简版：单队列按「租房小白被坑权重（高 -> 低）」排序的精炼短句题库
 * 每次仅展示 1 个问题（控制在 15~22 字以内，一眼扫完直接开口问），点「换一题」切下一条；看下一套房自动回到第 1 题。
 */
object PitfallQuestionBank {

    val builtInQuestions: List<PitfallQuestion> = listOf(
        PitfallQuestion(
            id = "q_1",
            zone = QuestionZone.COST,
            weight = 99,
            badge = "必问 Top 1 · 水电",
            question = "水多少钱一吨？电多少钱一度？（有无保底消费？）",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_2",
            zone = QuestionZone.COST,
            weight = 98,
            badge = "必问 Top 2 · 杂费",
            question = "除房租水电外，每月还有管理费、卫生费、公摊吗？",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_3",
            zone = QuestionZone.CONTRACT,
            weight = 97,
            badge = "必问 Top 3 · 押金",
            question = "退房正常打扫干净，押金能 100% 全额退吗？",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_4",
            zone = QuestionZone.CONTRACT,
            weight = 96,
            badge = "必问 Top 4 · 转租",
            question = "中途工作变动允许转租吗？收转租手续费吗？",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_5",
            zone = QuestionZone.ROOM,
            weight = 95,
            badge = "必问 Top 5 · 维修",
            question = "空调、热水器自然老化坏了，房东免费包修吗？",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_6",
            zone = QuestionZone.ROOM,
            weight = 93,
            badge = "现场看 · 空调",
            question = "看一眼空调贴纸：是几级能效？（警惕5级老定频）",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_7",
            zone = QuestionZone.BATHROOM,
            weight = 92,
            badge = "现场试 · 水压",
            question = "拧开花洒试一下：水压猛不猛？地漏下水快吗？",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_8",
            zone = QuestionZone.BATHROOM,
            weight = 90,
            badge = "现场闻 · 反味",
            question = "凑近闻一下：卫生间地漏和洗手池反臭味吗？",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_9",
            zone = QuestionZone.COST,
            weight = 88,
            badge = "高频坑 · 宽带",
            question = "宽带可以自己拉运营商的，还是必须绑房东宽带？",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_10",
            zone = QuestionZone.DOWNSTAIRS,
            weight = 86,
            badge = "高频坑 · 出入",
            question = "晚上大门几点锁？快递和外卖能直接送上楼吗？",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_11",
            zone = QuestionZone.ROOM,
            weight = 84,
            badge = "现场看 · 信号隔音",
            question = "看屋里手机信号满格吗？敲敲墙是不是空心隔断？",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_12",
            zone = QuestionZone.DOWNSTAIRS,
            weight = 82,
            badge = "高频坑 · 噪音",
            question = "楼下或隔壁晚上有夜宵摊油烟、商业噪音吗？",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_13",
            zone = QuestionZone.CONTRACT,
            weight = 80,
            badge = "签约核实 · 身份",
            question = "签约时能看下房产证或原承租合同核实身份吗？",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_14",
            zone = QuestionZone.CONTRACT,
            weight = 78,
            badge = "省钱项 · 免租期",
            question = "定下来的话，正式算房租前能给几天搬家免租期？",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_15",
            zone = QuestionZone.DOWNSTAIRS,
            weight = 75,
            badge = "生活项 · 停车",
            question = "电动车/自行车停哪里？楼下充电桩怎么收费？",
            subTip = ""
        ),
        PitfallQuestion(
            id = "q_16",
            zone = QuestionZone.CONTRACT,
            weight = 72,
            badge = "安全项 · 门锁",
            question = "入住后能重置密码锁管理员密码或自己换锁芯吗？",
            subTip = ""
        )
    )

    /**
     * 获取全局按防坑权重从高到低排序的单队列问题列表（合并自定义问题）
     */
    fun getAllSortedQuestions(customQuestions: List<PitfallQuestion>): List<PitfallQuestion> {
        return (customQuestions + builtInQuestions).sortedByDescending { it.weight }
    }
}
