package com.krishna.questblock.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.krishna.questblock.R
import com.krishna.questblock.data.YtMusicEngine
import com.krishna.questblock.data.YtTrack
import com.krishna.questblock.ui.LauncherActivity
import kotlin.math.abs

/**
 * Platform MediaSession + Foreground Service (mediaPlayback) + Notification.MediaStyle controller.
 * Keeps Walkman registered as an active Android MediaSession so SystemUI displays the
 * notification shade and lock screen media controller with zero extra Gradle dependencies.
 */
object WalkmanMediaController {
    const val CH_WALKMAN = "walkman_media_playback"
    const val NOTIF_ID = 9301

    const val ACTION_SYNC = "com.krishna.questblock.walkman.SYNC"
    const val ACTION_PREV = "com.krishna.questblock.walkman.PREV"
    const val ACTION_PLAY_PAUSE = "com.krishna.questblock.walkman.PLAY_PAUSE"
    const val ACTION_NEXT = "com.krishna.questblock.walkman.NEXT"
    const val ACTION_STOP = "com.krishna.questblock.walkman.STOP"

    private var session: MediaSession? = null
    private var lastArtTrackId: String? = null
    private var lastArtBitmap: Bitmap? = null
    private var defaultEmblemBitmap: Bitmap? = null
    private var channelCreated = false

