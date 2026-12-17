package com.krishna.questblock.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaDataSource
import android.media.MediaPlayer
import android.net.Uri
import android.os.PowerManager
import android.provider.MediaStore
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.UUID
import com.krishna.questblock.service.WalkmanMediaController
import kotlin.math.max
import kotlin.math.min

data class YtTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationSec: Int = 0,
    val thumbnailUrl: String = "",
    val localUri: String = "", // content://... or file path for local storage tracks
)

data class YtPlaylist(
    val id: String,
    val name: String,
    val tracks: List<YtTrack> = emptyList(),
)

enum class RepeatMode { OFF, ALL, ONE }

/**
 * Lightweight zero-dependency YouTube Music InnerTube + Local Audio engine.
 * - Echo-Music style InnerTube cookie authentication (paste raw cookies or capture via WebView -> SAPISIDHASH).
 * - Indian region defaults (gl = "IN", hl = "en") with curated mood chips.
 * - Local storage scanner (MediaStore.Audio.Media + offline filesDir/ytm_downloads/).
 * - Persistent custom playlists supporting both online and local tracks.
 */
object YtMusicEngine {
    private const val PREFS_NAME = "ytm_prefs"
    private const val KEY_COOKIE = "ytm_cookie"
    private const val KEY_SAPISID = "ytm_sapisid"
    private const val KEY_ACCOUNT = "ytm_account"
    private const val KEY_VISITOR_DATA = "ytm_visitor_data"
    private const val KEY_DATASYNC_ID = "ytm_datasync_id"
    private const val KEY_ACCOUNT_NAME = "ytm_account_name"
    private const val KEY_ACCOUNT_EMAIL = "ytm_account_email"
    private const val KEY_ACCOUNT_HANDLE = "ytm_account_handle"
    private const val KEY_LIKED = "ytm_liked"
    private const val KEY_RECENT = "ytm_recent"
    private const val KEY_DOWNLOADS = "ytm_downloads"
    private const val KEY_PLAYLISTS = "ytm_playlists"
    private const val KEY_FULL_COLOR_ART = "ytm_full_color_art"
    private const val KEY_LAST_TRACK = "ytm_last_track"
    private const val KEY_LAST_POS_MS = "ytm_last_pos_ms"
    private const val KEY_LAST_DUR_MS = "ytm_last_dur_ms"
    private const val KEY_TRACK_POSITIONS = "ytm_track_positions"
    private const val KEY_THEME_MODE = "ytm_theme_mode"
    private const val KEY_CACHED_FEED = "ytm_cached_feed"
    private const val KEY_CACHED_MOOD = "ytm_cached_mood"
    private const val KEY_CACHED_LOCAL = "ytm_cached_local"
    private const val KEY_AUTO_RADIO = "ytm_auto_radio"

    private const val ORIGIN_YTM = "https://music.youtube.com"
    private const val ORIGIN_YT = "https://www.youtube.com"
    private const val HOST_API = "https://youtubei.googleapis.com"
    private const val UA_WEB =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private const val UA_ANDROID_MUSIC =
        "com.google.android.apps.youtube.music/7.27.52 (Linux; U; Android 14; en_IN) gzip"
    private const val UA_ANDROID_VR =
        "com.google.android.apps.youtube.vr.oculus/1.62.20 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"
    private const val UA_ANDROID_VR_LEGACY =
        "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"
    private const val UA_IOS =
        "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X)"
    private const val UA_ANDROID =
        "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip"
    private const val UA_ANDROID_TESTSUITE =
        "com.google.android.youtube/1.9 (Linux; U; Android 11) gzip"

    private data class StreamResult(
        val url: String,
        val userAgent: String,
        val contentLength: Long = -1L,
        val initialChunk0: ByteArray? = null,
        val supportsRange: Boolean = false,
        val isHls: Boolean = false,
    )

    private data class InnerTubeClient(
        val name: String,
        val clientId: String,
        val version: String,
        val userAgent: String,
        val host: String,
        val origin: String,
        val sendAuth: Boolean,
        val deviceMake: String? = null,
        val deviceModel: String? = null,
        val osName: String? = null,
        val osVersion: String? = null,
        val androidSdkVersion: Int? = null,
        val platform: String? = null,
        val embedUrl: String? = null,
    )

    val INDIAN_MOODS: List<Pair<String, String>> = listOf(
        "Trending IN" to "top trending songs india 2025",
        "Bollywood" to "latest bollywood hit songs hindi",
        "Hindi Lo-Fi" to "hindi lofi chill study mix",
        "Punjabi" to "top punjabi songs hits",
        "Indie India" to "indian indie acoustic songs",
        "Arijit" to "arijit singh best songs",
        "Retro 90s" to "90s bollywood evergreen classics",
        "Study Beats" to "instrumental indian lofi study beats",
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: MediaPlayer? = null
    private var activeDataSource: ChunkedHttpMediaDataSource? = null
    @Volatile
    private var isPrepared: Boolean = false
    private val trackPositions = mutableMapOf<String, Long>()
    private var pendingResumePosMs: Long = 0L
    private var lastSavedTickMs: Long = 0L
    private var tickerJob: Job? = null
    private var playJob: Job? = null
    private var prepareTimeoutJob: Job? = null
    private var loaded = false
    private var appContext: Context? = null
    private var autoVisitorData: String = ""
    private var visitorFetchAttempted = false
    private var lastStreamFailReason: String = ""
    private var audioFocusRequest: AudioFocusRequest? = null
    private var pausedByTransientFocusLoss = false
    var pausedBySleepTimer by mutableStateOf(false)
        private set

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        val ctx = appContext ?: return@OnAudioFocusChangeListener
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                pausedByTransientFocusLoss = false
                pause(ctx)
                abandonAudioFocus(ctx)
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (isPlaying) {
                    pausedByTransientFocusLoss = true
                    pause(ctx)
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                runCatching { player?.setVolume(0.25f, 0.25f) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                runCatching { player?.setVolume(1f, 1f) }
                if (pausedByTransientFocusLoss && !pausedBySleepTimer) {
                    pausedByTransientFocusLoss = false
                    resumeOrPlay(ctx)
                }
            }
        }
    }

