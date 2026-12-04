package com.animeglass.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest

private val RimBrush = Brush.linearGradient(
    listOf(
        Color.White.copy(alpha = 0.85f),
        Color.White.copy(alpha = 0.10f),
        Color.White.copy(alpha = 0.30f),
        Color.White.copy(alpha = 0.70f)
    )
)

/**
 * "Liquid glass" surface (iOS 26 style), built to work on Android 10 (API 29):
 *  - translucent vertical tint
 *  - top-left specular highlight + bottom-right cool refraction glow (brushes cached per size)
 *  - bright, uneven rim light on the border
 *  - soft drop shadow
 */
fun Modifier.glass(
    shape: Shape = RoundedCornerShape(28.dp),
    elevation: Dp = 14.dp,
    strength: Float = 1f
): Modifier = this
    .shadow(
        elevation, shape, clip = false,
        ambientColor = Color.Black.copy(alpha = 0.35f),
        spotColor = Color.Black.copy(alpha = 0.35f)
    )
    .clip(shape)
    .background(
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.20f * strength),
                Color.White.copy(alpha = 0.06f * strength)
            )
        )
    )
    .drawWithCache {
        val highlight = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.26f * strength), Color.Transparent),
            center = Offset(size.width * 0.12f, 0f),
            radius = size.maxDimension * 0.75f
        )
        val glow = Brush.radialGradient(
            colors = listOf(Color(0xFF9BB8FF).copy(alpha = 0.16f * strength), Color.Transparent),
            center = Offset(size.width * 0.95f, size.height),
            radius = size.maxDimension * 0.6f
        )
        onDrawWithContent {
            drawContent()
            drawRect(highlight)
            drawRect(glow)
        }
    }
    .border(1.dp, RimBrush, shape)

@Composable
fun GlassIconButton(icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(46.dp)
            .springClick(0.86f, onClick)
            .glass(CircleShape, elevation = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White)
    }
}

@Composable
fun GlassButton(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .springClick(0.9f, onClick)
            .glass(RoundedCornerShape(50), elevation = 8.dp, strength = 1.4f)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
fun GlassChip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier.glass(RoundedCornerShape(50), elevation = 4.dp, strength = 0.9f)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text, color = Color.White, fontSize = 12.sp)
    }
}

/** Cover image with a soft placeholder and a short crossfade once loaded. */
@Composable
fun Poster(url: String?, contentDescription: String?, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val request = remember(url) { ImageRequest.Builder(ctx).data(url).crossfade(250).build() }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(Color.White.copy(alpha = 0.07f))
    )
}
