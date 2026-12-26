@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.vibe.music.ui

import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.height
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.border
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.activity.compose.BackHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vibe.music.MainViewModel
import com.vibe.music.data.Song
import com.vibe.music.data.SortBy
import com.vibe.music.data.UserData
import com.vibe.music.data.visible

/** A list of tracks opened from one of the tabs. */
sealed interface Group {
    data class Album(val name: String) : Group
    data class Artist(val name: String) : Group
    data class Folder(val name: String) : Group
    data class UserPlaylist(val id: Long) : Group
    data object RecentlyAdded : Group
    data object MostPlayed : Group
    data object RecentlyPlayed : Group
}

data class SongMenu(val song: Song, val playlistId: Long? = null)

private fun Group.songs(all: List<Song>, user: UserData): List<Song> {
    val byId = all.associateBy { it.id }
    return when (this) {
        is Group.Album -> all.filter { it.album == name }.sortedBy { it.track }
        is Group.Artist -> all.filter { it.artist == name }
        is Group.Folder -> all.filter { it.folder == name }
        is Group.UserPlaylist -> user.playlists.firstOrNull { it.id == id }?.songIds?.mapNotNull { byId[it] }.orEmpty()
        Group.RecentlyAdded -> all.sortedByDescending { it.dateAdded }.take(100)
        Group.MostPlayed -> user.playCounts.entries.sortedByDescending { it.value }.mapNotNull { byId[it.key] }.take(100)
        Group.RecentlyPlayed -> user.recent.mapNotNull { byId[it] }
    }
}

@Composable
private fun Group.title(user: UserData): String = when (this) {
    is Group.Album -> unknownAlbum(name)
    is Group.Artist -> unknownArtist(name)
    is Group.Folder -> name
    is Group.UserPlaylist -> user.playlists.firstOrNull { it.id == id }?.name.orEmpty()
    Group.RecentlyAdded -> "Recently added"
    Group.MostPlayed -> "Most played"
    Group.RecentlyPlayed -> "Recently played"
}

