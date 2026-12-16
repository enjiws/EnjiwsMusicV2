package com.enjiws.music.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
                Color.White.copy(alpha = 0.34f),
                accent.color.copy(alpha = 0.55f),
                accent.glow.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.08f)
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

/**
 * Seperti [pressable], tapi juga mendukung tekan lama (menu lagu).
 * Parameter onLongClick ditaruh SEBELUM onClick supaya trailing lambda
 * tetap mengikat ke onClick.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.pressableLong(onLongClick: (() -> Unit)? = null, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "pressLong"
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .combinedClickable(
            interactionSource = source,
            indication = null,
            onLongClick = onLongClick?.let {
                {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    it()
                }
            }
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/** Latar aurora: hitam pekat dengan semburat cahaya aksen yang jauh lebih berani. */
fun Modifier.aurora(): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFF050705))
    val accent = currentAccent()
    val top = Offset(w * 0.12f, -h * 0.06f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(accent.color.copy(alpha = 0.42f), accent.glow.copy(alpha = 0.16f), Color.Transparent),
            center = top, radius = w * 1.15f
        ),
        radius = w * 1.15f, center = top
    )
    val side = Offset(w * 1.05f, h * 0.32f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(accent.glow.copy(alpha = 0.24f), accent.color.copy(alpha = 0.08f), Color.Transparent),
            center = side, radius = w * 0.85f
        ),
        radius = w * 0.85f, center = side
    )
    val floor = Offset(w * 0.40f, h * 1.06f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(accent.container.copy(alpha = 0.55f), accent.color.copy(alpha = 0.12f), Color.Transparent),
            center = floor, radius = w * 1.0f
        ),
        radius = w * 1.0f, center = floor
    )
    val core = Offset(w * 0.85f, h * 0.78f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(accent.color.copy(alpha = 0.14f), Color.Transparent),
            center = core, radius = w * 0.55f
        ),
        radius = w * 0.55f, center = core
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
            .shadow(16.dp, shape, ambientColor = accent.color.copy(alpha = 0.30f), spotColor = accent.color.copy(alpha = 0.36f))
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        lerp(base, accent.container, 0.52f).copy(alpha = 0.96f),
                        lerp(base, accent.color, 0.10f).copy(alpha = 0.90f),
                        lerp(base, Color.Black, 0.34f).copy(alpha = 0.96f)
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
