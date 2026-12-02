package com.example.mymoney.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.example.mymoney.R
import java.lang.ref.WeakReference

/**
 * Trình quản lý âm thanh chạm & rung phản hồi cho toàn ứng dụng VCN.
 * Sử dụng SoundPool tải sẵn 4 hiệu ứng WAV siêu nhẹ, tôn trọng chế độ im lặng của máy,
 * hỗ trợ chống phát lặp (debounce) để âm thanh chạm toàn cục không bao giờ chồng lên âm lưu/xóa/công tắc.
 */
object VcnFeedbackManager {

    private const val PREFS_NAME = "vcn_ui_prefs"
    private const val KEY_SOUND_ENABLED = "touch_sound_enabled"
    private const val KEY_HAPTIC_ENABLED = "touch_haptic_enabled"
    private const val GLOBAL_FALLBACK_DEBOUNCE_MS = 140L

    var soundEnabled by mutableStateOf(true)
        private set

    var hapticEnabled by mutableStateOf(true)
        private set

    private var initialized = false
    private var appContext: Context? = null
    private var rootViewRef: WeakReference<View>? = null
    private var soundPool: SoundPool? = null
    private var lastFeedbackAtMs: Long = 0L

    private var tapSoundId = 0
    private var toggleSoundId = 0
    private var successSoundId = 0
    private var deleteSoundId = 0

    fun attachRootView(view: View?) {
        rootViewRef = if (view != null) WeakReference(view) else null
    }

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true)
        hapticEnabled = prefs.getBoolean(KEY_HAPTIC_ENABLED, true)

        if (initialized) return
        initialized = true

        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(attrs)
                .build()
            tapSoundId = pool.load(ctx, R.raw.vcn_sfx_tap, 1)
            toggleSoundId = pool.load(ctx, R.raw.vcn_sfx_toggle, 1)
            successSoundId = pool.load(ctx, R.raw.vcn_sfx_success, 1)
            deleteSoundId = pool.load(ctx, R.raw.vcn_sfx_delete, 1)
            soundPool = pool
        } catch (_: Exception) {
            soundPool = null
        }
    }

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        soundEnabled = enabled
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_SOUND_ENABLED, enabled)
        }
        if (enabled) {
            markFeedbackPlayed()
            playSoundInternal(toggleSoundId, volume = 0.55f)
        }
    }

    fun setHapticEnabled(context: Context, enabled: Boolean, view: View? = null) {
        hapticEnabled = enabled
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_HAPTIC_ENABLED, enabled)
        }
        if (enabled) {
            markFeedbackPlayed()
            performHaptic(view ?: rootViewRef?.get(), HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun playTap(view: View? = null) {
        markFeedbackPlayed()
        if (soundEnabled) playSoundInternal(tapSoundId, volume = 0.48f)
        if (hapticEnabled) performHaptic(view ?: rootViewRef?.get(), HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun playToggle(view: View? = null) {
        markFeedbackPlayed()
        if (soundEnabled) playSoundInternal(toggleSoundId, volume = 0.55f)
        if (hapticEnabled) performHaptic(view ?: rootViewRef?.get(), HapticFeedbackConstants.CLOCK_TICK)
    }

    fun playSuccess(view: View? = null) {
        markFeedbackPlayed()
        if (soundEnabled) playSoundInternal(successSoundId, volume = 0.65f)
        if (hapticEnabled) performHaptic(view ?: rootViewRef?.get(), HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun playDelete(view: View? = null) {
        markFeedbackPlayed()
        if (soundEnabled) playSoundInternal(deleteSoundId, volume = 0.55f)
        if (hapticEnabled) performHaptic(view ?: rootViewRef?.get(), HapticFeedbackConstants.LONG_PRESS)
    }

    /**
     * Phát âm chạm mặc định cho mọi thao tác chạm trên toàn ứng dụng nếu thao tác đó chưa tự phát
     * âm riêng (success/delete/toggle/tap) trong 140ms gần nhất.
     */
    fun playGlobalTapIfSilent(view: View? = null) {
        val now = safeElapsedRealtime()
        if (now - lastFeedbackAtMs < GLOBAL_FALLBACK_DEBOUNCE_MS) return
        lastFeedbackAtMs = now
        if (soundEnabled) playSoundInternal(tapSoundId, volume = 0.42f)
        if (hapticEnabled) performHaptic(view ?: rootViewRef?.get(), HapticFeedbackConstants.KEYBOARD_TAP)
    }

    private fun markFeedbackPlayed() {
        lastFeedbackAtMs = safeElapsedRealtime()
    }

    private fun safeElapsedRealtime(): Long = try {
        SystemClock.elapsedRealtime()
    } catch (_: Throwable) {
        System.currentTimeMillis()
    }

    private fun playSoundInternal(soundId: Int, volume: Float) {
        if (soundId == 0) return
        val ctx = appContext ?: return
        val audioManager = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null && audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return
        }
        try {
            soundPool?.play(soundId, volume, volume, 1, 0, 1.0f)
        } catch (_: Exception) {
            // Bỏ qua an toàn nếu hệ thống audio đang bận
        }
    }

    private fun performHaptic(view: View?, constant: Int) {
        try {
            view?.performHapticFeedback(constant)
        } catch (_: Exception) {
            // Bỏ qua an toàn trên thiết bị không hỗ trợ motor rung
        }
    }
}