@Composable
fun LibraryScreen(
    model: MainViewModel,
    group: Group?,
    onGroup: (Group?) -> Unit,
    onDashboard: () -> Unit,
    onMenu: (SongMenu) -> Unit,
    onRequestAccess: () -> Unit,
    onSheet: (Sheet) -> Unit,
) {
    val all by model.songs.collectAsState()
    val hasAccess by model.access.collectAsState()
    val scanning by model.scanning.collectAsState()
    val settings by model.store.settings.collectAsState()
    val user by model.store.user.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(settings.startTab) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val songs = remember(all, settings.hiddenFolders, settings.minDurationSec, settings.sortBy, settings.sortDescending) {
        all.visible(settings)
    }

    var scope by rememberSaveable { mutableStateOf(SearchScope.ALL) }
    fun closeSearch() {
        model.store.addSearch(query)
        searching = false
        query = ""
    }
    fun openResult(target: Group) {
        closeSearch()
        onGroup(target)
    }
    BackHandler(enabled = searching) { closeSearch() }

    Column(Modifier.fillMaxSize()) {
        if (searching) {
            SearchField(query, { query = it }, { model.store.addSearch(query) }) { closeSearch() }
        } else {
            if (group == null) {
                // One row: search at the start, the name in the middle of the screen, settings at the end.
                Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Box(Modifier.align(Alignment.Center).padding(horizontal = 52.dp)) {
                        AppTitle(settings.titleStyle, Modifier.clickable { onSheet(Sheet.TitleStyles) })
                    }
                    Box(Modifier.align(Alignment.CenterStart)) {
                        ThemedButton(settings.playerStyle, Icons.Rounded.Search, "Search", { searching = true }, 44.dp)
                    }
                    Box(Modifier.align(Alignment.CenterEnd)) {
                        ThemedButton(settings.playerStyle, Icons.Rounded.Settings, "Settings", onDashboard, 44.dp)
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton({ onGroup(null) }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                    Text(
                        group.title(user),
                        Modifier.weight(1f).padding(horizontal = 8.dp),
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ThemedButton(settings.playerStyle, Icons.Rounded.Settings, "Settings", onDashboard, 44.dp)
                }
            }
        }

        val browsing = hasAccess && !(scanning && all.isEmpty())
        val searchingNow = searching
        AnimatedVisibility(browsing && !searchingNow && group == null) {
            TabBar(settings, tab) { tab = it }
        }
        val destination: Any = when {
            !hasAccess -> "access"
            !browsing -> "loading"
            searchingNow -> "search"
            else -> group ?: tab
        }
        Box(Modifier.weight(1f)) {
            AnimatedContent(
                destination,
                transitionSpec = {
                    val from = initialState
                    val to = targetState
                    pageTransition(if (from is Int && to is Int) to > from else to !is Int)
                },
                label = "library",
            ) { shown ->
                when (shown) {
                    "access" -> Empty("Audio access is needed to show your music.") {
                        Button(onRequestAccess) { Text("Allow access") }
                    }
                    "loading" -> Empty("Reading your library…") { CircularProgressIndicator() }
                    "search" -> if (query.isBlank()) {
                        SearchSuggestions(songs, user, { query = it }, ::openResult, model.store::clearSearches)
                    } else {
                        val results = remember(songs, query, scope) { songs.find(query, scope) }
                        SongList(
                            model,
                            results,
                            onMenu,
                            query = query,
                            emptyText = "No songs match “$query” 🔍",
                            onPlay = { model.store.addSearch(query) },
                            header = { SearchFilters(query, scope, results, { scope = it }, ::openResult) },
                        )
                    }
                    is Group -> SongList(
                        model,
                        shown.songs(songs, user),
                        onMenu,
                        playlistId = (shown as? Group.UserPlaylist)?.id,
                        sortable = shown is Group.Artist || shown is Group.Folder,
                        header = {
                            if (shown is Group.UserPlaylist) PlaylistActions(model, shown.id) { onGroup(null) }
                        },
                    )
                    0 -> SongList(model, songs, onMenu)
                    1 -> SongList(model, songs.filter { it.id in user.favorites }, onMenu)
                    2 -> Playlists(model, user, onGroup)
                    3 -> GroupList(songs.groupBy { it.album }, Icons.Rounded.Album, { unknownAlbum(it) }) { onGroup(Group.Album(it)) }
                    4 -> GroupList(songs.groupBy { it.artist }, Icons.Rounded.Person, { unknownArtist(it) }) { onGroup(Group.Artist(it)) }
                    else -> GroupList(songs.groupBy { it.folder }, Icons.Rounded.Folder, { it }) { onGroup(Group.Folder(it)) }
                }
            }
        }
    }
}

@Composable
fun sortName(by: SortBy): String = when (by) {
    SortBy.TITLE -> "Title"
    SortBy.ARTIST -> "Artist"
    SortBy.ALBUM -> "Album"
    SortBy.DATE -> "Date added"
    SortBy.DURATION -> "Duration"
}

@Composable
private fun Empty(text: String, action: @Composable () -> Unit = {}) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text, textAlign = TextAlign.Center)
        Spacer(Modifier.size(16.dp))
        action()
    }
}

