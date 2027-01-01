package com.xiuxian.npcglass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun XiuxianApp() {
    var dockIdx by remember { mutableStateOf(0) } // 0主 1世界时间线 2收藏 3暗黑回响
    var sidebarOpen by remember { mutableStateOf(false) }
    var subOverlay by remember { mutableStateOf<String?>(null) } // profile / practice / dm
    var dmDark by remember { mutableStateOf(false) }

    // 番茄钟循环
    LaunchedEffect(GameState.timerRunning) {
        while (GameState.timerRunning) {
            delay(1000)
            if (GameState.timerRunning) {
                if (GameState.leftSec > 0) GameState.leftSec--
                GameState.focusSeconds++
                GameState.totalFocus++
                GameState.cult = (GameState.cult + 0.012 * GameState.speed).coerceAtMost(GameState.maxCult)
                val interval = if (GameState.speed >= 5) 5 else 60
                if (GameState.focusSeconds % interval == 0) {
                    GameState.triggerEvent()
                }
                if (GameState.leftSec <= 0) {
                    GameState.timerRunning = false
                    val bonus = 8 + kotlin.random.Random.nextDouble() * 6
                    GameState.cult = (GameState.cult + bonus).coerceAtMost(GameState.maxCult)
                    GameState.triggerEvent()
                    GameState.leftSec = GameState.totalSec
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF141B26))
            .pointerInput(dockIdx) {
                detectHorizontalDragGestures { _, dragAmount ->
                    if (dockIdx == 0 && dragAmount > 60f && !sidebarOpen) {
                        sidebarOpen = true
                    }
                    if (sidebarOpen && dragAmount < -60f) {
                        sidebarOpen = false
                    }
                }
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (dockIdx) {
                    0 -> MainProfileView(onSidebar = { sidebarOpen = true }, onSub = { subOverlay = it })
                    1 -> WorldTimelineView()
                    2 -> CollectionView()
                    3 -> RealmEchoView(onSwitch = { dockIdx = 0 }, onToggleTimer = { GameState.timerRunning = !GameState.timerRunning }, onEvent = { GameState.triggerEvent() }, onSidebar = { sidebarOpen = true })
                }
            }
            BottomDock(
                dockIdx = dockIdx,
                onDock = { dockIdx = it },
                onTimer = { GameState.timerRunning = !GameState.timerRunning },
                onSidebar = { sidebarOpen = true }
            )
        }

        // 侧边栏
        AnimatedVisibility(
            visible = sidebarOpen,
            enter = slideInHorizontally { -it },
            exit = slideOutHorizontally { -it }
        ) {
            SidebarView(
                onClose = { sidebarOpen = false },
                onSub = { sidebarOpen = false; subOverlay = it }
            )
        }

        // 三个独立子界面
        subOverlay?.let { which ->
            when (which) {
                "profile" -> SubProfileView(onBack = { subOverlay = null })
                "practice" -> SubPracticeView(onBack = { subOverlay = null })
                "dm" -> SubDMView(dark = dmDark, onToggleDark = { dmDark = !dmDark }, onBack = { subOverlay = null })
            }
        }
    }
}

