package com.example.uygulamaodev5

import androidx.core.view.isVisible
import androidx.core.net.toUri
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.VideoView
import kotlin.math.roundToInt

/** Links the walking footage and the matching turn animation to the timer's state. */
class FocusMotionController(
    private val video: VideoView,
    private val turn: FocusTurnView
) {
    private val anchors = intArrayOf(1, 17, 37, 56, 74, 91, 108, 126, 145, 164)
        .map { (it * 1000f / 30f).roundToInt() }
    private val handler = Handler(Looper.getMainLooper())
    private var media: MediaPlayer? = null
    private var animation: ValueAnimator? = null
    private var generation = 0
    private var currentAnchor = 0
    private var currentAnchorPosition = anchors.first()
    private data class StopPoint(val anchor: Int, val distance: Int, val playbackTime: Int)
    private var walking = false
    private var closed = false

    init {
        turn.show(currentAnchor, 1f)
        video.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> matchVideoBounds() }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            video.setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE)
        }
        video.setOnPreparedListener { player ->
            media = player
            player.isLooping = true
            player.setVolume(0f, 0f)
            player.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
            seekAnchor(currentAnchorPosition)
            if (walking && turn.progress == 0f) startFootage(generation)
        }
        val context = video.context
        video.setVideoURI(("android.resource://${context.packageName}/${R.raw.odak_loop}").toUri())
        matchVideoBounds()
    }

    private fun matchVideoBounds() {
        if (video.width <= 0 || video.height <= 0) return
        val bounds = turn.layoutParams as FrameLayout.LayoutParams
        if (bounds.width != video.width || bounds.height != video.height ||
            bounds.leftMargin != video.left || bounds.topMargin != video.top) {
            bounds.width = video.width
            bounds.height = video.height
            bounds.leftMargin = video.left
            bounds.topMargin = video.top
            turn.layoutParams = bounds
        }
        turn.scaleX = video.scaleX
        turn.scaleY = video.scaleY
        turn.translationX = video.translationX
        turn.translationY = video.translationY
    }

    fun setWalking(shouldWalk: Boolean, animate: Boolean = true) {
        if (closed) return
        if (shouldWalk == walking && animate) return
        walking = shouldWalk
        val token = ++generation
        animation?.cancel()
        animation = null
        handler.removeCallbacksAndMessages(null)

        if (shouldWalk) {
            if (turn.isVisible) {
                turnTo(0f, token) { startFootage(token) }
            } else {
                setSpeed(1f)
                video.start()
            }
        } else if (!animate) {
            val next = if (turn.isVisible) {
                StopPoint(currentAnchor, 0, currentAnchorPosition)
            } else nextAnchor(0)
            showStopped(next, token, false)
        } else if (turn.isVisible) {
            turnTo(1f, token) { }
        } else {
            slowToStop(token)
        }
    }

    private fun nextAnchor(minimumDistance: Int): StopPoint {
        val duration = media?.duration?.takeIf { it > 0 } ?: VIDEO_DURATION_MS
        val position = video.currentPosition.coerceIn(0, duration - 1)
        val cyclePosition = position % CYCLE_DURATION_MS
        return anchors.mapIndexed { index, time ->
            val distance = (time - cyclePosition + CYCLE_DURATION_MS) % CYCLE_DURATION_MS
            StopPoint(index, distance, (position + distance) % duration)
        }.filter { it.distance >= minimumDistance }.minByOrNull { it.distance }
            ?: StopPoint(0, anchors[0], anchors[0])
    }

    private fun slowToStop(token: Int) {
        if (media == null || !video.isPlaying) {
            showStopped(StopPoint(currentAnchor, 0, currentAnchorPosition), token, true)
            return
        }
        val stop = nextAnchor(180)
        val distance = stop.distance
        val duration = media?.duration?.takeIf { it > 0 } ?: VIDEO_DURATION_MS
        val from = video.currentPosition
        val slowDuration = (distance * 2.15f).roundToInt().toLong().coerceIn(400L, 1800L)
        var lastUpdate = 0L
        var stopping = false
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            this.duration = slowDuration
            interpolator = LinearInterpolator()
            addUpdateListener {
                if (token != generation) return@addUpdateListener
                val now = SystemClock.uptimeMillis()
                val moved = (video.currentPosition - from + duration) % duration
                if (now - lastUpdate >= 75) {
                    val remaining = (1f - moved.toFloat() / distance).coerceIn(0f, 1f)
                    setSpeed(0.22f + 0.78f * remaining)
                    lastUpdate = now
                }
                if (!stopping && moved >= distance - 15 && moved < distance + 350) {
                    stopping = true
                    end()
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(value: Animator) {
                    if (token == generation) showStopped(stop, token, true)
                }
            })
        }
        animation = animator
        animator.start()
    }

    private fun showStopped(stop: StopPoint, token: Int, animate: Boolean) {
        if (token != generation) return
        currentAnchor = stop.anchor
        currentAnchorPosition = stop.playbackTime
        video.pause()
        seekAnchor(stop.playbackTime)
        turn.show(stop.anchor, if (animate) 0f else 1f)
        if (animate) turnTo(1f, token) { }
    }

    private fun turnTo(target: Float, token: Int, finished: () -> Unit) {
        val start = turn.progress
        if (start == target) {
            finished()
            return
        }
        val animator = ValueAnimator.ofFloat(start, target).apply {
            duration = (1450f * kotlin.math.abs(target - start)).toLong().coerceAtLeast(1L)
            interpolator = LinearInterpolator()
            addUpdateListener { if (token == generation) turn.setTurnProgress(it.animatedValue as Float) }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(value: Animator) {
                    if (token == generation) finished()
                }
            })
        }
        animation = animator
        animator.start()
    }

    private fun seekAnchor(time: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && media != null) {
            runCatching { media?.seekTo(time.toLong(), MediaPlayer.SEEK_CLOSEST) }
        } else {
            video.seekTo(time)
        }
    }

    private fun setSpeed(speed: Float) {
        val player = media ?: return
        runCatching { player.playbackParams = player.playbackParams.setSpeed(speed) }
    }

    private fun startFootage(token: Int) {
        if (token != generation || !walking || media == null) return
        setSpeed(1f)
        video.start()
        handler.postDelayed({
            if (token == generation && walking) turn.visibility = View.INVISIBLE
        }, 16L)
    }

    fun close() {
        closed = true
        generation++
        animation?.cancel()
        handler.removeCallbacksAndMessages(null)
        video.stopPlayback()
        turn.release()
        media = null
    }

    companion object {
        private const val CYCLE_DURATION_MS = 6000
        private const val VIDEO_DURATION_MS = 48000
    }
}
