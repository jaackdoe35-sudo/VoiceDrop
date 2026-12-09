package com.jaackdoe.voicedrop

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import com.jaackdoe.voicedrop.data.MediaItem
import com.jaackdoe.voicedrop.data.MediaKind
import com.jaackdoe.voicedrop.data.MediaLibraryRepository
import com.jaackdoe.voicedrop.playback.AudioOnlyPlayer
import com.jaackdoe.voicedrop.ui.theme.VoiceDropTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VoiceDropTheme { VoiceDropApp() } }
    }
}

@Composable
fun VoiceDropApp() {
    val context = LocalContext.current
    val repository = remember(context) { MediaLibraryRepository(context) }
    val audioPlayer = remember(context) { AudioOnlyPlayer(context) }
    var library by remember { mutableStateOf(repository.items()) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var position by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }
    var volume by remember { mutableFloatStateOf(1f) }
    var category by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { repository.import(uri) }
                .onSuccess { item ->
                    library = repository.items()
                    selectedId = item.id
                    message = "Imported ${item.fileName}"
                }
                .onFailure { message = it.message ?: "Could not import this file." }
        }
    }

    DisposableEffect(audioPlayer.player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) isPlaying = false
                if (state == Player.STATE_READY) {
                    duration = audioPlayer.player.duration.coerceAtLeast(0L)
                    if (audioPlayer.player.currentTracks.groups.none { it.type == C.TRACK_TYPE_AUDIO }) {
                        message = "This file has no playable audio track."
                        audioPlayer.stop()
                    }
                }
            }
            override fun onTracksChanged(tracks: Tracks) {
                if (audioPlayer.player.playbackState == Player.STATE_READY &&
                    tracks.groups.none { it.type == C.TRACK_TYPE_AUDIO }) {
                    message = "This file has no playable audio track."
                    audioPlayer.stop()
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                isPlaying = false
                message = "Playback error: ${error.errorCodeName}"
            }
        }
        audioPlayer.player.addListener(listener)
        onDispose {
            audioPlayer.player.removeListener(listener)
            audioPlayer.release()
        }
    }

    LaunchedEffect(audioPlayer.player) {
        while (true) {
            position = audioPlayer.player.currentPosition.coerceAtLeast(0L)
            val length = audioPlayer.player.duration
            if (length > 0L) duration = length
            delay(250L)
        }
    }

    val selected = library.firstOrNull { it.id == selectedId }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("VoiceDrop", style = MaterialTheme.typography.headlineMedium)
            Text("Your greeting library", style = MaterialTheme.typography.bodyLarge)
            Button(
                onClick = { picker.launch(arrayOf("audio/*", "video/*")) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Import audio or video") }

            if (library.isEmpty()) {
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
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(library, key = { it.id }) { item ->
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
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(onClick = {
                                        selectedId = item.id
                                        message = null
                                        position = 0L
                                        duration = 0L
                                        runCatching { audioPlayer.play(repository.fileFor(item)) }
                                            .onFailure { message = it.message ?: "Playback could not start." }
                                    }) { Text("Play") }
                                    Button(onClick = {
                                        repository.update(item.copy(isFavorite = !item.isFavorite))
                                        library = repository.items()
                                    }) { Text(if (item.isFavorite) "★" else "☆") }
                                    Button(onClick = {
                                        if (category.isBlank()) message = "Enter a category name first."
                                        else {
                                            repository.update(item.copy(category = category.trim()))
                                            library = repository.items()
                                            message = "Category updated."
                                        }
                                    }) { Text("Set category") }
                                    Button(onClick = {
                                        if (selectedId == item.id) {
                                            audioPlayer.stop()
                                            selectedId = null
                                        }
                                        repository.delete(item)
                                        library = repository.items()
                                        message = "Removed ${item.fileName}"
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
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(selected?.title ?: "No greeting selected", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (selected?.kind == MediaKind.VIDEO) "Video source · audio only" else "Audio playback",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                        onValueChange = { fraction ->
                            if (duration > 0L) position = (fraction * duration).toLong()
                        },
                        onValueChangeFinished = { if (duration > 0L) audioPlayer.player.seekTo(position) },
                        enabled = duration > 0L
                    )
                    Text("${timeText(position)} / ${timeText(duration)}", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(enabled = selected != null, onClick = {
                            if (audioPlayer.player.isPlaying) audioPlayer.pause()
                            else if (audioPlayer.player.playbackState == Player.STATE_IDLE) {
                                selected?.let { audioPlayer.play(repository.fileFor(it)) }
                            } else audioPlayer.resume()
                        }) { Text(if (isPlaying) "Pause" else "Play / resume") }
                        Button(enabled = selected != null, onClick = {
                            audioPlayer.stop()
                            isPlaying = false
                            position = 0L
                        }) { Text("Stop") }
                    }
                    Text("Playback volume", style = MaterialTheme.typography.labelSmall)
                    Slider(value = volume, onValueChange = {
                        volume = it
                        audioPlayer.player.volume = it
                    }, valueRange = 0f..1f)
                }
            }
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

private fun timeText(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val seconds = ms / 1000L
    return "%d:%02d".format(seconds / 60L, seconds % 60L)
}