@Composable
fun MainProfileView(onSidebar: () -> Unit, onSub: (String) -> Unit) {
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(14.dp)
            .padding(bottom = 156.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("玄天大陆 · 第一季纪事", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E2329))
                Text("今日 浩然宗缉魔令 ›", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0E1013))
            }
            Row {
                listOf("+", "魔", "剑").forEach {
                    Box(
                        modifier = Modifier
                            .size(33.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.55f))
                            .border(1.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Text(it, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("ID for 无宗散修 · 筑基档案", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15171A))
            Text("☰", fontSize = 16.sp, modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.55f)).clickable { onSidebar() }.padding(horizontal = 10.dp, vertical = 4.dp))
        }

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            listOf("关于我 2", "造化 4", "档案", "联络").forEachIndexed { i, t ->
                Text(
                    t,
                    fontSize = 12.sp,
                    fontWeight = if (i == 2) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (i == 2) Color(0xFF111315) else Color(0xFF7B818A),
                    modifier = Modifier.clickable {
                        if (i == 0) onSub("profile")
                        if (i == 3) onSidebar()
                    }.padding(vertical = 6.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        ProfileRow("Introduction:", "魔修 · 筑基初期散修")
        ProfileRow("Being me:", "修为 ${GameState.cult.toInt()} (${(GameState.cult / GameState.maxCult * 100).toInt()}%)")
        ProfileRow("Social ID:", "@${GameState.sect}")

        Spacer(Modifier.height(14.dp))
        Text("演化事件", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF101214))
        Spacer(Modifier.height(8.dp))

        val recent = GameState.logs.reversed().take(8)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            recent.chunked(4).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    rowItems.forEach { log ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.72f))
                                .clickable { GameState.triggerEvent() }
                                .padding(8.dp)
                        ) {
                            Column {
                                Text(log.text.take(8), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(log.text, fontSize = 9.sp, color = Color(0xFF666C75), maxLines = 3, overflow = TextOverflow.Ellipsis)
                                Text(log.time, fontSize = 8.sp, color = Color(0xFF2F7CF6), modifier = Modifier.align(Alignment.End))
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("机缘 / 未读", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            val keys = GameState.bag.keys.toList().take(3)
            val display = if (keys.isEmpty()) listOf("太古圣泉·残闻", "浩然逆修残页", "百族异动密卷") else keys
            display.take(3).forEach { name ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.78f))
                        .padding(8.dp)
                ) {
                    Column {
                        Text(name, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("已入储物袋/待触发", fontSize = 8.5.sp, color = Color(0xFF777D86))
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("同界风声", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(6.dp))
        LiquidGlassBox(modifier = Modifier.fillMaxWidth().height(120.dp), radius = 20.dp) {
            Column(Modifier.padding(12.dp)) {
                Text("浩然宗 · 缉魔令：陈极不识字逆修《浩然正气诀》成魔功，尚未入青云宗。", fontSize = 11.sp, color = Color.White, maxLines = 2)
                Text("林琅天 · 首席剑修：剑意压百里，魔修散修避之不及。", fontSize = 11.sp, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.padding(top = 6.dp))
                Text("人族与东陵百族：边境暗流初起，太古圣泉仅闻其名。", fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
fun ProfileRow(k: String, v: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(k, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF6D737B))
        Text(v, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111315))
    }
}

@Composable
fun WorldTimelineView() {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF202224), Color(0xFF0D0E10))))
            .padding(14.dp)
            .padding(bottom = 156.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Diary|Pos ⌄", fontSize = 21.sp, color = Color(0xFFEEF0F2), fontWeight = FontWeight.Bold)
                Text("Message ${GameState.worldEvents.size} · 第一季", fontSize = 11.sp, color = Color(0xFF9AA0A8))
            }
        }
        items(GameState.worldEvents) { ev ->
            Row(Modifier.fillMaxWidth()) {
                Text(ev.label, fontSize = 10.sp, color = Color(0xFF8D939B), modifier = Modifier.width(34.dp).padding(top = 8.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .padding(10.dp)
                ) {
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(ev.title, fontSize = 12.5.sp, color = Color(0xFFE9ECEF), fontWeight = FontWeight.SemiBold)
                            Text(ev.ago, fontSize = 9.5.sp, color = Color(0xFF777D85))
                        }
                        Text(ev.desc, fontSize = 10.5.sp, color = Color(0xFF9399A1), modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun CollectionView() {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF2F3F5))
            .padding(14.dp)
            .padding(bottom = 156.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Text("散修总录 ⚙", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF17191C))
                Text("储物袋 · 功法秘籍 · 传承碑（最新在上，往下是旧的）", fontSize = 11.sp, color = Color(0xFF6C727B))
            }
        }
        items(GameState.collectionFeed) { item ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE8EAEE))
                    .padding(12.dp)
            ) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.name, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF181B1F))
                        Text(item.cat, fontSize = 11.sp, color = Color(0xFF2F7CF6), fontWeight = FontWeight.SemiBold)
                    }
                    Text(item.desc, fontSize = 11.sp, color = Color(0xFF3D4249), modifier = Modifier.padding(vertical = 6.dp))
                    Text(item.date, fontSize = 10.sp, color = Color(0xFF70767F), fontFamily = FontFamily.Monospace)
                    if (item.cat == "储物袋") {
                        val cleanName = item.name.substringAfter(" · ")
                        if (GameState.bag.containsKey(cleanName)) {
                            Text("炼化", fontSize = 11.sp, color = Color(0xFF2F7CF6), fontWeight = FontWeight.Bold, modifier = Modifier.clickable { GameState.useItem(cleanName) }.padding(top = 4.dp))
                        }
                    }
                    if (item.cat == "功法秘籍") {
                        val cleanName = item.name.substringAfter(" · ")
                        if (GameState.books.containsKey(cleanName)) {
                            Text("研读", fontSize = 11.sp, color = Color(0xFF2F7CF6), fontWeight = FontWeight.Bold, modifier = Modifier.clickable { GameState.studyBook(cleanName) }.padding(top = 4.dp))
                        }
                    }
                    if (item.cat == "传承碑") {
                        val cleanName = item.name.substringAfter(" · ")
                        if (GameState.inherit.containsKey(cleanName)) {
                            Text("参悟", fontSize = 11.sp, color = Color(0xFF2F7CF6), fontWeight = FontWeight.Bold, modifier = Modifier.clickable { GameState.useInherit(cleanName) }.padding(top = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RealmEchoView(onSwitch: () -> Unit, onToggleTimer: () -> Unit, onEvent: () -> Unit, onSidebar: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF141618), Color(0xFF0B0C0E))))
            .padding(16.dp)
            .padding(bottom = 156.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("✕  霧に沈む駅 ⌄", fontSize = 14.sp, color = Color(0xFFEEF0F2), fontWeight = FontWeight.Bold)
            Text("◷ 09:00", fontSize = 11.sp, color = Color(0xFFE3E6EA), modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0xFF1E2125)).padding(horizontal = 10.dp, vertical = 5.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("水たまりに映る空 · 魔息回响", fontSize = 18.sp, color = Color(0xFFEEF0F2), fontWeight = FontWeight.SemiBold)
        Text("アスファルトの隅で、雑草が揺れている。\n誰の声も届かない朝のこと。\n${GameState.realmName()} · 修为 ${GameState.cult.toInt()} / ${GameState.maxCult.toInt()}", fontSize = 11.5.sp, color = Color(0xFF9CA2AA), lineHeight = 18.sp, modifier = Modifier.padding(vertical = 10.dp))

        LiquidGlassBox(modifier = Modifier.fillMaxWidth().height(130.dp), radius = 18.dp, darkTheme = true) {
            Column(Modifier.padding(14.dp)) {
                Text("Would you like to check the reply from your friend · 魔息推演反馈", fontSize = 10.5.sp, color = Color(0xFFE0E4E8))
                Spacer(Modifier.height(12.dp))
                Text("このメッセージに返信する", fontSize = 11.sp, color = Color.White, modifier = Modifier.clip(RoundedCornerShape(999.dp)).border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(999.dp)).clickable { onEvent() }.padding(horizontal = 14.dp, vertical = 8.dp))
            }
        }

        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("◎", "▶", "≋", "⌕").forEachIndexed { i, ic ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .clickable {
                            when (i) {
                                0 -> onSwitch()
                                1 -> onToggleTimer()
                                2 -> onEvent()
                                3 -> onSidebar()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) { Text(ic, color = Color(0xFFCFD3D8), fontSize = 14.sp) }
            }
        }
    }
}

