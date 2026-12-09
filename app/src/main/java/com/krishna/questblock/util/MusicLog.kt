package com.krishna.questblock.util

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import com.krishna.questblock.data.AppCategorizer
import com.krishna.questblock.data.FUN_EXTEND_MIN
import com.krishna.questblock.data.FunLimit
import com.krishna.questblock.data.Prefs
import com.krishna.questblock.data.UsageTracker
import com.krishna.questblock.service.OptionalAlerts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Records when music/media is playing (any app) and which app it most likely came from.
 * Android's audio callback fires only when playback changes, so it costs no battery.
 * The source is the app you were using (or used last) when the music started; Android does not name the player.
 * Stored as "time:1:package" (started) / "time:0:" (stopped), newest last.
 */
object MusicLog {
    private const val KEY = "events"
    private const val MAX = 600
    private var sp: SharedPreferences? = null
    private var started = false
    private var ctx: Context? = null
    private var prefs: Prefs? = null
    private var lastOn = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var watch: Job? = null

    class Entry(val t: Long, val on: Boolean, val pkg: String)
    class Period(val pkg: String, val start: Long, val end: Long)

    @Synchronized
    fun start(app: Context, p: Prefs) {
        val c = app.applicationContext
        ctx = c; prefs = p
        sp = c.getSharedPreferences("qb_music", Context.MODE_PRIVATE)
        if (started || Build.VERSION.SDK_INT < 26) return
        started = true
        val am = c.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        am.registerAudioPlaybackCallback(object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>) {
                change(configs.any { it.audioAttributes.usage == AudioAttributes.USAGE_MEDIA })
            }
        }, Handler(Looper.getMainLooper()))
        change(am.isMusicActive)
    }

    @Synchronized
    private fun change(on: Boolean) {
        if (on == lastOn) return
        lastOn = on
        val t = System.currentTimeMillis()
        set(t, on, "")
        DebugLog.d(if (on) "music: started" else "music: stopped")
        if (on) {
            startWatch()
            // find the source in the background, then tag the entry
            scope.launch { runCatching { findSource()?.let { tag(t, it) } } }
        } else {
            watch?.cancel(); watch = null
        }
    }

    /** v205: the app that is playing media right now (null if none or notification access is off). */
    fun playingPkg(c: Context): String? = fromSession(c)

    /** The app Android says is playing, via notification access. Null if access is off or nothing is playing yet. */
    private fun fromSession(c: Context): String? = runCatching {
        val msm = c.getSystemService(Context.MEDIA_SESSION_SERVICE) as android.media.session.MediaSessionManager
        val cn = android.content.ComponentName(c, com.krishna.questblock.service.MediaListenerService::class.java)
        msm.getActiveSessions(cn)
            .firstOrNull {
                val st = it.playbackState?.state
                st == android.media.session.PlaybackState.STATE_PLAYING || st == android.media.session.PlaybackState.STATE_BUFFERING
            }?.packageName?.takeIf { it != c.packageName }
    }.onFailure { DebugLog.d("music: session lookup failed (${it.javaClass.simpleName})") }.getOrNull()

    private suspend fun findSource(): String? {
        val c = ctx ?: return null
        // the player reports PLAYING a moment after the audio starts, so try a few times
        for (i in 0 until 4) {
            fromSession(c)?.let { DebugLog.d("music: source $it (media session)"); return it }
            if (i < 3) delay(1_500L)
        }
        val now = System.currentTimeMillis()
        val hidden = UsageTracker.hiddenPackages(c)
        val open = UsageTracker.foreground(c, now - 30 * 60_000L, now).openPkg
        val guess = if (open != null && open !in hidden && open != c.packageName) open
            else UsageTracker.recentApp(c, 30 * 60_000L)
        DebugLog.d("music: source ${guess ?: "unknown"} (guess, notification access=${Perms.notificationAccess(c)})")
        return guess
    }

    /** One look right now, for the Self test: which app is playing and how we know. */
    fun guessNow(c: Context): Pair<String?, String> {
        fromSession(c)?.let { return it to "Android's media session (exact)" }
        val now = System.currentTimeMillis()
        val hidden = UsageTracker.hiddenPackages(c)
        val open = UsageTracker.foreground(c, now - 30 * 60_000L, now).openPkg
        val guess = if (open != null && open !in hidden && open != c.packageName) open
            else UsageTracker.recentApp(c, 30 * 60_000L)
        return guess to "a guess from the last app you used"
    }

    @Synchronized
    private fun set(t: Long, on: Boolean, pkg: String) {
        val p = sp ?: return
        val list = parse(p.getString(KEY, "").orEmpty())
        list.add(Entry(t, on, pkg))
        save(p, list)
    }

    @Synchronized
    private fun tag(t: Long, pkg: String) {
        val p = sp ?: return
        val list = parse(p.getString(KEY, "").orEmpty())
        val i = list.indexOfLast { it.t == t && it.on }
        if (i >= 0) { list[i] = Entry(t, true, pkg); save(p, list) }
    }

    private fun save(p: SharedPreferences, list: MutableList<Entry>) {
        val kept = if (list.size > MAX) list.subList(list.size - MAX, list.size) else list
        p.edit().putString(KEY, kept.joinToString(";") { "${it.t}:${if (it.on) 1 else 0}:${it.pkg}" }).apply()
    }

    private fun parse(s: String): MutableList<Entry> {
        val out = ArrayList<Entry>()
        if (s.isEmpty()) return out
        for (part in s.split(';')) {
            val a = part.split(':')
            val t = a.getOrNull(0)?.toLongOrNull() ?: continue
            out.add(Entry(t, a.getOrNull(1) == "1", a.getOrNull(2).orEmpty()))
        }
        return out
    }

    /** Playing periods inside [from, to]. A period is capped at 6 h in case a stop was never seen. */
    @Synchronized
    fun periods(c: Context, from: Long, to: Long): List<Period> {
        val p = sp ?: c.applicationContext.getSharedPreferences("qb_music", Context.MODE_PRIVATE)
        val all = parse(p.getString(KEY, "").orEmpty())
        val out = ArrayList<Period>()
        var start = -1L
        var pkg = ""
        fun add(s: Long, e: Long) {
            val a = maxOf(s, from)
            val b = minOf(minOf(e, s + 6 * 3_600_000L), to)
            if (b > a) out.add(Period(pkg, a, b))
        }
        for (e in all) {
            if (e.on) { if (start < 0) { start = e.t; pkg = e.pkg } else if (pkg.isEmpty()) pkg = e.pkg }
            else if (start >= 0) { add(start, e.t); start = -1L; pkg = "" }
        }
        if (start >= 0) add(start, to)
        return out
    }

    fun intervals(c: Context, from: Long, to: Long): List<LongArray> =
        periods(c, from, to).map { longArrayOf(it.start, it.end) }

    fun isPlaying(): Boolean {
        val c = ctx ?: return false
        return (c.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.isMusicActive == true
    }

    // ── Pause music once the fun limit is reached (or fun apps are locked) ──
    private fun startWatch() {
        if (watch?.isActive == true) return
        watch = scope.launch {
            while (true) {
                runCatching { evaluate() }
                delay(30_000L)
            }
        }
    }

    /** When the music will be paused after the 1-minute warning (0 = no warning running). */
    private var pauseAt = 0L

    private fun isYouTube(pkg: String?): Boolean =
        pkg == "com.google.android.youtube" || pkg == "app.revanced.android.youtube" || pkg == "com.vanced.android.youtube"

    private suspend fun evaluate() {
        val c = ctx ?: return
        val p = prefs ?: return
        if (!p.pauseMusicAtLimit || !isPlaying()) { clearWarning(c); return }
        val st = FunLimit.state(c, p, force = true)
        if (!(st.reached || p.funBlockedNow())) { clearWarning(c); return }
        // YouTube is never paused (lectures, music): only Shorts is cut, by the blocker.
        if (isYouTube(fromSession(c))) {
            DebugLog.d("music: playing from YouTube, never paused")
            return
        }
        // Study and coding apps may play their own audio, so leave those alone.
        val now = System.currentTimeMillis()
        val fg = UsageTracker.foreground(c, now - 3_600_000L, now).openPkg
        val cat = fg?.let { AppCategorizer.categoryOf(p, c.packageManager, it) }
        if (cat == "study" || cat == "coding") {
            DebugLog.d("music: playing but $fg ($cat) is on screen, not pausing")
            clearWarning(c)
            return
        }
        // Optional: a 1-minute warning first, with a "+5 min" button that costs coins
        if (p.optMusicWarn && st.reached) {
            if (pauseAt == 0L) {
                pauseAt = now + 60_000L
                OptionalAlerts.post(c, OptionalAlerts.ID_MUSIC, "🎧 Music stops in 1 minute", "Fun time is used up. Keep going for +$FUN_EXTEND_MIN min?", extend = true, route = "usage")
                return
            }
            if (now < pauseAt) return
        }
        clearWarning(c)
        DebugLog.d("music: pausing (limit reached=${st.reached}, locked=${p.funBlockedNow()}, on screen=$fg)")
        pauseNow(c)
    }

    private fun clearWarning(c: Context) {
        if (pauseAt != 0L) { pauseAt = 0L; OptionalAlerts.cancel(c, OptionalAlerts.ID_MUSIC) }
    }

    /** v309: Always send MEDIA_STOP + MEDIA_PAUSE when Focus starts or screen wakes during Focus. */
    fun stopMediaForFocus(context: Context? = ctx) {
        val c = (context ?: ctx)?.applicationContext ?: return
        scope.launch {
            runCatching {
                val am = c.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                if (am != null) {
                    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_STOP))
                    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_STOP))
                    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))
                    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE))
                }
                val msm = c.getSystemService(Context.MEDIA_SESSION_SERVICE) as? android.media.session.MediaSessionManager
                val cn = android.content.ComponentName(c, com.krishna.questblock.service.MediaListenerService::class.java)
                msm?.getActiveSessions(cn)?.forEach { ctrl ->
                    if (ctrl.packageName != c.packageName) {
                        runCatching { ctrl.transportControls.stop() }
                        runCatching { ctrl.transportControls.pause() }
                    }
                }
                delay(400L)
                if (am != null && am.isMusicActive && Build.VERSION.SDK_INT >= 26) {
                    val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
                        .setOnAudioFocusChangeListener { }
                        .build()
                    am.requestAudioFocus(req)
                    delay(800L)
                    am.abandonAudioFocusRequest(req)
                }
                DebugLog.d("music: stopMediaForFocus sent (stillActive=${am?.isMusicActive})")
            }
        }
    }

    /** Pause/stop music when a Focus session starts. */
    fun pauseForFocus() = stopMediaForFocus(ctx)

    private suspend fun pauseNow(c: Context) {
        val am = c.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE))
        delay(1_500L)
        if (!am.isMusicActive) return
        if (Build.VERSION.SDK_INT >= 26) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
                .setOnAudioFocusChangeListener { }
                .build()
            am.requestAudioFocus(req)
            delay(2_000L)
            am.abandonAudioFocusRequest(req)
        }
        DebugLog.d("music: pause tried, still playing=${am.isMusicActive}")
    }
}
