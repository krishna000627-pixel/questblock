package com.krishna.questblock.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import com.krishna.questblock.R
import com.krishna.questblock.data.YtMusicEngine
import com.krishna.questblock.data.YtTrack
import com.krishna.questblock.ui.LauncherActivity
import kotlin.math.abs

/**
 * Platform MediaSession + Notification.MediaStyle controller for Walkman.
 * Renders the system media player card on the Android notification shade and lock screen
 * with zero extra Gradle dependencies.
 */
object WalkmanMediaController {
    const val CH_WALKMAN = "walkman_media_playback"
    const val NOTIF_ID = 9301

    const val ACTION_PREV = "com.krishna.questblock.walkman.PREV"
    const val ACTION_PLAY_PAUSE = "com.krishna.questblock.walkman.PLAY_PAUSE"
    const val ACTION_NEXT = "com.krishna.questblock.walkman.NEXT"
    const val ACTION_STOP = "com.krishna.questblock.walkman.STOP"

    private var session: MediaSession? = null
    private var appCtx: Context? = null
    private var channelCreated = false

    private fun ensureSession(ctx: Context): MediaSession {
        val app = ctx.applicationContext
        appCtx = app
        session?.let { return it }
        val ms = MediaSession(app, "QuestBlockWalkman").apply {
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

    private fun ensureChannel(ctx: Context) {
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
        }
        nm.createNotificationChannel(ch)
        channelCreated = true
    }

    fun update(ctx: Context, artBitmap: Bitmap? = null) {
        val app = ctx.applicationContext
        val track = YtMusicEngine.currentTrack
        if (track == null) {
            dismiss(app)
            return
        }
        runCatching {
            ensureChannel(app)
            val ms = ensureSession(app)
            ms.isActive = true

            val resolvedArt = artBitmap ?: decodeFallbackCover(app, track)
            val durMs = YtMusicEngine.durationMs.coerceAtLeast(track.durationSec * 1000L)

            val metaBuilder = MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, track.album.ifBlank { "Walkman" })
                .putLong(MediaMetadata.METADATA_KEY_DURATION, durMs)
            if (resolvedArt != null) {
                metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, resolvedArt)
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

            val notif = Notification.Builder(app, CH_WALKMAN)
                .setSmallIcon(playPauseIcon)
                .setContentTitle(track.title)
                .setContentText(track.artist)
                .setSubText("Walkman")
                .setLargeIcon(resolvedArt)
                .setContentIntent(contentPi)
                .setDeleteIntent(stopPi)
                .setOngoing(YtMusicEngine.isPlaying)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .addAction(Notification.Action.Builder(android.R.drawable.ic_media_previous, "Previous", prevPi).build())
                .addAction(Notification.Action.Builder(playPauseIcon, playPauseLabel, togglePi).build())
                .addAction(Notification.Action.Builder(android.R.drawable.ic_media_next, "Next", nextPi).build())
                .setStyle(style)
                .build()

            val nm = app.getSystemService(NotificationManager::class.java) ?: return
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                androidx.core.content.ContextCompat.checkSelfPermission(
                    app,
                    android.Manifest.permission.POST_NOTIFICATIONS,
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                nm.notify(NOTIF_ID, notif)
            }
        }
    }

    fun dismiss(ctx: Context) {
        val app = ctx.applicationContext
        runCatching {
            session?.isActive = false
            app.getSystemService(NotificationManager::class.java)?.cancel(NOTIF_ID)
        }
    }

    private fun decodeFallbackCover(ctx: Context, track: YtTrack): Bitmap? {
        val styleIdx = YtMusicEngine.coverStyleIndex
        val resolved = if (styleIdx in 1..4) {
            styleIdx
        } else {
            val seed = "${track.title}|${track.artist}"
            var h = 17
            for (c in seed) h = h * 31 + c.code
            (abs(h) % 4) + 1
        }
        val resId = when (resolved) {
            1 -> R.drawable.walkman_cover_cassette
            2 -> R.drawable.walkman_cover_vinyl
            3 -> R.drawable.walkman_cover_rain
            else -> R.drawable.walkman_cover_headphones
        }
        return runCatching { BitmapFactory.decodeResource(ctx.resources, resId) }.getOrNull()
    }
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
