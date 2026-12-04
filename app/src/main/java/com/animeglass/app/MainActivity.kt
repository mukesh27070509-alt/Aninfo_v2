package com.animeglass.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import com.animeglass.app.ui.DetailScreen
import com.animeglass.app.ui.HomeScreen

class MainActivity : ComponentActivity() {
    private val vm: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                App(vm)
            }
        }
    }
}

@Composable
private fun App(vm: HomeViewModel) {
    var selected by remember { mutableStateOf<Anime?>(null) }
    val gridState = rememberLazyGridState()
    BackHandler(enabled = selected != null) { selected = null }

    Surface(color = Color(0xFF0B0B1A), contentColor = Color.White) {
        AnimatedContent(
            targetState = selected,
            transitionSpec = {
                val slide = spring<IntOffset>(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                    visibilityThreshold = IntOffset.VisibilityThreshold
                )
                if (targetState != null) {
                    // opening: detail slides in over the list, list drifts away
                    (slideInHorizontally(slide) { it / 3 } + fadeIn(tween(260)))
                        .togetherWith(slideOutHorizontally(slide) { -it / 6 } + fadeOut(tween(220)))
                        .apply { targetContentZIndex = 1f }
                } else {
                    // closing: detail slides off to the right, list drifts back
                    (slideInHorizontally(slide) { -it / 6 } + fadeIn(tween(260)))
                        .togetherWith(slideOutHorizontally(slide) { it / 3 } + fadeOut(tween(220)))
                        .apply { targetContentZIndex = -1f }
                }
            },
            label = "nav"
        ) { anime ->
            if (anime == null) HomeScreen(vm, gridState) { selected = it }
            else DetailScreen(anime) { selected = null }
        }
    }
}