    private fun requestAudioFocus(ctx: Context): Boolean {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return true
        val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAcceptsDelayedFocusGain(true)
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener(audioFocusListener)
            .build()
            .also { audioFocusRequest = it }
        val res = runCatching { am.requestAudioFocus(req) }.getOrDefault(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        return res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED || res == AudioManager.AUDIOFOCUS_REQUEST_DELAYED
    }

    private fun abandonAudioFocus(ctx: Context) {
        val req = audioFocusRequest ?: return
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching { am.abandonAudioFocusRequest(req) }
    }

    private val artCache = LruCache<String, Bitmap>(24)

    // Auth state (Echo-Music InnerTube cookie system)
    var isLoggedIn by mutableStateOf(false)
        private set
    var accountLabel by mutableStateOf("GUEST")
        private set
    var rawCookiePreview by mutableStateOf("")
        private set
    var visitorData by mutableStateOf("")
        private set
    var dataSyncId by mutableStateOf("")
        private set
    var accountName by mutableStateOf("")
        private set
    var accountEmail by mutableStateOf("")
        private set
    var accountHandle by mutableStateOf("")
        private set
    private var cookieHeader: String = ""
    private var sapisid: String = ""

    // Library & playback state
    val queue = mutableStateListOf<YtTrack>()
    val liked = mutableStateListOf<YtTrack>()
    val recent = mutableStateListOf<YtTrack>()
    val downloads = mutableStateListOf<YtTrack>()
    val localTracks = mutableStateListOf<YtTrack>()
    val playlists = mutableStateListOf<YtPlaylist>()
    val downloadingIds = mutableStateMapOf<String, Int>()
    val downloadingTracks = mutableStateListOf<YtTrack>()
    private val downloadJobs = mutableMapOf<String, Job>()

    var currentIndex by mutableIntStateOf(-1)
        private set
    var currentTrack by mutableStateOf<YtTrack?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var isBuffering by mutableStateOf(false)
        private set
    var isScanningLocal by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    var shuffleEnabled by mutableStateOf(false)
        private set
    var repeatMode by mutableStateOf(RepeatMode.OFF)
        private set
    var lcdArtTint by mutableStateOf(false)
        private set
    var autoGenCover by mutableStateOf(true)
        private set
    var coverStyleIndex by mutableIntStateOf(0) // 0=AUTO, 1=NOVEL, 2=CASSETTE, 3=VINYL, 4=RAIN, 5=HEADPHONES
        private set
    var themeMode by mutableIntStateOf(0) // 0=AUTO (launcher theme), 1=OLED, 2=PAPER
        private set
    val THEME_MODES = listOf("AUTO", "OLED", "PAPER")
    var playbackSpeed by mutableStateOf(1.0f)
        private set
    var sleepTimerRemainingSec by mutableIntStateOf(0)
        private set
    var sleepEndOfTrack by mutableStateOf(false)
        private set
    var sleepFadeOut by mutableStateOf(true)
        private set
    private var sleepJob: Job? = null
    var statusText by mutableStateOf("READY · IN")
        private set
    var errorText by mutableStateOf<String?>(null)
        private set

    var searchResults = mutableStateListOf<YtTrack>()
    var isSearching by mutableStateOf(false)
        private set
    var activeMood by mutableStateOf("Trending IN")
        private set
    var autoRadioEnabled by mutableStateOf(true)
        private set
    var isLoadingRadio by mutableStateOf(false)
        private set
    var queueSourceLabel by mutableStateOf("Queue")
        private set
    private var radioJob: Job? = null

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun downloadsDir(ctx: Context): File {
        val dir = File(ctx.filesDir, "ytm_downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun artCacheDir(ctx: Context): File {
        val dir = File(ctx.cacheDir, "ytm_art_cache")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun artCacheFile(ctx: Context, url: String): File {
        val md = MessageDigest.getInstance("SHA-1")
        val hex = md.digest(url.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        return File(artCacheDir(ctx), "$hex.jpg")
    }

    fun artCacheTotalBytes(ctx: Context): Long =
        artCacheDir(ctx).listFiles()?.sumOf { it.length() } ?: 0L

    fun savedPositionsCount(): Int = trackPositions.size

    fun trimMemory() {
        artCache.evictAll()
    }

    fun clearArtAndFeedCache(ctx: Context) {
        artCache.evictAll()
        artCacheDir(ctx).listFiles()?.forEach { runCatching { it.delete() } }
        sp(ctx).edit().remove(KEY_CACHED_FEED).remove(KEY_CACHED_MOOD).remove(KEY_CACHED_LOCAL).apply()
        statusText = "CACHE CLEARED"
    }

    fun localFile(ctx: Context, trackId: String): File = File(downloadsDir(ctx), "$trackId.m4a")

    fun isDownloaded(ctx: Context, trackId: String): Boolean {
        val f = localFile(ctx, trackId)
        return f.exists() && f.length() > 16_384L
    }

    fun downloadsTotalBytes(ctx: Context): Long =
        downloadsDir(ctx).listFiles()?.sumOf { it.length() } ?: 0L

    fun isLiked(trackId: String): Boolean = liked.any { it.id == trackId }

    fun audioStoragePermission(): String =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_AUDIO
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }

    fun hasAudioStoragePermission(ctx: Context): Boolean =
        androidx.core.content.ContextCompat.checkSelfPermission(
            ctx,
            audioStoragePermission(),
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

    fun ensureLoaded(ctx: Context) {
        appContext = ctx.applicationContext
        if (loaded) return
        loaded = true
        val p = sp(ctx)
        cookieHeader = p.getString(KEY_COOKIE, "") ?: ""
        sapisid = p.getString(KEY_SAPISID, "") ?: ""
        visitorData = p.getString(KEY_VISITOR_DATA, "") ?: ""
        dataSyncId = p.getString(KEY_DATASYNC_ID, "") ?: ""
        accountName = p.getString(KEY_ACCOUNT_NAME, "") ?: ""
        accountEmail = p.getString(KEY_ACCOUNT_EMAIL, "") ?: ""
        accountHandle = p.getString(KEY_ACCOUNT_HANDLE, "") ?: ""
        isLoggedIn = sapisid.isNotBlank() && cookieHeader.isNotBlank()
        accountLabel = p.getString(KEY_ACCOUNT, if (isLoggedIn) "INNERTUBE AUTH" else "GUEST") ?: "GUEST"
        rawCookiePreview = if (isLoggedIn) cookieHeader.take(48) + "..." else ""
        lcdArtTint = !p.getBoolean(KEY_FULL_COLOR_ART, true)
        themeMode = p.getInt(KEY_THEME_MODE, 0).coerceIn(0, THEME_MODES.lastIndex)
        autoRadioEnabled = p.getBoolean(KEY_AUTO_RADIO, true)
        val cachedMood = p.getString(KEY_CACHED_MOOD, null)
        if (!cachedMood.isNullOrBlank()) activeMood = cachedMood
        val cachedFeed = decodeTrackList(p.getString(KEY_CACHED_FEED, "[]"))
        if (searchResults.isEmpty() && cachedFeed.isNotEmpty()) {
            searchResults.addAll(cachedFeed)
        }
        val cachedLocal = decodeTrackList(p.getString(KEY_CACHED_LOCAL, "[]"))
        if (localTracks.isEmpty() && cachedLocal.isNotEmpty()) {
            localTracks.addAll(cachedLocal)
        }

        liked.clear()
        liked.addAll(decodeTrackList(p.getString(KEY_LIKED, "[]")))
        recent.clear()
        recent.addAll(decodeTrackList(p.getString(KEY_RECENT, "[]")))
        downloads.clear()
        downloads.addAll(decodeTrackList(p.getString(KEY_DOWNLOADS, "[]")).filter { isDownloaded(ctx, it.id) })
        playlists.clear()
        playlists.addAll(decodePlaylists(p.getString(KEY_PLAYLISTS, "[]")))
        if (downloads.isNotEmpty()) syncDownloadsPlaylist(ctx)

        trackPositions.clear()
        trackPositions.putAll(decodePositionMap(p.getString(KEY_TRACK_POSITIONS, "{}")))
        val savedTrackRaw = p.getString(KEY_LAST_TRACK, null)
        if (!savedTrackRaw.isNullOrBlank()) {
            runCatching {
                val restored = decodeTrackArray(JSONArray().put(JSONObject(savedTrackRaw))).firstOrNull()
                if (restored != null) {
                    currentTrack = restored
                    if (queue.none { it.id == restored.id }) {
                        queue.add(restored)
                        currentIndex = queue.lastIndex
                    } else {
                        currentIndex = queue.indexOfFirst { it.id == restored.id }
                    }
                    val savedPos = (trackPositions[restored.id] ?: p.getLong(KEY_LAST_POS_MS, 0L)).coerceAtLeast(0L)
                    val savedDur = p.getLong(KEY_LAST_DUR_MS, restored.durationSec * 1000L).coerceAtLeast(0L)
                    positionMs = savedPos
                    durationMs = savedDur
                    pendingResumePosMs = savedPos
                    statusText = if (savedPos > 0L) "RESUME READY" else "READY · IN"
                }
            }
        }
    }

    private fun savePlaybackProgress(ctx: Context?, track: YtTrack? = currentTrack, pos: Long = positionMs, dur: Long = durationMs) {
        val c = ctx ?: appContext ?: return
        val t = track ?: return
        val safePos = pos.coerceAtLeast(0L)
        if (safePos > 0L) {
            trackPositions[t.id] = safePos
        } else {
            trackPositions.remove(t.id)
        }
        val posObj = JSONObject()
        trackPositions.entries.take(80).forEach { (id, ms) -> posObj.put(id, ms) }
        val trackJson = encodeTrackArray(listOf(t)).optJSONObject(0)?.toString() ?: ""
        sp(c).edit()
            .putString(KEY_LAST_TRACK, trackJson)
            .putLong(KEY_LAST_POS_MS, safePos)
            .putLong(KEY_LAST_DUR_MS, dur.coerceAtLeast(0L))
            .putString(KEY_TRACK_POSITIONS, posObj.toString())
            .apply()
    }

    private fun decodePositionMap(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optLong(k, 0L)
                    if (v > 0L) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun toggleLcdArt(ctx: Context) {
        setFullColorArt(ctx, lcdArtTint)
    }

    fun setFullColorArt(ctx: Context, fullColor: Boolean) {
        lcdArtTint = !fullColor
        sp(ctx).edit().putBoolean(KEY_FULL_COLOR_ART, fullColor).apply()
    }

    fun toggleAutoGenCover() {
        autoGenCover = !autoGenCover
    }

    fun cycleCoverStyle() {
        coverStyleIndex = (coverStyleIndex + 1) % COVER_STYLES.size
    }

    fun setAutoRadio(ctx: Context, enabled: Boolean) {
        autoRadioEnabled = enabled
        sp(ctx).edit().putBoolean(KEY_AUTO_RADIO, enabled).apply()
        statusText = if (enabled) "AUTO RADIO ON" else "AUTO RADIO OFF"
    }

    private val junkTrackRegex = Regex("""(?i)^(ptt|aud|wa|call|voice|recording)[-_\s]?\d|^whatsapp audio""")
    private val titleNoiseRegex = Regex("""(?i)\s*[(\[]?(official|lyric|lyrics|audio|video|hd|4k|hq|visualizer|full song|music video|remastered|slowed|reverb|lofi|lo-fi|karaoke|instrumental)[\])]*\s*$""")

    private fun isVoiceNoteOrJunk(track: YtTrack): Boolean {
        val t = track.title.trim()
        if (t.length < 2) return true
        return junkTrackRegex.containsMatchIn(t)
    }

    private fun normalizeTrackKey(title: String): String {
        val cleaned = title
            .replace(Regex("""(?i)\([^)]*(official|lyric|audio|video|hd|4k|from|remaster|version|edit|mix)[^)]*\)"""), "")
            .replace(Regex("""(?i)\[[^\]]*(official|lyric|audio|video|hd|4k|from|remaster|version|edit|mix)[^\]]*\]"""), "")
            .replace(titleNoiseRegex, "")
            .lowercase()
            .replace(Regex("""[^a-z0-9]+"""), " ")
            .trim()
        return cleaned.ifBlank { title.lowercase().trim() }
    }

    private fun primaryArtistName(artist: String): String {
        val first = artist.split(",", "&", "feat.", "ft.", "x", "•", "·")
            .firstOrNull()?.trim().orEmpty()
        return if (first.equals("Unknown Artist", ignoreCase = true) || first.equals("Local Audio", ignoreCase = true)) "" else first
    }

    fun playWithRadio(ctx: Context, track: YtTrack, fallbackList: List<YtTrack> = emptyList()) {
        if (currentTrack?.id == track.id && (isPlaying || isBuffering || (player != null && isPrepared))) {
            if (!isPlaying && !isBuffering && isPrepared) resumeOrPlay(ctx, fromWalkmanUi = true)
            return
        }
        radioJob?.cancel()
        radioJob = null
        queue.clear()
        queue.add(track)
        queueSourceLabel = if (track.localUri.isNotBlank()) "Local" else "Smart Radio"
        playAtIndex(ctx, 0)
        if (track.localUri.isBlank() && autoRadioEnabled && !isNovelOrAudiobook(track)) {
            fetchAndAppendRadio(track, fallbackList, appendMode = false)
        } else if (fallbackList.isNotEmpty()) {
            fallbackList
                .filterNot { it.id == track.id || isVoiceNoteOrJunk(it) }
                .forEach { queue.add(it) }
            queueSourceLabel = "Search"
        }
    }

    fun loadRadioForCurrent() {
        val track = currentTrack ?: return
        if (track.localUri.isNotBlank()) {
            statusText = "LOCAL TRACK"
            return
        }
        fetchAndAppendRadio(track, searchResults.toList(), appendMode = true)
    }

    private fun fetchAndAppendRadio(
        seedTrack: YtTrack,
        fallbackList: List<YtTrack> = emptyList(),
        appendMode: Boolean = false,
    ) {
        radioJob?.cancel()
        isLoadingRadio = true
        radioJob = scope.launch {
            val (recs, sourceLabel) = withContext(Dispatchers.IO) {
                fetchSmartRecommendations(seedTrack, fallbackList)
            }
            isLoadingRadio = false
            if (!appendMode && currentTrack?.id != seedTrack.id) return@launch
            val existingIds = queue.map { it.id }.toMutableSet()
            val existingKeys = queue.map { normalizeTrackKey(it.title) }.toMutableSet()
            var added = 0
            recs.forEach { t ->
                val normKey = normalizeTrackKey(t.title)
                if (existingIds.add(t.id) && existingKeys.add(normKey)) {
                    queue.add(t)
                    added++
                }
            }
            if (added > 0) {
                queueSourceLabel = sourceLabel
                statusText = if (isPlaying) "PLAY · RADIO +$added" else statusText
            }
        }
    }

    private fun fetchSmartRecommendations(
        seedTrack: YtTrack,
        fallbackList: List<YtTrack>,
    ): Pair<List<YtTrack>, String> {
        if (isNovelOrAudiobook(seedTrack)) return emptyList<YtTrack>() to "Local"

        val candidates = mutableListOf<YtTrack>()
        var label = "YT Radio"

        // Tier 1: Direct InnerTube Radio mix for the current seed track
        val primary = fetchRadioRecommendations(seedTrack.id)
        candidates.addAll(primary)

        // Tier 2: Secondary artist-based discovery if primary radio is thin
        val seedArtist = primaryArtistName(seedTrack.artist)
        if (candidates.size < 10 && seedArtist.isNotBlank()) {
            val artistHits = fetchSearchTracks("$seedArtist popular songs")
            if (artistHits.isNotEmpty()) {
                candidates.addAll(artistHits)
                if (primary.isEmpty()) label = "Artist Mix"
            }
        }

        // Tier 3: Taste-blended sprinkle from a different liked track
        val likedSeed = liked.firstOrNull {
            it.localUri.isBlank() && it.id != seedTrack.id && !isNovelOrAudiobook(it)
        }
        if (likedSeed != null && candidates.size < 22) {
            val tasteRecs = fetchRadioRecommendations(likedSeed.id).take(6)
            if (tasteRecs.isNotEmpty()) {
                candidates.addAll(tasteRecs)
                if (label == "YT Radio") label = "Smart Mix"
            }
        }

        // Tier 4: Fallback list only if online calls returned nothing
        if (candidates.isEmpty() && fallbackList.isNotEmpty()) {
            candidates.addAll(fallbackList)
            label = "Related"
        }

        val ranked = rankAndDiversifyRecommendations(candidates, seedTrack)
        return ranked to label
    }

    private fun rankAndDiversifyRecommendations(
        raw: List<YtTrack>,
        seedTrack: YtTrack,
    ): List<YtTrack> {
        val seedKey = normalizeTrackKey(seedTrack.title)
        val seedArtist = primaryArtistName(seedTrack.artist).lowercase()
        val likedArtists = liked.mapNotNull { primaryArtistName(it.artist).lowercase().takeIf(String::isNotBlank) }.toSet()
        val recentArtists = recent.take(15).mapNotNull { primaryArtistName(it.artist).lowercase().takeIf(String::isNotBlank) }.toSet()

        val cleaned = raw
            .filterNot { it.id == seedTrack.id || isVoiceNoteOrJunk(it) || isNovelOrAudiobook(it) }
            .distinctBy { it.id }
            .filter { normalizeTrackKey(it.title) != seedKey }
            .distinctBy { normalizeTrackKey(it.title) }

        val scored = cleaned.mapIndexed { idx, track ->
            val artist = primaryArtistName(track.artist).lowercase()
            var score = (30 - idx).coerceAtLeast(0)
            if (artist.isNotBlank() && artist in likedArtists) score += 40
            if (artist.isNotBlank() && artist in recentArtists) score += 20
            if (artist.isNotBlank() && artist == seedArtist) score += 15
            when {
                track.durationSec in 120..420 -> score += 20
                track.durationSec in 1..44 -> score -= 35
                track.durationSec > 1200 -> score -= 30
            }
            if (track.thumbnailUrl.isNotBlank()) score += 5
            track to score
        }.sortedByDescending { it.second }.map { it.first }

        // Artist diversity interleaving: avoid back-to-back tracks from the same artist
        val buckets = LinkedHashMap<String, ArrayDeque<YtTrack>>()
        for (t in scored) {
            val key = primaryArtistName(t.artist).lowercase().ifBlank { t.id }
            buckets.getOrPut(key) { ArrayDeque() }.addLast(t)
        }
        val diversified = mutableListOf<YtTrack>()
        var lastArtist = seedArtist
        while (diversified.size < 25 && buckets.isNotEmpty()) {
            val keys = buckets.keys.toList()
            val pickKey = keys.firstOrNull { it != lastArtist } ?: keys.first()
            val q = buckets[pickKey] ?: break
            val next = q.removeFirst()
            diversified.add(next)
            lastArtist = pickKey
            if (q.isEmpty()) buckets.remove(pickKey)
        }
        return diversified
    }

    private fun fetchRadioRecommendations(videoId: String): List<YtTrack> {
        val ctxObj = JSONObject().put(
            "client",
            JSONObject()
                .put("clientName", "WEB_REMIX")
                .put("clientVersion", "1.20250101.01.00")
                .put("hl", "en")
                .put("gl", "IN"),
        )
        val payload = JSONObject()
            .put("context", ctxObj)
            .put("videoId", videoId)
            .put("playlistId", "RDAMVM$videoId")
            .put("enablePersistentPlaylistPanel", true)
            .put("isAudioOnly", true)
        val json = postInnerTube("next", payload, useAuth = isLoggedIn) ?: return emptyList()
        val parsed = mutableListOf<YtTrack>()
        collectPlaylistPanelItems(json, parsed)
        if (parsed.isEmpty()) {
            collectMusicItems(json, parsed)
        }
        return parsed
            .filterNot { it.id == videoId || isVoiceNoteOrJunk(it) }
            .distinctBy { it.id }
            .take(25)
    }

    private fun collectPlaylistPanelItems(node: Any?, out: MutableList<YtTrack>) {
        when (node) {
            is JSONObject -> {
                val item = node.optJSONObject("playlistPanelVideoRenderer")
                if (item != null) parsePlaylistPanelItem(item)?.let { out.add(it) }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k != "playlistPanelVideoRenderer") collectPlaylistPanelItems(node.opt(k), out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) collectPlaylistPanelItems(node.opt(i), out)
            }
        }
    }

    private fun parsePlaylistPanelItem(obj: JSONObject): YtTrack? {
        val videoId = obj.optString("videoId").takeIf { it.isNotBlank() } ?: return null
        val title = readRunsText(obj.optJSONObject("title"))
        if (title.isBlank()) return null
        val byline = readRunsText(obj.optJSONObject("shortBylineText"))
            .ifBlank { readRunsText(obj.optJSONObject("longBylineText")) }
        val parts = byline.split("•", "·").map { it.trim() }.filter { it.isNotBlank() }
        val artist = parts.firstOrNull() ?: "Unknown Artist"
        val album = parts.getOrNull(1) ?: ""
        val durText = obj.optJSONObject("lengthText")?.let { lt ->
            lt.optString("simpleText").ifBlank { readRunsText(lt) }
        } ?: ""
        val durSec = if (durText.isNotBlank()) parseDurationSec(durText) else 0
        val thumbs = obj.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
        val rawThumb = if (thumbs != null && thumbs.length() > 0) {
            thumbs.optJSONObject(thumbs.length() - 1)?.optString("url") ?: ""
        } else ""
        val thumbUrl = if (rawThumb.isNotBlank()) {
            rawThumb.replace(Regex("""=w\d+-h\d+[^"&]*"""), "=w720-h720-l90-rj")
        } else ""
        return YtTrack(
            id = videoId,
            title = title,
            artist = artist,
            album = album,
            durationSec = durSec,
            thumbnailUrl = thumbUrl,
        )
    }

    fun cycleThemeMode(ctx: Context) {
        themeMode = (themeMode + 1) % THEME_MODES.size
        sp(ctx).edit().putInt(KEY_THEME_MODE, themeMode).apply()
        statusText = "THEME ${THEME_MODES[themeMode]}"
    }

    fun toggleSleepFadeOut() {
        sleepFadeOut = !sleepFadeOut
    }

    fun setSpeed(speed: Float) {
        playbackSpeed = speed.coerceIn(0.5f, 2.5f)
        if (isPrepared) {
            runCatching {
                val mp = player ?: return
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    mp.playbackParams = mp.playbackParams.setSpeed(playbackSpeed)
                }
            }
        }
        statusText = "SPD ${playbackSpeed}X"
        appContext?.let { WalkmanMediaController.update(it) }
    }

    fun cancelSleepTimer() {
        sleepJob?.cancel()
        sleepJob = null
        sleepTimerRemainingSec = 0
        sleepEndOfTrack = false
        runCatching { player?.setVolume(1f, 1f) }
        statusText = "SLEEP OFF"
    }

    fun startSleepTimer(minutes: Int) {
        cancelSleepTimer()
        if (minutes <= 0) return
        sleepTimerRemainingSec = minutes * 60
        statusText = "SLEEP ${minutes}M"
        sleepJob = scope.launch {
            while (isActive && sleepTimerRemainingSec > 0) {
                delay(1000L)
                sleepTimerRemainingSec -= 1
                if (sleepFadeOut && sleepTimerRemainingSec in 1..10) {
                    val vol = (sleepTimerRemainingSec / 10f).coerceIn(0.05f, 1f)
                    runCatching { player?.setVolume(vol, vol) }
                }
            }
            if (sleepTimerRemainingSec <= 0) {
                sleepTimerRemainingSec = 0
                runCatching {
                    player?.pause()
                    player?.setVolume(1f, 1f)
                }
                this@YtMusicEngine.isPlaying = false
                pausedBySleepTimer = true
                pausedByTransientFocusLoss = false
                statusText = "SLEEP PAUSED"
                appContext?.let {
                    savePlaybackProgress(it, currentTrack, positionMs, durationMs)
                    abandonAudioFocus(it)
                    WalkmanMediaController.update(it)
                }
            }
        }
    }

    fun setSleepAtEndOfTrack(on: Boolean) {
        cancelSleepTimer()
        sleepEndOfTrack = on
        statusText = if (on) "SLEEP: EOT" else "SLEEP OFF"
    }

    val COVER_STYLES = listOf("AUTO", "NOVEL", "CASSETTE", "VINYL", "RAIN", "HEADPHONES")

    fun isNovelOrAudiobook(track: YtTrack): Boolean {
        if (playlists.any { pl -> pl.name.contains("novel", ignoreCase = true) && pl.tracks.any { it.id == track.id } }) {
            return true
        }
        val hay = "${track.title} ${track.album}".lowercase()
        val keywords = listOf("audiobook", "novel", "chapter", "ch0", "ch1", "ch2", "ch3", "ch4", "ch5", "ch6", "ch7", "ch8", "ch9", "complete_", "academy", "story", "book", "episode")
        if (keywords.any { hay.contains(it) }) return true
        if (track.durationSec >= 1200) return true
        return track.localUri.isNotBlank() && track.durationSec >= 600 && track.artist.equals("Local Audio", ignoreCase = true)
    }

    // =========================================================================
    // Echo-Music InnerTube Cookie Auth
    // =========================================================================

    private fun parseEchoCookieBlock(raw: String): Map<String, String> {
        val out = mutableMapOf<String, String>()
        val regex = Regex("""\*{3}\s*([A-Za-z0-9 _-]+?)\s*\*{3}\s*[=:]\s*""")
        val matches = regex.findAll(raw).toList()
        for (i in matches.indices) {
            val m = matches[i]
            val key = m.groupValues[1].trim().uppercase().replace(Regex("\\s+"), " ")
            val start = m.range.last + 1
            val end = if (i + 1 < matches.size) matches[i + 1].range.first else raw.length
            val value = raw.substring(start, end).trim()
            if (value.isNotBlank()) {
                out[key] = value
            }
        }
        return out
    }

    fun saveLoginCookies(ctx: Context, rawCookies: String, label: String = "INNERTUBE AUTH"): Boolean {
        val echoFields = parseEchoCookieBlock(rawCookies)
        val rawCookieSource = echoFields["INNERTUBE COOKIE"] ?: rawCookies
        val cleaned = rawCookieSource.replace("\n", " ").replace("\r", " ").trim()
        val extracted = extractSapisid(cleaned)
        if (extracted.isBlank()) return false

        val parsedVisitor = echoFields["VISITOR DATA"]?.replace("\n", "")?.replace("\r", "")?.trim() ?: ""
        val parsedDataSync = echoFields["DATASYNC ID"]?.replace("\n", "")?.replace("\r", "")?.trim() ?: ""
        val parsedName = echoFields["ACCOUNT NAME"]?.replace("\n", " ")?.replace("\r", " ")?.trim() ?: ""
        val parsedEmail = echoFields["ACCOUNT EMAIL"]?.replace("\n", " ")?.replace("\r", " ")?.trim() ?: ""
        val parsedHandle = echoFields["ACCOUNT CHANNEL HANDLE"]?.replace("\n", " ")?.replace("\r", " ")?.trim() ?: ""

        cookieHeader = cleaned
        sapisid = extracted
        visitorData = parsedVisitor
        dataSyncId = parsedDataSync
        accountName = parsedName
        accountEmail = parsedEmail
        accountHandle = parsedHandle
        isLoggedIn = true
        accountLabel = when {
            parsedName.isNotBlank() && parsedHandle.isNotBlank() -> "$parsedName ($parsedHandle)"
            parsedName.isNotBlank() -> parsedName
            parsedEmail.isNotBlank() -> parsedEmail
            else -> label
        }
        rawCookiePreview = cleaned.take(48) + if (cleaned.length > 48) "..." else ""
        sp(ctx).edit()
            .putString(KEY_COOKIE, cookieHeader)
            .putString(KEY_SAPISID, sapisid)
            .putString(KEY_ACCOUNT, accountLabel)
            .putString(KEY_VISITOR_DATA, visitorData)
            .putString(KEY_DATASYNC_ID, dataSyncId)
            .putString(KEY_ACCOUNT_NAME, accountName)
            .putString(KEY_ACCOUNT_EMAIL, accountEmail)
            .putString(KEY_ACCOUNT_HANDLE, accountHandle)
            .apply()
        statusText = "COOKIE SAVED"
        errorText = null
        return true
    }

    fun signOut(ctx: Context) {
        cookieHeader = ""
        sapisid = ""
        visitorData = ""
        dataSyncId = ""
        accountName = ""
        accountEmail = ""
        accountHandle = ""
        isLoggedIn = false
        accountLabel = "GUEST"
        rawCookiePreview = ""
        runCatching {
            android.webkit.CookieManager.getInstance().removeAllCookies(null)
            android.webkit.CookieManager.getInstance().flush()
        }
        sp(ctx).edit()
            .remove(KEY_COOKIE)
            .remove(KEY_SAPISID)
            .remove(KEY_VISITOR_DATA)
            .remove(KEY_DATASYNC_ID)
            .remove(KEY_ACCOUNT_NAME)
            .remove(KEY_ACCOUNT_EMAIL)
            .remove(KEY_ACCOUNT_HANDLE)
            .putString(KEY_ACCOUNT, "GUEST")
            .apply()
        statusText = "SIGNED OUT"
    }

    private fun extractSapisid(cookies: String): String {
        val parts = cookies.split(";")
        var fallback = ""
        for (raw in parts) {
            val idx = raw.indexOf('=')
            if (idx <= 0) continue
            val k = raw.substring(0, idx).trim()
            val v = raw.substring(idx + 1).trim()
            if (k == "__Secure-3PAPISID" && v.isNotBlank()) return v
            if (k == "SAPISID" && v.isNotBlank()) fallback = v
        }
        return fallback
    }

    private fun buildSapisidHash(sapi: String, origin: String = ORIGIN_YTM): String {
        val ts = System.currentTimeMillis() / 1000L
        val raw = "$ts $sapi $origin"
        val md = MessageDigest.getInstance("SHA-1")
        val digest = md.digest(raw.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${ts}_$hex"
    }

    // =========================================================================
    // Local Storage Audio Scanner (MediaStore + offline ytm_downloads/)
    // =========================================================================

    fun scanLocalAudio(ctx: Context) {
        if (isScanningLocal) return
        isScanningLocal = true
        scope.launch {
            val scanned = withContext(Dispatchers.IO) {
                val out = mutableListOf<YtTrack>()
                // 1. Offline Walkman downloads
                downloads.toList().forEach { t ->
                    val f = localFile(ctx, t.id)
                    if (f.exists() && f.length() > 16_384L) {
                        out.add(t.copy(album = "OFFLINE DL", localUri = f.absolutePath))
                    }
                }
                // 2. Device MediaStore audio files
                runCatching {
                    val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    val proj = arrayOf(
                        MediaStore.Audio.Media._ID,
                        MediaStore.Audio.Media.TITLE,
                        MediaStore.Audio.Media.ARTIST,
                        MediaStore.Audio.Media.ALBUM,
                        MediaStore.Audio.Media.DURATION,
                        MediaStore.Audio.Media.IS_MUSIC,
                    )
                    ctx.contentResolver.query(
                        uri,
                        proj,
                        "${MediaStore.Audio.Media.DURATION} > 10000",
                        null,
                        "${MediaStore.Audio.Media.TITLE} ASC",
                    )?.use { cur ->
                        val idCol = cur.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                        val titleCol = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                        val artistCol = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                        val albumCol = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                        val durCol = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                        while (cur.moveToNext()) {
                            val id = cur.getLong(idCol)
                            val title = cur.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Audio #$id"
                            val artist = cur.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Local Audio"
                            val album = cur.getString(albumCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "LOCAL"
                            val durSec = (cur.getLong(durCol) / 1000L).toInt().coerceAtLeast(0)
                            val contentUri = ContentUris.withAppendedId(uri, id).toString()
                            out.add(
                                YtTrack(
                                    id = "local_$id",
                                    title = title,
                                    artist = artist,
                                    album = album,
                                    durationSec = durSec,
                                    localUri = contentUri,
                                ),
                            )
                        }
                    }
                }
                out
            }
            localTracks.clear()
            localTracks.addAll(scanned)
            sp(ctx).edit().putString(KEY_CACHED_LOCAL, encodeTrackArray(scanned.take(200)).toString()).apply()
            isScanningLocal = false
            statusText = "${scanned.size} LOCAL TRACKS"
        }
    }

    fun clearDownloadsCache(ctx: Context) {
        downloadsDir(ctx).listFiles()?.forEach { it.delete() }
        downloads.clear()
        sp(ctx).edit().putString(KEY_DOWNLOADS, "[]").apply()
        statusText = "CACHE CLEARED"
        scanLocalAudio(ctx)
    }

    // =========================================================================
    // Custom Playlists
    // =========================================================================

    fun createPlaylist(ctx: Context, name: String): YtPlaylist? {
        val clean = name.trim()
        if (clean.isBlank()) return null
        val pl = YtPlaylist(id = UUID.randomUUID().toString(), name = clean, tracks = emptyList())
        playlists.add(0, pl)
        persistPlaylists(ctx)
        statusText = "PLAYLIST CREATED"
        return pl
    }

    fun renamePlaylist(ctx: Context, playlistId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        val idx = playlists.indexOfFirst { it.id == playlistId }
        if (idx >= 0) {
            playlists[idx] = playlists[idx].copy(name = clean)
            persistPlaylists(ctx)
        }
    }

    fun deletePlaylist(ctx: Context, playlistId: String) {
        playlists.removeAll { it.id == playlistId }
        persistPlaylists(ctx)
        statusText = "PLAYLIST DELETED"
    }

    fun addTrackToPlaylist(ctx: Context, playlistId: String, track: YtTrack): Boolean {
        val idx = playlists.indexOfFirst { it.id == playlistId }
        if (idx < 0) return false
        val pl = playlists[idx]
        if (pl.tracks.any { it.id == track.id }) return false
        playlists[idx] = pl.copy(tracks = pl.tracks + track)
        persistPlaylists(ctx)
        statusText = "ADDED TO ${pl.name.take(10).uppercase()}"
        return true
    }

    fun removeTrackFromPlaylist(ctx: Context, playlistId: String, trackId: String) {
        val idx = playlists.indexOfFirst { it.id == playlistId }
        if (idx < 0) return
        val pl = playlists[idx]
        playlists[idx] = pl.copy(tracks = pl.tracks.filterNot { it.id == trackId })
        persistPlaylists(ctx)
    }

    private fun persistPlaylists(ctx: Context) {
        val arr = JSONArray()
        playlists.forEach { pl ->
            arr.put(
                JSONObject()
                    .put("id", pl.id)
                    .put("name", pl.name)
                    .put("tracks", encodeTrackArray(pl.tracks)),
            )
        }
        sp(ctx).edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    private fun decodePlaylists(raw: String?): List<YtPlaylist> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val name = o.optString("name")
                    if (id.isBlank() || name.isBlank()) continue
                    val tArr = o.optJSONArray("tracks") ?: JSONArray()
                    add(YtPlaylist(id = id, name = name, tracks = decodeTrackArray(tArr)))
                }
            }
        }.getOrDefault(emptyList())
    }

    // =========================================================================
    // Playback & Queue
    // =========================================================================

    fun toggleLike(ctx: Context, track: YtTrack) {
        val idx = liked.indexOfFirst { it.id == track.id }
        if (idx >= 0) liked.removeAt(idx) else liked.add(0, track)
        sp(ctx).edit().putString(KEY_LIKED, encodeTrackArray(liked).toString()).apply()
    }

    private fun pushRecent(ctx: Context, track: YtTrack) {
        recent.removeAll { it.id == track.id }
        recent.add(0, track)
        while (recent.size > 40) recent.removeAt(recent.lastIndex)
        sp(ctx).edit().putString(KEY_RECENT, encodeTrackArray(recent).toString()).apply()
    }

    fun addToQueue(track: YtTrack) {
        if (queue.none { it.id == track.id }) {
            queue.add(track)
            statusText = "QUEUED"
        }
    }

    fun removeFromQueue(index: Int) {
        if (index !in queue.indices) return
        queue.removeAt(index)
        if (queue.isEmpty()) currentIndex = -1
        else if (index < currentIndex) currentIndex -= 1
        else if (index == currentIndex) currentIndex = min(currentIndex, queue.lastIndex)
    }

    fun toggleShuffle() {
        shuffleEnabled = !shuffleEnabled
        statusText = if (shuffleEnabled) "SHUFFLE ON" else "SHUFFLE OFF"
    }

    fun cycleRepeat() {
        repeatMode = when (repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        statusText = "RPT ${repeatMode.name}"
    }

    fun adjustVolume(ctx: Context, delta: Int) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val dir = if (delta >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI)
    }

    fun loadMood(moodLabel: String, query: String) {
        activeMood = moodLabel
        search(query)
    }

    fun search(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        isSearching = true
        errorText = null
        statusText = "SEARCHING..."
        scope.launch {
            val res = withContext(Dispatchers.IO) { fetchSearchTracks(q) }
            isSearching = false
            if (res.isNotEmpty()) {
                searchResults.clear()
                searchResults.addAll(res)
                appContext?.let { c ->
                    sp(c).edit()
                        .putString(KEY_CACHED_FEED, encodeTrackArray(res).toString())
                        .putString(KEY_CACHED_MOOD, activeMood)
                        .apply()
                }
            }
            statusText = if (res.isEmpty()) "NO RESULTS" else "${res.size} TRACKS · IN"
            if (res.isEmpty()) errorText = "Check internet or try another query."
        }
    }

    fun playFromList(ctx: Context, list: List<YtTrack>, index: Int) {
        if (index !in list.indices) return
        val target = list[index]
        if (currentTrack?.id == target.id && (isPlaying || isBuffering || (player != null && isPrepared))) {
            queue.clear()
            queue.addAll(list)
            currentIndex = index
            if (!isPlaying && !isBuffering && isPrepared) {
                resumeOrPlay(ctx, fromWalkmanUi = true)
            }
            return
        }
        queue.clear()
        queue.addAll(list)
        queueSourceLabel = if (list.firstOrNull()?.localUri?.isNotBlank() == true) "Local" else "List"
        playAtIndex(ctx, index)
    }

    fun playTrack(ctx: Context, track: YtTrack) {
        if (currentTrack?.id == track.id && (isPlaying || isBuffering || (player != null && isPrepared))) {
            if (!isPlaying && !isBuffering && isPrepared) {
                resumeOrPlay(ctx, fromWalkmanUi = true)
            }
            return
        }
        val existing = queue.indexOfFirst { it.id == track.id }
        if (existing >= 0) playAtIndex(ctx, existing)
        else {
            queue.add(track)
            playAtIndex(ctx, queue.lastIndex)
        }
    }

    private fun playAtIndex(ctx: Context, index: Int) {
        if (index !in queue.indices) return
        val prevTrack = currentTrack
        if (prevTrack != null && isPrepared && positionMs > 0L) {
            savePlaybackProgress(ctx, prevTrack, positionMs, durationMs)
        }
        playJob?.cancel()
        playJob = null
        releasePlayer()
        appContext = ctx.applicationContext
        val track = queue[index]
        currentIndex = index
        currentTrack = track
        pausedBySleepTimer = false
        errorText = null
        isBuffering = true
        val savedResume = trackPositions[track.id] ?: 0L
        pendingResumePosMs = if (savedResume > 2_000L) savedResume else 0L
        positionMs = 0L
        durationMs = 0L
        if (savedResume <= 2_000L) {
            savePlaybackProgress(ctx, track, 0L, track.durationSec * 1000L)
        }
        pushRecent(ctx, track)
        if (autoRadioEnabled && track.localUri.isBlank() && !isNovelOrAudiobook(track) &&
            !isLoadingRadio && (queue.size - 1 - index) <= 2
        ) {
            fetchAndAppendRadio(track, appendMode = true)
        }
        WalkmanMediaController.update(ctx)
        if (track.thumbnailUrl.isNotBlank()) {
            scope.launch {
                val bmp = loadBitmap(track.thumbnailUrl)
                if (bmp != null && currentTrack?.id == track.id) {
                    WalkmanMediaController.update(ctx, bmp)
                }
            }
        }

        // 1. Direct local storage URI (MediaStore or downloaded file path)
        if (track.localUri.isNotBlank()) {
            statusText = "PLAY · LOCAL"
            startMediaPlayer(ctx, track.localUri, isLocal = true, isContentUri = track.localUri.startsWith("content://"))
            return
        }

        // 2. Cached offline download
        val local = localFile(ctx, track.id)
        if (local.exists() && local.length() > 16_384L) {
            statusText = "PLAY · OFFLINE"
            startMediaPlayer(ctx, local.absolutePath, isLocal = true, isContentUri = false)
            return
        }

        // 3. Online InnerTube stream
        statusText = "TUNING..."
        playJob = scope.launch {
            val stream = withContext(Dispatchers.IO) {
                resolveAudioStream(track.id) { stageLabel ->
                    scope.launch {
                        if (currentTrack?.id == track.id && isBuffering) {
                            statusText = stageLabel
                        }
                    }
                }
            }
            if (!isActive || currentTrack?.id != track.id) return@launch
            if (stream == null || stream.url.isBlank()) {
                isBuffering = false
                isPlaying = false
                statusText = "STREAM ERR"
                val detail = lastStreamFailReason.take(80)
                errorText = if (detail.isNotBlank()) {
                    "Stream failed ($detail). Try again or play local."
                } else {
                    "Stream failed. Check internet, re-save cookie, or play local."
                }
                WalkmanMediaController.update(ctx)
                return@launch
            }
            statusText = "BUFFERING..."
            startMediaPlayer(
                ctx = ctx,
                source = stream.url,
                isLocal = false,
                isContentUri = false,
                streamUa = stream.userAgent,
                streamResult = stream,
            )
        }
    }

    private fun startMediaPlayer(
        ctx: Context,
        source: String,
        isLocal: Boolean,
        isContentUri: Boolean,
        streamUa: String = UA_ANDROID_VR,
        streamResult: StreamResult? = null,
        allowDirectFallback: Boolean = true,
    ) {
        releasePlayer()
        val useChunkedSource = !isLocal &&
            !isContentUri &&
            streamResult != null &&
            streamResult.supportsRange &&
            !streamResult.isHls &&
            streamResult.contentLength > 0L
        runCatching {
            val chunkedDs = if (useChunkedSource) {
                ChunkedHttpMediaDataSource(
                    initialUrl = streamResult!!.url,
                    userAgent = streamResult.userAgent,
                    knownSize = streamResult.contentLength,
                    initialChunk0 = streamResult.initialChunk0,
                )
            } else null
            activeDataSource = chunkedDs

            val mp = MediaPlayer().apply {
                runCatching { setWakeMode(ctx.applicationContext, PowerManager.PARTIAL_WAKE_LOCK) }
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build(),
                )
                if (isContentUri) {
                    val uri = Uri.parse(source)
                    val fdSet = runCatching {
                        ctx.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                            setDataSource(pfd.fileDescriptor)
                            true
                        } ?: false
                    }.getOrDefault(false)
                    if (!fdSet) setDataSource(ctx, uri)
                } else if (chunkedDs != null) {
                    setDataSource(chunkedDs)
                } else if (!isLocal && (source.startsWith("http://") || source.startsWith("https://"))) {
                    setDataSource(ctx, Uri.parse(source), mapOf("User-Agent" to streamUa, "Accept" to "*/*"))
                } else {
                    setDataSource(source)
                }
                setOnPreparedListener { readyMp ->
                    if (player !== readyMp) return@setOnPreparedListener
                    prepareTimeoutJob?.cancel()
                    prepareTimeoutJob = null
                    isPrepared = true
                    isBuffering = false
                    durationMs = if (readyMp.duration > 0) readyMp.duration.toLong() else (currentTrack?.durationSec ?: 0) * 1000L
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M && playbackSpeed != 1.0f) {
                        runCatching { readyMp.playbackParams = readyMp.playbackParams.setSpeed(playbackSpeed) }
                    }
                    requestAudioFocus(ctx)
                    pausedByTransientFocusLoss = false
                    val resumeTarget = pendingResumePosMs
                    pendingResumePosMs = 0L
                    if (resumeTarget > 2_000L && (durationMs <= 0L || resumeTarget < durationMs - 3_000L)) {
                        runCatching {
                            readyMp.seekTo(resumeTarget.toInt())
                            positionMs = resumeTarget
                        }
                    } else {
                        positionMs = 0L
                    }
                    readyMp.setVolume(1f, 1f)
                    readyMp.start()
                    savePlaybackProgress(ctx, currentTrack, positionMs, durationMs)
                    this@YtMusicEngine.isPlaying = true
                    statusText = if (isLocal) "PLAY · LOCAL" else "PLAY · STREAM"
                    startTicker()
                    WalkmanMediaController.update(ctx, currentTrack?.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { artCache.get(it) })
                }
                setOnCompletionListener { doneMp ->
                    if (player !== doneMp || !isPrepared) return@setOnCompletionListener
                    if (sleepEndOfTrack) {
                        sleepEndOfTrack = false
                        this@YtMusicEngine.isPlaying = false
                        pausedBySleepTimer = true
                        pausedByTransientFocusLoss = false
                        statusText = "SLEEP PAUSED"
                        savePlaybackProgress(ctx, currentTrack, 0L, durationMs)
                        abandonAudioFocus(ctx)
                        WalkmanMediaController.update(ctx)
                    } else if (repeatMode == RepeatMode.ONE) {
                        this@YtMusicEngine.seekTo(0L, ctx)
                        runCatching { doneMp.start() }
                    } else {
                        savePlaybackProgress(ctx, currentTrack, 0L, durationMs)
                        next(ctx)
                    }
                }
                setOnErrorListener { errMp, what, extra ->
                    if (player !== errMp) return@setOnErrorListener true
                    isPrepared = false
                    prepareTimeoutJob?.cancel()
                    prepareTimeoutJob = null
                    if (chunkedDs != null && allowDirectFallback) {
                        statusText = "RETRYING..."
                        scope.launch {
                            startMediaPlayer(
                                ctx = ctx,
                                source = source,
                                isLocal = false,
                                isContentUri = false,
                                streamUa = streamUa,
                                streamResult = null,
                                allowDirectFallback = false,
                            )
                        }
                        return@setOnErrorListener true
                    }
                    releasePlayer()
                    isBuffering = false
                    this@YtMusicEngine.isPlaying = false
                    positionMs = 0L
                    durationMs = 0L
                    statusText = "AUDIO ERROR"
                    errorText = "Playback failed (code $what/$extra). Tap PLAY to retry."
                    WalkmanMediaController.update(ctx)
                    true
                }
                prepareAsync()
            }
            player = mp
            if (!isLocal) {
                prepareTimeoutJob?.cancel()
                prepareTimeoutJob = scope.launch {
                    delay(20_000L)
                    if (player === mp && isBuffering && !isPlaying) {
                        releasePlayer()
                        isBuffering = false
                        positionMs = 0L
                        durationMs = 0L
                        statusText = "BUFFER TIMEOUT"
                        errorText = "Stream timed out while buffering. Tap PLAY to retry."
                        WalkmanMediaController.update(ctx)
                    }
                }
            }
        }.onFailure {
            isBuffering = false
            isPlaying = false
            statusText = "PLAYER ERR"
            errorText = it.message ?: "Unable to start player"
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val mp = player
                if (mp != null && isPrepared && isPlaying) {
                    runCatching {
                        positionMs = mp.currentPosition.toLong()
                        if (mp.duration > 0) durationMs = mp.duration.toLong()
                        val now = System.currentTimeMillis()
                        if (now - lastSavedTickMs >= 3_000L) {
                            lastSavedTickMs = now
                            savePlaybackProgress(appContext, currentTrack, positionMs, durationMs)
                        }
                    }
                }
                delay(300L)
            }
        }
    }

    fun togglePlayPause(ctx: Context) {
        appContext = ctx.applicationContext
        if (isBuffering) return
        val mp = player
        if (mp == null || !isPrepared) {
            if (currentTrack != null && currentIndex in queue.indices) playAtIndex(ctx, currentIndex)
            else if (localTracks.isNotEmpty()) playFromList(ctx, localTracks.toList(), 0)
            else if (searchResults.isNotEmpty()) playFromList(ctx, searchResults.toList(), 0)
            return
        }
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
                statusText = "PAUSED"
                savePlaybackProgress(ctx, currentTrack, positionMs, durationMs)
            } else {
                requestAudioFocus(ctx)
                pausedByTransientFocusLoss = false
                mp.setVolume(1f, 1f)
                pausedBySleepTimer = false
                mp.start()
                isPlaying = true
                statusText = "PLAYING"
                startTicker()
            }
            WalkmanMediaController.update(ctx, currentTrack?.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { artCache.get(it) })
        }
    }

    fun pause(ctx: Context) {
        appContext = ctx.applicationContext
        val mp = player ?: return
        if (!isPrepared) return
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
                statusText = "PAUSED"
                savePlaybackProgress(ctx, currentTrack, positionMs, durationMs)
                WalkmanMediaController.update(ctx, currentTrack?.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { artCache.get(it) })
            }
        }
    }

    fun resumeOrPlay(ctx: Context, fromWalkmanUi: Boolean = false) {
        if (pausedBySleepTimer && !fromWalkmanUi) return
        if (fromWalkmanUi) pausedBySleepTimer = false
        appContext = ctx.applicationContext
        if (isBuffering) return
        val mp = player
        if (mp == null || !isPrepared) {
            togglePlayPause(ctx)
            return
        }
        runCatching {
            if (!mp.isPlaying) {
                requestAudioFocus(ctx)
                pausedByTransientFocusLoss = false
                mp.setVolume(1f, 1f)
                pausedBySleepTimer = false
                mp.start()
                isPlaying = true
                statusText = "PLAYING"
                startTicker()
                WalkmanMediaController.update(ctx, currentTrack?.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { artCache.get(it) })
            }
        }
    }

    fun stopPlayback(ctx: Context) {
        if (isPrepared && positionMs > 0L) {
            savePlaybackProgress(ctx, currentTrack, positionMs, durationMs)
        }
        pausedByTransientFocusLoss = false
        abandonAudioFocus(ctx)
        releasePlayer()
        statusText = "STOPPED"
        WalkmanMediaController.dismiss(ctx)
    }

    fun seekTo(ms: Long, ctx: Context? = appContext) {
        val mp = player ?: return
        if (!isPrepared) return
        val clamped = ms.coerceIn(0L, max(durationMs, 1L))
        runCatching {
            mp.seekTo(clamped.toInt())
            positionMs = clamped
            savePlaybackProgress(ctx, currentTrack, clamped, durationMs)
            ctx?.let { WalkmanMediaController.update(it, currentTrack?.thumbnailUrl?.takeIf { u -> u.isNotBlank() }?.let { u -> artCache.get(u) }) }
        }
    }

    fun skipBy(deltaMs: Long) = seekTo(positionMs + deltaMs)

    fun next(ctx: Context) {
        if (queue.isEmpty()) return
        val nextIdx = when {
            shuffleEnabled && queue.size > 1 -> {
                var r = (0 until queue.size).random()
                if (r == currentIndex) r = (r + 1) % queue.size
                r
            }
            currentIndex + 1 < queue.size -> currentIndex + 1
            repeatMode == RepeatMode.ALL -> 0
            else -> {
                isPlaying = false
                statusText = "END OF QUEUE"
                return
            }
        }
        playAtIndex(ctx, nextIdx)
    }

    fun prev(ctx: Context) {
        if (positionMs > 4000L) {
            seekTo(0L)
            return
        }
        if (queue.isEmpty()) return
        val prevIdx = if (currentIndex - 1 >= 0) currentIndex - 1 else queue.lastIndex
        playAtIndex(ctx, prevIdx)
    }

    private fun syncDownloadsPlaylist(ctx: Context) {
        val idx = playlists.indexOfFirst { it.name.equals("Downloads", ignoreCase = true) }
        val dlList = downloads.distinctBy { it.id }
        if (dlList.isEmpty()) {
            if (idx >= 0) {
                playlists[idx] = playlists[idx].copy(tracks = emptyList())
                persistPlaylists(ctx)
            }
            return
        }
        if (idx < 0) {
            val pl = YtPlaylist(
                id = UUID.randomUUID().toString(),
                name = "Downloads",
                tracks = dlList,
            )
            playlists.add(0, pl)
        } else {
            val existing = playlists[idx]
            val dlIds = dlList.map { it.id }.toSet()
            // Keep downloaded tracks in sync with newest downloads first
            val merged = dlList + existing.tracks.filter { it.id !in dlIds && isDownloaded(ctx, it.id) }
            playlists[idx] = existing.copy(tracks = merged.distinctBy { it.id })
        }
        persistPlaylists(ctx)
    }

    private fun reportDownloadProgress(trackId: String, pct: Int, lastPct: IntArray) {
        val clamped = pct.coerceIn(1, 99)
        if (clamped >= lastPct[0] + 2 || clamped == 99) {
            lastPct[0] = clamped
            scope.launch(Dispatchers.Main) {
                if (downloadingIds.containsKey(trackId)) {
                    downloadingIds[trackId] = clamped
                }
            }
        }
    }

    private fun commitDownloadFile(tmp: File, target: File): Boolean {
        if (!tmp.exists() || tmp.length() <= 16_384L) {
            runCatching { tmp.delete() }
            return false
        }
        return runCatching {
            target.parentFile?.mkdirs()
            if (target.exists()) target.delete()
            if (tmp.renameTo(target)) {
                true
            } else {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
                target.exists() && target.length() > 16_384L
            }
        }.getOrElse {
            runCatching { tmp.delete() }
            false
        }
    }

    private fun downloadDirectStream(
        trackId: String,
        stream: StreamResult,
        tmp: File,
        lastPct: IntArray,
    ): String? {
        runCatching { tmp.delete() }
        tmp.parentFile?.mkdirs()
        return runCatching {
            val (conn, _) = openFollowingRedirects(
                targetUrl = stream.url,
                userAgent = stream.userAgent,
                rangeHeader = null,
                connectTimeoutMs = 15_000,
                readTimeoutMs = 30_000,
            )
            try {
                val code = conn.responseCode
                if (code !in 200..299) return@runCatching "HTTP $code"
                val total = conn.contentLengthLong.coerceAtLeast(stream.contentLength).coerceAtLeast(1L)
                var readTotal = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(tmp).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            readTotal += n
                            reportDownloadProgress(trackId, ((readTotal * 100L) / total).toInt(), lastPct)
                        }
                    }
                }
                if (readTotal <= 16_384L) "File too small ($readTotal B)" else null
            } finally {
                conn.disconnect()
            }
        }.getOrElse { it.message ?: it.javaClass.simpleName }
    }

    private fun appendRangeQueryParam(url: String, start: Long, end: Long): String {
        val base = url
            .replace(Regex("""([&?])range=[^&]*"""), "$1")
            .replace("?&", "?")
            .replace("&&", "&")
            .trimEnd('&', '?')
        val sep = if (base.contains("?")) "&" else "?"
        return "${base}${sep}range=${start}-${end}"
    }

    private fun downloadRangedStream(
        trackId: String,
        stream: StreamResult,
        tmp: File,
        lastPct: IntArray,
    ): String? {
        runCatching { tmp.delete() }
        tmp.parentFile?.mkdirs()
        val total = stream.contentLength
        if (!stream.supportsRange || total <= 0L) return "No range metadata"
        return runCatching {
            val step = STREAM_CHUNK_SIZE.toLong()
            var offset = 0L
            var currentUrl = stream.url
            FileOutputStream(tmp).use { output ->
                val first = stream.initialChunk0
                if (first != null && first.isNotEmpty()) {
                    output.write(first)
                    offset = first.size.toLong()
                    reportDownloadProgress(trackId, ((offset * 100L) / total).toInt(), lastPct)
                }
                while (offset < total) {
                    val end = min(offset + step - 1L, total - 1L)
                    val expected = end - offset + 1L
                    var chunkBytes: ByteArray? = null
                    var lastErr: String? = null
                    for (attempt in 0..2) {
                        val useQueryRange = attempt >= 1
                        val target = if (useQueryRange) appendRangeQueryParam(currentUrl, offset, end) else currentUrl
                        val hdr = if (useQueryRange) null else "bytes=$offset-$end"
                        val result = runCatching {
                            val (conn, finalUrl) = openFollowingRedirects(
                                targetUrl = target,
                                userAgent = stream.userAgent,
                                rangeHeader = hdr,
                                connectTimeoutMs = 10_000,
                                readTimeoutMs = 20_000,
                            )
                            try {
                                val code = conn.responseCode
                                if (code == 200 && !useQueryRange) {
                                    throw IllegalStateException("Server ignored range")
                                }
                                if (code != 206 && !(code == 200 && useQueryRange)) {
                                    throw IllegalStateException("HTTP $code")
                                }
                                if (!useQueryRange) currentUrl = finalUrl
                                val baos = ByteArrayOutputStream(expected.toInt().coerceAtLeast(1))
                                val buf = ByteArray(16 * 1024)
                                var chunkRead = 0L
                                conn.inputStream.use { input ->
                                    while (chunkRead < expected) {
                                        val toRead = min(buf.size.toLong(), expected - chunkRead).toInt()
                                        val n = input.read(buf, 0, toRead)
                                        if (n <= 0) break
                                        baos.write(buf, 0, n)
                                        chunkRead += n
                                    }
                                }
                                if (chunkRead == 0L) throw IllegalStateException("Empty chunk")
                                baos.toByteArray()
                            } finally {
                                conn.disconnect()
                            }
                        }
                        if (result.isSuccess) {
                            chunkBytes = result.getOrNull()
                            break
                        } else {
                            lastErr = result.exceptionOrNull()?.message ?: "Chunk error"
                        }
                    }
                    val bytes = chunkBytes ?: return@runCatching lastErr ?: "Chunk failed"
                    output.write(bytes)
                    offset += bytes.size.toLong()
                    reportDownloadProgress(trackId, ((offset * 100L) / total).toInt(), lastPct)
                }
            }
            if (tmp.length() <= 16_384L) "File too small" else null
        }.getOrElse { it.message ?: it.javaClass.simpleName }
    }

    fun cancelDownload(trackId: String) {
        downloadJobs.remove(trackId)?.cancel()
        downloadingIds.remove(trackId)
        downloadingTracks.removeAll { it.id == trackId }
        appContext?.let { ctx ->
            runCatching { File(downloadsDir(ctx), "$trackId.part").delete() }
        }
        statusText = "DL CANCELLED"
    }

    fun downloadTrack(ctx: Context, track: YtTrack) {
        if (track.localUri.isNotBlank() || downloadingIds.containsKey(track.id)) return
        appContext = ctx.applicationContext
        if (isDownloaded(ctx, track.id)) {
            if (downloads.none { it.id == track.id }) {
                downloads.add(0, track)
                sp(ctx).edit().putString(KEY_DOWNLOADS, encodeTrackArray(downloads).toString()).apply()
            }
            syncDownloadsPlaylist(ctx)
            statusText = "IN DOWNLOADS"
            return
        }
        downloadingIds[track.id] = 1
        if (downloadingTracks.none { it.id == track.id }) {
            downloadingTracks.add(0, track)
        }
        errorText = null
        statusText = "DL ${track.title.take(12).uppercase()}"
        val job = scope.launch {
            val failReason = withContext(Dispatchers.IO) {
                val stream = resolveAudioStream(track.id, skipHls = true)
                    ?: return@withContext lastStreamFailReason.ifBlank { "Stream unavailable" }
                if (stream.isHls) return@withContext "Only HLS stream available" 
                val target = localFile(ctx, track.id)
                val tmp = File(downloadsDir(ctx), "${track.id}.part")
                val lastPct = intArrayOf(1)

                // Attempt 1: 256 KB ranged chunks (header + &range= query param fallback)
                var err = if (stream.supportsRange && stream.contentLength > 0L) {
                    downloadRangedStream(track.id, stream, tmp, lastPct)
                } else {
                    "direct"
                }

                // Attempt 2: direct single-stream download on same URL
                if (err != null) {
                    lastPct[0] = 1
                    err = downloadDirectStream(track.id, stream, tmp, lastPct)
                }

                // Attempt 3: query-range full download on same URL
                if (err != null && stream.contentLength > 0L) {
                    lastPct[0] = 1
                    val rangeAllUrl = appendRangeQueryParam(stream.url, 0L, stream.contentLength - 1L)
                    err = downloadDirectStream(track.id, stream.copy(url = rangeAllUrl), tmp, lastPct)
                }

                // Attempt 4: fresh re-resolved stream URL and retry ranged/direct
                if (err != null) {
                    val fresh = resolveAudioStream(track.id, skipHls = true)
                    if (fresh != null) {
                        lastPct[0] = 1
                        err = if (fresh.supportsRange && fresh.contentLength > 0L) {
                            downloadRangedStream(track.id, fresh, tmp, lastPct)
                                ?.let { downloadDirectStream(track.id, fresh, tmp, lastPct) }
                        } else {
                            downloadDirectStream(track.id, fresh, tmp, lastPct)
                        }
                    }
                }

                if (err == null && commitDownloadFile(tmp, target)) {
                    null
                } else {
                    runCatching { tmp.delete() }
                    err ?: "Could not save file"
                }
            }
            downloadJobs.remove(track.id)
            downloadingIds.remove(track.id)
            downloadingTracks.removeAll { it.id == track.id }
            if (failReason == null) {
                downloads.removeAll { it.id == track.id }
                downloads.add(0, track)
                sp(ctx).edit().putString(KEY_DOWNLOADS, encodeTrackArray(downloads).toString()).apply()
                syncDownloadsPlaylist(ctx)
                statusText = "SAVED TO DOWNLOADS"
                scanLocalAudio(ctx)
            } else {
                statusText = "DL FAILED"
                errorText = "Download failed for ${track.title}: $failReason"
            }
        }
        downloadJobs[track.id] = job
    }

    fun deleteDownload(ctx: Context, trackId: String) {
        localFile(ctx, trackId).delete()
        downloads.removeAll { it.id == trackId }
        sp(ctx).edit().putString(KEY_DOWNLOADS, encodeTrackArray(downloads).toString()).apply()
        syncDownloadsPlaylist(ctx)
        statusText = "DL REMOVED"
        scanLocalAudio(ctx)
    }

    suspend fun loadBitmap(url: String): Bitmap? {
        if (url.isBlank()) return null
        artCache.get(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            val ctx = appContext
            if (ctx != null) {
                val cachedFile = runCatching { artCacheFile(ctx, url) }.getOrNull()
                if (cachedFile != null && cachedFile.exists() && cachedFile.length() > 1024L) {
                    val diskBmp = runCatching { BitmapFactory.decodeFile(cachedFile.absolutePath) }.getOrNull()
                    if (diskBmp != null) {
                        artCache.put(url, diskBmp)
                        return@withContext diskBmp
                    }
                }
            }
            runCatching {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("User-Agent", UA_WEB)
                }
                conn.connect()
                val bmp = conn.inputStream.use { BitmapFactory.decodeStream(it) }
                conn.disconnect()
                if (bmp != null) {
                    artCache.put(url, bmp)
                    if (ctx != null) {
                        runCatching {
                            val cachedFile = artCacheFile(ctx, url)
                            FileOutputStream(cachedFile).use { out ->
                                bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
                            }
                        }
                    }
                }
                bmp
            }.getOrNull()
        }
    }

    fun releasePlayer() {
        isPrepared = false
        prepareTimeoutJob?.cancel()
        prepareTimeoutJob = null
        tickerJob?.cancel()
        tickerJob = null
        val old = player
        player = null
        runCatching {
            old?.setOnPreparedListener(null)
            old?.setOnErrorListener(null)
            old?.setOnCompletionListener(null)
        }
        runCatching { activeDataSource?.close() }
        activeDataSource = null
        runCatching {
            old?.reset()
            old?.release()
        }
        isPlaying = false
    }

    // =========================================================================
    // InnerTube JSON Network Layer
    // =========================================================================

    private fun effectiveVisitorData(): String {
        if (visitorData.isNotBlank()) return visitorData
        if (autoVisitorData.isNotBlank() || visitorFetchAttempted) return autoVisitorData
        visitorFetchAttempted = true
        val fetched = runCatching {
            val body = JSONObject().put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject()
                        .put("clientName", "ANDROID_VR")
                        .put("clientVersion", "1.62.20")
                        .put("deviceMake", "Oculus")
                        .put("deviceModel", "Quest 3")
                        .put("osName", "Android")
                        .put("osVersion", "12L")
                        .put("androidSdkVersion", 32)
                        .put("hl", "en")
                        .put("gl", "IN"),
                ),
            )
            val conn = (URL("$HOST_API/youtubei/v1/visitor_id?prettyPrint=false").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 3_000
                readTimeout = 3_000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", UA_ANDROID_VR)
                setRequestProperty("X-YouTube-Client-Name", "28")
                setRequestProperty("X-YouTube-Client-Version", "1.62.20")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
            val txt = conn.inputStream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } } ?: ""
            conn.disconnect()
            JSONObject(txt).optJSONObject("responseContext")?.optString("visitorData") ?: ""
        }.getOrDefault("")
        if (fetched.isNotBlank()) autoVisitorData = fetched
        return autoVisitorData
    }

    private const val STREAM_CHUNK_SIZE = 262_144

    private fun extractClenFromUrl(url: String): Long {
        val m = Regex("""[?&]clen=(\d+)""").find(url) ?: return -1L
        return m.groupValues[1].toLongOrNull() ?: -1L
    }

    private fun parseTotalFromContentRange(header: String?): Long {
        if (header.isNullOrBlank()) return -1L
        val slash = header.lastIndexOf('/')
        if (slash < 0 || slash + 1 >= header.length) return -1L
        return header.substring(slash + 1).trim().toLongOrNull() ?: -1L
    }

    private fun openFollowingRedirects(
        targetUrl: String,
        userAgent: String,
        rangeHeader: String?,
        connectTimeoutMs: Int = 5_000,
        readTimeoutMs: Int = 8_000,
    ): Pair<HttpURLConnection, String> {
        var currentUrl = targetUrl
        for (hop in 0..5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", "*/*")
                if (!rangeHeader.isNullOrBlank()) {
                    setRequestProperty("Range", rangeHeader)
                }
            }
            val code = conn.responseCode
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) {
                    throw IllegalStateException("Redirect without Location")
                }
                currentUrl = URL(URL(currentUrl), loc).toString()
                continue
            }
            return conn to currentUrl
        }
        throw IllegalStateException("Too many redirects")
    }

    private fun probeAndPrefetchChunk0(
        url: String,
        userAgent: String,
        knownContentLength: Long = -1L,
    ): StreamResult? = runCatching {
        val rangeEnd = STREAM_CHUNK_SIZE - 1
        val (conn, finalUrl) = openFollowingRedirects(
            targetUrl = url,
            userAgent = userAgent,
            rangeHeader = "bytes=0-$rangeEnd",
            connectTimeoutMs = 5_000,
            readTimeoutMs = 8_000,
        )
        try {
            val code = conn.responseCode
            if (code != 200 && code != 206) return@runCatching null
            val contentType = (conn.contentType ?: "").lowercase()
            if (contentType.startsWith("text/")) return@runCatching null

            val totalFromRange = parseTotalFromContentRange(conn.getHeaderField("Content-Range"))
            val totalFromLength = if (code == 200) conn.contentLengthLong else -1L
            val totalSize = when {
                totalFromRange > 0L -> totalFromRange
                knownContentLength > 0L -> knownContentLength
                totalFromLength > 0L -> totalFromLength
                else -> extractClenFromUrl(finalUrl)
            }

            val baos = ByteArrayOutputStream(min(STREAM_CHUNK_SIZE, 65_536))
            val buf = ByteArray(16 * 1024)
            conn.inputStream.use { input ->
                var remaining = STREAM_CHUNK_SIZE
                while (remaining > 0) {
                    val n = input.read(buf, 0, min(buf.size, remaining))
                    if (n <= 0) break
                    baos.write(buf, 0, n)
                    remaining -= n
                }
            }
            val chunk0 = baos.toByteArray()
            if (chunk0.size < 1024 && (totalSize <= 0L || totalSize >= 1024L)) {
                return@runCatching null
            }
            val supportsRange = (code == 206) && totalSize > 0L
            StreamResult(
                url = finalUrl,
                userAgent = userAgent,
                contentLength = totalSize,
                initialChunk0 = if (supportsRange) chunk0 else null,
                supportsRange = supportsRange,
                isHls = false,
            )
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun probeHlsPlayable(url: String, userAgent: String): StreamResult? = runCatching {
        val (conn, finalUrl) = openFollowingRedirects(
            targetUrl = url,
            userAgent = userAgent,
            rangeHeader = null,
            connectTimeoutMs = 4_000,
            readTimeoutMs = 5_000,
        )
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            StreamResult(
                url = finalUrl,
                userAgent = userAgent,
                contentLength = -1L,
                initialChunk0 = null,
                supportsRange = false,
                isHls = true,
            )
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private class ChunkedHttpMediaDataSource(
        private val initialUrl: String,
        private val userAgent: String,
        knownSize: Long,
        initialChunk0: ByteArray?,
    ) : MediaDataSource() {
        @Volatile
        private var resolvedUrl: String = initialUrl

        @Volatile
        private var totalSize: Long = knownSize

        @Volatile
        private var closed: Boolean = false

        @Volatile
        private var activeConn: HttpURLConnection? = null

        private val cacheLock = Any()
        private val chunkCache = LruCache<Long, ByteArray>(24)
        private val prefetching = mutableSetOf<Long>()
        private val prefetchJobs = mutableListOf<Job>()

        init {
            if (initialChunk0 != null && initialChunk0.isNotEmpty()) {
                synchronized(cacheLock) {
                    chunkCache.put(0L, initialChunk0)
                }
                schedulePrefetch(1L)
            }
        }

        override fun getSize(): Long = if (totalSize > 0L) totalSize else -1L

        override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
            if (closed || position < 0L) return -1
            if (size <= 0) return 0
            val known = totalSize
            if (known > 0L && position >= known) return -1

            val chunkIndex = position / STREAM_CHUNK_SIZE
            val inChunkOffset = (position % STREAM_CHUNK_SIZE).toInt()

            var chunk = synchronized(cacheLock) { chunkCache.get(chunkIndex) }
            if (chunk == null) {
                chunk = fetchChunk(chunkIndex) ?: return -1
                synchronized(cacheLock) {
                    if (!closed) chunkCache.put(chunkIndex, chunk)
                }
            }
            if (closed || inChunkOffset >= chunk.size) return -1

            val toCopy = min(size, chunk.size - inChunkOffset)
            System.arraycopy(chunk, inChunkOffset, buffer, offset, toCopy)
            schedulePrefetch(chunkIndex + 1L)
            return toCopy
        }

        private fun schedulePrefetch(nextIndex: Long) {
            if (closed) return
            val known = totalSize
            if (known > 0L && nextIndex * STREAM_CHUNK_SIZE >= known) return
            synchronized(cacheLock) {
                if (closed || chunkCache.get(nextIndex) != null || !prefetching.add(nextIndex)) return
            }
            val job = scope.launch(Dispatchers.IO) {
                try {
                    val data = fetchChunk(nextIndex)
                    if (data != null && !closed) {
                        synchronized(cacheLock) {
                            if (!closed) chunkCache.put(nextIndex, data)
                        }
                    }
                } finally {
                    synchronized(cacheLock) { prefetching.remove(nextIndex) }
                }
            }
            synchronized(cacheLock) {
                if (closed) job.cancel() else prefetchJobs.add(job)
            }
        }

        private fun fetchChunk(chunkIndex: Long): ByteArray? {
            if (closed) return null
            val start = chunkIndex * STREAM_CHUNK_SIZE
            val known = totalSize
            if (known > 0L && start >= known) return null
            val end = if (known > 0L) {
                min(start + STREAM_CHUNK_SIZE - 1L, known - 1L)
            } else {
                start + STREAM_CHUNK_SIZE - 1L
            }
            val expectedLen = (end - start + 1L).toInt().coerceAtLeast(1)

            for (attempt in 0..1) {
                if (closed) return null
                val useQueryRange = attempt == 1
                val urlToTry = if (useQueryRange) {
                    appendRangeQueryParam(resolvedUrl, start, end)
                } else {
                    resolvedUrl
                }
                val data = runCatching {
                    val (conn, finalUrl) = openFollowingRedirects(
                        targetUrl = urlToTry,
                        userAgent = userAgent,
                        rangeHeader = if (useQueryRange) null else "bytes=$start-$end",
                        connectTimeoutMs = 6_000,
                        readTimeoutMs = 10_000,
                    )
                    activeConn = conn
                    try {
                        val code = conn.responseCode
                        if (code != 206 && !(code == 200 && (start == 0L || useQueryRange))) {
                            return@runCatching null
                        }
                        resolvedUrl = finalUrl
                        val parsedTotal = parseTotalFromContentRange(conn.getHeaderField("Content-Range"))
                        if (parsedTotal > 0L) totalSize = parsedTotal

                        val baos = ByteArrayOutputStream(expectedLen)
                        val buf = ByteArray(16 * 1024)
                        conn.inputStream.use { input ->
                            var remaining = expectedLen
                            while (remaining > 0 && !closed) {
                                val n = input.read(buf, 0, min(buf.size, remaining))
                                if (n <= 0) break
                                baos.write(buf, 0, n)
                                remaining -= n
                            }
                        }
                        if (closed) null else baos.toByteArray().takeIf { it.isNotEmpty() }
                    } finally {
                        if (activeConn === conn) activeConn = null
                        conn.disconnect()
                    }
                }.getOrNull()
                if (data != null) return data
            }
            return null
        }

        override fun close() {
            closed = true
            runCatching { activeConn?.disconnect() }
            activeConn = null
            synchronized(cacheLock) {
                prefetchJobs.forEach { it.cancel() }
                prefetchJobs.clear()
                prefetching.clear()
                chunkCache.evictAll()
            }
        }
    }

    private fun postInnerTube(
        endpoint: String,
        body: JSONObject,
        userAgent: String = UA_WEB,
        clientNameHeader: String = "67",
        clientVersionHeader: String = "1.20250101.01.00",
        host: String = ORIGIN_YTM,
        origin: String = ORIGIN_YTM,
        useAuth: Boolean = true,
        sendBrowserOrigin: Boolean = true,
    ): JSONObject? = runCatching {
        val conn = (URL("$host/youtubei/v1/$endpoint?prettyPrint=false").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 5_000
            readTimeout = 7_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", userAgent)
            setRequestProperty("X-YouTube-Client-Name", clientNameHeader)
            setRequestProperty("X-YouTube-Client-Version", clientVersionHeader)
            val vis = effectiveVisitorData()
            if (vis.isNotBlank()) {
                setRequestProperty("X-Goog-Visitor-Id", vis)
            }
            val shouldAuth = useAuth && sapisid.isNotBlank() && cookieHeader.isNotBlank()
            if (sendBrowserOrigin || shouldAuth) {
                setRequestProperty("Origin", origin)
                setRequestProperty("X-Origin", origin)
                setRequestProperty("Referer", "$origin/")
            }
            if (shouldAuth) {
                setRequestProperty("Cookie", cookieHeader)
                setRequestProperty("Authorization", buildSapisidHash(sapisid, origin))
                setRequestProperty("X-Goog-AuthUser", "0")
                if (dataSyncId.isNotBlank()) {
                    setRequestProperty("X-Goog-PageId", dataSyncId.substringBefore("||"))
                }
            }
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
        val stream = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream) ?: run {
            conn.disconnect()
            return@runCatching null
        }
        val text = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
        conn.disconnect()
        JSONObject(text)
    }.getOrNull()

    private fun fetchSearchTracks(query: String): List<YtTrack> {
        val ctxObj = JSONObject().put(
            "client",
            JSONObject()
                .put("clientName", "WEB_REMIX")
                .put("clientVersion", "1.20250101.01.00")
                .put("hl", "en")
                .put("gl", "IN"),
        )
        val payload = JSONObject()
            .put("context", ctxObj)
            .put("query", query)
            .put("params", "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D")

        val json = postInnerTube("search", payload, useAuth = isLoggedIn) ?: return emptyList()
        val parsed = mutableListOf<YtTrack>()
        collectMusicItems(json, parsed)
        if (parsed.isEmpty()) {
            payload.remove("params")
            val broad = postInnerTube("search", payload, useAuth = isLoggedIn)
            if (broad != null) collectMusicItems(broad, parsed)
        }
        return parsed.distinctBy { it.id }.take(25)
    }

    private fun resolveAudioStream(
        videoId: String,
        onStage: (String) -> Unit = {},
        skipHls: Boolean = false,
    ): StreamResult? {
        lastStreamFailReason = ""
        val clients = buildList {
            // 1. ANDROID_VR (unauthenticated on youtubei.googleapis.com, no browser Origin/Referer)
            add(
                InnerTubeClient(
                    name = "ANDROID_VR",
                    clientId = "28",
                    version = "1.62.20",
                    userAgent = UA_ANDROID_VR,
                    host = HOST_API,
                    origin = ORIGIN_YT,
                    sendAuth = false,
                    deviceMake = "Oculus",
                    deviceModel = "Quest 3",
                    osName = "Android",
                    osVersion = "12L",
                    androidSdkVersion = 32,
                    platform = "MOBILE",
                ),
            )
            // 2. ANDROID_VR (authenticated if signed in)
            if (isLoggedIn) {
                add(
                    InnerTubeClient(
                        name = "ANDROID_VR",
                        clientId = "28",
                        version = "1.60.19",
                        userAgent = UA_ANDROID_VR_LEGACY,
                        host = HOST_API,
                        origin = ORIGIN_YT,
                        sendAuth = true,
                        deviceMake = "Oculus",
                        deviceModel = "Quest 3",
                        osName = "Android",
                        osVersion = "12L",
                        androidSdkVersion = 32,
                        platform = "MOBILE",
                    ),
                )
            }
            // 2b. ANDROID (direct adaptiveFormats, fast & clean for playback and downloads)
            add(
                InnerTubeClient(
                    name = "ANDROID",
                    clientId = "3",
                    version = "20.10.38",
                    userAgent = UA_ANDROID,
                    host = HOST_API,
                    origin = ORIGIN_YT,
                    sendAuth = false,
                    osName = "Android",
                    osVersion = "14",
                    androidSdkVersion = 34,
                ),
            )
            // 3. IOS (youtubei.googleapis.com, supports both direct adaptiveFormats and hlsManifestUrl)
            add(
                InnerTubeClient(
                    name = "IOS",
                    clientId = "5",
                    version = "20.10.4",
                    userAgent = UA_IOS,
                    host = HOST_API,
                    origin = ORIGIN_YT,
                    sendAuth = false,
                    deviceMake = "Apple",
                    deviceModel = "iPhone16,2",
                    osName = "iPhone",
                    osVersion = "18.3.2.22D82",
                    platform = "MOBILE",
                ),
            )
            // 4. ANDROID_TESTSUITE (unauthenticated fallback)
            add(
                InnerTubeClient(
                    name = "ANDROID_TESTSUITE",
                    clientId = "30",
                    version = "1.9",
                    userAgent = UA_ANDROID_TESTSUITE,
                    host = HOST_API,
                    origin = ORIGIN_YT,
                    sendAuth = false,
                    osName = "Android",
                    osVersion = "11",
                    androidSdkVersion = 30,
                ),
            )
            // 5. ANDROID_MUSIC (with full Android context on youtubei.googleapis.com)
            add(
                InnerTubeClient(
                    name = "ANDROID_MUSIC",
                    clientId = "21",
                    version = "7.27.52",
                    userAgent = UA_ANDROID_MUSIC,
                    host = HOST_API,
                    origin = ORIGIN_YTM,
                    sendAuth = isLoggedIn,
                    osName = "Android",
                    osVersion = "14",
                    androidSdkVersion = 34,
                ),
            )
            // 6. TVHTML5_SIMPLY_EMBEDDED_PLAYER
            add(
                InnerTubeClient(
                    name = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
                    clientId = "85",
                    version = "2.0",
                    userAgent = UA_WEB,
                    host = HOST_API,
                    origin = ORIGIN_YT,
                    sendAuth = isLoggedIn,
                    embedUrl = "https://www.youtube.com/",
                ),
            )
            // 7. WEB_REMIX
            add(
                InnerTubeClient(
                    name = "WEB_REMIX",
                    clientId = "67",
                    version = "1.20250101.01.00",
                    userAgent = UA_WEB,
                    host = ORIGIN_YTM,
                    origin = ORIGIN_YTM,
                    sendAuth = isLoggedIn,
                ),
            )
        }

        val vis = effectiveVisitorData()
        for (c in clients) {
            val shortTag = when (c.name) {
                "ANDROID_VR" -> "VR"
                "ANDROID" -> "AND"
                "IOS" -> "IOS"
                "ANDROID_TESTSUITE" -> "TEST"
                "ANDROID_MUSIC" -> "MUSIC"
                "TVHTML5_SIMPLY_EMBEDDED_PLAYER" -> "TV"
                else -> "WEB"
            }
            onStage("TUNING ($shortTag)...")
            val clientObj = JSONObject()
                .put("clientName", c.name)
                .put("clientVersion", c.version)
                .put("hl", "en")
                .put("gl", "IN")
            c.deviceMake?.let { clientObj.put("deviceMake", it) }
            c.deviceModel?.let { clientObj.put("deviceModel", it) }
            c.osName?.let { clientObj.put("osName", it) }
            c.osVersion?.let { clientObj.put("osVersion", it) }
            c.androidSdkVersion?.let { clientObj.put("androidSdkVersion", it) }
            c.platform?.let { clientObj.put("platform", it) }
            if (vis.isNotBlank()) {
                clientObj.put("visitorData", vis)
            }
            val contextObj = JSONObject().put("client", clientObj)
            if (c.embedUrl != null) {
                contextObj.put("thirdParty", JSONObject().put("embedUrl", c.embedUrl))
            }
            val payload = JSONObject()
                .put("context", contextObj)
                .put("videoId", videoId)
                .put("contentCheckOk", true)
                .put("racyCheckOk", true)

            val isWebClient = c.name == "WEB_REMIX" || c.name == "TVHTML5_SIMPLY_EMBEDDED_PLAYER"
            val json = postInnerTube(
                endpoint = "player",
                body = payload,
                userAgent = c.userAgent,
                clientNameHeader = c.clientId,
                clientVersionHeader = c.version,
                host = c.host,
                origin = c.origin,
                useAuth = c.sendAuth,
                sendBrowserOrigin = isWebClient,
            ) ?: continue

            val playability = json.optJSONObject("playabilityStatus")
            val pStatus = playability?.optString("status") ?: ""
            val pReason = playability?.optString("reason") ?: ""
            if (pStatus.isNotBlank() && pStatus != "OK") {
                lastStreamFailReason = if (pReason.isNotBlank()) "$pStatus: $pReason" else pStatus
            }

            val streaming = json.optJSONObject("streamingData") ?: continue
            val candidates = mutableListOf<Triple<Int, String, Long>>()
            val adaptive = streaming.optJSONArray("adaptiveFormats") ?: JSONArray()
            for (i in 0 until adaptive.length()) {
                val f = adaptive.optJSONObject(i) ?: continue
                val mime = f.optString("mimeType").lowercase()
                val url = f.optString("url")
                if (url.isBlank() || !mime.startsWith("audio/")) continue
                if (mime.contains("ac-3") || mime.contains("ec-3") || mime.contains("dtse")) continue
                val bitrate = f.optInt("bitrate", 0)
                val clen = f.optString("contentLength").toLongOrNull() ?: extractClenFromUrl(url)
                val bonus = when {
                    mime.contains("mp4a") || mime.contains("audio/mp4") -> 500_000
                    mime.contains("opus") || mime.contains("webm") -> 100_000
                    else -> 0
                }
                candidates.add(Triple(bitrate + bonus, url, clen))
            }
            candidates.sortByDescending { it.first }
            for ((_, candUrl, clen) in candidates.take(3)) {
                onStage("VERIFY ($shortTag)...")
                val verified = probeAndPrefetchChunk0(candUrl, c.userAgent, clen)
                if (verified != null) return verified
                lastStreamFailReason = "$shortTag stream rejected"
            }

            val formats = streaming.optJSONArray("formats") ?: JSONArray()
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val url = f.optString("url")
                if (url.isBlank()) continue
                val clen = f.optString("contentLength").toLongOrNull() ?: extractClenFromUrl(url)
                onStage("VERIFY ($shortTag)...")
                val verified = probeAndPrefetchChunk0(url, c.userAgent, clen)
                if (verified != null) return verified
            }

            val hls = streaming.optString("hlsManifestUrl")
            if (!skipHls && hls.isNotBlank()) {
                onStage("VERIFY ($shortTag HLS)...")
                val verifiedHls = probeHlsPlayable(hls, c.userAgent)
                if (verifiedHls != null) return verifiedHls
            }
        }
        return null
    }

    private fun collectMusicItems(node: Any?, out: MutableList<YtTrack>) {
        when (node) {
            is JSONObject -> {
                val item = node.optJSONObject("musicResponsiveListItemRenderer")
                if (item != null) parseListItem(item)?.let { out.add(it) }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k != "musicResponsiveListItemRenderer") collectMusicItems(node.opt(k), out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) collectMusicItems(node.opt(i), out)
            }
        }
    }

    private fun parseListItem(obj: JSONObject): YtTrack? {
        val videoId = obj.optJSONObject("playlistItemData")?.optString("videoId")
            ?.takeIf { it.isNotBlank() }
            ?: obj.optJSONObject("overlay")
                ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("musicPlayButtonRenderer")
                ?.optJSONObject("playNavigationEndpoint")
                ?.optJSONObject("watchEndpoint")
                ?.optString("videoId")
                ?.takeIf { it.isNotBlank() }
            ?: return null

        val flex = obj.optJSONArray("flexColumns") ?: return null
        val title = readRunsText(flex.optJSONObject(0)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")?.optJSONObject("text"))
        if (title.isBlank()) return null

        val metaText = readRunsText(flex.optJSONObject(1)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")?.optJSONObject("text"))
        val metaParts = metaText.split("•", "·").map { it.trim() }.filter { it.isNotBlank() }
        val durationPart = metaParts.lastOrNull { it.matches(Regex("\\d+:\\d{2}(:\\d{2})?")) }
        val artist = metaParts.firstOrNull { !it.matches(Regex("\\d+:\\d{2}(:\\d{2})?")) } ?: "Unknown Artist"
        val album = metaParts.getOrNull(1)?.takeIf { it != durationPart } ?: ""
        val durSec = durationPart?.let { parseDurationSec(it) } ?: 0

        val thumbs = obj.optJSONObject("thumbnail")
            ?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
        val rawThumb = if (thumbs != null && thumbs.length() > 0) {
            thumbs.optJSONObject(thumbs.length() - 1)?.optString("url") ?: ""
        } else ""
        val thumbUrl = if (rawThumb.isNotBlank()) {
            rawThumb.replace(Regex("""=w\d+-h\d+[^"&]*"""), "=w720-h720-l90-rj")
        } else ""

        return YtTrack(
            id = videoId,
            title = title,
            artist = artist,
            album = album,
            durationSec = durSec,
            thumbnailUrl = thumbUrl,
        )
    }

    private fun readRunsText(textObj: JSONObject?): String {
        val runs = textObj?.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) sb.append(runs.optJSONObject(i)?.optString("text") ?: "")
        return sb.toString().trim()
    }

    private fun parseDurationSec(s: String): Int {
        val parts = s.split(":").mapNotNull { it.toIntOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 0
        }
    }

    private fun encodeTrackArray(list: List<YtTrack>): JSONArray {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("title", t.title)
                    .put("artist", t.artist)
                    .put("album", t.album)
                    .put("durationSec", t.durationSec)
                    .put("thumbnailUrl", t.thumbnailUrl)
                    .put("localUri", t.localUri),
            )
        }
        return arr
    }

    private fun decodeTrackList(raw: String?): List<YtTrack> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { decodeTrackArray(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    private fun decodeTrackArray(arr: JSONArray): List<YtTrack> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isBlank()) continue
            add(
                YtTrack(
                    id = id,
                    title = o.optString("title"),
                    artist = o.optString("artist"),
                    album = o.optString("album"),
                    durationSec = o.optInt("durationSec", 0),
                    thumbnailUrl = o.optString("thumbnailUrl"),
                    localUri = o.optString("localUri"),
                ),
            )
        }
    }
}
