package com.vedicpanchang.feature.more

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.res.ResourcesCompat
import com.vedicpanchang.core.config.AppBrandConfig
import com.vedicpanchang.core.designsystem.R as DesignR

enum class ShareCardFormat(val width: Int, val height: Int, val watermarkY: Float, val labelHi: String) {
    SQUARE_1_1(1080, 1080, 1015f, "1:1 ग्रुप कार्ड (1080×1080)"),
    STATUS_9_16(1080, 1920, 1550f, "9:16 व्हाट्सऐप स्टेटस (1080×1920)")
}

data class MalaSharePayload(
    val mantraName: String,
    val completedMalas: Long,
    val hideCount: Boolean
)

object ShareCardRenderer {
    fun renderCard(
        context: Context,
        format: ShareCardFormat,
        titleHi: String,
        subtitleHi: String,
        bodyLinesHi: List<String>
    ): Bitmap {
        val devRegular = runCatching { ResourcesCompat.getFont(context, DesignR.font.noto_sans_devanagari_regular) }.getOrNull() ?: Typeface.DEFAULT
        val devBold = runCatching { ResourcesCompat.getFont(context, DesignR.font.noto_sans_devanagari_semibold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val devSerif = runCatching { ResourcesCompat.getFont(context, DesignR.font.tiro_devanagari_hindi_regular) }.getOrNull() ?: devBold

        val bmp = Bitmap.createBitmap(format.width, format.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#FFFBF2"))

        // Double royal border + corner ornaments
        val maroon = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#7A1C1C"); style = Paint.Style.STROKE; strokeWidth = 10f }
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C59B27"); style = Paint.Style.STROKE; strokeWidth = 4f }
        c.drawRect(36f, 36f, format.width - 36f, format.height - 36f, maroon)
        c.drawRect(56f, 56f, format.width - 56f, format.height - 56f, gold)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A1C1C")
            textAlign = Paint.Align.CENTER
            textSize = 58f
            typeface = devSerif
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5C524B")
            textAlign = Paint.Align.CENTER
            textSize = 36f
            typeface = devRegular
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1916")
            textAlign = Paint.Align.CENTER
            textSize = 42f
            typeface = devRegular
        }

        val startY = if (format == ShareCardFormat.STATUS_9_16) 360f else 220f
        c.drawText("॥ श्री ॥", format.width / 2f, startY - 70f, subPaint)
        c.drawText(titleHi, format.width / 2f, startY, headPaint)
        c.drawText(subtitleHi, format.width / 2f, startY + 64f, subPaint)

        var y = startY + 170f
        bodyLinesHi.forEach { line ->
            c.drawText(line, format.width / 2f, y, bodyPaint)
            y += 74f
        }

        // Safe-zone watermark reading dynamically from AppBrandConfig (y=1520-1580 on 9:16, y=990-1035 on 1:1)
        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A1C1C")
            textAlign = Paint.Align.CENTER
            textSize = 34f
            typeface = devBold
        }
        c.drawText(AppBrandConfig.shareWatermark(), format.width / 2f, format.watermarkY, wmPaint)
        return bmp
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, displayName: String): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$displayName.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/VedicPanchang")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return uri
    }

    fun launchShareIntent(context: Context, imageUri: Uri, captionHi: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_TEXT, captionHi)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "कार्ड साझा करें"))
    }
}
