package com.carnet.notes

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme

class MainActivity : ComponentActivity() {
    private val vm: NotesViewModel by viewModels()

    companion object {
        const val EXTRA_NOTE_ID = "noteId"
        const val EXTRA_NEW_NOTE = "newNote"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        CustomImages.touch()
        setContent {
            val dark = when (vm.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            CarnetTheme(dark) {
                CarnetApp(vm)
            }
        }
        if (savedInstanceState == null) handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        if (intent.getBooleanExtra(EXTRA_NEW_NOTE, false)) {
            intent.removeExtra(EXTRA_NEW_NOTE)
            vm.create()
            return
        }
        val id = intent.getStringExtra(EXTRA_NOTE_ID) ?: return
        intent.removeExtra(EXTRA_NOTE_ID)
        vm.openFromNotification(id)
    }

    override fun onStop() {
        vm.flush()
        super.onStop()
    }
}
