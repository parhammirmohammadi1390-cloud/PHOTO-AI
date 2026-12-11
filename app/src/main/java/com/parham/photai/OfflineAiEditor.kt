package com.parham.photai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.ByteBufferExtractor
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.imagesegmenter.ImageSegmenter
import java.nio.ByteBuffer

/**
 * Runs person/background segmentation locally. No network calls are made.
 * The lightweight selfie model is bundled into the APK by the CI workflow.
 */
object OfflineAiEditor {
    fun removePersonBackground(context: Context, source: Bitmap): Bitmap {
        val options = ImageSegmenter.ImageSegmenterOptions.builder()
            .setBaseOptions(
                BaseOptions.builder()
                    .setModelAssetPath("selfie_segmenter.tflite")
                    .build()
            )
            .setRunningMode(RunningMode.IMAGE)
            .setOutputCategoryMask(true)
            .setOutputConfidenceMasks(false)
            .build()

        val segmenter = ImageSegmenter.createFromOptions(context, options)
        try {
            val safeBitmap = if (source.config == Bitmap.Config.ARGB_8888) {
                source
            } else {
                source.copy(Bitmap.Config.ARGB_8888, false)
            }
            val result = segmenter.segment(BitmapImageBuilder(safeBitmap).build())
            val mask = result.categoryMask().orElseThrow {
                IllegalStateException("مدل هوش مصنوعی ماسک خروجی نداد.")
            }
            val maskBuffer: ByteBuffer = ByteBufferExtractor.extract(mask)
            val maskWidth = mask.width
            val maskHeight = mask.height
            require(maskWidth > 0 && maskHeight > 0) { "ماسک تصویر معتبر نیست." }

            val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            val row = IntArray(source.width)
            val threshold = 1
            for (y in 0 until source.height) {
                val my = (y.toLong() * maskHeight / source.height).toInt().coerceIn(0, maskHeight - 1)
                for (x in 0 until source.width) {
                    val mx = (x.toLong() * maskWidth / source.width).toInt().coerceIn(0, maskWidth - 1)
                    val index = my * maskWidth + mx
                    val raw = maskBuffer.get(index).toInt() and 0xFF
                    // Google's selfie model encodes the foreground as class 1.
                    // A single-label export may encode foreground as class 0.
                    val foreground = if (segmenter.labels.size == 1) raw == 0 else raw >= threshold
                    val pixel = source.getPixel(x, y)
                    row[x] = if (foreground) {
                        Color.argb(255, Color.red(pixel), Color.green(pixel), Color.blue(pixel))
                    } else {
                        Color.TRANSPARENT
                    }
                }
                output.setPixels(row, 0, source.width, 0, y, source.width, 1)
            }
            if (safeBitmap !== source) safeBitmap.recycle()
            return output
        } finally {
            segmenter.close()
        }
    }
}
