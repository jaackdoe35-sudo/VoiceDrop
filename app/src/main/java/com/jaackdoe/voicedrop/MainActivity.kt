package com.jaackdoe.voicedrop

import android.content.ComponentName
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.MediaItem as PlayerMediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.jaackdoe.voicedrop.data.MediaItem
import com.jaackdoe.voicedrop.data.MediaKind
import com.jaackdoe.voicedrop.data.LibrarySort
import com.jaackdoe.voicedrop.data.MediaLibraryRepository
import com.jaackdoe.voicedrop.playback.VoiceDropPlaybackService
import com.jaackdoe.voicedrop.ui.theme.VoiceDropTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executor

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VoiceDropTheme { VoiceDropApp() } }
    }
}

@Composable
fun VoiceDropApp() {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val compactLayout = configuration.screenWidthDp < 420
    val compactHeight = configuration.screenHeightDp < 620
    val repository = remember(context) { MediaLibraryRepository(context) }
    val playbackPreferences = remember(context) {
        context.getSharedPreferences("playback_state", android.content.Context.MODE_PRIVATE)
    }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var controllerError by remember { mutableStateOf<String?>(null) }
    var currentMediaId by remember { mutableStateOf<String?>(null) }

    var library by remember { mutableStateOf(emptyList<MediaItem>()) }
    var categories by remember { mutableStateOf(emptyList<String>()) }
    var libraryLoaded by remember { mutableStateOf(false) }
    var libraryLoadSucceeded by remember { mutableStateOf(false) }
    var refreshVersion by remember { mutableStateOf(0) }
    var selectedId by remember(playbackPreferences) {
        mutableStateOf(playbackPreferences.getString("selected_media_id", null))
    }
    var isPlaying by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var volume by remember(playbackPreferences) {
        mutableFloatStateOf(playbackPreferences.getFloat("playback_volume", 1f).coerceIn(0f, 1f))
    }
    var audioTrackOptions by remember { mutableStateOf(emptyList<AudioTrackOption>()) }
    var trackMenuExpanded by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("All") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(LibrarySort.RECENT) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var categoryDialogOpen by remember { mutableStateOf(false) }
    var volumeDialogOpen by remember { mutableStateOf(false) }
    var createCategoryMode by remember { mutableStateOf(false) }
    var renameFrom by remember { mutableStateOf<String?>(null) }
    var renameTo by remember { mutableStateOf("") }
    var categoryItemId by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    suspend fun refreshLibraryState() {
        val requestVersion = ++refreshVersion
        val snapshot = withContext(Dispatchers.IO) {
            repository.snapshot()
        }
        // A slow earlier read must not overwrite a newer import or mutation refresh.
        if (requestVersion == refreshVersion) {
            library = snapshot.first
            categories = snapshot.second
            libraryLoaded = true
            libraryLoadSucceeded = true
        }
    }

    LaunchedEffect(repository) {
        runCatching { refreshLibraryState() }
            .onFailure {
                libraryLoaded = true
                message = it.message ?: "Could not load the saved library."
            }
    }

    LaunchedEffect(selectedId) {
        playbackPreferences.edit().putString("selected_media_id", selectedId).apply()
    }

    LaunchedEffect(libraryLoadSucceeded, library) {
        if (libraryLoadSucceeded && selectedId != null && library.none { it.id == selectedId }) {
            selectedId = null
        }
    }

    val sessionToken = remember(context) {
        SessionToken(context, ComponentName(context, VoiceDropPlaybackService::class.java))
    }
    DisposableEffect(sessionToken, context) {
        val lifecycle = (context as LifecycleOwner).lifecycle
        var releaseController: (() -> Unit)? = null
        var connectionGeneration = 0
        fun connectController() {
            if (releaseController != null) return
            controllerError = null
            val generation = ++connectionGeneration
            val future = MediaController.Builder(context, sessionToken).buildAsync()
            releaseController = { MediaController.releaseFuture(future) }
            future.addListener({
                if (connectionGeneration == generation) {
                    runCatching { future.get() }
                        .onSuccess {
                            controller = it
                            currentMediaId = it.currentMediaItem?.mediaId
                            isPlaying = it.isPlaying
                            position = it.currentPosition.coerceAtLeast(0L)
                            duration = it.duration.coerceAtLeast(0L)
                            audioTrackOptions = audioTrackOptionsFrom(it.currentTracks)
                            if (it.currentMediaItem == null) {
                                it.volume = volume
                            }
                            volume = it.volume.coerceIn(0f, 1f)
                        }
                        .onFailure {
                            controllerError = it.cause?.message ?: it.message ?: "Playback service unavailable."
                        }
                }
            }, Executor { runnable -> Handler(Looper.getMainLooper()).post(runnable) })
        }
        fun disconnectController() {
            connectionGeneration++
            val release = releaseController
            releaseController = null
            controller = null
            release?.invoke()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> connectController()
                Lifecycle.Event.ON_STOP -> disconnectController()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) connectController()
        onDispose {
            lifecycle.removeObserver(observer)
            disconnectController()
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                message = "Importing media…"
                try {
                    val item = withContext(Dispatchers.IO) { repository.import(uri) }
                    refreshLibraryState()
                    selectedId = item.id
                    message = "Imported ${item.fileName}"
                } catch (error: Exception) {
                    message = error.message ?: "Could not import this file."
                }
            }
        }
    }

    DisposableEffect(controller) {
        val activeController = controller
        if (activeController == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                    position = activeController.currentPosition.coerceAtLeast(0L)
                }
                override fun onPositionDiscontinuity(
                    oldPosition: Player.PositionInfo,
                    newPosition: Player.PositionInfo,
                    reason: Int
                ) {
                    position = newPosition.positionMs.coerceAtLeast(0L)
                }
                override fun onMediaItemTransition(
                    mediaItem: androidx.media3.common.MediaItem?,
                    reason: Int
                ) {
                    currentMediaId = mediaItem?.mediaId
                    mediaItem?.mediaId?.takeIf(String::isNotBlank)?.let { selectedId = it }
                }
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_ENDED) isPlaying = false
                    if (state == Player.STATE_READY) {
                        duration = activeController.duration.coerceAtLeast(0L)
                    }
                    if (shouldRejectMediaWithoutPlayableAudio(state, activeController.currentTracks)) {
                        message = "This file has no playable audio track."
                        activeController.playWhenReady = false
                        activeController.stop()
                        activeController.clearMediaItems()
                        position = 0L
                        duration = 0L
                        audioTrackOptions = emptyList()
                    }
                }
                override fun onTracksChanged(tracks: Tracks) {
                    audioTrackOptions = audioTrackOptionsFrom(tracks)
                    if (shouldRejectMediaWithoutPlayableAudio(activeController.playbackState, tracks)) {
                        message = "This file has no playable audio track."
                        activeController.playWhenReady = false
                        activeController.stop()
                        activeController.clearMediaItems()
                        position = 0L
                        duration = 0L
                        audioTrackOptions = emptyList()
                    }
                }
                override fun onPlayerError(error: PlaybackException) {
                    isPlaying = false
                    message = "Playback error: ${error.errorCodeName}"
                    position = 0L
                    duration = 0L
                    audioTrackOptions = emptyList()
                    activeController.playWhenReady = false
                    activeController.stop()
                    activeController.clearMediaItems()
                }
            }
            activeController.addListener(listener)
            onDispose { activeController.removeListener(listener) }
        }
    }

    LaunchedEffect(controller, isPlaying) {
        val activeController = controller ?: return@LaunchedEffect
        while (isPlaying) {
            position = activeController.currentPosition.coerceAtLeast(0L)
            val length = activeController.duration
            if (length > 0L) duration = length
            delay(250L)
        }
    }

    val selected = library.firstOrNull { it.id == selectedId }
    val selectedIsCurrentMedia = isSelectedMediaCurrent(selected?.id, currentMediaId)
    val managedCategories = categories
    val visibleLibrary = library.filter { item ->
        val matchesSearch = item.title.contains(searchQuery, ignoreCase = true) ||
            item.fileName.contains(searchQuery, ignoreCase = true)
        val matchesCategory = categoryFilter == "All" || item.category == categoryFilter
        val matchesFavorite = !favoritesOnly || item.isFavorite
        matchesSearch && matchesCategory && matchesFavorite
    }.let { filtered ->
        when (sortOrder) {
            LibrarySort.RECENT -> filtered.sortedByDescending { it.dateAddedMs }
            LibrarySort.TITLE -> filtered.sortedBy { it.title.lowercase() }
            LibrarySort.DURATION -> filtered.sortedByDescending { it.durationMs }
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(
                horizontal = if (compactLayout) 12.dp else 20.dp,
                vertical = if (compactHeight) 6.dp else 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (compactHeight) 6.dp else 12.dp)
        ) {
            Text("VoiceDrop", style = MaterialTheme.typography.headlineMedium)
            if (!compactHeight) {
                Text("Your greeting library", style = MaterialTheme.typography.bodyLarge)
            }
            Button(
                onClick = { picker.launch(arrayOf("audio/*", "video/*")) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Import audio or video") }

            if (!libraryLoaded) {
                Text("Loading library…")
            } else if (library.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Your library is empty", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("Import audio or video. Video files are used as audio sources only; no video is displayed.")
                        Button(onClick = { createCategoryMode = false; categoryDialogOpen = true }) { Text("Manage categories") }
                    }
                }
            } else {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search greetings") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(onClick = { categoryFilter = "All"; favoritesOnly = false }) { Text("All") }
                    Button(onClick = { favoritesOnly = !favoritesOnly }) {
                        Text(if (favoritesOnly) "★ Favorites on" else "☆ Favorites")
                    }
                    categories.forEach { name ->
                        Button(onClick = { categoryFilter = name; favoritesOnly = false }) { Text(name) }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = { sortMenuExpanded = true }) { Text("Sort: ${sortOrder.name.lowercase()}") }
                    DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                        LibrarySort.values().forEach { option ->
                            DropdownMenuItem(text = { Text(option.name.lowercase().replaceFirstChar { it.uppercase() }) }, onClick = {
                                sortOrder = option
                                sortMenuExpanded = false
                            })
                        }
                    }
                    Button(onClick = { categoryDialogOpen = true }) { Text("Manage categories") }
                }
                if (!compactHeight) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (visibleLibrary.isEmpty()) {
                        item(key = "empty-filter-result") {
                            Text("No greetings match these filters.", modifier = Modifier.padding(12.dp))
                        }
                    }
                    items(visibleLibrary, key = { it.id }) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { selectedId = item.id },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedId == item.id) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${if (item.kind == MediaKind.VIDEO) "Video · audio only" else "Audio"} • ${item.category}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "${timeText(item.durationMs)} • ${fileSizeText(item.fileSizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                if (!repository.isStoredFileAvailable(item)) {
                                    Text(
                                        "Media file missing · re-import to play",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(enabled = controller != null && repository.isStoredFileAvailable(item), onClick = {
                                        selectedId = item.id
                                        message = null
                                        position = 0L
                                        duration = 0L
                                        audioTrackOptions = emptyList()
                                        runCatching {
                                            controller?.setMediaItem(buildPlayerMediaItem(item, repository))
                                            controller?.prepare()
                                            controller?.play()
                                        }.onFailure { message = it.message ?: "Playback could not start." }
                                    }) { Text("Play") }
                                    Button(onClick = {
                                        scope.launch {
                                            try {
                                                withContext(Dispatchers.IO) {
                                                    repository.update(item.copy(isFavorite = !item.isFavorite))
                                                }
                                                refreshLibraryState()
                                            } catch (error: Exception) {
                                                message = error.message ?: "Could not update favourite."
                                            }
                                        }
                                    }) { Text(if (item.isFavorite) "★" else "☆") }
                                    Button(onClick = {
                                        if (category.isBlank()) {
                                            categoryItemId = item.id
                                            createCategoryMode = false
                                            renameFrom = null
                                            categoryDialogOpen = true
                                        } else {
                                            val categoryName = category
                                            scope.launch {
                                                try {
                                                    withContext(Dispatchers.IO) {
                                                        repository.assignCategory(item, categoryName)
                                                    }
                                                    refreshLibraryState()
                                                    categoryFilter = categories.firstOrNull {
                                                        it.equals(categoryName.trim(), ignoreCase = true)
                                                    } ?: "All"
                                                    message = "Category updated."
                                                } catch (error: Exception) {
                                                    message = error.message ?: "Could not assign category."
                                                }
                                            }
                                        }
                                    }) { Text("Set category") }
                                    Button(onClick = {
                                        if (currentMediaId == item.id) {
                                            controller?.let { activeController ->
                                                activeController.playWhenReady = false
                                                activeController.stop()
                                                activeController.clearMediaItems()
                                            }
                                            currentMediaId = null
                                            selectedId = null
                                            isPlaying = false
                                            position = 0L
                                            duration = 0L
                                            audioTrackOptions = emptyList()
                                        } else if (selectedId == item.id) {
                                            selectedId = null
                                        }
                                        scope.launch {
                                            try {
                                                withContext(Dispatchers.IO) { repository.delete(item) }
                                                refreshLibraryState()
                                                message = "Removed ${item.fileName}"
                                            } catch (error: Exception) {
                                                message = error.message ?: "Could not remove this greeting."
                                            }
                                        }
                                    }) { Text("Delete") }
                                }
                            }
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    Modifier.padding(if (compactHeight) 10.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compactHeight) 4.dp else 6.dp)
                ) {
                    Text(selected?.title ?: "No greeting selected", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (selected?.kind == MediaKind.VIDEO) "Video source · audio only" else "Audio playback",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (selected != null && !repository.isStoredFileAvailable(selected)) {
                        Text(
                            "This imported file is missing. Remove it from the library or import it again.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Text(
                        when {
                            selectedIsCurrentMedia -> "Now playing"
                            selected != null && isPlaying -> "Another greeting is playing · select Play selected to switch"
                            selected != null -> "Selected · not currently playing"
                            else -> "No playback selected"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = if (selectedIsCurrentMedia && duration > 0L) {
                            (position.toFloat() / duration).coerceIn(0f, 1f)
                        } else 0f,
                        onValueChange = { fraction ->
                            if (selectedIsCurrentMedia && duration > 0L) {
                                position = (fraction * duration).toLong()
                            }
                        },
                        onValueChangeFinished = {
                            if (selectedIsCurrentMedia && duration > 0L) controller?.seekTo(position)
                        },
                        enabled = selectedIsCurrentMedia && duration > 0L
                    )
                    Text(
                        if (selectedIsCurrentMedia) "${timeText(position)} / ${timeText(duration)}" else "—",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            enabled = selected != null &&
                                repository.isStoredFileAvailable(selected) &&
                                controller != null,
                            onClick = {
                                val activeController = controller ?: return@Button
                                val selectedItem = selected ?: return@Button
                                val selectionIsCurrent =
                                    activeController.currentMediaItem?.mediaId == selectedItem.id
                                if (!selectionIsCurrent) {
                                    message = null
                                    position = 0L
                                    duration = 0L
                                    audioTrackOptions = emptyList()
                                    activeController.setMediaItem(buildPlayerMediaItem(selectedItem, repository))
                                    activeController.prepare()
                                    activeController.play()
                                } else if (activeController.isPlaying) {
                                    activeController.pause()
                                } else if (
                                    activeController.playbackState == Player.STATE_IDLE ||
                                    activeController.playbackState == Player.STATE_ENDED
                                ) {
                                    activeController.setMediaItem(buildPlayerMediaItem(selectedItem, repository))
                                    activeController.prepare()
                                    activeController.play()
                                } else {
                                    activeController.play()
                                }
                            }
                        ) {
                            Text(
                                when {
                                    selectedIsCurrentMedia && isPlaying -> "Pause"
                                    selectedIsCurrentMedia -> "Play / resume"
                                    else -> "Play selected"
                                }
                            )
                        }
                        Button(
                            enabled = selectedIsCurrentMedia && controller != null,
                            onClick = {
                                controller?.let { activeController ->
                                    activeController.playWhenReady = false
                                    activeController.stop()
                                    activeController.clearMediaItems()
                                }
                                currentMediaId = null
                                isPlaying = false
                                position = 0L
                                duration = 0L
                                audioTrackOptions = emptyList()
                            }
                        ) { Text("Stop") }
                        if (compactHeight) {
                            Button(onClick = { volumeDialogOpen = true }) { Text("Volume") }
                        }
                    }
                    if (selectedIsCurrentMedia && audioTrackOptions.size > 1) {
                        Button(onClick = { trackMenuExpanded = true }) {
                            Text("Choose audio track")
                        }
                        DropdownMenu(
                            expanded = trackMenuExpanded,
                            onDismissRequest = { trackMenuExpanded = false }
                        ) {
                            audioTrackOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(option.title + if (option.selected) " ✓" else "")
                                    },
                                    onClick = {
                                        controller?.let { activeController ->
                                            activeController.trackSelectionParameters = selectAudioTrackParameters(
                                                activeController.trackSelectionParameters,
                                                option
                                            )
                                        }
                                        trackMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    if (!compactHeight) {
                        Text("Playback volume", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = volume,
                            onValueChange = {
                                volume = it
                                controller?.volume = it
                            },
                            onValueChangeFinished = {
                                playbackPreferences.edit().putFloat("playback_volume", volume).apply()
                            },
                            valueRange = 0f..1f
                        )
                    }
                }
            }
            if (categoryDialogOpen) {
                AlertDialog(
                    onDismissRequest = { categoryDialogOpen = false; renameFrom = null; renameTo = ""; categoryItemId = null; createCategoryMode = false },
                    title = { Text("Manage categories") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (categoryItemId != null) {
                                Text("Assign a category to ${library.firstOrNull { it.id == categoryItemId }?.title ?: "greeting"}")
                                OutlinedTextField(
                                    value = category,
                                    onValueChange = { category = it },
                                    label = { Text("Category name") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                                )
                            }
                            if (createCategoryMode) {
                                OutlinedTextField(
                                    value = category,
                                    onValueChange = { category = it },
                                    label = { Text("New category name") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                                )
                            }
                            TextButton(onClick = {
                                categoryItemId = null
                                renameFrom = null
                                createCategoryMode = true
                                category = ""
                            }) { Text("New category") }
                            if (managedCategories.isEmpty()) Text("No categories created yet.")
                            managedCategories.forEach { name ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(name, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { createCategoryMode = false; renameFrom = name; renameTo = name }) { Text("Rename") }
                                    TextButton(onClick = {
                                        scope.launch {
                                            try {
                                                withContext(Dispatchers.IO) { repository.deleteCategory(name) }
                                                refreshLibraryState()
                                                if (categoryFilter == name) categoryFilter = "All"
                                                message = "Category moved to Uncategorized."
                                            } catch (error: Exception) {
                                                message = error.message ?: "Could not delete category."
                                            }
                                        }
                                    }) { Text("Delete") }
                                }
                            }
                            if (renameFrom != null) {
                                OutlinedTextField(
                                    value = renameTo,
                                    onValueChange = { renameTo = it },
                                    label = { Text("New category name") },
                                    singleLine = true
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = (categoryItemId != null && category.isNotBlank()) ||
                                (createCategoryMode && category.isNotBlank()) ||
                                (renameFrom != null && renameTo.isNotBlank()),
                            onClick = {
                                val targetId = categoryItemId
                                val categoryName = category.trim()
                                val oldName = renameFrom
                                val newName = renameTo.trim()
                                scope.launch {
                                    try {
                                        when {
                                            targetId != null && categoryName.isNotBlank() -> {
                                                val item = library.firstOrNull { it.id == targetId }
                                                    ?: throw IllegalStateException("Greeting no longer exists.")
                                                withContext(Dispatchers.IO) {
                                                    repository.assignCategory(item, categoryName)
                                                }
                                                refreshLibraryState()
                                                categoryFilter = categories.firstOrNull {
                                                    it.equals(categoryName, ignoreCase = true)
                                                } ?: "All"
                                                categoryItemId = null
                                                category = ""
                                                categoryDialogOpen = false
                                                message = "Category assigned."
                                            }
                                            createCategoryMode && categoryName.isNotBlank() -> {
                                                withContext(Dispatchers.IO) {
                                                    repository.createCategory(categoryName)
                                                }
                                                refreshLibraryState()
                                                category = ""
                                                createCategoryMode = false
                                                categoryDialogOpen = false
                                                message = "Category created."
                                            }
                                            oldName != null && newName.isNotBlank() -> {
                                                withContext(Dispatchers.IO) {
                                                    repository.renameCategory(oldName, newName)
                                                }
                                                refreshLibraryState()
                                                if (categoryFilter == oldName) categoryFilter = newName
                                                renameFrom = null
                                                renameTo = ""
                                                message = "Category renamed."
                                            }
                                        }
                                    } catch (error: Exception) {
                                        message = error.message ?: "Could not update categories."
                                    }
                                }
                            }
                        ) {
                            Text(
                                when {
                                    categoryItemId != null -> "Assign category"
                                    createCategoryMode -> "Create category"
                                    else -> "Apply rename"
                                }
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { categoryDialogOpen = false; renameFrom = null; renameTo = ""; categoryItemId = null; createCategoryMode = false }) { Text("Close") }
                    }
                )
            }
            if (volumeDialogOpen) {
                AlertDialog(
                    onDismissRequest = { volumeDialogOpen = false },
                    title = { Text("Playback volume") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Adjust VoiceDrop playback volume.")
                            Slider(
                                value = volume,
                                onValueChange = {
                                    volume = it
                                    controller?.volume = it
                                },
                                onValueChangeFinished = {
                                    playbackPreferences.edit().putFloat("playback_volume", volume).apply()
                                },
                                valueRange = 0f..1f
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { volumeDialogOpen = false }) { Text("Done") }
                    }
                )
            }
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            controllerError?.let { Text("Playback connection: $it", style = MaterialTheme.typography.bodySmall) }
        }
    }
}

internal fun isSelectedMediaCurrent(selectedMediaId: String?, currentMediaId: String?): Boolean =
    selectedMediaId != null && selectedMediaId == currentMediaId

internal fun audioTrackOptionsFrom(tracks: Tracks): List<AudioTrackOption> =
    tracks.groups.mapNotNull { group ->
        if (group.type != C.TRACK_TYPE_AUDIO) return@mapNotNull null
        val supportedIndices = (0 until group.length).filter { group.isTrackSupported(it) }
        if (supportedIndices.isEmpty()) return@mapNotNull null
        val representative = group.getTrackFormat(supportedIndices.first())
        AudioTrackOption(
            group = group,
            trackIndices = supportedIndices,
            title = representative.label?.takeIf { it.isNotBlank() }
                ?: representative.language?.takeIf { it.isNotBlank() }
                ?: "Audio track ${tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }.indexOf(group) + 1}",
            selected = supportedIndices.any { group.isTrackSelected(it) }
        )
    }

internal fun shouldRejectMediaWithoutPlayableAudio(playbackState: Int, tracks: Tracks): Boolean =
    (playbackState == Player.STATE_READY || playbackState == Player.STATE_ENDED) &&
        audioTrackOptionsFrom(tracks).isEmpty()

internal fun selectAudioTrackParameters(
    parameters: TrackSelectionParameters,
    option: AudioTrackOption
): TrackSelectionParameters = parameters.buildUpon()
    .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
    .addOverride(TrackSelectionOverride(option.group.mediaTrackGroup, option.trackIndices))
    .build()

private fun buildPlayerMediaItem(
    item: MediaItem,
    repository: MediaLibraryRepository
): PlayerMediaItem = PlayerMediaItem.Builder()
    .setMediaId(item.id)
    .setUri(Uri.fromFile(repository.fileFor(item)))
    .setMediaMetadata(MediaMetadata.Builder().setTitle(item.title).build())
    .build()

private fun fileSizeText(bytes: Long): String = when {
    bytes <= 0L -> "Size unknown"
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "%.1f KB".format(bytes / 1024.0)
    else -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
}

private fun timeText(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val seconds = ms / 1000L
    return "%d:%02d".format(seconds / 60L, seconds % 60L)
}

internal data class AudioTrackOption(
    val group: Tracks.Group,
    val trackIndices: List<Int>,
    val title: String,
    val selected: Boolean
)
