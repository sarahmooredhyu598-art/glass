package com.xiuxian.npcglass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class WorldEvent(val title: String, val desc: String, val ago: String, val label: String, val type: String)
data class CollectionItem(val name: String, val desc: String, val cat: String, val date: String)
data class LogItem(val time: String, val text: String, val type: String)
data class BookState(var count: Int = 1, var studied: Boolean = false)
data class InheritState(var count: Int = 1, var used: Boolean = false)

object GameState {
    var cult by mutableStateOf(0.0)
    val maxCult = 10000.0
    var joined by mutableStateOf(false)
    var sect by mutableStateOf("无宗门 · 散修")
    var eventCount by mutableStateOf(0)
    var totalFocus by mutableStateOf(0)

    val bag = mutableStateMapOf<String, Int>()
    val books = mutableStateMapOf<String, BookState>()
    val inherit = mutableStateMapOf<String, InheritState>()

    // 索引 0 = 最新，永远插在最上面
    val worldEvents = mutableStateListOf<WorldEvent>()
    val collectionFeed = mutableStateListOf<CollectionItem>()
    val logs = mutableStateListOf<LogItem>()

    var timerRunning by mutableStateOf(false)
    var totalSec by mutableStateOf(30 * 60)
    var leftSec by mutableStateOf(30 * 60)
    var focusSeconds by mutableStateOf(0)
    var speed by mutableStateOf(1)

