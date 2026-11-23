package com.team2.carddogam

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.graphics.ColorUtils
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class DragBoxCropView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var bitmap: Bitmap? = null

    // 4 corners in view coordinates: [tl_x, tl_y, tr_x, tr_y, br_x, br_y, bl_x, bl_y]
    private val pts = FloatArray(8)
    private var normalizedPts: FloatArray? = null // [0..1] relative to actual displayed image bounds
    private var hasSelection = false
    private var isCreating = false
    private var activeCornerIndex = -1 // 0: TL, 1: TR, 2: BR, 3: BL, -1: none

    private var startX = 0f
    private var startY = 0f

    private val touchRadius = 60f * resources.displayMetrics.density

    private val boxPaint = Paint()
    private val fillPaint = Paint()
    private val handlePaint = Paint()
    private val handleBorderPaint = Paint()
    private val magnifierPaint = Paint()
    private val magnifierBorderPaint = Paint()
    private val crosshairPaint = Paint()

    init {
        val forestGreen = context.getColor(R.color.forest_green)
        val white = context.getColor(R.color.white)

        boxPaint.color = forestGreen
        boxPaint.style = Paint.Style.STROKE
        boxPaint.strokeWidth = 4f // Original pixel unit
        boxPaint.isAntiAlias = true

        fillPaint.color = ColorUtils.setAlphaComponent(forestGreen, 51)
        fillPaint.style = Paint.Style.FILL
        fillPaint.isAntiAlias = true

        handlePaint.color = forestGreen
        handlePaint.style = Paint.Style.FILL
        handlePaint.isAntiAlias = true

        handleBorderPaint.color = white
        handleBorderPaint.style = Paint.Style.STROKE
        handleBorderPaint.strokeWidth = 3f // Original pixel unit
        handleBorderPaint.isAntiAlias = true

        magnifierPaint.color = white
        magnifierPaint.style = Paint.Style.FILL
        magnifierPaint.isAntiAlias = true

        magnifierBorderPaint.color = forestGreen
        magnifierBorderPaint.style = Paint.Style.STROKE
        magnifierBorderPaint.strokeWidth = 4f // Original pixel unit
        magnifierBorderPaint.isAntiAlias = true

        crosshairPaint.color = android.graphics.Color.RED
        crosshairPaint.style = Paint.Style.STROKE
        crosshairPaint.strokeWidth = 2f // Original pixel unit
        crosshairPaint.isAntiAlias = true
    }

    private val destRect = RectF()

    fun setImageBitmap(bmp: Bitmap?) {
        bitmap = bmp
        hasSelection = false
        isCreating = false
        activeCornerIndex = -1
        if (bitmap != null && width > 0 && height > 0 && normalizedPts != null) {
            updatePtsFromNormalized()
        }
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (bitmap != null && normalizedPts != null) {
            updatePtsFromNormalized()
        }
    }

    private fun updatePtsFromNormalized() {
        val nPts = normalizedPts ?: return
        val bmp = bitmap ?: return
        val viewW = width.toFloat()
        val viewH = height.toFloat()
        val bmpW = bmp.width.toFloat()
        val bmpH = bmp.height.toFloat()
        if (viewW <= 0f || viewH <= 0f || bmpW <= 0f || bmpH <= 0f) return

        val scale = min(viewW / bmpW, viewH / bmpH)
        val renderedW = bmpW * scale
        val renderedH = bmpH * scale
        val offsetX = (viewW - renderedW) / 2f
        val offsetY = (viewH - renderedH) / 2f

        for (i in 0 until 4) {
            pts[i * 2] = offsetX + nPts[i * 2] * renderedW
            pts[i * 2 + 1] = offsetY + nPts[i * 2 + 1] * renderedH
        }
        hasSelection = true
    }

    private fun updateNormalizedFromPts() {
        val bmp = bitmap ?: return
        val viewW = width.toFloat()
        val viewH = height.toFloat()
        val bmpW = bmp.width.toFloat()
        val bmpH = bmp.height.toFloat()
        if (viewW <= 0f || viewH <= 0f || bmpW <= 0f || bmpH <= 0f) return

        val scale = min(viewW / bmpW, viewH / bmpH)
        val renderedW = bmpW * scale
        val renderedH = bmpH * scale
        val offsetX = (viewW - renderedW) / 2f
        val offsetY = (viewH - renderedH) / 2f

        val nPts = FloatArray(8)
        for (i in 0 until 4) {
            nPts[i * 2] = (pts[i * 2] - offsetX) / renderedW
            nPts[i * 2 + 1] = (pts[i * 2 + 1] - offsetY) / renderedH
        }
        normalizedPts = nPts
    }

    fun initDefaultSelection() {
        val bmp = bitmap ?: return
        val viewW = width.toFloat()
        val viewH = height.toFloat()
        val bmpW = bmp.width.toFloat()
        val bmpH = bmp.height.toFloat()
        if (viewW <= 0f || viewH <= 0f || bmpW <= 0f || bmpH <= 0f) return

        val scale = min(viewW / bmpW, viewH / bmpH)
        val renderedW = bmpW * scale
        val renderedH = bmpH * scale
        val offsetX = (viewW - renderedW) / 2f
        val offsetY = (viewH - renderedH) / 2f

        val left = offsetX + renderedW * 0.1f
        val top = offsetY + renderedH * 0.1f
        val right = offsetX + renderedW * 0.9f
        val bottom = offsetY + renderedH * 0.9f

        setInitialRect(left, top, right, bottom)
        hasSelection = true
        updateNormalizedFromPts()
        invalidate()
    }

    fun getNormalizedPoints(): FloatArray? {
        updateNormalizedFromPts()
        return normalizedPts?.clone()
    }

    fun setNormalizedPoints(newNormalizedPts: FloatArray?) {
        normalizedPts = newNormalizedPts?.clone()
        if (bitmap != null && width > 0 && height > 0 && normalizedPts != null) {
            updatePtsFromNormalized()
        }
    }

    fun getCroppedBitmap(): Bitmap? {
        val bmp = bitmap ?: return null
        if (!hasSelection) return null

        val viewW = width.toFloat()
        val viewH = height.toFloat()
        val bmpW = bmp.width.toFloat()
        val bmpH = bmp.height.toFloat()

        if (viewW <= 0f || viewH <= 0f || bmpW <= 0f || bmpH <= 0f) return null

        val scale = min(viewW / bmpW, viewH / bmpH)
        val renderedW = bmpW * scale
        val renderedH = bmpH * scale
        val offsetX = (viewW - renderedW) / 2f
        val offsetY = (viewH - renderedH) / 2f

        // Convert view coords (pts) to bitmap coords (src)
        val src = FloatArray(8)
        for (i in 0 until 4) {
            val vx = pts[i * 2]
            val vy = pts[i * 2 + 1]
            src[i * 2] = max(0f, min(bmpW, (vx - offsetX) / scale))
            src[i * 2 + 1] = max(0f, min(bmpH, (vy - offsetY) / scale))
        }

        // Compute output width and height
        val topWidth = hypot((src[2] - src[0]).toDouble(), (src[3] - src[1]).toDouble()).toFloat()
        val widthBtm = hypot((src[4] - src[6]).toDouble(), (src[5] - src[7]).toDouble()).toFloat()
        val outW = max(topWidth, widthBtm).toInt()

        val leftHeight = hypot((src[6] - src[0]).toDouble(), (src[7] - src[1]).toDouble()).toFloat()
        val rightHeight = hypot((src[4] - src[2]).toDouble(), (src[5] - src[3]).toDouble()).toFloat()
        val outH = max(leftHeight, rightHeight).toInt()

        if (outW < 10 || outH < 10) return null

        val dst = floatArrayOf(
            0f, 0f,
            outW.toFloat(), 0f,
            outW.toFloat(), outH.toFloat(),
            0f, outH.toFloat()
        )

        val polyMatrix = Matrix()
        if (!polyMatrix.setPolyToPoly(src, 0, dst, 0, 4)) {
            return null
        }

        return try {
            val outputBmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outputBmp)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            canvas.drawBitmap(bmp, polyMatrix, paint)
            outputBmp
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            android.util.Log.e(TAG, "Failed to create cropped bitmap", e)
            null
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (bitmap == null) return false

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                performClick()
                val x = event.x
                val y = event.y

                if (hasSelection) {
                    var closestCorner = -1
                    var minDist = touchRadius
                    for (i in 0 until 4) {
                        val cx = pts[i * 2]
                        val cy = pts[i * 2 + 1]
                        val dist = hypot((x - cx).toDouble(), (y - cy).toDouble()).toFloat()
                        if (dist < minDist) {
                            minDist = dist
                            closestCorner = i
                        }
                    }
                    if (closestCorner != -1) {
                        activeCornerIndex = closestCorner
                        invalidate()
                        return true
                    } else {
                        // Touched outside corner handles when selection exists -> keep selection
                        return false
                    }
                } else {
                    startX = x
                    startY = y
                    isCreating = true
                    hasSelection = false
                    setInitialRect(x, y, x, y)
                    invalidate()
                    return true
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (activeCornerIndex != -1) {
                    pts[activeCornerIndex * 2] = event.x
                    pts[activeCornerIndex * 2 + 1] = event.y
                    clampPointsToImageBounds()
                    updateNormalizedFromPts()
                    invalidate()
                    return true
                } else if (isCreating) {
                    setInitialRect(startX, startY, event.x, event.y)
                    invalidate()
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (activeCornerIndex != -1) {
                    activeCornerIndex = -1
                    updateNormalizedFromPts()
                    invalidate()
                    return true
                } else if (isCreating) {
                    isCreating = false
                    val w = kotlin.math.abs(pts[2] - pts[0])
                    val h = kotlin.math.abs(pts[5] - pts[1])
                    hasSelection = (w > 20f && h > 20f)
                    if (hasSelection) {
                        updateNormalizedFromPts()
                    }
                    invalidate()
                    return true
                }
            }
        }
        return super.onTouchEvent(event)
    }

    private fun setInitialRect(x1: Float, y1: Float, x2: Float, y2: Float) {
        val left = min(x1, x2)
        val top = min(y1, y2)
        val right = max(x1, x2)
        val bottom = max(y1, y2)

        // TL
        pts[0] = left
        pts[1] = top
        // TR
        pts[2] = right
        pts[3] = top
        // BR
        pts[4] = right
        pts[5] = bottom
        // BL
        pts[6] = left
        pts[7] = bottom
    }

    private fun clampPointsToImageBounds() {
        val bmp = bitmap ?: return
        val viewW = width.toFloat()
        val viewH = height.toFloat()
        val bmpW = bmp.width.toFloat()
        val bmpH = bmp.height.toFloat()

        val scale = min(viewW / bmpW, viewH / bmpH)
        val renderedW = bmpW * scale
        val renderedH = bmpH * scale
        val offsetX = (viewW - renderedW) / 2f
        val offsetY = (viewH - renderedH) / 2f

        val minX = offsetX
        val minY = offsetY
        val maxX = offsetX + renderedW
        val maxY = offsetY + renderedH

        for (i in 0 until 4) {
            pts[i * 2] = max(minX, min(maxX, pts[i * 2]))
            pts[i * 2 + 1] = max(minY, min(maxY, pts[i * 2 + 1]))
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bmp = bitmap ?: return

        val viewW = width.toFloat()
        val viewH = height.toFloat()
        val bmpW = bmp.width.toFloat()
        val bmpH = bmp.height.toFloat()

        if (viewW <= 0f || viewH <= 0f) return

        val scale = min(viewW / bmpW, viewH / bmpH)
        val renderedW = bmpW * scale
        val renderedH = bmpH * scale
        val offsetX = (viewW - renderedW) / 2f
        val offsetY = (viewH - renderedH) / 2f

        destRect.set(offsetX, offsetY, offsetX + renderedW, offsetY + renderedH)
        canvas.drawBitmap(bmp, null, destRect, null)

        if (hasSelection || isCreating || activeCornerIndex != -1) {
            val path = Path().apply {
                moveTo(pts[0], pts[1])
                lineTo(pts[2], pts[3])
                lineTo(pts[4], pts[5])
                lineTo(pts[6], pts[7])
                close()
            }

            canvas.drawPath(path, fillPaint)
            canvas.drawPath(path, boxPaint)

            // Draw 4 corner handles
            for (i in 0 until 4) {
                val hx = pts[i * 2]
                val hy = pts[i * 2 + 1]
                canvas.drawCircle(hx, hy, 16f, handlePaint)
                canvas.drawCircle(hx, hy, 16f, handleBorderPaint)
            }

            // Draw magnifier at upper-right if dragging a corner
            if (activeCornerIndex != -1) {
                drawMagnifier(canvas, bmp, scale, offsetX, offsetY)
            }
        }
    }

    private fun drawMagnifier(canvas: Canvas, bmp: Bitmap, scale: Float, offsetX: Float, offsetY: Float) {
        val cx = pts[activeCornerIndex * 2]
        val cy = pts[activeCornerIndex * 2 + 1]

        val magRadius = 100f
        val magCenterX = width - 130f
        val magCenterY = 130f
        val zoom = 2.5f

        canvas.save()
        canvas.drawCircle(magCenterX, magCenterY, magRadius, magnifierPaint)
        canvas.drawCircle(magCenterX, magCenterY, magRadius, magnifierBorderPaint)

        canvas.clipPath(Path().apply {
            addCircle(magCenterX, magCenterY, magRadius, Path.Direction.CW)
        })

        canvas.translate(magCenterX, magCenterY)
        canvas.scale(zoom, zoom)
        canvas.translate(-cx, -cy)

        destRect.set(offsetX, offsetY, offsetX + bmp.width * scale, offsetY + bmp.height * scale)
        canvas.drawBitmap(bmp, null, destRect, null)

        canvas.restore()

        canvas.drawLine(magCenterX - 15f, magCenterY, magCenterX + 15f, magCenterY, crosshairPaint)
        canvas.drawLine(magCenterX, magCenterY - 15f, magCenterX, magCenterY + 15f, crosshairPaint)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    companion object {
        private const val TAG = "DragBoxCropView"
    }
}
