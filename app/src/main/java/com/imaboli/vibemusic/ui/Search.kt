@file:OptIn(ExperimentalLayoutApi::class)

package com.imaboli.vibemusic.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imaboli.vibemusic.data.Song
import com.imaboli.vibemusic.data.UserData
import com.imaboli.vibemusic.data.normalize

/** Which part of a song the query has to match. */
enum class SearchScope(val label: String) { ALL("✨ All"), TITLE("🎵 Title"), ARTIST("🎤 Artist"), ALBUM("💿 Album") }

/** Every word of the query must appear somewhere in the chosen fields, in any order. */
fun List<Song>.find(query: String, scope: SearchScope): List<Song> {
    val words = normalize(query).split(' ').filter { it.isNotEmpty() }
    return filter { song ->
        val text = normalize(
            when (scope) {
                SearchScope.ALL -> "${song.title} ${song.artist} ${song.album}"
                SearchScope.TITLE -> song.title
                SearchScope.ARTIST -> song.artist
                SearchScope.ALBUM -> song.album
            },
        )
        words.all { it in text }
    }
}

/** [text] with the searched words picked out. */
fun highlighted(text: String, query: String, style: SpanStyle): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    // Same length as the original, so positions found in it are valid there too.
    val plain = text.map { it.lowercaseChar() }.joinToString("")
        .replace('ي', 'ی').replace('ك', 'ک').replace('\u200c', ' ')
    return buildAnnotatedString {
        append(text)
        normalize(query).split(' ').filter { it.isNotEmpty() }.forEach { word ->
            var at = plain.indexOf(word)
            while (at >= 0) {
                addStyle(style, at, at + word.length)
                at = plain.indexOf(word, at + word.length)
            }
        }
    }
}

/** A field outline in the shape of the theme, with its colours travelling around it. */
@Composable
private fun Modifier.searchSurface(): Modifier {
    val c = MaterialTheme.colorScheme
    val shape = themeShape(LocalVibe.current.theme, 26)
    val time by rememberInfiniteTransition(label = "search").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "time",
    )
    val brush = Brush.linearGradient(
        listOf(c.primary, c.tertiary, c.primary.copy(alpha = 0.25f), c.primary),
        Offset(time * 700f, 0f), Offset(time * 700f + 700f, 90f), TileMode.Repeated,
    )
    return clip(shape).background(c.primaryContainer.copy(alpha = 0.35f)).border(1.5.dp, brush, shape)
}

/** The resting search field on the home page; touching it opens the search. */
@Composable
fun SearchPill(count: Int, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).searchSurface()
            .clickable(onClickLabel = "Search", onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, "Search", tint = c.primary)
        Text(
            "Search $count songs, artists, albums",
            Modifier.weight(1f).padding(horizontal = 10.dp),
            color = c.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(tabEmojis(LocalVibe.current.theme).first())
    }
}

/** The open search field, focused as soon as it appears. */
@Composable
fun SearchField(query: String, onQuery: (String) -> Unit, onSubmit: () -> Unit, onClose: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val focus = remember { FocusRequester() }
    val manager = LocalFocusManager.current
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Close search") }
        Row(
            Modifier.weight(1f).heightIn(min = 50.dp).searchSurface().padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(tabEmojis(LocalVibe.current.theme).first())
            BasicTextField(
                query,
                onQuery,
                Modifier.weight(1f).padding(horizontal = 10.dp).focusRequester(focus),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.onSurface),
                cursorBrush = SolidColor(c.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    onSubmit()
                    manager.clearFocus()
                }),
                decorationBox = { field ->
                    if (query.isEmpty()) Text("What do you want to hear?", color = c.onSurfaceVariant, maxLines = 1)
                    field()
                },
            )
            AnimatedVisibility(query.isNotEmpty()) {
                IconButton({ onQuery("") }) { Icon(Icons.Rounded.Close, "Clear") }
            }
        }
    }
}

@Composable
private fun Pill(text: String, selected: Boolean = false, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = buttonShape(LocalVibe.current.theme)
    Text(
        text,
        Modifier.clip(shape).background(if (selected) c.primary else c.surfaceContainerHigh)
            .border(1.dp, if (selected) c.primary else c.outlineVariant, shape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        color = if (selected) c.onPrimary else c.onSurface,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun Heading(text: String, action: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        action()
    }
}

/** Scope chips above the results, with the artists and albums that match by name. */
@Composable
fun SearchFilters(
    query: String,
    scope: SearchScope,
    results: List<Song>,
    onScope: (SearchScope) -> Unit,
    onGroup: (Group) -> Unit,
) {
    Column {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchScope.entries.forEach { Pill(it.label, it == scope) { onScope(it) } }
        }
        val words = normalize(query).split(' ').filter { it.isNotEmpty() }
        fun matching(name: String) = name.isNotBlank() && words.all { it in normalize(name) }
        val artists = remember(results, query) { results.map { it.artist }.distinct().filter(::matching).take(8) }
        val albums = remember(results, query) { results.map { it.album }.distinct().filter(::matching).take(8) }
        if (artists.isNotEmpty() || albums.isNotEmpty()) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                artists.forEach { Pill("🎤 $it") { onGroup(Group.Artist(it)) } }
                albums.forEach { Pill("💿 $it") { onGroup(Group.Album(it)) } }
            }
        }
    }
}

/** What an empty search offers: recent searches and the artists and albums played most. */
@Composable
fun SearchSuggestions(
    songs: List<Song>,
    user: UserData,
    onQuery: (String) -> Unit,
    onGroup: (Group) -> Unit,
    onClearRecent: () -> Unit,
) {
    fun top(name: (Song) -> String) = songs.filter { name(it).isNotBlank() }.groupBy(name).entries
        .sortedByDescending { (_, list) -> list.sumOf { user.playCounts[it.id] ?: 0 } * 1000 + list.size }
        .take(10).map { it.key }
    val artists = remember(songs, user.playCounts) { top { it.artist } }
    val albums = remember(songs, user.playCounts) { top { it.album } }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = bottomSpace(true)),
    ) {
        if (user.searches.isNotEmpty()) {
            Heading("🕘 Recent searches") { TextButton(onClearRecent) { Text("Clear") } }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                user.searches.forEach { Pill(it) { onQuery(it) } }
            }
        }
        if (artists.isNotEmpty()) {
            Heading("🎤 Top artists")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                artists.forEach { Pill(it) { onGroup(Group.Artist(it)) } }
            }
        }
        if (albums.isNotEmpty()) {
            Heading("💿 Top albums")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                albums.forEach { Pill(it) { onGroup(Group.Album(it)) } }
            }
        }
    }
}
