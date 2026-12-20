@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.carlauncher.app

import android.content.Context
import android.content.Intent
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
import androidx.compose.ui.graphics.Color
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

fun launchApp(ctx: Context, app: AppInfo) {
    try {
        ctx.startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(app.component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        )
    } catch (_: Exception) { }
}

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

@Composable
private fun AppLabel(a: AppInfo, size: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Image(a.icon, null, Modifier.size(size.dp))
