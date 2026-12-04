package com.animeglass.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.animeglass.app.Anime
import com.animeglass.app.Category
import com.animeglass.app.HomeViewModel
import kotlinx.coroutines.launch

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
        if (nearEnd && vm.items.isNotEmpty()) vm.loadMore()
    }

    Box(Modifier.fillMaxSize()) {
        GlassBackdrop(vm.items.firstOrNull()?.image)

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
            items(vm.items, key = { it.id }) { AnimeCard(it) { onOpen(it) } }

            if (vm.error != null) {
                item(span = { GridItemSpan(2) }) {
                    Column(
                        Modifier.fillMaxWidth().glass().clickable { vm.loadMore() }.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Couldn't load anime", fontWeight = FontWeight.SemiBold)
                        Text(vm.error ?: "", color = Color.White.copy(0.7f), fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("Tap to retry", color = Color(0xFF8FD3FF))
                    }
                }
            } else if (vm.loading) {
                item(span = { GridItemSpan(2) }) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
                    }
                }
            } else if (vm.items.isEmpty()) {
                item(span = { GridItemSpan(2) }) {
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

        // ---- floating glass tab bar ----
        Row(
            Modifier.align(Alignment.BottomCenter)
                .padding(bottom = bottom + 14.dp, start = 20.dp, end = 20.dp)
                .fillMaxWidth()
                .glass(RoundedCornerShape(40.dp), elevation = 18.dp)
                .padding(6.dp)
        ) {
            Category.values().forEach { c ->
                val selected = c == vm.category && vm.query.isBlank()
                Column(
                    Modifier.weight(1f).height(56.dp)
                        .then(if (selected) Modifier.glass(RoundedCornerShape(34.dp), 0.dp, 1.9f) else Modifier)
                        .clip(RoundedCornerShape(34.dp))
                        .clickable {
                            vm.selectCategory(c)
                            scope.launch { gridState.scrollToItem(0) }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        c.icon(), null, Modifier.size(22.dp),
                        tint = if (selected) Color.White else Color.White.copy(0.65f)
                    )
                    Text(
                        c.label, fontSize = 11.sp,
                        color = if (selected) Color.White else Color.White.copy(0.65f),
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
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
private fun AnimeCard(a: Anime, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(24.dp), strength = 0.8f)
            .clickable(onClick = onClick).padding(6.dp)
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.7f).clip(RoundedCornerShape(18.dp))) {
            AsyncImage(
                model = a.image, contentDescription = a.title,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
            )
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
