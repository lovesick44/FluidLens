package com.lovesick44.fluidlens.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lovesick44.fluidlens.theme.GlassQuality

/**
 * Real, persisted gallery settings (SharedPreferences "fluidlens_prefs"). Every field is a
 * Compose state so a change in Settings updates the screens immediately, and is written to disk
 * so it survives the next launch. [load] runs once when the app starts.
 */
object Prefs {
    private const val FILE = "fluidlens_prefs"
    private fun sp(c: Context) = c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** Show the PHOTOS / VIDEOS / ALBUMS counts strip on Home. */
    var homeCounts by mutableStateOf(true)
        private set
    /** Reopen on the dock tab you left. */
    var rememberTab by mutableStateOf(true)
        private set
    /** Video player: play the next clip when one ends. */
    var autoNext by mutableStateOf(true)
        private set
    /** Video player default loop: 0 Off, 1 All, 2 One. */
    var loopMode by mutableIntStateOf(0)
        private set
    /** Photo slideshow interval in seconds (2, 4 or 8). */
    var slideshowSec by mutableIntStateOf(4)
        private set
    /** Viewer controls auto-hide delay in seconds (3, 5 or 10). */
    var hideSec by mutableIntStateOf(5)
        private set
    /** Mix videos into the Home RECENT strip. */
    var recentVideos by mutableStateOf(true)
        private set
    /** Default sort in Pics / Videos: 0 Newest, 1 Oldest, 2 Name. */
    var sort by mutableIntStateOf(0)
        private set
    /** Trash retention in days; 0 = keep forever (nothing is purged). */
    var keepDays by mutableIntStateOf(0)
        private set
    /** Last dock tab name, saved only while [rememberTab] is on. */
    var lastTab by mutableStateOf<String?>(null)
        private set

    /** Glass render quality (LOW / MEDIUM / HIGH), persisted so it survives the next launch. */
    var glassQuality by mutableStateOf(GlassQuality.HIGH)
        private set

    fun load(c: Context) {
        val p = sp(c)
        homeCounts = p.getBoolean("homeCounts", true)
        rememberTab = p.getBoolean("rememberTab", true)
        autoNext = p.getBoolean("autoNext", true)
        loopMode = p.getInt("loopMode", 0).coerceIn(0, 2)
        slideshowSec = p.getInt("slideshowSec", 4).let { if (it in listOf(2, 4, 8)) it else 4 }
        hideSec = p.getInt("hideSec", 5).let { if (it in listOf(3, 5, 10)) it else 5 }
        recentVideos = p.getBoolean("recentVideos", true)
        sort = p.getInt("sort", 0).coerceIn(0, 2)
        keepDays = p.getInt("keepDays", 0).coerceIn(0, 3650)
        lastTab = p.getString("lastTab", null)
        glassQuality = runCatching { GlassQuality.valueOf(p.getString("glassQuality", null) ?: "") }
            .getOrDefault(GlassQuality.HIGH)
    }

    fun setHomeCounts(c: Context, v: Boolean) { homeCounts = v; sp(c).edit().putBoolean("homeCounts", v).apply() }
    fun setRememberTab(c: Context, v: Boolean) { rememberTab = v; sp(c).edit().putBoolean("rememberTab", v).apply() }
    fun setAutoNext(c: Context, v: Boolean) { autoNext = v; sp(c).edit().putBoolean("autoNext", v).apply() }
    fun setLoopMode(c: Context, v: Int) { loopMode = v; sp(c).edit().putInt("loopMode", v).apply() }
    fun setSlideshowSec(c: Context, v: Int) { slideshowSec = v; sp(c).edit().putInt("slideshowSec", v).apply() }
    fun setHideSec(c: Context, v: Int) { hideSec = v; sp(c).edit().putInt("hideSec", v).apply() }
    fun setRecentVideos(c: Context, v: Boolean) { recentVideos = v; sp(c).edit().putBoolean("recentVideos", v).apply() }
    fun setSort(c: Context, v: Int) { sort = v; sp(c).edit().putInt("sort", v).apply() }
    fun setKeepDays(c: Context, v: Int) { keepDays = v; sp(c).edit().putInt("keepDays", v).apply() }
    fun setLastTab(c: Context, name: String) {
        if (lastTab == name) return
        lastTab = name
        sp(c).edit().putString("lastTab", name).apply()
    }

    fun setGlassQuality(c: Context, q: GlassQuality) {
        glassQuality = q
        sp(c).edit().putString("glassQuality", q.name).apply()
    }

    /**
     * Saved playback position for one clip in milliseconds (0 = none), keyed by the clip's
     * content URI. The video player resumes from here next time the clip is opened.
     */
    fun resumePosition(c: Context, key: String): Long = sp(c).getLong("resume_" + key, 0L)

    /**
     * Remembers where playback of [key] was left. The first few seconds and the final five
     * seconds are not remembered, so a clip always starts from the top when it was barely
     * started or already watched to the end.
     */
    fun setResumePosition(c: Context, key: String, ms: Long, durationMs: Long = 0L) {
        val nearEnd = durationMs > 0L && ms >= durationMs - 5000L
        val e = sp(c).edit()
        if (ms <= 3000L || nearEnd) e.remove("resume_" + key) else e.putLong("resume_" + key, ms)
        e.apply()
    }

    /** Default sort for the Pics and Videos tabs. */
    fun defaultMediaSort(): MediaSort = when (sort) {
        1 -> MediaSort.OLDEST
        2 -> MediaSort.NAME
        else -> MediaSort.NEWEST
    }
}