@Composable
fun BottomDock(dockIdx: Int, onDock: (Int) -> Unit, onTimer: () -> Unit, onSidebar: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // 上方迷你胶囊
        LiquidGlassBox(
            modifier = Modifier.fillMaxWidth().height(58.dp),
            radius = 999.dp,
            onClick = onTimer
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.width(4.dp).height(26.dp).clip(RoundedCornerShape(99.dp)).background(Color(0xFF141618)))
                Column(Modifier.weight(1f)) {
                    Text(GameState.realmName(), fontSize = 12.5.sp, color = Color(0xFF141619), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (GameState.timerRunning) "闭关演化中 · 勿扰" else "未入定 · 点击开始闭关", fontSize = 10.sp, color = Color(0xFF5E646D))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(formatSec(GameState.leftSec), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111315))
                    Text(formatSec((GameState.totalSec * 0.85).toInt()), fontSize = 11.sp, color = Color(0xFF4F555E))
                }
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFF8F949C)))
                Column {
                    Text("闭关演化", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15171A))
                    Text("修为 +${GameState.cult.toInt()}", fontSize = 9.5.sp, color = Color(0xFF5E646D))
                }
            }
        }

        // 下方导航胶囊
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            LiquidGlassBox(modifier = Modifier.weight(1f).height(56.dp), radius = 999.dp) {
                Row(Modifier.fillMaxSize().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceAround) {
                    listOf("⊞", "▤", "👜", "☰").forEachIndexed { idx, icon ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (dockIdx == idx) Color(0xFF9EA4AE).copy(alpha = 0.42f) else Color.Transparent)
                                .clickable { onDock(idx) },
                            contentAlignment = Alignment.Center
                        ) { Text(icon, fontSize = 18.sp, color = if (dockIdx == idx) Color(0xFF111315) else Color(0xFF5E646D)) }
                    }
                }
            }

            LiquidGlassBox(modifier = Modifier.height(56.dp).width(118.dp), radius = 999.dp) {
                Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("▤", fontSize = 16.sp, color = Color(0xFF5E646D), modifier = Modifier.clickable { onDock(1) })
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFF6E747D), Color(0xFF1E2126))))
                            .border(1.5.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                            .clickable { onSidebar() },
                        contentAlignment = Alignment.Center
                    ) { Text("散", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun SidebarView(onClose: () -> Unit, onSub: (String) -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)).clickable { onClose() }) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(340.dp)
                .background(Brush.verticalGradient(listOf(Color(0xFFB8BDC6), Color(0xFF6B7078), Color(0xFF2E3238))))
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 顶部头像
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF777D86), Color(0xFF111315)))).border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape))
                    Column {
                        Text("Shira Miki", fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Alano · 散修", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)).clickable { onSub("profile") }, contentAlignment = Alignment.Center) { Text("▤", color = Color.White) }
                    Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) { Text("⚙", color = Color.White) }
                }
            }

            // 方格1：雨窗猫 + Zen -> 图四个人页
            LiquidGlassBox(modifier = Modifier.fillMaxWidth().height(220.dp), radius = 10.dp, darkTheme = true, onClick = { onSub("profile") }) {
                Column(Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFF2A2D31)), contentAlignment = Alignment.BottomCenter) {
                        Text("你外套味道还没散 假装你还在\n私語Talk 都看过了", color = Color.White, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(10.dp))
                    }
                    Row(Modifier.height(68.dp).fillMaxWidth().background(Color.White.copy(alpha = 0.14f)).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White))
                        Column {
                            Text("Zen… 09.11 @11/16 (Mon)", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Medium)
                            Text("Not all endings are loud · 筑基魔修散修", fontSize = 10.sp, color = Color.White.copy(alpha = 0.75f))
                        }
                    }
                }
            }

            Text("私たちの約束", fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.75f))

            // 方格2：表面UI
            LiquidGlassBox(modifier = Modifier.fillMaxWidth().height(176.dp), radius = 10.dp, darkTheme = true) {
                Column(Modifier.fillMaxSize()) {
                    listOf("◫ 私語Talk", "⚙ 訊息Msg", "✉ 邮件Mail", "▤ 記錄Log").forEachIndexed { idx, row ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(if (idx == 1) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.CenterStart
                        ) { Text(row, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium) }
                    }
                }
            }

            // 方格3：修行中 -> 图二子页
            LiquidGlassBox(modifier = Modifier.fillMaxWidth().height(104.dp), radius = 10.dp, darkTheme = true, onClick = { onSub("practice") }) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (GameState.timerRunning) "修行中" else "未开始修行", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("⏻ ⏮", color = Color.White)
                            Box(Modifier.size(34.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { Text("❚❚", color = Color(0xFF141618), fontSize = 12.sp) }
                            Text("⏭", color = Color.White)
                        }
                    }
                    Text("${formatSec(GameState.focusSeconds)} / ${formatSec(GameState.totalSec)}", fontSize = 11.sp, color = Color.White.copy(alpha = 0.75f), modifier = Modifier.padding(top = 6.dp))
                }
            }

            // 方格4：来年陌生的 -> 图三 DM 子页
            LiquidGlassBox(modifier = Modifier.fillMaxWidth().height(90.dp), radius = 10.dp, darkTheme = true, onClick = { onSub("dm") }) {
                Column(Modifier.padding(15.dp)) {
                    Text("来年陌生的", fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.Medium)
                    Text("是昨日最親的某某", fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.72f), modifier = Modifier.padding(top = 4.dp))
                }
            }

            // 方格5：表面UI
            LiquidGlassBox(modifier = Modifier.fillMaxWidth().height(50.dp), radius = 10.dp, darkTheme = true) {
                Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("花とアリス", color = Color.White, fontSize = 13.sp)
                    Text("📎  🎚  ✉  ▥", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun SubProfileView(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFE6E8EB)).padding(14.dp)) {
        Text("Chat Message › 返回", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onBack() }.padding(bottom = 10.dp))
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text("@Angel user | 天使用户", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text("Snowyn_1920@gmail.com · 筑基魔修散修 · 第一季", fontSize = 11.sp, color = Color(0xFF6D737B))
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFF3F4F6)).padding(14.dp)) {
                Column {
                    Text("Emily Chen", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("我不適合人類 · 超過半小時的派對 靈魂在這裡沒有同類\n——浩然宗缉魔令期间，魔修散修不敢露头", fontSize = 11.sp, color = Color(0xFF666C75), modifier = Modifier.padding(top = 6.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFE7E9ED)).padding(12.dp)) {
                Text("用户1920：Tears are the smallest sea.\n我知这世界本如露水短暂 然而然而", fontSize = 11.sp, color = Color(0xFF2F343B))
            }
        }
    }
}

