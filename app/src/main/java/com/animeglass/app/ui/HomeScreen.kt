package com.animeglass.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animeglass.app.Anime
import com.animeglass.app.Category
import com.animeglass.app.HomeViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private fun Category.icon(): ImageVector = when (this) {
    Category.TOP -> Icons.Filled.Star
    Category.AIRING -> Icons.Filled.PlayArrow
    Category.POPULAR -> Icons.Filled.Favorite
    Category.UPCOMING -> Icons.Filled.DateRange
}

@Composable
fun HomeScreen(vm: HomeViewModel, gridState: LazyGridState, onOpen: (Anime) -> Unit) {
    val scope = rememberCoroutineScope()
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val nearEnd by remember {
        derivedStateOf {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= gridState.layoutInfo.totalItemsCount - 4
        }
    }
    LaunchedEffect(nearEnd, vm.items.size) {
        if (nearEnd && vm.items.isNotEmpty() && vm.error == null) vm.loadMore()
    }

    // Keep the last poster as backdrop while a new list loads, so the background never flashes empty.
    val firstImage = vm.items.firstOrNull()?.image
    var backdrop by remember { mutableStateOf(firstImage) }
    LaunchedEffect(firstImage) { if (firstImage != null) backdrop = firstImage }

    Box(Modifier.fillMaxSize()) {
        GlassBackdrop(backdrop)

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp, end = 14.dp, top = top + 150.dp, bottom = bottom + 120.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(vm.items, key = { _, a -> a.id }) { index, a ->
                AnimeCard(a, index, vm) { onOpen(a) }
            }

            // First load: skeleton cards instead of a blank page.
            if (vm.loading && vm.items.isEmpty()) {
                items(6, key = { "skeleton$it" }) { SkeletonCard() }
            }

            val err = vm.error
            if (err != null) {
                item(span = { GridItemSpan(2) }, key = "error") {
                    ErrorCard(err, vm::retry)
                }
            } else if (vm.loading && vm.items.isNotEmpty()) {
                item(span = { GridItemSpan(2) }, key = "more") {
                    Box(Modifier.fillMaxWidth().padding(20.dp), Alignment.Center) {
                        CircularProgressIndicator(
                            color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(28.dp)
                        )
                    }
                }
            } else if (!vm.loading && vm.items.isEmpty()) {
                item(span = { GridItemSpan(2) }, key = "empty") {
                    Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) {
                        Text("No anime found", color = Color.White.copy(0.7f))
                    }
                }
            }
        }

        // ---- floating glass header ----
        Column(
            Modifier.align(Alignment.TopCenter)
                .padding(top = top + 8.dp, start = 14.dp, end = 14.dp)
                .fillMaxWidth()
                .glass(RoundedCornerShape(30.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text("Anime Glass", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            SearchField(vm.query, vm::onQueryChange)
        }

        // ---- floating glass tab bar with a sliding spring indicator ----
        GlassTabBar(
            selected = vm.category,
            active = vm.query.isBlank(),
            onSelect = { c ->
                if (c == vm.category && vm.query.isBlank()) {
                    scope.launch { gridState.animateScrollToItem(0) }
                } else {
                    vm.selectCategory(c)
                    scope.launch { gridState.scrollToItem(0) }
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
                .padding(bottom = bottom + 14.dp, start = 20.dp, end = 20.dp)
        )
    }
}

@Composable
private fun GlassTabBar(
    selected: Category,
    active: Boolean,
    onSelect: (Category) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = Category.values()
    val position = animateFloatAsState(
        selected.ordinal.toFloat(), spring(dampingRatio = 0.68f, stiffness = 380f), label = "tabPos"
    )
    val indicatorAlpha = animateFloatAsState(if (active) 1f else 0f, tween(250), label = "tabAlpha")

    BoxWithConstraints(
        modifier.fillMaxWidth()
            .glass(RoundedCornerShape(40.dp), elevation = 18.dp)
            .padding(6.dp)
    ) {
        val tabWidth = maxWidth / tabs.size
        Box(
            Modifier
                .offset { IntOffset((tabWidth.toPx() * position.value).roundToInt(), 0) }
                .width(tabWidth)
                .height(56.dp)
                .graphicsLayer { alpha = indicatorAlpha.value }
                .glass(RoundedCornerShape(34.dp), 0.dp, 1.9f)
        )
        Row(Modifier.fillMaxWidth()) {
            tabs.forEach { c ->
                TabItem(c, c == selected && active, Modifier.weight(1f)) { onSelect(c) }
            }
        }
    }
}

@Composable
private fun TabItem(c: Category, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val tint = animateColorAsState(
        if (selected) Color.White else Color.White.copy(0.65f), tween(200), label = "tabTint"
    )
    val iconScale = animateFloatAsState(
        if (selected) 1.14f else 1f, spring(dampingRatio = 0.55f, stiffness = 450f), label = "tabIcon"
    )
    Column(
        modifier.height(56.dp).springClick(0.88f, onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            c.icon(), null,
            Modifier.size(22.dp).graphicsLayer {
                scaleX = iconScale.value
                scaleY = iconScale.value
            },
            tint = tint.value
        )
        Text(
            c.label, fontSize = 11.sp, color = tint.value,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(46.dp)
            .glass(RoundedCornerShape(50), elevation = 0.dp, strength = 0.8f)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, null, tint = Color.White.copy(0.8f), modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(10.dp))
        BasicTextField(
            value = value, onValueChange = onChange, singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
            cursorBrush = SolidColor(Color.White),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (value.isEmpty()) Text("Search anime series…", color = Color.White.copy(0.55f), fontSize = 15.sp)
                inner()
            }
        )
        if (value.isNotEmpty()) {
            Icon(
                Icons.Filled.Clear, null, tint = Color.White.copy(0.8f),
                modifier = Modifier.size(20.dp).clip(CircleShape).clickable { onChange("") }
            )
        }
    }
}

@Composable
private fun AnimeCard(a: Anime, index: Int, vm: HomeViewModel, onClick: () -> Unit) {
    val play = remember(a.id) { vm.markSeen(a.id) }
    Column(
        Modifier.fillMaxWidth()
            .staggerIn(index, play)
            .springClick(0.95f, onClick)
            .glass(RoundedCornerShape(24.dp), strength = 0.8f)
            .padding(6.dp)
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.7f).clip(RoundedCornerShape(18.dp))) {
            Poster(a.image, a.title, Modifier.fillMaxSize())
            if (a.score != null) {
                Row(
                    Modifier.align(Alignment.TopEnd).padding(8.dp)
                        .glass(RoundedCornerShape(50), 0.dp, 1.4f)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Star, null, tint = Color(0xFFFFD66B), modifier = Modifier.size(13.dp))
                    Spacer(Modifier.size(3.dp))
                    Text(String.format("%.1f", a.score), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Column(Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
            Text(
                a.title, maxLines = 2, overflow = TextOverflow.Ellipsis,
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 17.sp
            )
            Spacer(Modifier.height(3.dp))
            Text(
                listOfNotNull(a.type, a.episodes?.let { "$it ep" }, a.year?.toString()).joinToString(" • "),
                color = Color.White.copy(0.65f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SkeletonCard() {
    Column(
        Modifier.fillMaxWidth()
            .glass(RoundedCornerShape(24.dp), strength = 0.8f)
            .shimmer()
            .padding(6.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(0.7f)
                .clip(RoundedCornerShape(18.dp)).background(Color.White.copy(0.08f))
        )
        Column(
            Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                Modifier.fillMaxWidth(0.85f).height(12.dp)
                    .clip(RoundedCornerShape(6.dp)).background(Color.White.copy(0.12f))
            )
            Box(
                Modifier.fillMaxWidth(0.5f).height(10.dp)
                    .clip(RoundedCornerShape(5.dp)).background(Color.White.copy(0.08f))
            )
        }
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(28.dp)).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.Warning, null, tint = Color(0xFFFFB86B), modifier = Modifier.size(32.dp))
        Spacer(Modifier.height(10.dp))
        Text("Couldn't load anime", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        Spacer(Modifier.height(4.dp))
        Text(message, color = Color.White.copy(0.7f), fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        GlassButton("Retry", Icons.Filled.Refresh, onRetry)
    }
}
