package com.pixora.app.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import androidx.compose.runtime.staticCompositionLocalOf
import com.pixora.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

enum class PixoraSound(val rawResId: Int, val volume: Float) {
    CART_ADD(R.raw.sfx_cart_add, 0.72f),
    REMOVE(R.raw.sfx_remove, 0.65f),
    SUCCESS(R.raw.sfx_success, 0.75f),
    SHARE(R.raw.sfx_share, 0.72f),
    ERROR(R.raw.sfx_error, 0.68f),
}

/**
 * Lifecycle-safe, low-latency UI Sound Effects manager backed by Android's [SoundPool].
 *
 * - Uses `USAGE_ASSISTANCE_SONIFICATION` + `CONTENT_TYPE_SONIFICATION` so background music is
 *   never ducked or interrupted.
 * - Respects both the user's DataStore preference (`soundEffectsEnabled`) AND device ringer mode
 *   (plays only in [AudioManager.RINGER_MODE_NORMAL]; silent in Silent/Vibrate modes).
 * - Guards all audio hardware calls with `try/catch` so platform quirks can never crash the app.
 */
class SoundEffectManager(
    context: Context,
    soundEffectsEnabledFlow: Flow<Boolean>,
) {
    private val appContext = context.applicationContext
    private val audioManager: AudioManager? =
        runCatching { appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()

    private val isEnabled = AtomicBoolean(true)
    private val isReleased = AtomicBoolean(false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val soundIdMap = ConcurrentHashMap<PixoraSound, Int>()
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()

    private var soundPool: SoundPool? = null

    init {
        initSoundPool()
        scope.launch {
            soundEffectsEnabledFlow.collect { enabled ->
                isEnabled.set(enabled)
            }
        }
    }

    private fun initSoundPool() {
        try {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val pool = SoundPool.Builder()
                .setMaxStreams(MAX_STREAMS)
                .setAudioAttributes(attributes)
                .build()

            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    loadedSoundIds.add(sampleId)
                }
            }

            PixoraSound.entries.forEach { sound ->
                val sampleId = pool.load(appContext, sound.rawResId, 1)
                if (sampleId != 0) {
                    soundIdMap[sound] = sampleId
                }
            }

            soundPool = pool
        } catch (_: Exception) {
            soundPool = null
        }
    }

    fun play(sound: PixoraSound, bypassPreferenceCheck: Boolean = false) {
        if (isReleased.get()) return
        if (!bypassPreferenceCheck && !isEnabled.get()) return
        if (!isDeviceInNormalRingerMode()) return

        try {
            val pool = soundPool ?: return
            val sampleId = soundIdMap[sound] ?: return
            if (sampleId !in loadedSoundIds) return
            pool.play(
                sampleId,
                sound.volume,
                sound.volume,
                1,
                0,
                1.0f,
            )
        } catch (_: Exception) {
            // Safely ignore audio hardware errors
        }
    }

    fun playCartAdd() = play(PixoraSound.CART_ADD)

    fun playRemove() = play(PixoraSound.REMOVE)

    fun playSuccess() = play(PixoraSound.SUCCESS)

    fun playShare() = play(PixoraSound.SHARE)

    fun playError() = play(PixoraSound.ERROR)

    /**
     * Immediately updates the in-memory enabled flag and plays `sfx_cart_add` once when
     * toggled ON (still respecting device Silent/Vibrate mode).
     */
    fun onUserToggleChanged(enabled: Boolean) {
        isEnabled.set(enabled)
        if (enabled) {
            play(PixoraSound.CART_ADD, bypassPreferenceCheck = true)
        }
    }

    fun release() {
        if (!isReleased.compareAndSet(false, true)) return
        scope.cancel()
        loadedSoundIds.clear()
        soundIdMap.clear()
        try {
            soundPool?.release()
        } catch (_: Exception) {
            // Safely ignore release errors
        } finally {
            soundPool = null
        }
    }

    private fun isDeviceInNormalRingerMode(): Boolean {
        return try {
            val mode = audioManager?.ringerMode ?: return false
            mode == AudioManager.RINGER_MODE_NORMAL
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        private const val MAX_STREAMS = 3
    }
}

val LocalSoundEffectManager = staticCompositionLocalOf<SoundEffectManager?> { null }
