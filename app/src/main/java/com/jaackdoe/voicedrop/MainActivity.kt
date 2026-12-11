package com.jaackdoe.voicedrop

import android.content.ComponentName
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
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
    val repository = remember(context) { MediaLibraryRepository(context) }
    val playbackPreferences = remember(context) {
        context.getSharedPreferences("playback_state", android.content.Context.MODE_PRIVATE)
    }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    var controller by remember { mutableStateOf<MediaController?>(null) }
    var controllerError by remember { mutableStateOf<String?>(null) }
    var currentMediaId by remember { mutableStateOf<String?>(null) }
    var library by remember { mutableStateOf(emptyList<MediaItem>()) }
    var libraryLoaded by remember { mutableStateOf(false) }
    var selectedId by remember(playbackPreferences) {
        mutableStateOf(playbackPreferences.getString("selected_media_id", null))
    }
    var isPlaying by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var message by remember { mutableStateOf<String?>(null) }

    suspend fun refreshLibrary() {
        library = withContext(Dispatchers.IO) { repository.items() }
        libraryLoaded = true
    }

    LaunchedEffect(repository) {
        runCatching { refreshLibrary() }
            .onFailure {
                libraryLoaded = true
                message = it.message ?: "Could not load saved media."
            }
    }

    LaunchedEffect(selectedId) {
        playbackPreferences.edit().putString("selected_media_id", selectedId).apply()
    }

    LaunchedEffect(library, libraryLoaded) {
        if (libraryLoaded && selectedId != null && library.none { it.id == selectedId }) {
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
                        .onSuccess { player ->
                            controller = player
                            currentMediaId = player.currentMediaItem?.mediaId
                            isPlaying = player.isPlaying
                            position = player.currentPosition.coerceAtLeast(0L)
                            duration = player.duration.coerceAtLeast(0L)
                        }
                        .onFailure {
                            controllerError = it.cause?.message
                                ?: it.message ?: "Playback service unavailable."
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
                runCatching {
                    withContext(Dispatchers.IO) { repository.import(uri) }
                }.onSuccess { item ->
                    refreshLibrary()
                    selectedId = item.id
                    message = "Imported ${item.fileName}"
                }.onFailure { error ->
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
                        currentMediaId = null
                        position = 0L
                        duration = 0L
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    isPlaying = false
                    message = "Playback error: ${error.errorCodeName}"
                    position = 0L
                    duration = 0L
                    activeController.playWhenReady = false
                    activeController.stop()
                    activeController.clearMediaItems()
                    currentMediaId = null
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

    fun startPlayback(item: MediaItem) {
        val activeController = controller
        if (activeController == null) {
            message = "Playback is still connecting. Try again in a moment."
            return
        }
        selectedId = item.id
        message = null
        position = 0L
        duration = 0L
        runCatching {
            activeController.setMediaItem(buildPlayerMediaItem(item, repository))
            activeController.prepare()
            activeController.play()
        }.onFailure {
            message = it.message ?: "Playback could not start."
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            val compactHeight = maxHeight < 600.dp || configuration.screenHeightDp < 700
            Column(
                modifier = Modifier.fillMaxSize().padding(
                    horizontal = if (compactLayout) 12.dp else 20.dp,
                    vertical = if (compactHeight) 8.dp else 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(if (compactHeight) 8.dp else 12.dp)
            ) {
                Text("VoiceDrop", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Choose a file and play its audio. Video files play audio only.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = { picker.launch(arrayOf("audio/*", "video/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Choose audio or video")
                }

                if (!libraryLoaded) {
                    Text("Loading media…")
                } else if (library.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text(
                            "No media selected yet.",
                            modifier = Modifier.padding(18.dp),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(library, key = { it.id }) { item ->
                            val available = repository.isStoredFileAvailable(item)
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { selectedId = item.id },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selectedId == item.id) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            if (item.kind == MediaKind.VIDEO) "Video · audio only" else "Audio",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        if (!available) {
                                            Text(
                                                "File missing · choose it again to import",
                                                color = MaterialTheme.colorScheme.error,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                    Button(
                                        enabled = available && controller != null,
                                        onClick = { startPlayback(item) }
                                    ) {
                                        Text("Play")
                                    }
                                }
                            }
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            selected?.title ?: "No media selected",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            when {
                                selectedIsCurrentMedia && isPlaying -> "Playing audio"
                                selectedIsCurrentMedia -> "Paused"
                                selected != null -> "Ready to play"
                                else -> "Select a file above"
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
                                if (selectedIsCurrentMedia && duration > 0L) {
                                    controller?.seekTo(position)
                                }
                            },
                            enabled = selectedIsCurrentMedia && duration > 0L
                        )
                        Text(
                            if (selectedIsCurrentMedia) "${timeText(position)} / ${timeText(duration)}" else "—",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = selected != null &&
                                    repository.isStoredFileAvailable(selected) &&
                                    controller != null,
                                onClick = {
                                    val item = selected ?: return@Button
                                    val player = controller ?: return@Button
                                    val isCurrent = player.currentMediaItem?.mediaId == item.id
                                    if (!isCurrent ||
                                        player.playbackState == Player.STATE_IDLE ||
                                        player.playbackState == Player.STATE_ENDED
                                    ) {
                                        startPlayback(item)
                                    } else if (player.isPlaying) {
                                        player.pause()
                                    } else {
                                        player.play()
                                    }
                                }
                            ) {
                                Text(
                                    if (selectedIsCurrentMedia && isPlaying) "Pause" else "Play"
                                )
                            }
                            Button(
                                enabled = selectedIsCurrentMedia && controller != null,
                                onClick = {
                                    controller?.let { player ->
                                        player.playWhenReady = false
                                        player.stop()
                                        player.clearMediaItems()
                                    }
                                    currentMediaId = null
                                    isPlaying = false
                                    position = 0L
                                    duration = 0L
                                }
                            ) {
                                Text("Stop")
                            }
                        }
                    }
                }

                message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                controllerError?.let {
                    Text("Playback connection: $it", style = MaterialTheme.typography.bodySmall)
                }
            }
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