@Composable
fun SubPracticeView(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFEBEDF0)).padding(14.dp)) {
        Text("${if (GameState.timerRunning) "修行中" else "未開始修行"} ✉️ › 返回", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onBack() }.padding(bottom = 10.dp))
        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFFF7F8FA)).padding(16.dp)) {
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("LO (5:20)", fontWeight = FontWeight.Bold)
                    Text("- - ✦ - -")
                    Text("VE (13:14)", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(14.dp))
                Text("UNSENT LETTER · 025", fontSize = 10.sp, color = Color(0xFF7F858D), letterSpacing = 1.sp)
                Text("I kept the light on longer than I needed to. The room stayed silent, the message remained unsent.", fontSize = 11.sp, color = Color(0xFF3B4047), modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("☁ 下午好 • ${GameState.nowTime()} • 9月26日", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    // 小飞机按钮：切修行中/未开始修行
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.dp, Color.LightGray, CircleShape)
                            .clickable {
                                GameState.timerRunning = !GameState.timerRunning
                            },
                        contentAlignment = Alignment.Center
                    ) { Text("✈", fontSize = 18.sp, color = Color(0xFF111315)) }
                }
            }
        }
    }
}

@Composable
fun SubDMView(dark: Boolean, onToggleDark: () -> Unit, onBack: () -> Unit) {
    val bg = if (dark) Color(0xFF101214) else Color(0xFFF6F7F8)
    val fg = if (dark) Color(0xFFE3E6EA) else Color(0xFF17191C)
    Column(modifier = Modifier.fillMaxSize().background(bg).padding(14.dp)) {
        Text("DM ⌄ › 返回", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = fg, modifier = Modifier.clickable { onBack() }.padding(bottom = 8.dp))
        Text("收件箱已空 · 訊息傳達中…", fontSize = 12.sp, color = if (dark) Color(0xFF9AA0A8) else Color(0xFF6E747D))
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (dark) Color(0xFF181A1E) else Color.White)
        ) {
            // 唯一可点：An_ei2ua 切暗黑/明亮
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onToggleDark() }.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("An_ei2ua  ◎ Contact", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = fg)
                    Text("Pass2为你贴了一个表情 · 点我切暗黑/明亮", fontSize = 11.sp, color = if (dark) Color(0xFF9399A1) else Color(0xFF6E747D))
                }
                Text("00:04", fontSize = 10.5.sp, color = if (dark) Color(0xFF9399A1) else Color(0xFF7D838C))
            }
            listOf("@Eternallove · @Su邀请你来一起听", "Wishu2here · 我和你 永远永远", "Eversol · 那些缘由我不想清楚了").forEach { row ->
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(row, fontSize = 12.5.sp, color = fg)
                    Text("20:45", fontSize = 10.5.sp, color = if (dark) Color(0xFF9399A1) else Color(0xFF7D838C))
                }
            }
        }
    }
}

fun formatSec(sec: Int): String {
    val s = sec.coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}
