@file:OptIn(ExperimentalFoundationApi::class)

package com.carlauncher.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

object Dim {
    val radius = 28.dp
    val gap = 20.dp
    val pad = 24.dp
}

enum class Accent(val label: String, val color: Color) {
    Albastru("Albastru", Color(0xFF4FC3F7)),
    Verde("Verde", Color(0xFF69F0AE)),
    Portocaliu("Portocaliu", Color(0xFFFFB74D)),
    Rosu("Roșu", Color(0xFFFF6B6B)),
    Violet("Violet", Color(0xFFB388FF)),
    Roz("Roz", Color(0xFFFF80AB)),
    Gri("Gri", Color(0xFFCFD8DC)),
}

@Immutable
data class Palette(
    val night: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val glass: Color,
    val glassHi: Color,
    val stroke: Color,
    val text: Color,
    val textDim: Color,
    val accent: Color,
)

val LocalPalette = staticCompositionLocalOf<Palette> { error("Palette missing") }

fun buildPalette(night: Boolean, accent: Accent): Palette =
    if (night) Palette(
        night = true,
        bgTop = Color(0xFF111A2B),
        bgBottom = Color(0xFF05080D),
        glass = Color.White.copy(alpha = 0.06f),
        glassHi = Color.White.copy(alpha = 0.12f),
        stroke = Color.White.copy(alpha = 0.14f),
        text = Color(0xFFF2F5F8),
        textDim = Color(0xFF9AA7B5),
        accent = accent.color,
    ) else Palette(
        night = false,
        bgTop = Color(0xFFF4F7FB),
        bgBottom = Color(0xFFDCE3ED),
        glass = Color.White.copy(alpha = 0.65f),
        glassHi = Color.White.copy(alpha = 0.90f),
        stroke = Color.Black.copy(alpha = 0.08f),
        text = Color(0xFF10151B),
        textDim = Color(0xFF5B6773),
        accent = lerp(accent.color, Color.Black, 0.25f),
    )

@Composable
fun LauncherTheme(night: Boolean, accent: Accent, content: @Composable () -> Unit) {
    val p = remember(night, accent) { buildPalette(night, accent) }
    val scheme = remember(p) {
        if (night) darkColorScheme(
            primary = p.accent, onPrimary = Color.Black,
            background = p.bgBottom, onBackground = p.text,
            surface = p.bgBottom, onSurface = p.text,
            surfaceVariant = Color(0xFF18202A), onSurfaceVariant = p.text,
            secondaryContainer = p.accent.copy(alpha = 0.28f), onSecondaryContainer = p.text,
        ) else lightColorScheme(
            primary = p.accent, onPrimary = Color.White,
            background = p.bgBottom, onBackground = p.text,
            surface = p.bgBottom, onSurface = p.text,
            surfaceVariant = Color.White, onSurfaceVariant = p.text,
            secondaryContainer = p.accent.copy(alpha = 0.22f), onSecondaryContainer = p.text,
        )
    }
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

@Composable
fun AppBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p = LocalPalette.current
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(p.bgTop, p.bgBottom)))
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(
                            p.accent.copy(alpha = if (p.night) 0.20f else 0.14f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.1f),
                        radius = size.width * 0.6f,
                    )
                )
            },
        content = content,
    )
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(Dim.radius)
    Box(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(p.glassHi, p.glass)))
            .border(1.dp, if (highlight) p.accent.copy(alpha = 0.65f) else p.stroke, shape)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun GlassTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    highlight: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = 600f),
        label = "press",
    )
    GlassPanel(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .combinedClickable(
                interactionSource = source,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        highlight = highlight,
        content = content,
    )
}
