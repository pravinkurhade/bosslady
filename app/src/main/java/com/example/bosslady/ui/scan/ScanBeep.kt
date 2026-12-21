package com.example.bosslady.ui.scan

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper

internal object ScanBeep {
    fun play() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, ToneGenerator.MAX_VOLUME)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
            Handler(Looper.getMainLooper()).postDelayed({
                runCatching { tone.release() }
            }, 250)
        }
    }
}
