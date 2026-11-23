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
    private var hasSelection = false
    private var isCreating = false
    private var activeCornerIndex = -1 // 0: TL, 1: TR, 2: BR, 3: BL, -1: none

    private var startX = 0f
    private var startY = 0f

    private val touchRadius = 60f * resources.displayMetrics.density

    private val boxPaint = Paint().apply {
        color = 0xFF245C48.toInt() // Forest Green
        style = Paint.Style.STROKE
        strokeWidth = 4f
        isAntiAlias = true
    }

    private val fillPaint = Paint().apply {
        color = 0x33245C48.toInt()
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val handlePaint = Paint().apply {
        color = 0xFF245C48.toInt()
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val handleBorderPaint = Paint().apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f
        isAntiAlias = true
    }

    private val magnifierPaint = Paint().apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val magnifierBorderPaint = Paint().apply {
        color = 0xFF245C48.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 4f
        isAntiAlias = true
    }

    private val crosshairPaint = Paint().apply {
        color = 0xFFFF0000.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 2f
        isAntiAlias = true
    }

    private val destRect = RectF()

    fun setImageBitmap(bmp: Bitmap?) {
        bitmap = bmp
        hasSelection = false
        isCreating = false
        activeCornerIndex = -1
        invalidate()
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
        invalidate()
    }

    fun getPoints(): FloatArray = pts.clone()

    fun setPoints(newPts: FloatArray) {
        if (newPts.size == 8) {
            newPts.copyInto(pts)
            hasSelection = true
            invalidate()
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
                        // Touched outside corner handles when selection exists -> keep selection (Adjustment 1)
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
                    invalidate()
                    return true
                } else if (isCreating) {
                    isCreating = false
                    val w = kotlin.math.abs(pts[2] - pts[0])
                    val h = kotlin.math.abs(pts[5] - pts[1])
                    hasSelection = (w > 20f && h > 20f)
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
}
