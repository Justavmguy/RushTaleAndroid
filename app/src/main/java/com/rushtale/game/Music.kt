package com.rushtale.game

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri

object Music {
    private var player: MediaPlayer? = null
    private var customPath: String? = null
    private var musicOn = true
    private var volume = 30

    fun load(ctx: Context) {
        val prefs = ctx.getSharedPreferences("rushtale", Context.MODE_PRIVATE)
        musicOn = prefs.getBoolean("music.on", true)
        volume = prefs.getInt("music.volume", 30)
        customPath = prefs.getString("music.custom", null)
        start(ctx)
    }

    fun start(ctx: Context) {
        stop()
        player = try {
            val mp = MediaPlayer()
            val path = customPath
            if (path != null && path.startsWith("content://")) {
                mp.setDataSource(ctx, Uri.parse(path))
            } else {
                val resId = ctx.resources.getIdentifier("music", "raw", ctx.packageName)
                mp.setDataSource(ctx, Uri.parse("android.resource://${ctx.packageName}/$resId"))
            }
            mp.isLooping = true
            mp.setVolume(volume / 100f, volume / 100f)
            if (!musicOn) mp.setVolume(0f, 0f)
            mp.prepare()
            mp.start()
            mp
        } catch (e: Exception) { null }
    }

    fun stop() {
        player?.let { try { it.stop(); it.release() } catch (e: Exception) {} }
        player = null
    }

    fun setOn(on: Boolean, ctx: Context) {
        musicOn = on
        ctx.getSharedPreferences("rushtale", Context.MODE_PRIVATE).edit().putBoolean("music.on", on).apply()
        player?.setVolume(if (on) volume / 100f else 0f, if (on) volume / 100f else 0f)
    }

    fun setVolume(v: Int, ctx: Context) {
        volume = v
        ctx.getSharedPreferences("rushtale", Context.MODE_PRIVATE).edit().putInt("music.volume", v).apply()
        if (musicOn) player?.setVolume(v / 100f, v / 100f)
    }

    fun setCustom(ctx: Context, uri: Uri?) {
        customPath = uri?.toString()
        ctx.getSharedPreferences("rushtale", Context.MODE_PRIVATE).edit().putString("music.custom", customPath).apply()
        start(ctx)
    }

    fun restoreOriginal(ctx: Context) {
        customPath = null
        ctx.getSharedPreferences("rushtale", Context.MODE_PRIVATE).edit().remove("music.custom").apply()
        start(ctx)
    }

    val isOn: Boolean get() = musicOn
    val currentVolume: Int get() = volume
    val hasCustom: Boolean get() = customPath != null
}
