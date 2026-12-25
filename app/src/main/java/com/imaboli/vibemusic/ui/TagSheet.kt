package com.imaboli.vibemusic.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.imaboli.vibemusic.MainViewModel
import com.imaboli.vibemusic.data.Song
import com.imaboli.vibemusic.data.TagEditor
import com.imaboli.vibemusic.data.Tags

@Composable
fun TagContent(model: MainViewModel, song: Song, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var tags by remember(song.id) { mutableStateOf<Tags?>(null) }
    var failed by remember(song.id) { mutableStateOf(false) }

    Text("Edit tags", style = MaterialTheme.typography.titleLarge)
    if (Build.VERSION.SDK_INT < 26) {
        Text("Editing tags needs Android 8 or newer.")
        return
    }
    LaunchedEffect(song.id) {
        TagEditor.read(context, song).onSuccess { tags = it }.onFailure { failed = true }
    }
    val current = tags
    if (current == null) {
        if (failed) Text("The tags of this file cannot be read.") else CircularProgressIndicator()
        return
    }

    fun save() {
        model.saveTags(song, current) { ok ->
            val message = if (ok) "Tags saved" else "Could not save the tags"
            Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
        }
        onDismiss()
    }
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        if (it.resultCode == Activity.RESULT_OK) save()
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) save()
    }
    // Changing another app's file needs the user's approval, asked in a version-specific way.
    fun requestSave() {
        if (Build.VERSION.SDK_INT >= 30) {
            val request = MediaStore.createWriteRequest(context.contentResolver, listOf(song.uri))
            consent.launch(IntentSenderRequest.Builder(request.intentSender).build())
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            save()
        } else {
            permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        @Composable
        fun field(label: String, value: String, number: Boolean = false, change: (String) -> Unit) {
            OutlinedTextField(
                value, { change(if (number) it.filter(Char::isDigit) else it) },
                Modifier.fillMaxWidth(),
                label = { Text(label) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
            )
        }
        field("Title", current.title) { tags = current.copy(title = it) }
        field("Artist", current.artist) { tags = current.copy(artist = it) }
        field("Album", current.album) { tags = current.copy(album = it) }
        field("Album artist", current.albumArtist) { tags = current.copy(albumArtist = it) }
        field("Genre", current.genre) { tags = current.copy(genre = it) }
        field("Year", current.year, number = true) { tags = current.copy(year = it) }
        field("Track number", current.track, number = true) { tags = current.copy(track = it) }
        Button({ requestSave() }, Modifier.fillMaxWidth()) { Text("Save to file") }
    }
}
