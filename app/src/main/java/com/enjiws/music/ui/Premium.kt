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
                Color.White.copy(alpha = 0.26f),
                accent.color.copy(alpha = 0.20f),
                accent.glow.copy(alpha = 0.12f),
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

/** Latar dark silver: hitam pekat (AMOLED hemat baterai) + dua semburat silver sangat tipis. */
fun Modifier.aurora(): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFF000000))
    val accent = currentAccent()
    val top = Offset(w * 0.15f, -h * 0.08f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(accent.color.copy(alpha = 0.10f), Color.Transparent),
            center = top, radius = w * 1.05f
        ),
        radius = w * 1.05f, center = top
    )
    val floor = Offset(w * 0.85f, h * 1.08f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(accent.glow.copy(alpha = 0.05f), Color.Transparent),
            center = floor, radius = w * 0.9f
        ),
        radius = w * 0.9f, center = floor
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
            .shadow(8.dp, shape, ambientColor = Color.Black.copy(alpha = 0.55f), spotColor = Color.Black.copy(alpha = 0.65f))
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        lerp(base, Color.White, 0.07f).copy(alpha = 0.78f),
                        lerp(base, accent.container, 0.28f).copy(alpha = 0.72f),
                        lerp(base, Color.Black, 0.45f).copy(alpha = 0.82f)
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
            .shadow(4.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.45f), spotColor = Color.Black.copy(alpha = 0.55f))
            .pressable(onClick).clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
                        lerp(MaterialTheme.colorScheme.surfaceContainer, accent.container, 0.25f).copy(alpha = 0.88f)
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
            .shadow(10.dp, CircleShape, ambientColor = accent.color.copy(alpha = 0.22f), spotColor = accent.glow.copy(alpha = 0.28f))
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
