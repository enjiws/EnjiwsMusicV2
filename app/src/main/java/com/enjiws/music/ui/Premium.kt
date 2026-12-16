package com.enjiws.music.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.enjiws.music.data.Prefs

/** Aksen yang sedang dipilih di Pengaturan. */
fun currentAccent(): Accent = Accents[Prefs.accent.coerceIn(Accents.indices)]

/** Garis tepi kaca: terang di satu sisi, memudar ke aksen di sisi lain. */
val GlassBorder: Brush
    get() {
        val accent = currentAccent()
        return Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.20f),
                accent.color.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.05f)
            )
        )
    }

/** Animasi tekan + haptic halus: mengecil sedikit saat disentuh lalu memantul kembali. */
fun Modifier.pressable(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "press"
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = null) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/** Latar aurora: hitam pekat dengan dua semburat cahaya aksen yang berani tapi tetap gelap. */
fun Modifier.aurora(): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFF070907))
    val accent = currentAccent()
    val top = Offset(w * 0.18f, -h * 0.04f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(accent.color.copy(alpha = 0.24f), accent.glow.copy(alpha = 0.07f), Color.Transparent),
            center = top, radius = w * 1.05f
        ),
        radius = w * 1.05f, center = top
    )
    val side = Offset(w * 1.02f, h * 0.34f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(accent.glow.copy(alpha = 0.13f), Color.Transparent),
            center = side, radius = w * 0.78f
        ),
        radius = w * 0.78f, center = side
    )
    val floor = Offset(w * 0.45f, h * 1.04f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(accent.container.copy(alpha = 0.34f), Color.Transparent),
            center = floor, radius = w * 0.92f
        ),
        radius = w * 0.92f, center = floor
    )
}

/** Kartu kaca: gradien permukaan gelap, garis tepi bercahaya, dan bayangan lembut. */
@Composable
fun GlassCard(modifier: Modifier = Modifier, radius: Dp = 24.dp, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(radius)
    val accent = currentAccent()
    val base = MaterialTheme.colorScheme.surfaceContainer
    Box(
        modifier
            .shadow(10.dp, shape, ambientColor = accent.color.copy(alpha = 0.18f), spotColor = accent.color.copy(alpha = 0.22f))
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        lerp(base, accent.container, 0.34f).copy(alpha = 0.94f),
                        base.copy(alpha = 0.88f),
                        lerp(base, Color.Black, 0.28f).copy(alpha = 0.94f)
                    )
                )
            )
            .border(1.dp, GlassBorder, shape)
    ) { content() }
}

/** Tombol ikon bulat bergaya kaca dengan semburat aksen. */
@Composable
fun GlassIconButton(icon: ImageVector, desc: String, onClick: () -> Unit) {
    val accent = currentAccent()
    Box(
        Modifier.size(46.dp)
            .shadow(8.dp, CircleShape, ambientColor = accent.color.copy(alpha = 0.20f), spotColor = accent.color.copy(alpha = 0.24f))
            .pressable(onClick).clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
                        lerp(MaterialTheme.colorScheme.surfaceContainer, accent.container, 0.42f).copy(alpha = 0.92f)
                    )
                )
            )
            .border(1.dp, GlassBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, desc, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
    }
}

/** Tombol bulat gradien aksen dengan glow. */
@Composable
fun GradientCircleButton(onClick: () -> Unit, size: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val accent = currentAccent()
    Box(
        modifier.size(size)
            .shadow(16.dp, CircleShape, ambientColor = accent.color.copy(alpha = 0.45f), spotColor = accent.glow.copy(alpha = 0.55f))
            .pressable(onClick)
            .clip(CircleShape).background(accentGradient())
            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
        contentAlignment = Alignment.Center
    ) { content() }
}

/** Warna kolom teks yang seragam dengan tema kaca. */
@Composable
fun premiumFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = MaterialTheme.colorScheme.primary
)
