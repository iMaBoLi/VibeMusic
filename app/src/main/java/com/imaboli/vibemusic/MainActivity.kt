package com.imaboli.vibemusic

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.imaboli.vibemusic.ui.VibeApp

class MainActivity : ComponentActivity() {
    private val model: MainViewModel by viewModels()
    private val audioPermission =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    private val request = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (hasAudioAccess()) model.scan()
    }

    private fun hasAudioAccess() =
        ContextCompat.checkSelfPermission(this, audioPermission) == PackageManager.PERMISSION_GRANTED

    private fun askPermissions() {
        val wanted = mutableListOf(audioPermission)
        if (Build.VERSION.SDK_INT >= 33) wanted += Manifest.permission.POST_NOTIFICATIONS
        request.launch(wanted.toTypedArray())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { VibeApp(model, onRequestAccess = ::askPermissions, hasAccess = ::hasAudioAccess) }
        if (savedInstanceState == null) {
            handle(intent)
            if (!hasAudioAccess()) askPermissions()
        }
    }

    override fun onStart() {
        super.onStart()
        model.setVisible(true)
        if (hasAudioAccess()) model.scan()
    }

    override fun onStop() {
        model.setVisible(false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    /** "Open with" from a file manager or another app. */
    private fun handle(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        val name = runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull()
        model.open(uri, name ?: uri.lastPathSegment ?: "Audio")
    }
}
