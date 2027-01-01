package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.R
import com.example.model.CaptionItem
import com.example.model.GradientPresets
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ExportResult(
    val galleryUri: Uri?,
    val shareUri: Uri,
    val fileName: String,
)

object CaptionImageExporter {
    private const val SIZE = 1080
    private const val PADDING = 96f

    suspend fun exportCaptionPng(
        context: Context,
        caption: CaptionItem,
    ): Result<ExportResult> = withContext(Dispatchers.IO) {
        try {
            val bitmap = renderCaptionBitmap(context, caption)
            val fileName = "bangla-caption-${System.currentTimeMillis()}.png"

            // Always save a shareable copy in cache for quick Share intent
            val cacheDir = File(context.cacheDir, "captions").apply { mkdirs() }
            val cacheFile = File(cacheDir, fileName)
            FileOutputStream(cacheFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile,
            )

            // Save to device Gallery (zero storage permission on Android 10+)
            val galleryUri = saveBitmapToGallery(context, bitmap, fileName)
            bitmap.recycle()

            Result.success(
                ExportResult(
                    galleryUri = galleryUri,
                    shareUri = shareUri,
                    fileName = fileName,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun renderCaptionBitmap(
        context: Context,
        caption: CaptionItem,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val preset = GradientPresets.byId(caption.gradientId)

        val bgBitmap = if (caption.imageUrl.startsWith("https://")) {
            fetchBackgroundBitmap(context, caption.imageUrl)
        } else {
            null
        }

        if (bgBitmap != null) {
            drawCenterCroppedBitmap(canvas, bgBitmap)
            bgBitmap.recycle()
            // Readable dark gradient scrim overlay
            val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, SIZE.toFloat(),
                    intArrayOf(
                        Color.argb(135, 10, 10, 18),
                        Color.argb(165, 10, 10, 18),
                        Color.argb(190, 10, 10, 18),
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), scrimPaint)
        } else {
            // Draw rich diagonal 3-stop gradient background
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, SIZE.toFloat(), SIZE.toFloat(),
                    intArrayOf(
                        preset.startColor.toInt(),
                        preset.midColor.toInt(),
                        preset.endColor.toInt(),
                    ),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), bgPaint)

            // Subtle ambient radial glow orbs for visual depth
            val topGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    SIZE * 0.85f, SIZE * 0.16f, SIZE * 0.45f,
                    preset.accentGlowColor.toInt(),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(SIZE * 0.85f, SIZE * 0.16f, SIZE * 0.45f, topGlow)

            val bottomGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    SIZE * 0.14f, SIZE * 0.86f, SIZE * 0.42f,
                    Color.argb(45, 255, 255, 255),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(SIZE * 0.14f, SIZE * 0.86f, SIZE * 0.42f, bottomGlow)
        }

        // Subtle inner editorial frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(45, 255, 255, 255)
        }
        canvas.drawRoundRect(
            RectF(42f, 42f, SIZE - 42f, SIZE - 42f),
            44f, 44f,
            framePaint,
        )

        val baseTypeface = ResourcesCompat.getFont(context, R.font.hind_siliguri)
            ?: Typeface.DEFAULT
        val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)

        // Category pill at top center
        val badgeText = "${caption.categoryEmoji}  ${caption.categoryName}"
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 30f
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
        }
        val badgeTextWidth = badgeTextPaint.measureText(badgeText)
        val badgeRect = RectF(
            SIZE / 2f - badgeTextWidth / 2f - 40f,
            96f,
            SIZE / 2f + badgeTextWidth / 2f + 40f,
            162f,
        )
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(55, 255, 255, 255)
        }
        canvas.drawRoundRect(badgeRect, 36f, 36f, badgeBgPaint)
        canvas.drawText(
            badgeText,
            SIZE / 2f,
            badgeRect.centerY() - (badgeTextPaint.descent() + badgeTextPaint.ascent()) / 2f,
            badgeTextPaint,
        )

        // Decorative giant quote mark
        val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.SERIF
            textSize = 180f
            color = Color.argb(85, 255, 255, 255)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("“", SIZE / 2f, 315f, quotePaint)

        // Adaptive Bengali font size so short and long captions both fit cleanly
        val textLength = caption.text.length
        val fontSize = when {
            textLength <= 55 -> 68f
            textLength <= 110 -> 58f
            textLength <= 190 -> 48f
            textLength <= 300 -> 40f
            else -> 34f
        }
        val maxWidth = (SIZE - PADDING * 2).toInt()
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = fontSize
            color = preset.textColor.toInt()
            setShadowLayer(12f, 0f, 3f, Color.argb(95, 0, 0, 0))
        }

        val layout = StaticLayout.Builder.obtain(
            caption.text, 0, caption.text.length, textPaint, maxWidth,
        )
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(12f, 1.18f)
            .setIncludePad(true)
            .build()

        val textTop = (SIZE - layout.height) / 2f + 16f
        canvas.save()
        canvas.translate(PADDING, textTop.coerceAtLeast(250f))
        layout.draw(canvas)
        canvas.restore()

        // Decorative divider line above footer
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(110, 255, 255, 255)
            strokeWidth = 3f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(SIZE / 2f - 64f, SIZE - 134f, SIZE / 2f + 64f, SIZE - 134f, linePaint)

        // Subtle footer text
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseTypeface
            textSize = 26f
            color = Color.argb(215, 255, 255, 255)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.04f
        }
        canvas.drawText("বাংলা ক্যাপশন ও স্ট্যাটাস", SIZE / 2f, SIZE - 84f, footerPaint)

        return bitmap
    }

    private suspend fun fetchBackgroundBitmap(context: Context, url: String): Bitmap? {
        return try {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(SIZE, SIZE)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            if (result is SuccessResult) {
                result.drawable.toBitmap(config = Bitmap.Config.ARGB_8888)
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun drawCenterCroppedBitmap(canvas: Canvas, source: Bitmap) {
        val scale = maxOf(
            SIZE.toFloat() / source.width,
            SIZE.toFloat() / source.height,
        )
        val scaledWidth = source.width * scale
        val scaledHeight = source.height * scale
        val dx = (SIZE - scaledWidth) / 2f
        val dy = (SIZE - scaledHeight) / 2f
        val destRect = RectF(dx, dy, dx + scaledWidth, dy + scaledHeight)
        canvas.drawBitmap(source, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
    ): Uri? {
        return try {
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/BanglaCaption",
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
            }
            uri
        } catch (_: Exception) {
            null
        }
    }

    fun shareImage(context: Context, uri: Uri, captionText: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, captionText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "ছবি শেয়ার করুন"))
    }

    fun shareText(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "$text\n\n— বাংলা ক্যাপশন ও স্ট্যাটাস")
        }
        context.startActivity(Intent.createChooser(intent, "ক্যাপশন শেয়ার করুন"))
    }
}
