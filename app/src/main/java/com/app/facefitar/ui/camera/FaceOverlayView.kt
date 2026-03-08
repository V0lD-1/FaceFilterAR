package com.app.facefitar.ui.camera

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceLandmark
import kotlin.math.pow
import kotlin.math.sqrt

class FaceOverlayView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var faces: List<Face> = emptyList()
    private var currentFilterId: String = "original"
    private var imageRotation: Int = 0
    private var imageWidth: Int = 0
    private var imageHeight: Int = 0
    private var isFrontCamera: Boolean = true

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val reusableRect = RectF()
    private val bitmapCache = mutableMapOf<String, Bitmap>()

    init {
        // Ensure the overlay doesn't intercept touches so buttons underneath/above work
        isClickable = false
        isFocusable = false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        // Explicitly return false to pass touches to layers below if needed, 
        // though Z-order in Compose should handle it if this is below the UI.
        return false
    }

    private fun getBitmap(filterId: String): Bitmap? {
        if (bitmapCache.containsKey(filterId)) return bitmapCache[filterId]
        val resId = resources.getIdentifier(filterId, "drawable", context.packageName)
        if (resId != 0) {
            val bitmap = BitmapFactory.decodeResource(resources, resId)
            bitmapCache[filterId] = bitmap
            return bitmap
        }
        return null
    }

    fun updateFaces(newFaces: List<Face>, width: Int, height: Int, filterId: String, rotation: Int, isFront: Boolean) {
        faces = newFaces
        imageWidth = width
        imageHeight = height
        currentFilterId = filterId
        imageRotation = rotation
        isFrontCamera = isFront
        invalidate()
    }

    fun setFilter(filterId: String) {
        currentFilterId = filterId
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawFilters(canvas, width.toFloat(), height.toFloat())
    }

    fun drawFilters(canvas: Canvas, viewWidth: Float, viewHeight: Float, isCapture: Boolean = false) {
        if (imageWidth == 0 || imageHeight == 0) return

        val isPortrait = imageRotation == 90 || imageRotation == 270
        val scaleX = if (isPortrait) viewWidth / imageHeight else viewWidth / imageWidth
        val scaleY = if (isPortrait) viewHeight / imageWidth else viewHeight / imageHeight

        for (face in faces) {
            if (currentFilterId == "original") {
                drawDebugInfo(canvas, face, scaleX, scaleY, viewWidth)
            } else {
                drawBitmapFilter(canvas, face, scaleX, scaleY, viewWidth, currentFilterId)
            }
        }
    }

    private fun translateX(x: Float, scaleX: Float, viewWidth: Float): Float {
        return if (isFrontCamera) {
            viewWidth - (x * scaleX)
        } else {
            x * scaleX
        }
    }

    private fun drawDebugInfo(canvas: Canvas, face: Face, scaleX: Float, scaleY: Float, viewWidth: Float) {
        paint.reset()
        paint.isAntiAlias = true
        paint.color = Color.GREEN
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 5f
        val box = face.boundingBox
        
        val left = translateX(box.left.toFloat(), scaleX, viewWidth)
        val right = translateX(box.right.toFloat(), scaleX, viewWidth)
        
        canvas.drawRect(
            minOf(left, right),
            box.top * scaleY,
            maxOf(left, right),
            box.bottom * scaleY,
            paint
        )
    }

    private fun drawBitmapFilter(canvas: Canvas, face: Face, scaleX: Float, scaleY: Float, viewWidth: Float, filterId: String) {
        val bitmap = getBitmap(filterId) ?: return
        val box = face.boundingBox
        
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)
        val noseBase = face.getLandmark(FaceLandmark.NOSE_BASE)

        var anchorX = translateX(box.centerX().toFloat(), scaleX, viewWidth)
        var anchorY = box.centerY() * scaleY
        var filterWidth = box.width() * scaleX
        
        if (leftEye != null && rightEye != null) {
            val lx = translateX(leftEye.position.x, scaleX, viewWidth)
            val rx = translateX(rightEye.position.x, scaleX, viewWidth)
            val ly = leftEye.position.y * scaleY
            val ry = rightEye.position.y * scaleY
            
            val eyeMidX = (lx + rx) / 2
            val eyeMidY = (ly + ry) / 2
            val eyeDist = sqrt((lx - rx).pow(2) + (ly - ry).pow(2))
            
            when (filterId) {
                "filter_rose_crown" -> {
                    anchorX = eyeMidX
                    anchorY = eyeMidY - eyeDist * 2f
                    filterWidth = eyeDist * 4.4f
                }
                "filter_cat_ears" -> {
                    anchorX = eyeMidX
                    anchorY = eyeMidY - eyeDist * 2.5f
                    filterWidth = eyeDist * 4.5f
                }
                "filter_dog_ears" -> {
                    anchorX = eyeMidX
                    val tempWidth = eyeDist * 7.6f
                    val tempHeight = (tempWidth * bitmap.height) / bitmap.width
                    anchorY = if (noseBase != null) (noseBase.position.y * scaleY) - (tempHeight * 0.09f) else eyeMidY - (eyeDist * 7f)
                    filterWidth = tempWidth
                }
                "filter_glass_shades", "filter_sigma_shades" -> {
                    anchorX = eyeMidX
                    anchorY = eyeMidY
                    filterWidth = eyeDist * 3.65f
                }
                "filter_teeth_mask" -> {
                    anchorX = eyeMidX
                    anchorY = if (noseBase != null) (noseBase.position.y * scaleY) + (eyeDist * 0.88f) else eyeMidY + eyeDist * 2.4f
                    filterWidth = eyeDist * 4.6f
                }
                "filter_clown_mask" -> {
                    anchorX = eyeMidX
                    anchorY = eyeMidY + eyeDist * 1f
                    filterWidth = eyeDist * 4.6f
                }
            }
        }

        val filterHeight = (filterWidth * bitmap.height) / bitmap.width

        canvas.save()
        canvas.translate(anchorX, anchorY)
        // Fixed rotation: For front camera (mirrored), use headEulerAngleZ as is.
        // For back camera, invert it to convert ML Kit's CCW-positive to Canvas CW-positive.
        val rotation = if (isFrontCamera) face.headEulerAngleZ else -face.headEulerAngleZ
        canvas.rotate(rotation)
        
        reusableRect.set(-filterWidth / 2, -filterHeight / 2, filterWidth / 2, filterHeight / 2)
        canvas.drawBitmap(bitmap, null, reusableRect, paint)
        
        canvas.restore()
    }
}
