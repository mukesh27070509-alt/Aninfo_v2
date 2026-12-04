package com.animeglass.app.ui

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import coil.transform.Transformation

/** Cheap blur that works on every API level: repeatedly halve the bitmap with bilinear filtering.
 *  Compose then scales the tiny bitmap back up smoothly, giving a soft frosted look. */
class LowResBlur : Transformation {
    override val cacheKey: String = "lowres_blur_v1"
    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        var bmp = input
        while (bmp.width > 40 && bmp.height > 2) {
            bmp = Bitmap.createScaledBitmap(
                bmp, (bmp.width / 2).coerceAtLeast(1), (bmp.height / 2).coerceAtLeast(1), true
            )
        }
        return bmp
    }
}

/** Animated colourful backdrop (blurred poster + drifting light blobs) that the glass sits on. */
@Composable
fun GlassBackdrop(imageUrl: String?, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val t = rememberInfiniteTransition(label = "bg")
    val phase = t.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse),
        label = "a"
    )
    // Own graphics layer: the endless animation below only re-draws this layer, never the screen above it.
    Box(modifier.fillMaxSize().graphicsLayer { }.background(Color(0xFF0B0B1A))) {
        Crossfade(targetState = imageUrl, animationSpec = tween(900), label = "bd") { url ->
            if (!url.isNullOrBlank()) {
                val req = remember(url) {
                    ImageRequest.Builder(ctx).data(url)
                        .transformations(LowResBlur())
                        .crossfade(true).build()
                }
                AsyncImage(
                    model = req, contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.55f)
                )
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            fun blob(c: Color, cx: Float, cy: Float, r: Float) = drawCircle(
                brush = Brush.radialGradient(listOf(c, Color.Transparent), Offset(cx, cy), r),
                radius = r, center = Offset(cx, cy)
            )
            val a = phase.value   // read while drawing, so nothing recomposes each frame
            val w = size.width
            val h = size.height
            blob(Color(0xFF7A5CFF).copy(alpha = 0.50f), w * (0.15f + 0.5f * a), h * (0.12f + 0.15f * a), w * 0.8f)
            blob(Color(0xFF2EC4FF).copy(alpha = 0.38f), w * (0.9f - 0.5f * a), h * (0.55f + 0.1f * a), w * 0.9f)
            blob(Color(0xFFFF5CA8).copy(alpha = 0.30f), w * (0.2f + 0.3f * a), h * (0.95f - 0.2f * a), w * 0.8f)
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
    }
}
