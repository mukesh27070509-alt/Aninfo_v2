package com.animeglass.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import com.animeglass.app.Anime
import com.animeglass.app.Character
import com.animeglass.app.AniListApi
import com.animeglass.app.compact

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(a: Anime, onBack: () -> Unit) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val uri = LocalUriHandler.current

    // null = still loading, empty = failed / none
    var chars by remember(a.id) { mutableStateOf<List<Character>?>(null) }
    LaunchedEffect(a.id) {
        chars = try {
            AniListApi.characters(a.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }
    var expanded by remember(a.id) { mutableStateOf(false) }
    val seen = remember(a.id) { HashSet<Int>() }

    Box(Modifier.fillMaxSize()) {
        GlassBackdrop(a.imageLarge)

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 70.dp, bottom = bottom + 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(
                    Modifier.fillMaxWidth().reveal(seen, 0),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.width(210.dp).glass(RoundedCornerShape(30.dp), 20.dp).padding(7.dp)) {
                        Poster(
                            a.imageLarge, a.title,
                            Modifier.fillMaxWidth().aspectRatio(0.7f).clip(RoundedCornerShape(24.dp))
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(a.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    a.romaji?.let {
                        Text(it, color = Color.White.copy(0.65f), fontSize = 14.sp, textAlign = TextAlign.Center)
                    }
                }
            }

            item {
                Row(
                    Modifier.fillMaxWidth().reveal(seen, 1),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Stat("Score", a.score?.let { String.format("%.2f", it) } ?: "–", Modifier.weight(1f), star = true)
                    Stat("Rank", a.rank?.let { "#$it" } ?: "–", Modifier.weight(1f))
                    Stat("Popularity", a.popularity?.let { "#$it" } ?: "–", Modifier.weight(1f))
                    Stat("Members", a.members?.let { compact(it) } ?: "–", Modifier.weight(1f))
                }
            }

            val trailer = a.trailerUrl
            if (trailer != null) {
                item {
                    Row(
                        Modifier.fillMaxWidth().reveal(seen, 2)
                            .springClick(0.95f) { uri.openUri(trailer) }
                            .glass(RoundedCornerShape(50), 10.dp, 1.4f).padding(14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.PlayArrow, null)
                        Spacer(Modifier.size(6.dp))
                        Text("Watch trailer", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (a.genres.isNotEmpty()) {
                item {
                    FlowRow(
                        modifier = Modifier.reveal(seen, 3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) { a.genres.forEach { GlassChip(it) } }
                }
            }

            val synopsis = a.synopsis
            if (!synopsis.isNullOrBlank()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().reveal(seen, 4)
                            .springClick(0.98f) { expanded = !expanded }
                            .glass(RoundedCornerShape(26.dp))
                            .animateContentSize()
                            .padding(18.dp)
                    ) {
                        Text("Synopsis", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            synopsis, fontSize = 14.sp, lineHeight = 20.sp,
                            color = Color.White.copy(0.9f),
                            maxLines = if (expanded) Int.MAX_VALUE else 6,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(if (expanded) "Show less" else "Read more", color = Color(0xFF8FD3FF), fontSize = 13.sp)
                    }
                }
            }

            item {
                val rows: List<Pair<String, String>> = listOfNotNull(
                    a.type?.let { "Type" to it },
                    a.episodes?.let { "Episodes" to it.toString() },
                    a.status?.let { "Status" to it },
                    a.aired?.let { "Aired" to it },
                    a.season?.let { s -> "Season" to listOfNotNull(s, a.year?.toString()).joinToString(" ") },
                    a.duration?.let { "Duration" to it },
                    a.studios.takeIf { it.isNotEmpty() }?.let { "Studio" to it.joinToString() },
                    a.source?.let { "Source" to it }
                )
                Column(
                    Modifier.fillMaxWidth().reveal(seen, 5).glass(RoundedCornerShape(26.dp)).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Information", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    rows.forEach { (k, v) ->
                        Row {
                            Text(k, color = Color.White.copy(0.6f), fontSize = 14.sp, modifier = Modifier.width(90.dp))
                            Text(v, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            val characters = chars
            if (characters == null || characters.isNotEmpty()) {
                item {
                    Text(
                        "Characters", fontWeight = FontWeight.Bold, fontSize = 17.sp,
                        modifier = Modifier.padding(start = 4.dp).reveal(seen, 6)
                    )
                }
                item {
                    LazyRow(
                        modifier = Modifier.reveal(seen, 7),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        if (characters == null) {
                            items(4) { CharacterSkeleton() }
                        } else {
                            items(characters) { c ->
                                Column(
                                    Modifier.width(110.dp).glass(RoundedCornerShape(22.dp), 8.dp, 0.8f).padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Poster(
                                        c.image, c.name,
                                        Modifier.fillMaxWidth().aspectRatio(0.75f).clip(RoundedCornerShape(16.dp))
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        c.name, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        c.voice ?: c.role, fontSize = 10.sp, color = Color.White.copy(0.6f),
                                        maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        GlassIconButton(
            Icons.AutoMirrored.Filled.ArrowBack, onBack,
            Modifier.align(Alignment.TopStart).padding(top = top + 10.dp, start = 16.dp)
        )
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier, star: Boolean = false) {
    Column(
        modifier.glass(RoundedCornerShape(20.dp), 8.dp, 0.9f).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (star) {
                Icon(Icons.Filled.Star, null, tint = Color(0xFFFFD66B), modifier = Modifier.size(14.dp))
                Spacer(Modifier.size(3.dp))
            }
            Text(value, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Text(label, color = Color.White.copy(0.6f), fontSize = 11.sp)
    }
}

/** Entrance animation that plays once per section, the first time it appears. */
@Composable
private fun Modifier.reveal(seen: MutableSet<Int>, index: Int): Modifier =
    staggerIn(index, remember { seen.add(index) })

@Composable
private fun CharacterSkeleton() {
    Column(
        Modifier.width(110.dp).glass(RoundedCornerShape(22.dp), 8.dp, 0.8f).shimmer().padding(6.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(0.75f)
                .clip(RoundedCornerShape(16.dp)).background(Color.White.copy(0.08f))
        )
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth(0.8f).height(10.dp).align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(5.dp)).background(Color.White.copy(0.12f))
        )
        Spacer(Modifier.height(14.dp))
    }
}