@Composable
private fun SongList(
    model: MainViewModel,
    songs: List<Song>,
    onMenu: (SongMenu) -> Unit,
    playlistId: Long? = null,
    header: @Composable () -> Unit = {},
    query: String = "",
    emptyText: String = "Nothing here yet.",
    onPlay: () -> Unit = {},
    sortable: Boolean = true,
) {
    val state by model.player.state.collectAsState()
    val settings by model.store.settings.collectAsState()
    val floating = bottomSpace(state.current != null)
    Column(Modifier.fillMaxSize()) {
        header()
        if (songs.isEmpty()) {
            Empty(emptyText)
            return@Column
        }
        ListBar(model, songs.size, sortable)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = floating + if (settings.playButtons) 152.dp else 12.dp)) {
                itemsIndexed(songs) { index, song ->
                    SongRow(
                        song = song,
                        current = state.current?.id == song.id,
                        playing = state.playing,
                        onClick = {
                            onPlay()
                            model.player.play(songs, index)
                        },
                        onMenu = { onMenu(SongMenu(song, playlistId)) },
                        artwork = settings.listArtwork,
                        query = query,
                    )
                }
            }
            val bottom by animateDpAsState(floating + 12.dp, label = "fab")
            if (settings.playButtons) {
                Column(
                    Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = bottom),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FloatingAction(Icons.Rounded.Shuffle, "Shuffle", primary = false) { model.player.play(songs, 0, shuffle = true) }
                    FloatingAction(Icons.Rounded.PlayArrow, "Play all", primary = true) { model.player.play(songs, 0) }
                }
            }
        }
    }
}

/** An action hovering over the list; a press plays the switching animation of the theme. */
@Composable
private fun FloatingAction(icon: ImageVector, label: String, primary: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val theme = LocalVibe.current.theme
    var presses by remember { mutableIntStateOf(0) }
    Box(Modifier.appear()) {
        ThemedButton(
            theme, icon, label,
            onClick = {
                presses++
                onClick()
            },
            size = 58.dp, primary = primary, trigger = presses,
            solid = if (primary) c.primary else c.surfaceContainerHigh,
        )
    }
}

/** The number of songs and, for lists that can be reordered, the sort controls. */
@Composable
private fun ListBar(model: MainViewModel, count: Int, sortable: Boolean) {
    val settings by model.store.settings.collectAsState()
    val c = MaterialTheme.colorScheme
    val shape = themeShape(LocalVibe.current.theme, 18)
    var open by remember { mutableStateOf(false) }
    val turn by animateFloatAsState(if (settings.sortDescending) 180f else 0f, label = "direction")
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 6.dp).height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            val theme = LocalVibe.current.theme
            Row(
                Modifier.vibeSurface(18).border(1.dp, c.primary.copy(alpha = 0.45f), shape).height(40.dp).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tabEmojis(theme).first())
                Text(
                    "$count",
                    Modifier.padding(horizontal = 6.dp),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    fontFamily = themeFont(theme),
                    color = c.primary,
                )
                Text("songs", style = MaterialTheme.typography.labelLarge, fontFamily = themeFont(theme), color = c.onSurfaceVariant)
            }
        }
        if (!sortable) return@Row
        Row(
            Modifier.clip(shape).background(c.primaryContainer.copy(alpha = 0.7f)).border(1.dp, c.primary.copy(alpha = 0.45f), shape),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                Row(
                    Modifier.height(40.dp).clickable(onClickLabel = "Sort by") { open = true }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Sort, null, Modifier.size(18.dp), tint = c.primary)
                    AnimatedContent(settings.sortBy, label = "sort") { by ->
                        Text(sortName(by), Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.labelLarge)
                    }
                    Icon(Icons.Rounded.ExpandMore, null, Modifier.size(18.dp))
                }
                DropdownMenu(open, { open = false }) {
                    SortBy.entries.forEach { by ->
                        val selected = settings.sortBy == by
                        DropdownMenuItem(
                            text = { Text(sortName(by), color = if (selected) c.primary else Color.Unspecified) },
                            leadingIcon = { Icon(sortIcon(by), null, tint = if (selected) c.primary else c.onSurfaceVariant) },
                            trailingIcon = { if (selected) Icon(Icons.Rounded.Check, null, tint = c.primary) },
                            onClick = {
                                model.store.edit { it.copy(sortBy = by) }
                                open = false
                            },
                        )
                    }
                }
            }
            Box(Modifier.width(1.dp).height(22.dp).background(c.primary.copy(alpha = 0.4f)))
            Box(
                Modifier.size(40.dp).clickable { model.store.edit { it.copy(sortDescending = !it.sortDescending) } },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.ArrowUpward,
                    if (settings.sortDescending) "Descending" else "Ascending",
                    Modifier.size(18.dp).graphicsLayer { rotationZ = turn },
                    tint = c.primary,
                )
            }
        }
    }
}

