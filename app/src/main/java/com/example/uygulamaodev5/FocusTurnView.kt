package com.example.uygulamaodev5

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.roundToInt

/** Draws the original video frame and the small animated figure at its original position. */
class FocusTurnView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val source = Rect()
    private val screen = RectF()
    private val patch = RectF()
    private var anchor = -1
    private var background: Bitmap? = null
    private var poses: Bitmap? = null
    var progress = 1f
        private set

    fun show(anchorIndex: Int, turnProgress: Float) {
        if (anchor != anchorIndex) {
            val id = anchorIndex.toString().padStart(2, '0')
            background?.recycle()
            poses?.recycle()
            background = context.assets.open("focus_turn/anchor_$id.jpg").use(BitmapFactory::decodeStream)
            poses = context.assets.open("focus_turn/turn_$id.png").use(BitmapFactory::decodeStream)
            anchor = anchorIndex
        }
        setTurnProgress(turnProgress)
        visibility = VISIBLE
    }

    fun setTurnProgress(value: Float) {
        progress = value.coerceIn(0f, 1f)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val image = background ?: return
        val sprites = poses ?: return
        screen.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawBitmap(image, null, screen, paint)
        val frame = (progress * (FRAME_COUNT - 1)).roundToInt()
        source.set(frame * PATCH_WIDTH, 0, (frame + 1) * PATCH_WIDTH, PATCH_HEIGHT)
        val sx = width / 720f
        val sy = height / 1280f
        patch.set(330 * sx, 1088 * sy, (330 + PATCH_WIDTH) * sx, (1088 + PATCH_HEIGHT) * sy)
        canvas.drawBitmap(sprites, source, patch, paint)
    }

    fun release() {
        background?.recycle()
        poses?.recycle()
        background = null
        poses = null
        anchor = -1
    }

    companion object {
        private const val FRAME_COUNT = 40
        private const val PATCH_WIDTH = 100
        private const val PATCH_HEIGHT = 102
    }
}
