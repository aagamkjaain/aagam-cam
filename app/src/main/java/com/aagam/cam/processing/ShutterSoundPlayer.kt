package com.aagam.cam.processing

import android.media.MediaActionSound

class ShutterSoundPlayer {
    private val sound = MediaActionSound().apply {
        load(MediaActionSound.SHUTTER_CLICK)
        load(MediaActionSound.START_VIDEO_RECORDING)
        load(MediaActionSound.STOP_VIDEO_RECORDING)
        load(MediaActionSound.FOCUS_COMPLETE)
    }

    fun playShutter(enabled: Boolean) {
        if (enabled) sound.play(MediaActionSound.SHUTTER_CLICK)
    }

    fun playFocus(enabled: Boolean) {
        if (enabled) sound.play(MediaActionSound.FOCUS_COMPLETE)
    }

    fun playRecordStart(enabled: Boolean) {
        if (enabled) sound.play(MediaActionSound.START_VIDEO_RECORDING)
    }

    fun playRecordStop(enabled: Boolean) {
        if (enabled) sound.play(MediaActionSound.STOP_VIDEO_RECORDING)
    }

    fun release() {
        sound.release()
    }
}
