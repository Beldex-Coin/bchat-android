package io.beldex.bchat.util

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.text.TextPaint
import android.text.TextUtils
import java.math.BigInteger
import java.security.MessageDigest
import java.util.*
import android.content.res.Configuration
import android.graphics.Path
import com.beldex.libbchat.utilities.GroupUtil
import io.beldex.bchat.compose_utils.AVATAR_NOTCH_FRACTION

object AvatarPlaceholderGenerator {

    private const val EMPTY_LABEL = "0"

    @SuppressLint("ResourceAsColor")
    @JvmStatic
    @JvmOverloads
    fun generate(context: Context, pixelSize: Int, hashString: String, displayName: String?, isDarkTheme: Boolean? = null): BitmapDrawable {
        val hash: Long
        if (hashString.length >= 12 && hashString.matches(Regex("^[0-9A-Fa-f]+\$"))) {
            hash = getSha512(hashString).substring(0 until 12).toLong(16)
        } else {
            hash = 0
        }
        val isDark = isDarkTheme ?: when (UiModeUtilities.getUserSelectedUiMode(context)) {
            UiMode.NIGHT -> true
            UiMode.DAY -> false
            UiMode.SYSTEM_DEFAULT -> (context.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
        val colorPrimary = if (isDark) 0xFF1A1A1A.toInt() else 0xFFFFFFFF.toInt()

        val labelText = when {
            !TextUtils.isEmpty(displayName) -> extractLabel(displayName!!.capitalize(Locale.ROOT))
            !TextUtils.isEmpty(hashString) -> extractLabel(hashString)
            else -> EMPTY_LABEL
        }

        val bitmap = Bitmap.createBitmap(pixelSize, pixelSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Draw background/frame
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = colorPrimary
        val size = pixelSize.toFloat()
        val cut = size * AVATAR_NOTCH_FRACTION
        val shape = Path().apply {
            moveTo(0f, 0f); lineTo(size - cut, 0f); lineTo(size, cut); lineTo(size, size); lineTo(0f, size); close()
        }
        canvas.drawPath(shape, paint)
        val contentColor = if (isDark) 0xFF8D8D8D.toInt() else 0xFF737373.toInt()
        if (GroupUtil.isClosedGroup(hashString)) {
            val borderWidth = context.resources.displayMetrics.density
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = borderWidth
                color = if (isDark) 0xFF444444.toInt() else 0xFFC4C4C4.toInt()
            }
            val inset = borderWidth / 2
            val insetCut = cut - inset
            val border = Path().apply {
                moveTo(inset, inset); lineTo(size - inset - insetCut, inset); lineTo(size - inset, inset + insetCut)
                lineTo(size - inset, size - inset); lineTo(inset, size - inset); close()
            }
            canvas.drawPath(border, borderPaint)
        }
        // Draw text
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.textSize = pixelSize * 0.5f
        textPaint.color = contentColor
        val textBounds = Rect()
        textPaint.getTextBounds(labelText, 0, labelText.length, textBounds)
        val textX = (canvas.width - textBounds.width()) / 2.0f
        val textY = (canvas.height + textBounds.height()) / 2.0f
        canvas.drawText(labelText, textX, textY, textPaint)
        return BitmapDrawable(context.resources, bitmap)
    }

    fun extractLabel(content: String): String {
        var trimmedContent = content.trim()
        if (trimmedContent.isEmpty()) return EMPTY_LABEL
        return if (trimmedContent.length > 2 && trimmedContent.startsWith("bd")) {
            trimmedContent[2].toString()
        } else {
            val splitWords = trimmedContent.split(Regex("\\W"))
            if (splitWords.size < 2) {
                trimmedContent.take(2)
            } else {
                splitWords.filter { word -> word.isNotEmpty() }.take(2).map { it.first() }.joinToString("")
            }
        }.uppercase()
    }

    private fun getSha512(input: String): String {
        val messageDigest = MessageDigest.getInstance("SHA-512").digest(input.toByteArray())

        // Convert byte array into signum representation
        val no = BigInteger(1, messageDigest)

        // Convert message digest into hex value
        var hashText: String = no.toString(16)

        // Add preceding 0s to make it 32 bytes
        if (hashText.length < 128) {
            val sb = StringBuilder()
            for (i in 0 until 128 - hashText.length) {
                sb.append('0')
            }
            hashText = sb.append(hashText).toString()
        }

        return hashText
    }
}