    fun nowTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    fun nowDate(): String = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date())

    private val firstSeasonEvents = listOf(
        WorldEvent("陈极逆修魔功", "陈极刚得《浩然正气诀》，不识字看图逆修成魔功，被浩然宗追杀，尚未入青云宗。", "刚刚", "火曜日", "gold"),
        WorldEvent("林琅天剑意巡视", "浩然宗首席剑修林琅天御剑百里，剑气横扫，魔修散修不敢露头。", "10分钟前", "火曜日", "red"),
        WorldEvent("荒山废洞吐纳", "你在荒山废洞吐纳魔气，筑基经脉隐痛，修为仅涨一丝。", "1小时前", "火曜日", "normal"),
        WorldEvent("缉魔令盘查", "城头贴满陈极画像，但见魔修也顺手盘查，你压低斗笠混入凡城。", "2小时前", "土曜日", "normal"),
        WorldEvent("隐世老者风声", "陈极逃亡途中遇隐世老者，得令牌与化龙功法传闻，你只远远听见风声。", "昨日", "土曜日", "gold"),
        WorldEvent("血神府暗流", "血神府使者暗中观察浩然宗乱局，也在挑拣可收编的筑基魔修散修。", "昨日", "11/13", "normal"),
        WorldEvent("天魔宗冷眼", "天魔宗外门弟子冷扫你一眼：“无宗散修？死了没人收尸。”", "昨日", "11/13", "red"),
        WorldEvent("东陵百族风声", "边境偶有百族斥候异动传闻，人族与万族暗流初起。", "2日前", "11/12", "normal")
    )

    private val itemDb = mapOf(
        "太古圣泉·一滴" to Pair("太古圣泉一滴残液，可洗经脉，前期极难见。", 80.0),
        "太古圣泉·小瓶" to Pair("小半瓶太古圣泉，可松动筑基瓶颈。", 420.0),
        "太古圣泉·完整泉眼" to Pair("完整圣泉泉眼，此世罕见，足以续命洗髓。", 2200.0),
        "血灵晶骨·碎片" to Pair("精纯血气晶骨碎片，魔修炼化凝元。", 65.0),
        "通天建木树心·碎屑" to Pair("一丝建木气息，助感悟天地灵气。", 95.0),
        "血神古池·结晶" to Pair("血神古池气息结晶，与魔修契合。", 130.0),
        "镇苍碑·碎石" to Pair("镇苍之地封印碎石，气息沉重。", 110.0)
    )

    private val bookDb = mapOf(
        "地摊魔功玉简" to Pair("散修地摊淘来的粗浅魔功，聊胜于无。", 35.0),
        "《浩然正气诀》原页" to Pair("正道功法原页，魔修看不懂，只能看图瞎琢磨。", 40.0),
        "《浩然正气诀》逆修残页" to Pair("陈极逆修法残页，魔气运转诡异，慎学。", 85.0),
        "《化龙功法》残卷" to Pair("隐世老者所赐功法残卷，隐现真龙气息。", 120.0)
    )

    private val inheritDb = mapOf(
        "化龙传承·龙息" to Pair("化龙功法深处真龙传承气息，前期极低概率。", 320.0),
        "古帝传承·碎片" to Pair("极远处古帝宫殿残留印记，第一季几乎不可得。", 260.0)
    )

    private val sectEvents = listOf(
        Triple(1200.0, "血神府 · 外门客卿", "血神府使者见你筑基魔气尚纯，赐下外门客卿令牌。你终于有宗门庇护。"),
        Triple(2600.0, "天魔宗 · 外围执事", "天魔宗乱中招人，你成为外围执事。"),
        Triple(4500.0, "轮回宗 · 记名弟子", "古碑共鸣，轮回宗残存长老收你为记名弟子。"),
        Triple(6500.0, "尸傀宗 · 客卿炼师", "尸傀宗邀你参研造物天书外围残卷，资源管够。")
    )

    init {
        resetDefaults()
    }

    fun resetDefaults() {
        worldEvents.clear()
        worldEvents.addAll(firstSeasonEvents)
        collectionFeed.clear()
        collectionFeed.add(
            CollectionItem("散修初始魔气", "筑基初期魔修散修，无宗门无正式功法。", "基础", nowDate())
        )
        collectionFeed.add(
            CollectionItem("太古圣泉·残闻卷", "古卷记太古圣泉可洗经脉续命，目前仅闻其名。", "储物袋", "10/31 22:11")
        )
        logs.clear()
        logs.add(LogItem(nowTime(), "第一季开局：陈极刚得《浩然正气诀》看图逆修成魔功，正被浩然宗追杀，尚未加入青云宗。", "gold"))
        logs.add(LogItem(nowTime(), "你以魔修散修之身苟在玄天大陆荒山，筑基初期，无宗门庇护。", "normal"))
        logs.add(LogItem(nowTime(), "浩然宗首席剑修林琅天剑意横空，方圆百里魔修皆不敢露头。", "red"))
    }

    fun realmName(): String {
        val s = if (joined) sect.split(" · ")[0] else "散修"
        return when {
            cult < 2500 -> "筑基初期 · ${if (joined) s else "魔修散修"}"
            cult < 5500 -> "筑基中期 · $s"
            cult < 9000 -> "筑基后期 · $s"
            else -> "筑基大圆满 · 瓶颈"
        }
    }

    fun addLog(text: String, type: String = "normal") {
        logs.add(LogItem(nowTime(), text, type))
        if (logs.size > 100) logs.removeAt(0)
    }

    fun pushWorld(title: String, desc: String, type: String) {
        worldEvents.add(0, WorldEvent(title, desc, "刚刚", "火曜日", type))
        if (worldEvents.size > 60) worldEvents.removeAt(worldEvents.size - 1)
    }

    fun pushCollection(name: String, desc: String, cat: String) {
        collectionFeed.add(0, CollectionItem(name, desc, cat, nowDate()))
        if (collectionFeed.size > 80) collectionFeed.removeAt(collectionFeed.size - 1)
    }

    fun triggerEvent() {
        eventCount++
        checkJoinSect()
        val ev = firstSeasonEvents[Random.nextInt(firstSeasonEvents.size)]
        val gain = when (ev.type) {
            "gold" -> 2.4
            "red" -> 0.2
            else -> 1.0
        } * 0.55
        cult = (cult + gain).coerceAtMost(maxCult)
        addLog(ev.desc, ev.type)
        pushWorld(ev.title, ev.desc, ev.type)

        val base = if (speed >= 5) 0.28 else 0.11
        val late = (cult / 5000.0).coerceAtMost(1.0)
        val rnd = Random.nextDouble()

        if (rnd < base * 0.55) {
            val pool = mutableListOf("地摊魔功玉简", "《浩然正气诀》原页", "《浩然正气诀》逆修残页")
            if (late > 0.4) pool.add("《化龙功法》残卷")
            val book = pool[Random.nextInt(pool.size)]
            val st = books[book] ?: BookState(0, false)
            st.count++
            books[book] = st
            pushCollection("秘籍残卷 · $book", bookDb[book]?.first ?: "残缺功法", "功法秘籍")
        } else if (rnd < base * 1.1) {
            val r = Random.nextDouble()
            val item = when {
                cult > 8800 && r > 0.985 -> "太古圣泉·完整泉眼"
                cult > 5200 && r > 0.9 -> "太古圣泉·小瓶"
                cult < 800 || eventCount < 10 -> if (r < 0.6) "太古圣泉·一滴" else "血灵晶骨·碎片"
                r < 0.42 -> "太古圣泉·一滴"
                r < 0.62 -> "血灵晶骨·碎片"
                r < 0.78 -> "通天建木树心·碎屑"
                r < 0.9 -> "血神古池·结晶"
                else -> "镇苍碑·碎石"
            }
            bag[item] = (bag[item] ?: 0) + 1
            pushCollection("储物所得 · $item", itemDb[item]?.first ?: "机缘之物", "储物袋")
        } else if (late > 0.55 && rnd < base * 0.18) {
            val pool = listOf("化龙传承·龙息", "古帝传承·碎片")
            val inh = pool[Random.nextInt(pool.size)]
            val st = inherit[inh] ?: InheritState(0, false)
            st.count++
            inherit[inh] = st
            pushCollection("传承碑 · $inh", inheritDb[inh]?.first ?: "残破传承", "传承碑")
        }
    }

    fun checkJoinSect() {
        if (joined) return
        for ((min, name, log) in sectEvents) {
            if (cult >= min && Random.nextDouble() < 0.28) {
                joined = true
                sect = name
                addLog(log, "gold")
                pushWorld("入宗机缘 · $name", log, "gold")
                pushCollection("宗门令牌 · $name", log, "宗门")
                break
            }
        }
    }

    fun useItem(name: String) {
        val cnt = bag[name] ?: return
        if (cnt <= 0) return
        if (cnt == 1) bag.remove(name) else bag[name] = cnt - 1
        val gain = itemDb[name]?.second ?: 20.0
        cult = (cult + gain).coerceAtMost(maxCult)
        addLog("你炼化了【$name】，修为增加 $gain。", "gold")
        checkJoinSect()
    }

    fun studyBook(name: String) {
        val st = books[name] ?: return
        if (st.studied) return
        st.studied = true
        val gain = bookDb[name]?.second ?: 30.0
        cult = (cult + gain).coerceAtMost(maxCult)
        addLog("你研读了【$name】，获益 $gain。", "gold")
        checkJoinSect()
    }

    fun useInherit(name: String) {
        val st = inherit[name] ?: return
        if (st.used) return
        st.used = true
        val gain = inheritDb[name]?.second ?: 100.0
        cult = (cult + gain).coerceAtMost(maxCult)
        addLog("你参悟【$name】，修为增加 $gain。", "gold")
        checkJoinSect()
    }
}
