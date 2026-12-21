package com.joeableframework.ecwms.pda.common.scanner

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import com.joeableframework.ecwms.pda.common.storage.TerminalSettings

class ScanFeedback(context: Context) {
    private val vibrator = context.getSystemService(Vibrator::class.java)
    private var tones: ToneGenerator? = null

    fun play(success: Boolean, settings: TerminalSettings) {
        if (if (success) settings.successSound else settings.failureSound) {
            // 有些手持设备没有可用音频通道，提示音失败不能改变作业结果。
            runCatching {
                val player = tones ?: ToneGenerator(AudioManager.STREAM_MUSIC, 70).also { tones = it }
                player.startTone(if (success) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK, 145)
            }
        }
        if (settings.haptics && vibrator?.hasVibrator() == true) {
            val duration = if (success) 45L else 145L
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                // Android 6 和 7 仍需使用时长接口。
                @Suppress("DEPRECATION")
                vibrator.vibrate(duration)
            }
        }
    }

    fun close() {
        tones?.release()
        tones = null
    }
}
