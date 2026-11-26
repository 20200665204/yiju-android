package com.yiju.app.data

/**
 * 按「租房小白被坑惨烈度（金钱损失 + 居住痛苦 + 退房扯皮率）」从高到低严格排序的内置防坑题库
 * 每个看房区域默认仅露出最高权重的 Top 2~3 条，点「换一条」依次向下递补；看下一套房时自动重新从 Top 1 开始。
 */
object PitfallQuestionBank {

    val builtInQuestions: List<PitfallQuestion> = listOf(
        // ==================== 1. 楼下与周边区域（6条） ====================
        PitfallQuestion(
            id = "down_1",
            zone = QuestionZone.DOWNSTAIRS,
            weight = 98,
            badge = "🔥 权重98 · 夜归必问",
            question = "大门或巷口晚上几点锁门？晚归加班能正常刷卡进吗？门禁卡押金多少、退房退吗？",
            subTip = "防坑点：部分自建房12点锁铁门，或一张门禁卡收50元退租不退"
        ),
        PitfallQuestion(
            id = "down_2",
            zone = QuestionZone.DOWNSTAIRS,
            weight = 93,
            badge = "🔥 权重93 · 噪音油烟刺客",
            question = "楼下或隔壁晚上有没有烧烤夜宵摊、汽修店、垃圾站或清早施工？",
            subTip = "防坑点：白天看房风平浪静，凌晨两点猜拳油烟+夏天蟑螂顺管道爬上楼"
        ),
        PitfallQuestion(
            id = "down_3",
            zone = QuestionZone.DOWNSTAIRS,
            weight = 86,
            badge = "⚠️ 权重86 · 快递外卖",
            question = "平时快递和外卖小哥能直接送上楼到门口，还是只能放楼下货架自己下来拿？",
            subTip = "防坑点：步梯高层如果不能送外卖快递，夏天每天上下楼极痛苦"
        ),
        PitfallQuestion(
            id = "down_4",
            zone = QuestionZone.DOWNSTAIRS,
            weight = 80,
            badge = "⚠️ 权重80 · 停车充电",
            question = "电动车/自行车平时停哪里？楼下有正规扫码充电桩吗、怎么收费？",
            subTip = "防坑点：有些楼栋收高额停车管理费，或充电桩长期被占满"
        ),
        PitfallQuestion(
            id = "down_5",
            zone = QuestionZone.DOWNSTAIRS,
            weight = 74,
            badge = "💡 权重74 · 夜路安全",
            question = "从地铁/公交站走进来这段巷子晚上路灯亮不亮？楼道口有监控摄像头吗？",
            subTip = "防坑点：晚归独居安全第一，留意沿途是否有盲区暗巷"
        ),
        PitfallQuestion(
            id = "down_6",
            zone = QuestionZone.DOWNSTAIRS,
            weight = 68,
            badge = "💡 权重68 · 暴雨积水",
            question = "这边地势低不低？夏天台风下大暴雨的时候一楼巷口会不会积水倒灌？",
            subTip = "防坑点：留意一楼墙根有无明显黄褐色水渍线"
        ),

        // ==================== 2. 房间内部与家电（7条） ====================
        PitfallQuestion(
            id = "room_1",
            zone = QuestionZone.ROOM,
            weight = 99,
            badge = "🔥 权重99 · 夏天电费刺客",
            question = "【抬头看空调贴纸】空调是1~3级新变频，还是老式5级定频？制冷正常吗？",
            subTip = "防坑点：5级老定频空调+1.5元电费=夏天每月光空调电费就四五百元！"
        ),
        PitfallQuestion(
            id = "room_2",
            zone = QuestionZone.ROOM,
            weight = 96,
            badge = "🔥 权重96 · 维修扯皮王",
            question = "空调、洗衣机、热水器、灯管这些设备自然老化坏了，都是房东免费包修包换吧？",
            subTip = "防坑点：务必录音留证！防止黑心房东在入住一个月空调坏了让你掏钱修"
        ),
        PitfallQuestion(
            id = "room_3",
            zone = QuestionZone.ROOM,
            weight = 91,
            badge = "🔥 权重91 · 失联与隔断",
            question = "【当场看手机右上角】屋里4G/5G信号满格吗？顺手敲敲四面墙是实心砖墙还是空心木板？",
            subTip = "防坑点：城中村低楼层常在屋里完全没信号；隔断墙隔壁打呼噜听得一清二楚"
        ),
        PitfallQuestion(
            id = "room_4",
            zone = QuestionZone.ROOM,
            weight = 85,
            badge = "⚠️ 权重85 · 渗水霉斑",
            question = "检查窗框下方、天花板墙角、衣柜背面有没有发黑发霉、掉皮或刚刷白遮盖的痕迹？",
            subTip = "防坑点：漏水霉菌屋住久了衣服全发霉且伤呼吸道"
        ),
        PitfallQuestion(
            id = "room_5",
            zone = QuestionZone.ROOM,
            weight = 79,
            badge = "⚠️ 权重79 · 真实采光通风",
            question = "【关掉房间所有灯看3秒】白天不开灯屋里亮不亮？开窗看和隔壁楼间距太近吗？",
            subTip = "防坑点：房东带看房总是提前把灯全打开制造明亮假象，关灯才见真章"
        ),
        PitfallQuestion(
            id = "room_6",
            zone = QuestionZone.ROOM,
            weight = 73,
            badge = "💡 权重73 · 隔壁住户",
            question = "同楼层和隔壁目前住的大多是正常作息上班族吗？有没有深夜直播或养吵闹宠物的？",
            subTip = "防坑点：好邻居决定一半睡眠质量，顺便看走廊门外有没有堆满垃圾杂物"
        ),
        PitfallQuestion(
            id = "room_7",
            zone = QuestionZone.ROOM,
            weight = 69,
            badge = "💡 权重69 · 床头插座储物",
            question = "床头两边有充电插座吗？床垫软硬塌不塌、衣柜收纳空间够不够放换季被子？",
            subTip = "防坑点：老房子经常全屋只有两个插座，拉排插非常不便"
        ),

        // ==================== 3. 卫生间与厨房区域（6条） ====================
        PitfallQuestion(
            id = "bath_1",
            zone = QuestionZone.BATHROOM,
            weight = 97,
            badge = "🔥 权重97 · 洗澡崩溃王",
            question = "【当场拧开花洒试10秒】最高档水压猛不猛？地漏下水快不快、地面会不会积水？",
            subTip = "防坑点：高楼层未加压水小得像滴水，下水慢洗澡脚泡在脏水里！"
        ),
        PitfallQuestion(
            id = "bath_2",
            zone = QuestionZone.BATHROOM,
            weight = 94,
            badge = "🔥 权重94 · 下水道反臭",
            question = "【凑近闻一下】卫生间地漏和洗手池下水管有没有反臭味？洗手管带S型存水弯吗？",
            subTip = "防坑点：无防臭存水弯的老房子一到阴雨天全屋弥漫下水道恶臭且往上返小飞虫"
        ),
        PitfallQuestion(
            id = "bath_3",
            zone = QuestionZone.BATHROOM,
            weight = 88,
            badge = "⚠️ 权重88 · 热水器安全容量",
            question = "热水器是电储水式（多少升、冬天够洗一个人吗）还是燃气式（机身装在浴室外通风处吗）？",
            subTip = "防坑点：直排燃气热水器严禁装在密闭浴室内！小容量老电热水器冬天洗8分钟就凉"
        ),
        PitfallQuestion(
            id = "bath_4",
            zone = QuestionZone.BATHROOM,
            weight = 82,
            badge = "⚠️ 权重82 · 马桶冲力",
            question = "【当场按一下冲水】马桶/蹲坑冲水劲大不大？以前有没有经常堵塞反水的情况？",
            subTip = "防坑点：一二楼总管转弯处和老旧虹吸马桶极易堵塞"
        ),
        PitfallQuestion(
            id = "bath_5",
            zone = QuestionZone.BATHROOM,
            weight = 76,
            badge = "💡 权重76 · 做饭与燃气",
            question = "平时允许做饭吗？是通便宜的市政管道天然气，还是只能用电磁炉？抽油烟机排烟顺畅吗？",
            subTip = "防坑点：开间无独立厨房若抽油烟机不给力，炒一次菜被子衣服全是油烟味"
        ),
        PitfallQuestion(
            id = "bath_6",
            zone = QuestionZone.BATHROOM,
            weight = 70,
            badge = "💡 权重70 · 暗卫排风",
            question = "卫生间有朝外明窗吗？如果是暗卫，打开排风扇听听风力正不正常、吵不吵？",
            subTip = "防坑点：暗卫如果排风扇坏了，毛巾牙刷三天就长霉斑"
        ),

        // ==================== 4. 水电与隐形杂费区域（6条） ====================
        PitfallQuestion(
            id = "cost_1",
            zone = QuestionZone.COST,
            weight = 99,
            badge = "🔥 权重99 · 隐形杂费刺客",
            question = "除了房租和水电费，每月还有没有公摊水电费、卫生费、管理费、监控费、电梯费？所有固定杂费加起来一共多少？",
            subTip = "防坑点：很多房源报价1500，签合同时才冒出管理费100+卫生费30+公摊电费60！"
        ),
        PitfallQuestion(
            id = "cost_2",
            zone = QuestionZone.COST,
            weight = 95,
            badge = "🔥 权重95 · 水电保底套路",
            question = "水费电费是按独立表实际用多少算多少吧？有没有“最低保底吨数/度数”（如不满5吨水按5吨收）？",
            subTip = "防坑点：单人住一月往往只用2吨水，保底5吨相当于水费变相翻倍！"
        ),
        PitfallQuestion(
            id = "cost_3",
            zone = QuestionZone.COST,
            weight = 89,
            badge = "⚠️ 权重89 · 强制高价宽带",
            question = "网费是必须办楼栋统一共享宽带（多少钱一个月、晚上卡不卡），还是允许我自己拉三大运营商宽带？",
            subTip = "防坑点：二房东共享宽带常收80~100元/月，晚上8点连视频都刷不出来还不让自装"
        ),
        PitfallQuestion(
            id = "cost_4",
            zone = QuestionZone.COST,
            weight = 84,
            badge = "⚠️ 权重84 · 独立表底数核对",
            question = "我这间有单独的一户一表吗？电表水表在哪、入住交接时我们会当面拍照记底数写进合同吧？",
            subTip = "防坑点：防止替上一任租客背锅结清历史水电欠费，或分表跑得比总表快"
        ),
        PitfallQuestion(
            id = "cost_5",
            zone = QuestionZone.COST,
            weight = 77,
            badge = "💡 权重77 · 合同期禁涨价",
            question = "合同期内房租、水电单价和管理费都白纸黑字锁死不涨价吧？明年续租大概什么政策？",
            subTip = "防坑点：防止夏天用电高峰二房东单方面通知涨电费"
        ),
        PitfallQuestion(
            id = "cost_6",
            zone = QuestionZone.COST,
            weight = 71,
            badge = "💡 权重71 · 付款留痕",
            question = "房租是每月几号交？支持微信/支付宝转账并开具电子收据明细吗？",
            subTip = "防坑点：所有押金租金务必线上转账备注用途，切勿无收据给现金"
        ),

        // ==================== 5. 房东身份与签约退租区域（7条） ====================
        PitfallQuestion(
            id = "sign_1",
            zone = QuestionZone.CONTRACT,
            weight = 99,
            badge = "🔥 权重99 · 退房扣押金王",
            question = "合同到期退房时，只要家具电器无恶意损坏、正常打扫干净，押金是100%全额退还吧？不会强扣“深度清洁费/折旧费/刷墙费”吧？",
            subTip = "防坑点：退房提灯定损重灾区！回答时务必开着录音，并要求入住前拍全屋瑕疵视频留底"
        ),
        PitfallQuestion(
            id = "sign_2",
            zone = QuestionZone.CONTRACT,
            weight = 97,
            badge = "🔥 权重97 · 中途转租救命条",
            question = "如果合同期内我工作调动搬家，允许我自己找人转租续签吗？转租收不收“转租手续费”？",
            subTip = "防坑点：很多二房东要么禁止转租直接没收押金，要么转租强收300~500元手续费！"
        ),
        PitfallQuestion(
            id = "sign_3",
            zone = QuestionZone.CONTRACT,
            weight = 94,
            badge = "🔥 权重94 · 核验真假房东",
            question = "请问您是一手房东本人还是二房东/管家？正式签合同时能看一下房产证+身份证（或原房东允许转租的合同）拍照留档吗？",
            subTip = "防坑点：防假房东或二房东合同快到期却骗你签一年长租卷款跑路"
        ),
        PitfallQuestion(
            id = "sign_4",
            zone = QuestionZone.CONTRACT,
            weight = 88,
            badge = "⚠️ 权重88 · 搬家免租期",
            question = "如果这两天定下来，正式起算房租前能给3~5天免租期方便我收拾卫生和搬家吗？",
            subTip = "防坑点：房子空着也是空着，主动开口通常都能要到2~5天免租期省一两百块"
        ),
        PitfallQuestion(
            id = "sign_5",
            zone = QuestionZone.CONTRACT,
            weight = 82,
            badge = "⚠️ 权重82 · 门锁安全",
            question = "入住后密码锁能不能重置管理员密码（或允许我自己换个锁芯、退租时换回原锁芯）？",
            subTip = "防坑点：前租客、中介手里可能留有备用钥匙或旧密码，换锁芯最安心"
        ),
        PitfallQuestion(
            id = "sign_6",
            zone = QuestionZone.CONTRACT,
            weight = 75,
            badge = "💡 权重75 · 留宿与宠物",
            question = "家人朋友偶尔周末过来借住两天没限制吧？（如有宠物：允许养安静不拆家的猫/小宠吗？）",
            subTip = "防坑点：部分公寓连亲友留宿都要登记加收水费，提前问清免生闷气"
        ),
        PitfallQuestion(
            id = "sign_7",
            zone = QuestionZone.CONTRACT,
            weight = 69,
            badge = "💡 权重69 · 违约责任对等",
            question = "合同里违约条款是对等的吧？如果房东中途卖房或提前收房，也是按同等标准赔偿我违约金吧？",
            subTip = "防坑点：警惕只写租客违约扣押金、房东违约只需提前7天通知拍屁股走人的霸王合同"
        )
    )

    /**
     * 获取某个位置按防坑权重从高到低排序的全部问题（含用户自定义追加问题）
     */
    fun getSortedQuestionsForZone(
        zone: QuestionZone,
        customQuestions: List<PitfallQuestion>
    ): List<PitfallQuestion> {
        return (builtInQuestions.filter { it.zone == zone } + customQuestions.filter { it.zone == zone })
            .sortedByDescending { it.weight }
    }
}
