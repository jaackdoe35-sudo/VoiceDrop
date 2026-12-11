package com.jaackdoe.voicedrop

import android.content.ComponentName
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Intent
import android.content.res.Configuration
import android.app.AppOpsManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.util.Rational
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem as PlayerMediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.jaackdoe.voicedrop.data.MediaItem
import com.jaackdoe.voicedrop.data.MediaKind
import com.jaackdoe.voicedrop.data.MediaLibraryRepository
import com.jaackdoe.voicedrop.playback.VoiceDropPlaybackService
import com.jaackdoe.voicedrop.playback.PlaybackPipActionReceiver
import com.jaackdoe.voicedrop.ui.theme.VoiceDropTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executor
class MainActivity : ComponentActivity() {
    var isInPipMode by mutableStateOf(false)
        private set
    private var pipPlaybackAvailable = false
    var pipPermissionAllowed by mutableStateOf(false)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refreshPipPermission()
        setContent { VoiceDropTheme { VoiceDropApp(inPictureInPicture = isInPipMode) } }
    }

    override fun onResume() {
        super.onResume()
        refreshPipPermission()
    }

    private fun refreshPipPermission() {
        pipPermissionAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val appOps = getSystemService(AppOpsManager::class.java)
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_PICTURE_IN_PICTURE,
                Process.myUid(),
                packageName
            ) == AppOpsManager.MODE_ALLOWED
        } else false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            setPictureInPictureParams(buildPictureInPictureParams(
                pipPlaybackAvailable && pipPermissionAllowed
            ))
        }
    }

    fun openPictureInPictureSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val pipSettings = Intent("android.settings.PICTURE_IN_PICTURE_SETTINGS").apply {
            data = Uri.parse("package:$packageName")
        }
        try {
            startActivity(pipSettings)
        } catch (_: Exception) {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                }
            )
        }
    }

    fun setPipPlaybackAvailable(available: Boolean) {
        pipPlaybackAvailable = available
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            setPictureInPictureParams(
                buildPictureInPictureParams(available && pipPermissionAllowed)
            )
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S &&
            pipPlaybackAvailable &&
            pipPermissionAllowed &&
            !isInPictureInPictureMode
        ) {
            enterPictureInPictureMode(buildPictureInPictureParams(true))
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    private fun buildPictureInPictureParams(available: Boolean): PictureInPictureParams {
        val actions = listOf(
            createPipAction(PlaybackPipActionReceiver.ACTION_PLAY, android.R.drawable.ic_media_play, "Play audio", 7101),
            createPipAction(PlaybackPipActionReceiver.ACTION_PAUSE, android.R.drawable.ic_media_pause, "Pause audio", 7102)
        )
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .setActions(actions)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(available)
        }
        return builder.build()
    }

    private fun createPipAction(
        action: String,
        iconResource: Int,
        title: String,
        requestCode: Int
    ): RemoteAction {
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            requestCode,
            Intent(this, PlaybackPipActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return RemoteAction(
            Icon.createWithResource(this, iconResource),
            title,
            title,
            pendingIntent
        ).apply { isEnabled = true }
    }
}

@Composable
fun VoiceDropApp(inPictureInPicture: Boolean = false) {
    val context = LocalContext.current
    val pipPermissionAllowed = (context as? MainActivity)?.pipPermissionAllowed ?: false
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

    LaunchedEffect(currentMediaId, isPlaying, controller) {
        (context as? MainActivity)?.setPipPlaybackAvailable(
            currentMediaId != null &&
                controller != null &&
                controller?.playbackState != Player.STATE_ENDED &&
                controller?.playbackState != Player.STATE_IDLE
        )
    }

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
        if (inPictureInPicture) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(8.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(selected?.title ?: "VoiceDrop", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(if (isPlaying) "Playing audio" else "Paused")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = controller != null && currentMediaId != null,
                        onClick = {
                            controller?.let { player ->
                                if (player.isPlaying) player.pause() else player.play()
                            }
                        }
                    ) { Text(if (isPlaying) "Pause" else "Play") }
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
                    ) { Text("Stop") }
                }
            }
        } else {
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

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Picture-in-picture", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (pipPermissionAllowed) {
                                "Allowed by your phone. VoiceDrop can show its audio mini-player when you leave the app."
                            } else {
                                "Allow VoiceDrop to show its audio mini-player over other apps."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = {
                                (context as? MainActivity)?.openPictureInPictureSettings()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (pipPermissionAllowed) "Manage phone permission"
                                else "Enable picture-in-picture"
                            )
                        }
                    }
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
                                Column(
                                    Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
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
}

internal fun isSelectedMediaCurrent(selectedMediaId: String?, currentMediaId: String?): Boolean =
    selectedMediaId != null && selectedMediaId == currentMediaId

internal fun hasPlayableAudioTrack(tracks: Tracks): Boolean =
    tracks.groups.any { group ->
        group.type == C.TRACK_TYPE_AUDIO &&
            (0 until group.length).any { group.isTrackSupported(it) }
    }

internal fun shouldRejectMediaWithoutPlayableAudio(playbackState: Int, tracks: Tracks): Boolean =
    (playbackState == Player.STATE_READY || playbackState == Player.STATE_ENDED) &&
        !hasPlayableAudioTrack(tracks)

private fun buildPlayerMediaItem(
    item: MediaItem,
    repository: MediaLibraryRepository
): PlayerMediaItem = PlayerMediaItem.Builder()
    .setMediaId(item.id)
    .setUri(Uri.fromFile(repository.fileFor(item)))
    .setMediaMetadata(MediaMetadata.Builder().setTitle(item.title).build())
    .build()

private fun timeText(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val seconds = ms / 1000L
    return "%d:%02d".format(seconds / 60L, seconds % 60L)
}