    @Suppress("DEPRECATION")
    fun ensureSession(ctx: Context): MediaSession {
        val app = ctx.applicationContext
        session?.let { return it }
        val ms = MediaSession(app, "QuestBlockWalkman").apply {
            setFlags(
                MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or
                    MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS,
            )
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    YtMusicEngine.resumeOrPlay(app)
                }

                override fun onPause() {
                    YtMusicEngine.pause(app)
                }

                override fun onSkipToNext() {
                    YtMusicEngine.next(app)
                }

                override fun onSkipToPrevious() {
                    YtMusicEngine.prev(app)
                }

                override fun onSeekTo(pos: Long) {
                    YtMusicEngine.seekTo(pos, app)
                }

                override fun onStop() {
                    YtMusicEngine.stopPlayback(app)
                }
            })
            isActive = true
        }
        session = ms
        return ms
    }

    fun ensureChannel(ctx: Context) {
        if (channelCreated) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val ch = NotificationChannel(
            CH_WALKMAN,
            "Walkman Music Controller",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Playback controls for Walkman YT Music"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(ch)
        channelCreated = true
    }

    fun buildNotification(ctx: Context, artBitmap: Bitmap? = lastArtBitmap): Notification? {
        val app = ctx.applicationContext
        val track = YtMusicEngine.currentTrack ?: return null
        ensureChannel(app)
        val ms = ensureSession(app)
        ms.isActive = true

        if (lastArtTrackId != track.id) {
            lastArtTrackId = track.id
            lastArtTrackId = null
        lastArtBitmap = null
        }
        val effectiveArt = artBitmap ?: lastArtBitmap
        val resolvedArt = effectiveArt ?: decodeFallbackCover(app, track)
        val durMs = YtMusicEngine.durationMs.coerceAtLeast(track.durationSec * 1000L)

        val metaBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, track.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist)
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, track.artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, track.album.ifBlank { "Walkman" })
            .putLong(MediaMetadata.METADATA_KEY_DURATION, durMs)
        if (resolvedArt != null) {
            metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, resolvedArt)
            metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, resolvedArt)
        }
        ms.setMetadata(metaBuilder.build())

        val stateCode = when {
            YtMusicEngine.isBuffering -> PlaybackState.STATE_BUFFERING
            YtMusicEngine.isPlaying -> PlaybackState.STATE_PLAYING
            else -> PlaybackState.STATE_PAUSED
        }
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_STOP

        val playbackState = PlaybackState.Builder()
            .setActions(actions)
            .setState(
                stateCode,
                YtMusicEngine.positionMs.coerceAtLeast(0L),
                if (YtMusicEngine.isPlaying) YtMusicEngine.playbackSpeed else 0f,
                SystemClock.elapsedRealtime(),
            )
            .build()
        ms.setPlaybackState(playbackState)

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openIntent = Intent(app, LauncherActivity::class.java).apply {
            putExtra("open_walkman", true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val contentPi = PendingIntent.getActivity(app, 9300, openIntent, flags)

        val prevPi = PendingIntent.getBroadcast(
            app, 9301, Intent(app, WalkmanMediaReceiver::class.java).setAction(ACTION_PREV), flags,
        )
        val togglePi = PendingIntent.getBroadcast(
            app, 9302, Intent(app, WalkmanMediaReceiver::class.java).setAction(ACTION_PLAY_PAUSE), flags,
        )
        val nextPi = PendingIntent.getBroadcast(
            app, 9303, Intent(app, WalkmanMediaReceiver::class.java).setAction(ACTION_NEXT), flags,
        )
        val stopPi = PendingIntent.getBroadcast(
            app, 9304, Intent(app, WalkmanMediaReceiver::class.java).setAction(ACTION_STOP), flags,
        )

        val playPauseIcon = if (YtMusicEngine.isPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val playPauseLabel = if (YtMusicEngine.isPlaying) "Pause" else "Play"

        val style = Notification.MediaStyle()
            .setMediaSession(ms.sessionToken)
            .setShowActionsInCompactView(0, 1, 2)

        return Notification.Builder(app, CH_WALKMAN)
            .setSmallIcon(playPauseIcon)
            .setContentTitle(track.title)
            .setContentText(track.artist)
            .setSubText("Walkman")
            .setLargeIcon(resolvedArt)
            .setContentIntent(contentPi)
            .setDeleteIntent(stopPi)
            .setOngoing(YtMusicEngine.isPlaying || YtMusicEngine.isBuffering)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_previous, "Previous", prevPi).build())
            .addAction(Notification.Action.Builder(playPauseIcon, playPauseLabel, togglePi).build())
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_next, "Next", nextPi).build())
            .setStyle(style)
            .build()
    }

    fun update(ctx: Context, artBitmap: Bitmap? = null) {
        val app = ctx.applicationContext
        val track = YtMusicEngine.currentTrack
        if (track == null) {
            dismiss(app)
            return
        }
        if (lastArtTrackId != track.id) {
            lastArtTrackId = track.id
            lastArtBitmap = null
        }
        if (artBitmap != null) {
            lastArtBitmap = artBitmap
        }
        runCatching {
            val notif = buildNotification(app, lastArtBitmap) ?: return
            // Always update the notification in-place so pausing never hides the controller
            app.getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, notif)
            if (YtMusicEngine.isPlaying || YtMusicEngine.isBuffering) {
                val svcIntent = Intent(app, WalkmanPlaybackService::class.java).setAction(ACTION_SYNC)
                runCatching { ContextCompat.startForegroundService(app, svcIntent) }
            }
        }
    }

    fun dismiss(ctx: Context) {
        val app = ctx.applicationContext
        lastArtBitmap = null
        runCatching {
            session?.setPlaybackState(
                PlaybackState.Builder()
                    .setState(PlaybackState.STATE_STOPPED, 0L, 0f, SystemClock.elapsedRealtime())
                    .build(),
            )
            session?.isActive = false
            app.stopService(Intent(app, WalkmanPlaybackService::class.java))
            app.getSystemService(NotificationManager::class.java)?.cancel(NOTIF_ID)
        }
    }

    private fun decodeFallbackCover(ctx: Context, track: YtTrack): Bitmap? {
        // 1. Try embedded album art for local/offline audio files
        if (track.localUri.isNotBlank()) {
            val embedded = runCatching {
                val mmr = MediaMetadataRetriever()
                try {
                    if (track.localUri.startsWith("content://")) {
                        mmr.setDataSource(ctx, Uri.parse(track.localUri))
                    } else {
                        mmr.setDataSource(track.localUri)
                    }
                    val bytes = mmr.embeddedPicture
                    if (bytes != null && bytes.isNotEmpty()) {
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } else null
                } finally {
                    runCatching { mmr.release() }
                }
            }.getOrNull()
            if (embedded != null) return embedded
        }

        // 2. Universal AI Novel / Audiobook banner for novel/audiobook tracks or NOVEL style
        if (YtMusicEngine.coverStyleIndex == 1 || YtMusicEngine.isNovelOrAudiobook(track)) {
            val novelBmp = runCatching { BitmapFactory.decodeResource(ctx.resources, R.drawable.walkman_cover_novel) }.getOrNull()
            if (novelBmp != null) return novelBmp
        }

        // 3. Crisp dark-charcoal concentric music-note emblem banner (matches Expressive OLED player)
        return getOrCreateMonochromeBanner()
    }

    private fun getOrCreateMonochromeBanner(): Bitmap {
        defaultEmblemBitmap?.let { if (!it.isRecycled) return it }
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        // Neutral dark charcoal background
        canvas.drawColor(Color.rgb(56, 56, 60))

        val cx = size / 2f
        val cy = size / 2f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
        }
        ringPaint.strokeWidth = size * 0.052f
        canvas.drawCircle(cx, cy, size * 0.36f, ringPaint)

        ringPaint.strokeWidth = size * 0.048f
        canvas.drawCircle(cx, cy, size * 0.24f, ringPaint)

        // Centered white eighth-note glyph inside the inner ring
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        // Note head
        canvas.drawCircle(cx - size * 0.025f, cy + size * 0.065f, size * 0.052f, notePaint)
        // Note stem
        canvas.drawRect(
            cx + size * 0.004f,
            cy - size * 0.105f,
            cx + size * 0.036f,
            cy + size * 0.065f,
            notePaint,
        )
        // Note flag
        canvas.drawRect(
            cx + size * 0.004f,
            cy - size * 0.105f,
            cx + size * 0.088f,
            cy - size * 0.066f,
            notePaint,
        )
        defaultEmblemBitmap = bmp
        return bmp
    }
}

