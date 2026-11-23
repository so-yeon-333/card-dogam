package com.team2.carddogam

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException

object ImageProcessor {
    private const val MAX_DIMENSION = 768
    private const val JPEG_QUALITY = 90

    fun process(context: Context, sourceUri: Uri): Uri {
        val orientation = readOrientation(context, sourceUri)
        val bounds = readBounds(context, sourceUri)
        var workingBitmap = decodeSampledBitmap(context, sourceUri, bounds)

        try {
            val orientedBitmap = applyOrientation(workingBitmap, orientation)
            if (orientedBitmap !== workingBitmap) {
                workingBitmap.recycle()
                workingBitmap = orientedBitmap
            }

            val targetSize = ImageSizeCalculator.calculate(
                workingBitmap.width,
                workingBitmap.height,
                MAX_DIMENSION,
            )
            if (
                targetSize.width != workingBitmap.width ||
                targetSize.height != workingBitmap.height
            ) {
                val resizedBitmap = Bitmap.createScaledBitmap(
                    workingBitmap,
                    targetSize.width,
                    targetSize.height,
                    true,
                )
                workingBitmap.recycle()
                workingBitmap = resizedBitmap
            }

            return saveToCache(context, workingBitmap)
        } finally {
            if (!workingBitmap.isRecycled) {
                workingBitmap.recycle()
            }
        }
    }

    private fun readBounds(context: Context, sourceUri: Uri): ImageSize {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val stream = context.contentResolver.openInputStream(sourceUri)
            ?: throw FileNotFoundException("Unable to open image Uri: $sourceUri")
        stream.use {
            BitmapFactory.decodeStream(stream, null, options)
        }

        if (options.outWidth <= 0 || options.outHeight <= 0) {
            throw IOException("Unable to read image dimensions")
        }
        return ImageSize(options.outWidth, options.outHeight)
    }

    private fun decodeSampledBitmap(
        context: Context,
        sourceUri: Uri,
        bounds: ImageSize,
    ): Bitmap {
        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        } ?: throw IOException("Unable to decode selected image")
    }

    private fun calculateInSampleSize(bounds: ImageSize): Int {
        var sampleSize = 1
        val longestDimension = maxOf(bounds.width, bounds.height)
        while (longestDimension / (sampleSize * 2) >= MAX_DIMENSION) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun readOrientation(context: Context, sourceUri: Uri): Int =
        try {
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (error: IOException) {
            Log.e(TAG, "Unable to read EXIF orientation; using default", error)
            ExifInterface.ORIENTATION_NORMAL
        }

    private fun applyOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun saveBitmapToCache(context: Context, bitmap: Bitmap): Uri {
        return saveToCache(context, bitmap)
    }

    private fun saveToCache(context: Context, bitmap: Bitmap): Uri {
        val outputDirectory = File(context.cacheDir, "processed_cards")
        if (!outputDirectory.exists() && !outputDirectory.mkdirs()) {
            throw IOException("Unable to create processed image cache directory")
        }
        val outputFile = File(outputDirectory, "card_${System.currentTimeMillis()}.jpg")
        try {
            FileOutputStream(outputFile).use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
                    throw IOException("Unable to save processed image")
                }
            }
        } catch (error: Exception) {
            outputFile.delete()
            throw error
        }
        return FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            outputFile,
        )
    }

    private const val TAG = "ImageProcessor"
}
