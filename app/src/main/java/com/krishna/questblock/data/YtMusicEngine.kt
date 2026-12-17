package com.krishna.questblock.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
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
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.min

data class YtTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationSec: Int = 0,
    val thumbnailUrl: String = "",
)

enum class RepeatMode { OFF, ALL, ONE }

/**
 * Lightweight zero-dependency YouTube Music InnerTube engine.
 * - Uses java.net.HttpURLConnection + org.json (no Ktor/OkHttp/Media3/Coil bloat).
 * - Indian region defaults (gl = "IN", hl = "en") with curated Hindi/Bollywood/Indie/Punjabi moods.
 * - Optional WebView login cookie persistence with SAPISIDHASH Authorization headers.
 * - Offline downloads saved under filesDir/ytm_downloads/<videoId>.m4a.
 */
object YtMusicEngine {
    private const val PREFS_NAME = "ytm_prefs"
    private const val KEY_COOKIE = "ytm_cookie"
    private const val KEY_SAPISID = "ytm_sapisid"
    private const val KEY_ACCOUNT = "ytm_account"
    private const val KEY_LIKED = "ytm_liked"
    private const val KEY_RECENT = "ytm_recent"
    private const val KEY_DOWNLOADS = "ytm_downloads"
    private const val KEY_LCD_ART = "ytm_lcd_art"

    private const val ORIGIN_YTM = "https://music.youtube.com"
    private const val UA_WEB =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
    private const val UA_ANDROID_MUSIC =
        "com.google.android.apps.youtube.music/7.27.52 (Linux; U; Android 14; en_IN) gzip"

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
    private var tickerJob: Job? = null
    private var loaded = false

    private val artCache = LruCache<String, Bitmap>(24)

    // Reactive auth state
    var isLoggedIn by mutableStateOf(false)
        private set
    var accountLabel by mutableStateOf("GUEST")
        private set
    private var cookieHeader: String = ""
    private var sapisid: String = ""

    // Reactive playback state
    val queue = mutableStateListOf<YtTrack>()
    val liked = mutableStateListOf<YtTrack>()
    val recent = mutableStateListOf<YtTrack>()
    val downloads = mutableStateListOf<YtTrack>()
    val downloadingIds = mutableStateMapOf<String, Int>() // id -> progress 0..100 (or -1)

    var currentIndex by mutableIntStateOf(-1)
        private set
    var currentTrack by mutableStateOf<YtTrack?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var isBuffering by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    var shuffleEnabled by mutableStateOf(false)
        private set
    var repeatMode by mutableStateOf(RepeatMode.OFF)
        private set
    var lcdArtTint by mutableStateOf(true)
        private set
    var statusText by mutableStateOf("READY · IN")
        private set
    var errorText by mutableStateOf<String?>(null)
        private set

