package com.pixora.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pixora.app.core.audio.LocalSoundEffectManager
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.core.navigation.PixoraNavGraph

class MainActivity : ComponentActivity() {

    private val appContainer: PixoraAppContainer
        get() = (application as PixoraApplication).appContainer

    private val mainViewModel: MainViewModel by viewModels {
        MainViewModel.factory(appContainer)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()

            PixoraTheme(themeMode = uiState.themeMode) {
                CompositionLocalProvider(
                    LocalSoundEffectManager provides appContainer.soundEffectManager,
                ) {
                    PixoraNavGraph(
                        uiState = uiState,
                        appContainer = appContainer,
                        onCompleteOnboarding = mainViewModel::completeOnboarding,
                        onSelectThemeMode = mainViewModel::setThemeMode,
                        onToggleSoundEffects = { enabled ->
                            appContainer.soundEffectManager.onUserToggleChanged(enabled)
                            mainViewModel.setSoundEffectsEnabled(enabled)
                        },
                        onRefreshStorageUsage = mainViewModel::refreshStorageUsage,
                        onClearShareHistory = mainViewModel::clearShareHistory,
                    )
                }
            }
        }
    }
}
