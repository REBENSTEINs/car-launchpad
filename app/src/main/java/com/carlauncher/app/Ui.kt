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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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

private val NightScheme = darkColorScheme(
    primary = Color(0xFF4FC3F7), onPrimary = Color.Black,
    background = Color(0xFF0B0F14), onBackground = Color(0xFFF2F5F8),
    surface = Color(0xFF0B0F14), onSurface = Color(0xFFF2F5F8),
    surfaceVariant = Color(0xFF18202A), onSurfaceVariant = Color(0xFFF2F5F8),
)
private val DayScheme = lightColorScheme(
    primary = Color(0xFF0277BD), onPrimary = Color.White,
    background = Color(0xFFEFF2F6), onBackground = Color(0xFF10151B),
    surface = Color(0xFFEFF2F6), onSurface = Color(0xFF10151B),
    surfaceVariant = Color.White, onSurfaceVariant = Color(0xFF10151B),
)

private fun isNightHour(): Boolean = LocalTime.now().hour.let { it < 7 || it >= 19 }

fun launchApp(ctx: Context, app: AppInfo) {
    try {
        ctx.startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(app.component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        )
    } catch (_: Exception) { }
}

private fun mediaKey(am: AudioManager, code: Int) {
    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
}

@Composable
fun LauncherApp(vm: LauncherViewModel) {
    val autoNight by produceState(isNightHour()) {
        while (true) { value = isNightHour(); delay(60_000) }
    }
    val night = when (vm.themeMode) { 1 -> false; 2 -> true; else -> autoNight }

    MaterialTheme(colorScheme = if (night) NightScheme else DayScheme) {
        BackHandler(enabled = vm.screen != Screen.Home) { vm.screen = Screen.Home }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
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

@Composable
fun Tile(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Surface(
        onClick = onClick, modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center, content = content)
    }
}

@Composable
fun HomeScreen(vm: LauncherViewModel) {
    val ctx = LocalContext.current
    val nav = remember(vm.apps, vm.navPkg) {
        vm.apps.firstOrNull { it.pkg == vm.navPkg } ?: vm.apps.firstOrNull { it.pkg in KNOWN_NAV }
    }
    val favApps = remember(vm.apps, vm.favs) { vm.favs.mapNotNull { p -> vm.apps.firstOrNull { it.pkg == p } } }

    Row(Modifier.fillMaxSize().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(Modifier.weight(1.7f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Tile(
                onClick = { if (nav != null) launchApp(ctx, nav) else vm.screen = Screen.Settings },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    if (nav != null) Image(nav.icon, null, Modifier.size(112.dp))
                    Column {
                        Text("Navigație", fontSize = 44.sp, fontWeight = FontWeight.Bold)
                        Text(nav?.label ?: "Alege aplicația în Setări", fontSize = 20.sp)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(170.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (favApps.isEmpty()) {
                    Tile({ vm.screen = Screen.Drawer }, Modifier.fillMaxSize()) {
                        Text(
                            "Ține apăsat pe o aplicație din listă ca s-o adaugi aici",
                            fontSize = 20.sp, textAlign = TextAlign.Center,
                        )
                    }
                } else favApps.take(5).forEach { a ->
                    Tile({ launchApp(ctx, a) }, Modifier.weight(1f).fillMaxHeight()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(a.icon, null, Modifier.size(vm.iconSize.coerceAtMost(88).dp))
                            Spacer(Modifier.height(8.dp))
                            Text(a.label, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            ClockBlock(Modifier.weight(1f).fillMaxWidth())
            MediaCard(Modifier.fillMaxWidth().height(130.dp))
            Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Tile({ vm.screen = Screen.Drawer }, Modifier.weight(1f).fillMaxHeight()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        DotsIcon(MaterialTheme.colorScheme.primary, Modifier.size(34.dp))
                        Text("Aplicații", fontSize = 22.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Tile({ vm.screen = Screen.Settings }, Modifier.weight(1f).fillMaxHeight()) {
                    Text("Setări", fontSize = 22.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun ClockBlock(modifier: Modifier = Modifier) {
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(60_000L - System.currentTimeMillis() % 60_000L + 50L)
        }
    }
    Column(modifier, verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(now.format(DateTimeFormatter.ofPattern("HH:mm")), fontSize = 92.sp, fontWeight = FontWeight.Bold)
        Text(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())), fontSize = 22.sp)
    }
}

@Composable
fun MediaCard(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val am = remember { ctx.getSystemService(AudioManager::class.java) }
    val playing by produceState(false) { while (true) { value = am.isMusicActive; delay(1500) } }
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(modifier, shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            MediaBtn(0, false, tint) { mediaKey(am, KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
            MediaBtn(1, playing, MaterialTheme.colorScheme.primary) { mediaKey(am, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
            MediaBtn(2, false, tint) { mediaKey(am, KeyEvent.KEYCODE_MEDIA_NEXT) }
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
    Tile({ vm.screen = Screen.Home }, Modifier.width(150.dp).height(68.dp)) {
        Text("‹ Înapoi", fontSize = 22.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun DrawerScreen(vm: LauncherViewModel) {
    val ctx = LocalContext.current
    var q by remember { mutableStateOf("") }
    val list = remember(vm.apps, q) { if (q.isBlank()) vm.apps else vm.apps.filter { it.label.contains(q, true) } }
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            BackTile(vm)
            OutlinedTextField(
                value = q, onValueChange = { q = it }, singleLine = true,
                placeholder = { Text("Caută aplicație") }, modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text("Ține apăsat pe o aplicație = favorită ★", fontSize = 14.sp)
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(a.icon, null, Modifier.size(vm.iconSize.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(a.label, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (a.pkg in vm.favs) Text("★", color = MaterialTheme.colorScheme.primary, fontSize = 22.sp, modifier = Modifier.align(Alignment.TopEnd))
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(vm: LauncherViewModel) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BackTile(vm)
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Mărime pictograme", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf("Mică" to 72, "Medie" to 88, "Mare" to 108).forEach { (n, v) ->
                        FilterChip(vm.iconSize == v, { vm.changeIconSize(v) }, { Text(n, fontSize = 18.sp) })
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Temă", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf("Auto (zi/noapte)" to 0, "Zi" to 1, "Noapte" to 2).forEach { (n, v) ->
                        FilterChip(vm.themeMode == v, { vm.setTheme(v) }, { Text(n, fontSize = 18.sp) })
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Text("Aplicația de navigație", fontSize = 22.sp, fontWeight = FontWeight.Bold)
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
                            if (a.pkg == vm.navPkg) Text("✓", color = MaterialTheme.colorScheme.primary, fontSize = 26.sp)
                        }
                    }
                }
            }
        }
    }
}