    var searchResults = mutableStateListOf<YtTrack>()
    var isSearching by mutableStateOf(false)
        private set
    var activeMood by mutableStateOf("Trending IN")
        private set

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun downloadsDir(ctx: Context): File {
        val dir = File(ctx.filesDir, "ytm_downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun localFile(ctx: Context, trackId: String): File = File(downloadsDir(ctx), "$trackId.m4a")

    fun isDownloaded(ctx: Context, trackId: String): Boolean {
        val f = localFile(ctx, trackId)
        return f.exists() && f.length() > 16_384L
    }

    fun downloadsTotalBytes(ctx: Context): Long {
        val dir = downloadsDir(ctx)
        return dir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun isLiked(trackId: String): Boolean = liked.any { it.id == trackId }

    fun ensureLoaded(ctx: Context) {
        if (loaded) return
        loaded = true
        val p = sp(ctx)
        cookieHeader = p.getString(KEY_COOKIE, "") ?: ""
        sapisid = p.getString(KEY_SAPISID, "") ?: ""
        isLoggedIn = sapisid.isNotBlank() && cookieHeader.isNotBlank()
        accountLabel = p.getString(KEY_ACCOUNT, if (isLoggedIn) "YTM USER" else "GUEST") ?: "GUEST"
        lcdArtTint = p.getBoolean(KEY_LCD_ART, true)

        liked.clear()
        liked.addAll(decodeTrackList(p.getString(KEY_LIKED, "[]")))
        recent.clear()
        recent.addAll(decodeTrackList(p.getString(KEY_RECENT, "[]")))
        downloads.clear()
        downloads.addAll(decodeTrackList(p.getString(KEY_DOWNLOADS, "[]")).filter { isDownloaded(ctx, it.id) })
    }

    fun toggleLcdArt(ctx: Context) {
        lcdArtTint = !lcdArtTint
        sp(ctx).edit().putBoolean(KEY_LCD_ART, lcdArtTint).apply()
    }

    fun saveLoginCookies(ctx: Context, rawCookies: String, label: String = "GOOGLE ACCT"): Boolean {
        val extracted = extractSapisid(rawCookies)
        if (extracted.isBlank()) return false
        cookieHeader = rawCookies.trim()
        sapisid = extracted
        isLoggedIn = true
        accountLabel = label
        sp(ctx).edit()
            .putString(KEY_COOKIE, cookieHeader)
            .putString(KEY_SAPISID, sapisid)
            .putString(KEY_ACCOUNT, accountLabel)
            .apply()
        statusText = "SIGNED IN"
        errorText = null
        return true
    }

    fun signOut(ctx: Context) {
        cookieHeader = ""
        sapisid = ""
        isLoggedIn = false
        accountLabel = "GUEST"
        runCatching {
            android.webkit.CookieManager.getInstance().removeAllCookies(null)
            android.webkit.CookieManager.getInstance().flush()
        }
        sp(ctx).edit()
            .remove(KEY_COOKIE)
            .remove(KEY_SAPISID)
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

    private fun buildSapisidHash(sapi: String): String {
        val ts = System.currentTimeMillis() / 1000L
        val raw = "$ts $sapi $ORIGIN_YTM"
        val md = MessageDigest.getInstance("SHA-1")
        val digest = md.digest(raw.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${ts}_$hex"
    }

    fun toggleLike(ctx: Context, track: YtTrack) {
        val idx = liked.indexOfFirst { it.id == track.id }
        if (idx >= 0) liked.removeAt(idx) else liked.add(0, track)
        sp(ctx).edit().putString(KEY_LIKED, encodeTrackList(liked)).apply()
    }

    private fun pushRecent(ctx: Context, track: YtTrack) {
        recent.removeAll { it.id == track.id }
        recent.add(0, track)
        while (recent.size > 40) recent.removeAt(recent.lastIndex)
        sp(ctx).edit().putString(KEY_RECENT, encodeTrackList(recent)).apply()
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
        if (queue.isEmpty()) {
            currentIndex = -1
        } else if (index < currentIndex) {
            currentIndex -= 1
        } else if (index == currentIndex) {
            currentIndex = min(currentIndex, queue.lastIndex)
        }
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
            searchResults.clear()
            searchResults.addAll(res)
            statusText = if (res.isEmpty()) "NO RESULTS" else "${res.size} TRACKS · IN"
            if (res.isEmpty()) errorText = "Check internet or try another Indian song query."
        }
    }

    fun playFromList(ctx: Context, list: List<YtTrack>, index: Int) {
        if (index !in list.indices) return
        queue.clear()
        queue.addAll(list)
        playAtIndex(ctx, index)
    }

    fun playTrack(ctx: Context, track: YtTrack) {
        val existing = queue.indexOfFirst { it.id == track.id }
        if (existing >= 0) {
            playAtIndex(ctx, existing)
        } else {
            queue.add(track)
            playAtIndex(ctx, queue.lastIndex)
        }
    }

    private fun playAtIndex(ctx: Context, index: Int) {
        if (index !in queue.indices) return
        val track = queue[index]
        currentIndex = index
        currentTrack = track
        errorText = null
        isBuffering = true
        positionMs = 0L
        durationMs = track.durationSec * 1000L
        statusText = if (isDownloaded(ctx, track.id)) "OFFLINE PLAY" else "TUNING..."
        pushRecent(ctx, track)

        val local = localFile(ctx, track.id)
        scope.launch {
            val dataSource: String? = if (local.exists() && local.length() > 16_384L) {
                local.absolutePath
            } else {
                withContext(Dispatchers.IO) { resolveAudioStreamUrl(track.id) }
            }

            if (dataSource.isNullOrBlank()) {
                isBuffering = false
                isPlaying = false
                statusText = "STREAM ERR"
                errorText = "Could not resolve audio stream. Try downloading or signing in."
                return@launch
            }

            startMediaPlayer(ctx, dataSource, isLocal = dataSource == local.absolutePath)
        }
    }

    private fun startMediaPlayer(ctx: Context, source: String, isLocal: Boolean) {
        releasePlayer()
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(source)
                setOnPreparedListener { readyMp ->
                    isBuffering = false
                    durationMs = max(readyMp.duration.toLong(), durationMs)
                    readyMp.start()
                    isPlaying = true
                    statusText = if (isLocal) "PLAY · OFFLINE" else "PLAY · STREAM"
                    startTicker()
                }
                setOnCompletionListener {
                    if (repeatMode == RepeatMode.ONE) {
                        seekTo(0L)
                        start()
                    } else {
                        next(ctx)
                    }
                }
                setOnErrorListener { _, _, _ ->
                    isBuffering = false
                    isPlaying = false
                    statusText = "AUDIO ERROR"
                    errorText = "Playback failed on this format. Try another track."
                    true
                }
                prepareAsync()
            }
            player = mp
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
                if (mp != null && isPlaying) {
                    runCatching {
                        positionMs = mp.currentPosition.toLong()
                        if (mp.duration > 0) durationMs = mp.duration.toLong()
                    }
                }
                delay(300L)
            }
        }
    }

    fun togglePlayPause(ctx: Context) {
        val mp = player
        if (mp == null) {
            if (currentTrack != null && currentIndex in queue.indices) {
                playAtIndex(ctx, currentIndex)
            } else if (searchResults.isNotEmpty()) {
                playFromList(ctx, searchResults.toList(), 0)
            }
            return
        }
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
                statusText = "PAUSED"
            } else {
                mp.start()
                isPlaying = true
                statusText = "PLAYING"
                startTicker()
            }
        }
    }

    fun seekTo(ms: Long) {
        val mp = player ?: return
        val clamped = ms.coerceIn(0L, max(durationMs, 1L))
        runCatching {
            mp.seekTo(clamped.toInt())
            positionMs = clamped
        }
    }

    fun skipBy(deltaMs: Long) {
        seekTo(positionMs + deltaMs)
    }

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

    fun downloadTrack(ctx: Context, track: YtTrack) {
        if (downloadingIds.containsKey(track.id) || isDownloaded(ctx, track.id)) return
        downloadingIds[track.id] = 1
        statusText = "DL ${track.title.take(12).uppercase()}"
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                val streamUrl = resolveAudioStreamUrl(track.id) ?: return@withContext false
                val target = localFile(ctx, track.id)
                val tmp = File(downloadsDir(ctx), "${track.id}.part")
                runCatching {
                    val conn = (URL(streamUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15_000
                        readTimeout = 25_000
                        setRequestProperty("User-Agent", UA_ANDROID_MUSIC)
                    }
                    conn.connect()
                    val total = conn.contentLengthLong.coerceAtLeast(1L)
                    var readTotal = 0L
                    conn.inputStream.use { input ->
                        FileOutputStream(tmp).use { output ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val n = input.read(buf)
                                if (n <= 0) break
                                output.write(buf, 0, n)
                                readTotal += n
                                val pct = ((readTotal * 100L) / total).toInt().coerceIn(1, 99)
                                launch(Dispatchers.Main) {
                                    downloadingIds[track.id] = pct
                                }
                            }
                        }
                    }
                    conn.disconnect()
                    if (tmp.length() > 16_384L) {
                        if (target.exists()) target.delete()
                        tmp.renameTo(target)
                    } else {
                        tmp.delete()
                        false
                    }
                }.getOrElse {
                    tmp.delete()
                    false
                }
            }
            downloadingIds.remove(track.id)
            if (ok) {
                if (downloads.none { it.id == track.id }) downloads.add(0, track)
                sp(ctx).edit().putString(KEY_DOWNLOADS, encodeTrackList(downloads)).apply()
                statusText = "SAVED OFFLINE"
            } else {
                statusText = "DL FAILED"
                errorText = "Offline download failed for ${track.title}."
            }
        }
    }

    fun deleteDownload(ctx: Context, trackId: String) {
        localFile(ctx, trackId).delete()
        downloads.removeAll { it.id == trackId }
        sp(ctx).edit().putString(KEY_DOWNLOADS, encodeTrackList(downloads)).apply()
        statusText = "DL REMOVED"
    }

    suspend fun loadBitmap(url: String): Bitmap? {
        if (url.isBlank()) return null
        artCache.get(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("User-Agent", UA_WEB)
                }
                conn.connect()
                val bmp = conn.inputStream.use { BitmapFactory.decodeStream(it) }
                conn.disconnect()
                if (bmp != null) artCache.put(url, bmp)
                bmp
            }.getOrNull()
        }
    }

    fun releasePlayer() {
        tickerJob?.cancel()
        tickerJob = null
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
        isPlaying = false
    }

    // =========================================================================
    // InnerTube JSON Network Layer (zero extra dependencies)
    // =========================================================================

    private fun postInnerTube(
        endpoint: String,
        body: JSONObject,
        userAgent: String = UA_WEB,
        useAuth: Boolean = true,
    ): JSONObject? = runCatching {
        val conn = (URL("$ORIGIN_YTM/youtubei/v1/$endpoint?prettyPrint=false").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 12_000
            readTimeout = 16_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", userAgent)
            setRequestProperty("Origin", ORIGIN_YTM)
            setRequestProperty("Referer", "$ORIGIN_YTM/")
            setRequestProperty("X-YouTube-Client-Name", "67")
            setRequestProperty("X-YouTube-Client-Version", "1.20250101.01.00")
            if (useAuth && sapisid.isNotBlank() && cookieHeader.isNotBlank()) {
                setRequestProperty("Cookie", cookieHeader)
                setRequestProperty("Authorization", buildSapisidHash(sapisid))
            }
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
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
        // params for Songs filter on YouTube Music
        val payload = JSONObject()
            .put("context", ctxObj)
            .put("query", query)
            .put("params", "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D")

        val json = postInnerTube("search", payload, useAuth = isLoggedIn) ?: return emptyList()
        val parsed = mutableListOf<YtTrack>()
        collectMusicItems(json, parsed)
        if (parsed.isEmpty()) {
            // Retry without strict songs filter
            payload.remove("params")
            val broad = postInnerTube("search", payload, useAuth = isLoggedIn)
            if (broad != null) collectMusicItems(broad, parsed)
        }
        return parsed.distinctBy { it.id }.take(25)
    }

    private fun resolveAudioStreamUrl(videoId: String): String? {
        val clients = listOf(
            Triple("ANDROID_MUSIC", "7.27.52", UA_ANDROID_MUSIC),
            Triple("IOS", "19.45.4", "com.google.ios.youtube/19.45.4 (iPhone16,2; U; CPU iOS 17_7 like Mac OS X)"),
            Triple("WEB_REMIX", "1.20250101.01.00", UA_WEB),
        )
        for ((name, ver, ua) in clients) {
            val payload = JSONObject()
                .put(
                    "context",
                    JSONObject().put(
                        "client",
                        JSONObject()
                            .put("clientName", name)
                            .put("clientVersion", ver)
                            .put("hl", "en")
                            .put("gl", "IN"),
                    ),
                )
                .put("videoId", videoId)
                .put("contentCheckOk", true)
                .put("racyCheckOk", true)
            val json = postInnerTube("player", payload, userAgent = ua, useAuth = (name == "WEB_REMIX" && isLoggedIn))
                ?: continue
            val streaming = json.optJSONObject("streamingData") ?: continue
            val adaptive = streaming.optJSONArray("adaptiveFormats") ?: JSONArray()
            var bestUrl: String? = null
            var bestScore = -1
            for (i in 0 until adaptive.length()) {
                val f = adaptive.optJSONObject(i) ?: continue
                val mime = f.optString("mimeType")
                val url = f.optString("url")
                if (url.isBlank() || !mime.startsWith("audio/")) continue
                val bitrate = f.optInt("bitrate", 0)
                val m4aBonus = if (mime.contains("mp4")) 200_000 else 0
                val score = bitrate + m4aBonus
                if (score > bestScore) {
                    bestScore = score
                    bestUrl = url
                }
            }
            if (!bestUrl.isNullOrBlank()) return bestUrl

            val formats = streaming.optJSONArray("formats") ?: JSONArray()
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val url = f.optString("url")
                if (url.isNotBlank()) return url
            }
        }
        return null
    }

    private fun collectMusicItems(node: Any?, out: MutableList<YtTrack>) {
        when (node) {
            is JSONObject -> {
                val item = node.optJSONObject("musicResponsiveListItemRenderer")
                if (item != null) {
                    parseListItem(item)?.let { out.add(it) }
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k != "musicResponsiveListItemRenderer") {
                        collectMusicItems(node.opt(k), out)
                    }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    collectMusicItems(node.opt(i), out)
                }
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
        var thumbUrl = ""
        if (thumbs != null && thumbs.length() > 0) {
            thumbUrl = thumbs.optJSONObject(thumbs.length() - 1)?.optString("url") ?: ""
        }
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
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text") ?: "")
        }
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

    private fun encodeTrackList(list: List<YtTrack>): String {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("title", t.title)
                    .put("artist", t.artist)
                    .put("album", t.album)
                    .put("durationSec", t.durationSec)
                    .put("thumbnailUrl", t.thumbnailUrl),
            )
        }
        return arr.toString()
    }

    private fun decodeTrackList(raw: String?): List<YtTrack> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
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
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
