package com.jaackdoe.voicedrop

import androidx.annotation.OptIn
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
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.findViewTreeLifecycleOwner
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
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.jaackdoe.voicedrop.data.MediaItem
import com.jaackdoe.voicedrop.data.MediaKind
import com.jaackdoe.voicedrop.data.LibrarySort
import com.jaackdoe.voicedrop.data.MediaLibraryRepository
import com.jaackdoe.voicedrop.playback.SpeechClaritySettings
import com.jaackdoe.voicedrop.playback.audioTrackSelectionParameters
import com.jaackdoe.voicedrop.playback.shouldRejectMediaWithoutPlayableAudio
import com.jaackdoe.voicedrop.playback.stopAndClearPlayback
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

@OptIn(UnstableApi::class)
@Composable
fun VoiceDropApp(connectPlaybackController: Boolean = true) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val compactLayout = configuration.screenWidthDp < 420
    val compactHeight = configuration.screenHeightDp < 620
    val repository = remember(context) { MediaLibraryRepository(context) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var controllerError by remember { mutableStateOf<String?>(null) }

    var library by remember { mutableStateOf(emptyList<MediaItem>()) }
    val latestLibrary = rememberUpdatedState(library)
    var isLibraryLoading by remember { mutableStateOf(true) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isSeeking by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var volume by remember { mutableFloatStateOf(1f) }
    var speechClarityEnabled by remember(context) {
        mutableStateOf(SpeechClaritySettings.load(context))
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
    var renameFrom by remember { mutableStateOf<String?>(null) }
    var renameTo by remember { mutableStateOf("") }
    var categoryItemId by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var libraryLoadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(repository) {
        val result = withContext(Dispatchers.IO) { runCatching { repository.items() } }
        result.onSuccess { library = it }
            .onFailure {
                libraryLoadError = it.message ?: "Could not load the media library."
                message = libraryLoadError
            }
        isLibraryLoading = false
    }

    fun performLibraryMutation(
        successMessage: String?,
        onUpdated: (List<MediaItem>) -> Unit = {},
        operation: () -> Unit
    ) {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    operation()
                    repository.items()
                }
            }
            result.onSuccess { updated ->
                library = updated
                onUpdated(updated)
                if (successMessage != null) message = successMessage
            }.onFailure {
                message = it.message ?: "Could not update the media library."
            }
        }
    }

    val sessionToken = remember(context) {
        SessionToken(context, ComponentName(context, VoiceDropPlaybackService::class.java))
    }
    val composeView = LocalView.current
    if (connectPlaybackController) {
        DisposableEffect(sessionToken, composeView) {
        val lifecycle = composeView.findViewTreeLifecycleOwner()?.lifecycle
        if (lifecycle == null) {
            controllerError = "Playback lifecycle unavailable."
            onDispose { }
        } else {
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
                                it.currentMediaItem?.mediaId?.let { mediaId ->
                                    selectedId = selectedLibraryIdForMedia(mediaId, library)
                                }
                                isPlaying = it.isPlaying
                                position = it.currentPosition.coerceAtLeast(0L)
                                duration = it.duration.coerceAtLeast(0L)
                                volume = it.volume.coerceIn(0f, 1f)
                                audioTrackOptions = audioTrackOptionsFrom(it.currentTracks)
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
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                message = "Importing media…"
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val item = repository.import(uri)
                        item to repository.items()
                    }
                }
                result.onSuccess { (item, updatedLibrary) ->
                    library = updatedLibrary
                    selectedId = item.id
                    message = "Imported ${item.fileName}"
                }.onFailure {
                    message = it.message ?: "Could not import this file."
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
                override fun onMediaItemTransition(mediaItem: PlayerMediaItem?, reason: Int) {
                    mediaItem?.mediaId?.let { mediaId ->
                        selectedId = selectedLibraryIdForMedia(mediaId, latestLibrary.value)
                    }
                    position = 0L
                    duration = activeController.duration.coerceAtLeast(0L)
                    audioTrackOptions = audioTrackOptionsFrom(activeController.currentTracks)
                }
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                    if (!playing) {
                        position = activeController.currentPosition.coerceAtLeast(0L)
                        val currentDuration = activeController.duration
                        if (currentDuration > 0L) duration = currentDuration
                    }
                }
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_ENDED) isPlaying = false
                    if (state == Player.STATE_READY) {
                        duration = activeController.duration.coerceAtLeast(0L)
                        if (shouldRejectMediaWithoutPlayableAudio(state, activeController.currentTracks)) {
                            message = "This file has no playable audio track."
                            stopAndClearPlayback(activeController)
                            position = 0L
                            duration = 0L
                            audioTrackOptions = emptyList()
                        }
                    }
                }
                override fun onTracksChanged(tracks: Tracks) {
                    audioTrackOptions = audioTrackOptionsFrom(tracks)
                    if (shouldRejectMediaWithoutPlayableAudio(activeController.playbackState, tracks)) {
                        message = "This file has no playable audio track."
                        stopAndClearPlayback(activeController)
                        position = 0L
                        duration = 0L
                        audioTrackOptions = emptyList()
                    }
                }
                override fun onPlayerError(error: PlaybackException) {
                    // Stop first: pausing emits a state callback that otherwise
                    // overwrites the reset progress values with the failed item's position.
                    stopAndClearPlayback(activeController)
                    isPlaying = false
                    message = "Playback error: ${error.errorCodeName}"
                    position = 0L
                    duration = 0L
                    audioTrackOptions = emptyList()
                }
            }
            activeController.addListener(listener)
            onDispose { activeController.removeListener(listener) }
        }
    }

    // Reconcile the session's current media item after either side becomes ready.
    // The controller can reconnect before the asynchronous library load completes.
    LaunchedEffect(controller, library) {
        val mediaId = controller?.currentMediaItem?.mediaId ?: return@LaunchedEffect
        selectedLibraryIdForMedia(mediaId, library)?.let { selectedId = it }
    }

    // Poll progress only during active playback. Polling while paused/idle keeps
    // Compose perpetually busy and prevents UI automation from reaching an idle state.
    LaunchedEffect(controller, isPlaying, isSeeking) {
        val activeController = controller ?: return@LaunchedEffect
        while (isPlaying && !isSeeking && activeController.isPlaying) {
            position = activeController.currentPosition.coerceAtLeast(0L)
            val length = activeController.duration
            if (length > 0L) duration = length
            delay(250L)
        }
    }

    val selected = library.firstOrNull { it.id == selectedId }
    val currentMediaId = controller?.currentMediaItem?.mediaId
    val currentPlaybackItem = library.firstOrNull { it.id == currentMediaId }
    val selectedIsCurrent = selected?.id != null && selected.id == currentMediaId
    val categories = library.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    val managedCategories = categories.filter { it != "Uncategorized" }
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
                vertical = if (compactHeight) 8.dp else 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (compactHeight) 6.dp else 12.dp)
        ) {
            Text("VoiceDrop", style = if (compactHeight) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium)
            if (!compactHeight) {
                Text("Your greeting library", style = MaterialTheme.typography.bodyLarge)
            }
            if (!compactHeight) {
                Text(
                    "Use split-screen with WhatsApp: start a voice note, play a greeting here, then review and send it in WhatsApp.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Button(
                onClick = { picker.launch(arrayOf("audio/*", "video/*")) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Import audio or video") }

            if (isLibraryLoading) {
                Text("Loading your library…", style = MaterialTheme.typography.bodyMedium)
            } else if (libraryLoadError != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Library unavailable", style = MaterialTheme.typography.titleMedium)
                        Text(libraryLoadError ?: "The saved library could not be read.")
                    }
                }
            } else if (library.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Your library is empty", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("Import audio or video. Video files are used as audio sources only; no video is displayed.")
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
                            Column(Modifier.padding(if (compactHeight) 8.dp else 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${if (item.kind == MediaKind.VIDEO) "Video · audio only" else "Audio"} • ${item.category}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "${timeText(item.durationMs)} • ${fileSizeText(item.fileSizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Column(
                                    modifier = Modifier.fillMaxWidth()
                                        .testTag("library-item-actions-${item.id}"),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(enabled = controller != null, onClick = {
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
                                            performLibraryMutation(successMessage = null) {
                                                repository.update(item.copy(isFavorite = !item.isFavorite))
                                            }
                                        }) { Text(if (item.isFavorite) "★" else "☆") }
                                    }
                                    Button(
                                        modifier = Modifier.fillMaxWidth()
                                            .testTag("set-category-${item.id}"),
                                        onClick = {
                                            if (category.isBlank()) {
                                                categoryItemId = item.id
                                                renameFrom = null
                                                categoryDialogOpen = true
                                            } else {
                                                val categoryName = category
                                                performLibraryMutation("Category updated.") {
                                                    repository.assignCategory(item, categoryName)
                                                }
                                            }
                                        }
                                    ) { Text("Set category") }
                                    Button(onClick = {
                                        if (controller?.currentMediaItem?.mediaId == item.id) {
                                            controller?.let(::stopAndClearPlayback)
                                        }
                                        if (selectedId == item.id) selectedId = null
                                        performLibraryMutation("Removed ${item.fileName}") {
                                            repository.delete(item)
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
                Column(Modifier.padding(if (compactHeight) 10.dp else 14.dp), verticalArrangement = Arrangement.spacedBy(if (compactHeight) 4.dp else 6.dp)) {
                    Text(selected?.title ?: "No greeting selected", style = MaterialTheme.typography.titleMedium)
                    if (currentPlaybackItem != null && currentPlaybackItem.id != selected?.id) {
                        Text("Currently playing: ${currentPlaybackItem.title}", style = MaterialTheme.typography.labelSmall)
                    }
                    Text(
                        if (selected?.kind == MediaKind.VIDEO) "Video source · audio only" else "Audio playback",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        modifier = Modifier.testTag("playback-seek-slider"),
                        value = if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                        onValueChange = { fraction ->
                            if (duration > 0L) {
                                isSeeking = true
                                position = (fraction * duration).toLong()
                            }
                        },
                        onValueChangeFinished = {
                            if (duration > 0L) controller?.seekTo(position.coerceIn(0L, duration))
                            isSeeking = false
                        },
                        enabled = duration > 0L
                    )
                    Text("${timeText(position)} / ${timeText(duration)}", style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(enabled = selected != null && controller != null, onClick = {
                            val activeController = controller ?: return@Button
                            val target = selected ?: return@Button
                            val targetIsCurrent = activeController.currentMediaItem?.mediaId == target.id
                            if (targetIsCurrent && activeController.isPlaying) {
                                activeController.pause()
                            } else if (
                                shouldLoadSelectedMedia(
                                    activeController.currentMediaItem?.mediaId,
                                    target.id,
                                    activeController.playbackState
                                )
                            ) {
                                activeController.setMediaItem(buildPlayerMediaItem(target, repository))
                                activeController.prepare()
                                activeController.play()
                            } else {
                                activeController.play()
                            }
                        }) {
                            Text(if (selectedIsCurrent && isPlaying) "Pause" else "Play selected")
                        }
                        Button(enabled = selected != null && controller != null, onClick = {
                            controller?.let(::stopAndClearPlayback)
                            isPlaying = false
                            position = 0L
                            duration = 0L
                            audioTrackOptions = emptyList()
                        }) { Text("Stop") }
                    }
                    if (audioTrackOptions.size > 1) {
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
                                            activeController.trackSelectionParameters = audioTrackSelectionParameters(
                                                activeController.trackSelectionParameters,
                                                option.group.mediaTrackGroup,
                                                option.trackIndices
                                            )
                                        }
                                        trackMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Text("Playback volume", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        modifier = Modifier.testTag("playback-volume-slider"),
                        value = volume,
                        onValueChange = {
                            volume = it
                            controller?.volume = it
                        },
                        valueRange = 0f..1f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            if (compactLayout) "Experimental speech EQ" else "Experimental speech clarity",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Button(onClick = {
                            speechClarityEnabled = !speechClarityEnabled
                            SpeechClaritySettings.setEnabled(context, speechClarityEnabled)
                        }) {
                            Text(if (speechClarityEnabled) "On" else "Off")
                        }
                    }
                    if (!compactHeight) {
                        Text(
                            "Reduces low rumble and gently lifts speech presence. It does not remove room noise or echo.",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
            if (categoryDialogOpen) {
                AlertDialog(
                    onDismissRequest = { categoryDialogOpen = false; renameFrom = null; renameTo = ""; categoryItemId = null },
                    title = { Text("Manage categories") },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (categoryItemId != null) {
                                Text("Assign a category to ${library.firstOrNull { it.id == categoryItemId }?.title ?: "greeting"}", modifier = Modifier.testTag("assign-category-heading"))
                                OutlinedTextField(
                                    value = category,
                                    onValueChange = { category = it },
                                    label = { Text("Category name") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                    modifier = Modifier.fillMaxWidth().testTag("assign-category-name")
                                )
                            }
                            if (managedCategories.isEmpty()) Text("Categories will appear here after you assign one to a greeting.")
                            managedCategories.forEach { name ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(name, modifier = Modifier.weight(1f))
                                    TextButton(
                                        modifier = Modifier.testTag("rename-category-$name"),
                                        onClick = { renameFrom = name; renameTo = name }
                                    ) { Text("Rename") }
                                    TextButton(
                                        modifier = Modifier.testTag("delete-category-$name"),
                                        onClick = {
                                        performLibraryMutation(
                                            successMessage = "Category moved to Uncategorized.",
                                            onUpdated = { if (categoryFilter == name) categoryFilter = "All" }
                                        ) {
                                            repository.deleteCategory(name)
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
                                (renameFrom != null && renameTo.isNotBlank()),
                            onClick = {
                                val targetId = categoryItemId
                                if (targetId != null && category.isNotBlank()) {
                                    library.firstOrNull { it.id == targetId }?.let { item ->
                                        val categoryName = category
                                        performLibraryMutation(
                                            successMessage = "Category assigned.",
                                            onUpdated = { updated ->
                                                categoryFilter = updated.firstOrNull { it.id == targetId }?.category ?: "All"
                                            }
                                        ) {
                                            repository.assignCategory(item, categoryName)
                                        }
                                    }
                                    categoryItemId = null
                                    category = ""
                                    categoryDialogOpen = false
                                } else {
                                    val oldName = renameFrom
                                    val newName = renameTo.trim()
                                    if (oldName != null && newName.isNotBlank()) {
                                        performLibraryMutation(
                                            successMessage = "Category renamed.",
                                            onUpdated = { if (categoryFilter == oldName) categoryFilter = newName }
                                        ) {
                                            repository.renameCategory(oldName, newName)
                                        }
                                    }
                                    renameFrom = null
                                    renameTo = ""
                                }
                            }
                        ) { Text(if (categoryItemId != null) "Assign category" else "Apply rename", modifier = Modifier.testTag("assign-category-confirm")) }
                    },
                    dismissButton = {
                        TextButton(onClick = { categoryDialogOpen = false; renameFrom = null; renameTo = ""; categoryItemId = null }) { Text("Close") }
                    }
                )
            }
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            controllerError?.let { Text("Playback connection: $it", style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@OptIn(UnstableApi::class)
internal fun audioTrackOptionsFrom(tracks: Tracks): List<AudioTrackOption> =
    tracks.groups.mapIndexedNotNull { groupIndex, group ->
        if (group.type != C.TRACK_TYPE_AUDIO) return@mapIndexedNotNull null
        val supportedIndices = (0 until group.length).filter { group.isTrackSupported(it) }
        if (supportedIndices.isEmpty()) return@mapIndexedNotNull null

        val format = group.getTrackFormat(supportedIndices.first())
        AudioTrackOption(
            group = group,
            trackIndices = supportedIndices,
            title = format.label?.takeIf { it.isNotBlank() }
                ?: format.language?.takeIf { it.isNotBlank() }
                ?: "Audio track ${groupIndex + 1}",
            selected = supportedIndices.any { group.isTrackSelected(it) }
        )
    }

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

/** True when the selected greeting is not the active item or playback must be restarted. */
internal fun shouldLoadSelectedMedia(
    currentMediaId: String?,
    selectedMediaId: String,
    playbackState: Int
): Boolean = currentMediaId != selectedMediaId ||
    playbackState == Player.STATE_IDLE ||
    playbackState == Player.STATE_ENDED


/** Resolves a MediaSession media ID against the current persisted library snapshot. */
internal fun selectedLibraryIdForMedia(mediaId: String?, library: List<MediaItem>): String? =
    mediaId?.takeIf { id -> library.any { it.id == id } }
