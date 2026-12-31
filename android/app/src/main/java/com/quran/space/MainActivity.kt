package com.quran.space

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.quran.space.data.HadithRepository
import com.quran.space.data.HadithTranslationManager
import com.quran.space.data.JournalRepository
import com.quran.space.data.MadaniPackManager
import com.quran.space.data.QuranRepository
import com.quran.space.data.RecitationController
import com.quran.space.data.RecitationRepository
import com.quran.space.data.TranslationManager
import com.quran.space.ui.QuranSpaceApp
import com.quran.space.ui.components.OpeningSplash

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* playback still works even if user declines notification */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestMaxDisplayRefreshRate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            val quranRepo = remember { QuranRepository(applicationContext) }
            val hadithRepo = remember { HadithRepository(applicationContext) }
            val hadithTranslationManager = remember { HadithTranslationManager(applicationContext) }
            val recitationRepo = remember { RecitationRepository(applicationContext) }
            val recitationController = remember { RecitationController(applicationContext, recitationRepo) }
            androidx.compose.runtime.DisposableEffect(recitationController) {
                onDispose { recitationController.release() }
            }
            val journalRepo = remember { JournalRepository(applicationContext) }
            val madaniPack = remember { MadaniPackManager(applicationContext) }
            val translationManager = remember { TranslationManager(applicationContext) }
            var showOpening by remember { mutableStateOf(true) }
            Box(modifier = Modifier.fillMaxSize()) {
                QuranSpaceApp(
                    quranRepository = quranRepo,
                    hadithRepository = hadithRepo,
                    hadithTranslationManager = hadithTranslationManager,
                    recitationRepository = recitationRepo,
                    recitationController = recitationController,
                    journalRepository = journalRepo,
                    madaniPack = madaniPack,
                    translationManager = translationManager,
                )
                if (showOpening) {
                    OpeningSplash(
                        onFinished = { showOpening = false },
                        isLight = journalRepo.getThemeMode() == "LIGHT",
                    )
                }
            }
        }
    }

    /** Ask Android to run at the display's highest native refresh rate (e.g. 90/120Hz). */
    private fun requestMaxDisplayRefreshRate() {
        val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else @Suppress("DEPRECATION") windowManager.defaultDisplay
        val currentMode = activeDisplay?.mode ?: return
        val bestMode = activeDisplay.supportedModes
            .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
            .maxByOrNull { it.refreshRate }
            ?: return
        if (bestMode.modeId != currentMode.modeId) {
            window.attributes = window.attributes.apply {
                preferredDisplayModeId = bestMode.modeId
            }
        }
    }
}