private fun sortIcon(by: SortBy): ImageVector = when (by) {
    SortBy.TITLE -> Icons.Rounded.SortByAlpha
    SortBy.ARTIST -> Icons.Rounded.Person
    SortBy.ALBUM -> Icons.Rounded.Album
    SortBy.DATE -> Icons.Rounded.CalendarMonth
    SortBy.DURATION -> Icons.Rounded.Schedule
}

@Composable
private fun SongRow(
    song: Song,
    current: Boolean,
    playing: Boolean,
    onClick: () -> Unit,
    onMenu: () -> Unit,
    artwork: Boolean,
    query: String = "",
) {
    val c = MaterialTheme.colorScheme
    val mark = SpanStyle(color = c.primary, fontWeight = FontWeight.ExtraBold)
    val vibe = LocalVibe.current
    val pad = if (vibe.compact) 5.dp else 9.dp
    val radius = vibe.radius.coerceAtMost(28)
    Row(
        Modifier.fillMaxWidth()
            .appear()
            .padding(horizontal = 12.dp, vertical = if (vibe.compact) 3.dp else 5.dp)
            .vibeSurface(radius)
            // A soft wash of the accent colour behind the cover, stronger on the playing track.
            .background(Brush.horizontalGradient(listOf(c.primary.copy(alpha = if (current) 0.26f else 0.09f), Color.Transparent)))
            .then(if (current) Modifier.nowPlaying(playing, radius).playingWave(playing, radius) else Modifier)
            .combinedClickable(onClick = onClick, onLongClick = onMenu)
            .padding(start = pad, top = pad, bottom = pad, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val coverShape = RoundedCornerShape((vibe.radius * 2 / 3).coerceAtMost(20).dp)
        if (artwork) {
            Box(
                Modifier.size(if (vibe.compact) 44.dp else 62.dp)
                    .clip(coverShape)
                    .border(1.dp, c.primary.copy(alpha = if (current) 0.9f else 0.35f), coverShape),
            ) {
                Artwork(song.uri, Modifier.fillMaxSize(), size = 128)
            }
        }
        Column(
            Modifier.weight(1f).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (vibe.compact) 1.dp else 3.dp),
        ) {
            Text(
                highlighted(song.title, query, mark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (current) c.primary else Color.Unspecified,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                highlighted(unknownArtist(song.artist), query, mark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = c.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoChip(Icons.Rounded.Schedule, formatTime(song.duration))
                // The album takes what is left of the line.
                if (!vibe.compact) InfoChip(Icons.Rounded.Album, unknownAlbum(song.album), Modifier.weight(1f, fill = false), query, mark)
            }
        }
        MoreButton(current, onMenu)
    }
}

/** The menu button of a row: three dots in the corner shape of the theme, on a small glass tile. */
@Composable
private fun MoreButton(current: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val theme = LocalVibe.current.theme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.85f else 1f, label = "press")
    val tile = themeShape(theme, 14)
    val dot = themeShape(theme, 6)
    Box(
        Modifier.size(44.dp).clickable(interaction, indication = null, onClickLabel = "More", role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier.size(width = 30.dp, height = 38.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(tile)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            c.primary.copy(alpha = if (pressed || current) 0.32f else 0.16f),
                            c.tertiary.copy(alpha = if (pressed || current) 0.2f else 0.07f),
                        ),
                    ),
                )
                .border(1.dp, c.primary.copy(alpha = if (current) 0.8f else 0.3f), tile)
                .semantics { contentDescription = "More" },
        ) {
            val side = 5.dp.toPx()
            val outline = dot.createOutline(Size(side, side), layoutDirection, this)
            listOf(c.primary, lerp(c.primary, c.tertiary, 0.5f), c.tertiary).forEachIndexed { i, color ->
                translate((size.width - side) / 2, (size.height - side) / 2 + (i - 1) * 8.dp.toPx()) {
                    drawOutline(outline, color)
                }
            }
        }
    }
}