class WalkmanPlaybackService : Service() {
    private var noisyRegistered = false
    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                YtMusicEngine.pause(context.applicationContext)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        WalkmanMediaController.ensureChannel(this)
        WalkmanMediaController.ensureSession(this)
        runCatching {
            ContextCompat.registerReceiver(
                this,
                noisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            noisyRegistered = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            WalkmanMediaController.ACTION_PREV -> YtMusicEngine.prev(applicationContext)
            WalkmanMediaController.ACTION_PLAY_PAUSE -> YtMusicEngine.togglePlayPause(applicationContext)
            WalkmanMediaController.ACTION_NEXT -> YtMusicEngine.next(applicationContext)
            WalkmanMediaController.ACTION_STOP -> {
                YtMusicEngine.stopPlayback(applicationContext)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val notif = WalkmanMediaController.buildNotification(applicationContext)
        if (notif == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    WalkmanMediaController.NOTIF_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                )
            } else {
                startForeground(WalkmanMediaController.NOTIF_ID, notif)
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        if (noisyRegistered) {
            runCatching { unregisterReceiver(noisyReceiver) }
            noisyRegistered = false
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

class WalkmanMediaReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        when (intent?.action) {
            WalkmanMediaController.ACTION_PREV -> YtMusicEngine.prev(app)
            WalkmanMediaController.ACTION_PLAY_PAUSE -> YtMusicEngine.togglePlayPause(app)
            WalkmanMediaController.ACTION_NEXT -> YtMusicEngine.next(app)
            WalkmanMediaController.ACTION_STOP -> YtMusicEngine.stopPlayback(app)
        }
    }
}
