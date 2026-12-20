@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.carlauncher.app

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun isNightHour(): Boolean = LocalTime.now().hour.let { it < 7 || it >= 19 }

@Composable
fun LauncherApp(vm: LauncherViewModel) {
    val cfg = Cfg.theme
    val autoNight by produceState(isNightHour()) {
        while (true) {
            val la = Live.lastLat
            val lo = Live.lastLon
            value = if (la != null && lo != null) Sun.isNight(la, lo) else isNightHour()
            delay(60_000)
        }
    }
    val night = when (cfg.themeMode) { 1 -> false; 2 -> true; else -> autoNight }

    LauncherTheme(night = night, cfg = cfg) {
        BackHandler(enabled = vm.screen != Screen.Home) {
            vm.screen = if (vm.screen == Screen.Theme) Screen.Settings else Screen.Home
        }
        val p = LocalPalette.current
        Surface(Modifier.fillMaxSize(), color = Color.Transparent, contentColor = p.text) {
            AppBackground {
                // Layout proiectat pentru 600dp înălțime; se scalează automat pe orice ecran
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val fs = LocalDensity.current.fontScale * cfg.textScale
                    val d = Density(constraints.maxHeight / 600f, fs)
                    CompositionLocalProvider(LocalDensity provides d) {
                        Crossfade(targetState = vm.screen, animationSpec = tween(160), label = "screen") { s ->
                            when (s) {
                                Screen.Home -> HomeScreen(vm)
                                Screen.Drawer -> DrawerScreen(vm)
                                Screen.Settings -> SettingsScreen(vm)
                                Screen.Theme -> ThemeEditorScreen(vm)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun mediaKey(am: AudioManager, code: Int) {
    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
}

@Composable
fun LauncherApp(vm: LauncherViewModel) {
    val autoNight by produceState(isNightHour()) {
        while (true) {
            val la = Live.lastLat
            val lo = Live.lastLon
            value = if (la != null && lo != null) Sun.isNight(la, lo) else isNightHour()
            delay(60_000)
        }
    }
    val night = when (vm.themeMode) { 1 -> false; 2 -> true; else -> autoNight }
    val accent = Accent.entries.getOrElse(vm.accent) { Accent.Albastru }

    LauncherTheme(night = night, accent = accent) {
        BackHandler(enabled = vm.screen != Screen.Home) { vm.screen = Screen.Home }
        val p = LocalPalette.current
        Surface(Modifier.fillMaxSize(), color = Color.Transparent, contentColor = p.text) {
            AppBackground {
                // Layout proiectat pentru 600dp înălțime; se scalează automat pe orice ecran
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val fs = LocalDensity.current.fontScale
                    val d = Density(constraints.maxHeight / 600f, fs)
                    CompositionLocalProvider(LocalDensity provides d) {
                        Crossfade(targetState = vm.screen, animationSpec = tween(160), label = "screen") { s ->
                            when (s) {
                                Screen.Home -> HomeScreen(vm)
                                Screen.Drawer -> DrawerScreen(vm)
                                Screen.Settings -> SettingsScreen(vm)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLabel(a: AppInfo, size: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Image(a.icon, null, Modifier.size(size.dp))
        Spacer(Modifier.height(8.dp))
        Text(a.label, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { i ->
            Box(
                Modifier
                    .size(if (i == current) 10.dp else 8.dp)
                    .clip(CircleShape)
                    .background(if (i == current) p.accent else p.textDim.copy(alpha = 0.5f))
            )
        }
    }
}

@Composable
fun HomeScreen(vm: LauncherViewModel) {
    val pager = rememberPagerState { 3 }
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            when (page) {
                0 -> DashboardPage(vm)
                1 -> DrivePage()
                else -> ShortcutsPage(vm)
            }
        }
        PageDots(
            count = 3,
            current = pager.currentPage,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
        )
    }
}

@Composable
fun DashboardPage(vm: LauncherViewModel) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    val nav = remember(vm.apps, vm.navPkg) {
        vm.apps.firstOrNull { it.pkg == vm.navPkg } ?: vm.apps.firstOrNull { it.pkg in KNOWN_NAV }
    }
    val favApps = remember(vm.apps, vm.favs) { vm.favs.mapNotNull { f -> vm.apps.firstOrNull { it.pkg == f } } }

    Row(
        Modifier.fillMaxSize().padding(start = Dim.pad, end = Dim.pad, top = Dim.pad, bottom = 30.dp),
        horizontalArrangement = Arrangement.spacedBy(Dim.gap),
    ) {
        Column(Modifier.weight(1.7f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Dim.gap)) {
            GlassTile(
                onClick = { if (nav != null) launchApp(ctx, nav) else vm.screen = Screen.Settings },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                highlight = true,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    if (nav != null) Image(nav.icon, null, Modifier.size(112.dp))
                    Column {
                        Text("Navigație", fontSize = 44.sp, fontWeight = FontWeight.Bold)
                        Text(nav?.label ?: "Alege aplicația în Setări", fontSize = 20.sp, color = p.textDim)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(170.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (favApps.isEmpty()) {
                    GlassTile({ vm.screen = Screen.Drawer }, Modifier.fillMaxSize()) {
                        Text(
                            "Ține apăsat pe o aplicație din listă ca s-o adaugi aici",
                            fontSize = 20.sp, textAlign = TextAlign.Center, color = p.textDim,
                        )
                    }
                } else favApps.take(5).forEach { a ->
                    GlassTile(
                        onClick = { launchApp(ctx, a) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onLongClick = { vm.toggleFav(a.pkg) },
                    ) { AppLabel(a, vm.iconSize.coerceAtMost(88)) }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Dim.gap)) {
            ClockBlock(Modifier.weight(1f).fillMaxWidth())
            MediaPanel(Modifier.fillMaxWidth().height(170.dp))
            Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                GlassTile({ vm.screen = Screen.Drawer }, Modifier.weight(1f).fillMaxHeight()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        DotsIcon(p.accent, Modifier.size(34.dp))
                        Text("Aplicații", fontSize = 22.sp, fontWeight = FontWeight.Medium)
                    }
                }
                GlassTile({ vm.screen = Screen.Settings }, Modifier.weight(1f).fillMaxHeight()) {
                    Text("Setări", fontSize = 22.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun ShortcutsPage(vm: LauncherViewModel) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    val favApps = remember(vm.apps, vm.favs) { vm.favs.mapNotNull { f -> vm.apps.firstOrNull { it.pkg == f } } }
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Dim.pad, end = Dim.pad, top = Dim.pad, bottom = 36.dp),
        horizontalArrangement = Arrangement.spacedBy(Dim.gap),
        verticalArrangement = Arrangement.spacedBy(Dim.gap),
    ) {
        items(favApps, key = { it.pkg }) { a ->
            GlassTile(
                onClick = { launchApp(ctx, a) },
                modifier = Modifier.fillMaxWidth().height(170.dp),
                onLongClick = { vm.toggleFav(a.pkg) },
            ) { AppLabel(a, vm.iconSize) }
        }
        item(key = "add") {
            GlassTile({ vm.screen = Screen.Drawer }, Modifier.fillMaxWidth().height(170.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("+", fontSize = 56.sp, color = p.accent)
                    Text("Adaugă", fontSize = 16.sp, color = p.textDim)
                }
            }
        }
    }
}

@Composable
fun ClockBlock(modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(60_000L - System.currentTimeMillis() % 60_000L + 50L)
        }
    }
    Column(modifier, verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(now.format(DateTimeFormatter.ofPattern("HH:mm")), fontSize = 96.sp, fontWeight = FontWeight.Light)
        Text(
            now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
            fontSize = 22.sp, color = p.textDim,
        )
    }
}

@Composable
fun MediaCard(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    val am = remember { ctx.getSystemService(AudioManager::class.java) }
    val playing by produceState(false) { while (true) { value = am.isMusicActive; delay(1500) } }
    GlassPanel(modifier) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            MediaBtn(0, false, p.text) { mediaKey(am, KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
            MediaBtn(1, playing, p.accent) { mediaKey(am, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
            MediaBtn(2, false, p.text) { mediaKey(am, KeyEvent.KEYCODE_MEDIA_NEXT) }
        }
    }
}

@Composable
private fun MediaBtn(kind: Int, playing: Boolean, color: Color, onClick: () -> Unit) {
    Box(Modifier.size(92.dp).clip(CircleShape).clickable(onClick = onClick).padding(24.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            fun tri(x0: Float, x1: Float) = Path().apply {
                moveTo(x0 * w, 0.1f * h); lineTo(x0 * w, 0.9f * h); lineTo(x1 * w, 0.5f * h); close()
            }
            when (kind) {
                0 -> { drawRect(color, Offset(0.05f * w, 0.1f * h), Size(0.12f * w, 0.8f * h)); drawPath(tri(0.95f, 0.25f), color) }
                2 -> { drawRect(color, Offset(0.83f * w, 0.1f * h), Size(0.12f * w, 0.8f * h)); drawPath(tri(0.05f, 0.75f), color) }
                else -> if (playing) {
                    drawRect(color, Offset(0.15f * w, 0.1f * h), Size(0.25f * w, 0.8f * h))
                    drawRect(color, Offset(0.60f * w, 0.1f * h), Size(0.25f * w, 0.8f * h))
                } else drawPath(tri(0.15f, 0.9f), color)
            }
        }
    }
}

@Composable
private fun DotsIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val step = size.width / 3f
        for (r in 0..2) for (c in 0..2)
            drawCircle(color, radius = step * 0.28f, center = Offset(step * (c + 0.5f), step * (r + 0.5f)))
    }
}

@Composable
private fun BackTile(vm: LauncherViewModel) {
    GlassTile({ vm.screen = Screen.Home }, Modifier.width(150.dp).height(68.dp)) {
        Text("‹ Înapoi", fontSize = 22.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun DrawerScreen(vm: LauncherViewModel) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    var q by remember { mutableStateOf("") }
    val list = remember(vm.apps, q) { if (q.isBlank()) vm.apps else vm.apps.filter { it.label.contains(q, true) } }
    Column(Modifier.fillMaxSize().padding(Dim.pad)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            BackTile(vm)
            OutlinedTextField(
                value = q, onValueChange = { q = it }, singleLine = true,
                placeholder = { Text("Caută aplicație") },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text("Ține apăsat pe o aplicație = favorită ★", fontSize = 14.sp, color = p.textDim)
        Spacer(Modifier.height(8.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive((vm.iconSize + 56).dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(list, key = { it.pkg }) { a ->
                Box(
                    Modifier.padding(4.dp).clip(RoundedCornerShape(20.dp))
                        .combinedClickable(onClick = { launchApp(ctx, a) }, onLongClick = { vm.toggleFav(a.pkg) })
                        .padding(10.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    AppLabel(a, vm.iconSize)
                    if (a.pkg in vm.favs) Text("★", color = p.accent, fontSize = 22.sp, modifier = Modifier.align(Alignment.TopEnd))
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
}

@Composable
fun SettingsScreen(vm: LauncherViewModel) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().padding(Dim.pad), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            BackTile(vm)
            GlassTile({ vm.screen = Screen.Theme }, Modifier.width(260.dp).height(68.dp), highlight = true) {
                Text("Aspect și teme", fontSize = 22.sp, fontWeight = FontWeight.Medium)
            }
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dim.gap)) {
            GlassPanel(Modifier.weight(1f).fillMaxHeight()) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SectionTitle("Culoare accent")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Accent.entries.forEachIndexed { i, a ->
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(a.color)
                                    .then(if (vm.accent == i) Modifier.border(4.dp, p.text, CircleShape) else Modifier)
                                    .clickable { vm.changeAccent(i) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    SectionTitle("Mărime pictograme")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf("Mică" to 72, "Medie" to 88, "Mare" to 108).forEach { (n, v) ->
                            FilterChip(vm.iconSize == v, { vm.changeIconSize(v) }, { Text(n, fontSize = 18.sp) })
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    SectionTitle("Temă")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf("Auto" to 0, "Zi" to 1, "Noapte" to 2).forEach { (n, v) ->
                            FilterChip(vm.themeMode == v, { vm.setTheme(v) }, { Text(n, fontSize = 18.sp) })
                        }
                    }
                }
            }
            GlassPanel(Modifier.weight(1f).fillMaxHeight()) {
                Column(Modifier.fillMaxSize()) {
                    SectionTitle("Aplicația de navigație")
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(vm.apps, key = { it.pkg }) { a ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                    .clickable { vm.setNav(a.pkg) }.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Image(a.icon, null, Modifier.size(44.dp))
                                Text(a.label, fontSize = 20.sp, modifier = Modifier.weight(1f))
                                if (a.pkg == vm.navPkg) Text("✓", color = p.accent, fontSize = 26.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