/** A small rounded label with one detail of a track. */
@Composable
private fun InfoChip(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    query: String = "",
    mark: SpanStyle = SpanStyle(),
) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier.clip(CircleShape).background(c.primary.copy(alpha = 0.13f)).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, null, Modifier.size(12.dp), tint = c.primary)
        Text(
            highlighted(text, query, mark),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall,
            color = c.onSurfaceVariant,
        )
    }
}

@Composable
private fun EntryRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .appear()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .vibeSurface()
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(36.dp).clip(CircleShape), tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun GroupList(
    groups: Map<String, List<Song>>,
    icon: ImageVector,
    label: @Composable (String) -> String,
    onOpen: (String) -> Unit,
) {
    val keys = remember(groups) { groups.keys.sortedWith(String.CASE_INSENSITIVE_ORDER) }
    if (keys.isEmpty()) return Empty("Nothing here yet.")
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = bottomSpace(true))) {
        items(keys) { key ->
            EntryRow(icon, label(key), "${groups[key]?.size ?: 0} songs") { onOpen(key) }
        }
    }
}

@Composable
private fun Playlists(model: MainViewModel, user: UserData, onGroup: (Group) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = bottomSpace(true))) {
        item {
            val smart = "Smart list"
            EntryRow(Icons.Rounded.NewReleases, "Recently added", smart) { onGroup(Group.RecentlyAdded) }
            EntryRow(Icons.Rounded.Whatshot, "Most played", smart) { onGroup(Group.MostPlayed) }
            EntryRow(Icons.Rounded.History, "Recently played", smart) { onGroup(Group.RecentlyPlayed) }
            EntryRow(Icons.Rounded.Add, "New playlist", "") { creating = true }
        }
        items(user.playlists) { p ->
            EntryRow(Icons.AutoMirrored.Rounded.PlaylistPlay, p.name, "${p.songIds.size} songs") {
                onGroup(Group.UserPlaylist(p.id))
            }
        }
    }
    if (creating) {
        NameDialog("New playlist", "", { creating = false }) {
            model.store.createPlaylist(it)
            creating = false
        }
    }
}

@Composable
private fun PlaylistActions(model: MainViewModel, id: Long, onDeleted: () -> Unit) {
    val user by model.store.user.collectAsState()
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val name = user.playlists.firstOrNull { it.id == id }?.name ?: return
    Row(Modifier.padding(horizontal = 16.dp)) {
        TextButton({ renaming = true }) {
            Icon(Icons.Rounded.Edit, null)
            Text("Rename")
        }
        TextButton({ deleting = true }) {
            Icon(Icons.Rounded.Delete, null)
            Text("Delete playlist")
        }
    }
    if (renaming) {
        NameDialog("Rename", name, { renaming = false }) {
            model.store.renamePlaylist(id, it)
            renaming = false
        }
    }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Delete this playlist?") },
            text = { Text(name) },
            confirmButton = {
                TextButton({
                    deleting = false
                    onDeleted()
                    model.store.deletePlaylist(id)
                }) { Text("Delete") }
            },
            dismissButton = { TextButton({ deleting = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(name, { name = it }, Modifier.appear(), singleLine = true) },
        confirmButton = {
            TextButton({ onDone(name) }, enabled = name.isNotBlank()) { Text("Save") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}
