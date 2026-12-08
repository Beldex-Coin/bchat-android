package io.beldex.bchat.util

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory.decodeStream
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.beldex.libbchat.utilities.TextSecurePreferences
import com.beldex.libbchat.utilities.dynamiclanguage.DynamicLanguageContextWrapper
import com.beldex.libbchat.utilities.recipients.Recipient
import io.beldex.bchat.notifications.NotificationChannels
import io.beldex.bchat.service.WebRtcCallService
import io.beldex.bchat.webrtc.IncomingCallBanner
import io.beldex.bchat.webrtc.WebRTCComposeActivity
import io.beldex.bchat.R
import android.graphics.Path
import io.beldex.bchat.my_account.ui.MyAccountActivity
import io.beldex.bchat.my_account.ui.MyAccountScreens


class CallNotificationBuilder {

    companion object {
        const val WEBRTC_NOTIFICATION = 313388

        const val TYPE_INCOMING_RINGING = 1
        const val TYPE_OUTGOING_RINGING = 2
        const val TYPE_ESTABLISHED = 3
        const val TYPE_INCOMING_CONNECTING = 4
        const val TYPE_INCOMING_PRE_OFFER = 5
        const val TYPE_SCREEN_ON = 6

        private const val AVATAR_SIZE_PX = 144
        private const val ANDROID_16 = 36

        @JvmStatic
        fun areNotificationsEnabled(context: Context): Boolean {
            val notificationManager = NotificationManagerCompat.from(context)
            return when {
                !notificationManager.areNotificationsEnabled() -> false
                true -> {
                    notificationManager.notificationChannels.firstOrNull { channel ->
                        channel.importance == NotificationManager.IMPORTANCE_NONE
                    } == null
                }
                else -> true
            }
        }

        @JvmStatic
        fun getFirstCallNotification(context: Context): Notification {
            val language = TextSecurePreferences.getAppSelectedLanguage(context)
            val localizedContext = DynamicLanguageContextWrapper.updateContext(context, language)
            val contentIntent = MyAccountActivity.intentForRoute(context, MyAccountScreens.PrivacySettingsScreen.route)

            val pendingIntent = PendingIntent.getActivity(context, 0, contentIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

            val text = localizedContext.getString(R.string.CallNotificationBuilder_first_call_message)

            val builder = NotificationCompat.Builder(localizedContext, NotificationChannels.CALLS)
                .setSound(null)
                .setSmallIcon(R.drawable.ic_baseline_call_24)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentTitle(localizedContext.getString(R.string.CallNotificationBuilder_first_call_title))
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)

            return builder.build()
        }
        @JvmStatic
        fun getCallInProgressNotification(context: Context, type: Int, recipient: Recipient?): Notification {
            val language = TextSecurePreferences.getAppSelectedLanguage(context)
            val localizedContext = DynamicLanguageContextWrapper.updateContext(context, language)
            val contentIntent = Intent(context, WebRTCComposeActivity::class.java)
                .setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pendingIntent = PendingIntent.getActivity(context, 0, contentIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

            val callerName = recipient?.name?.takeIf { it.isNotBlank() }
                ?: recipient?.address?.serialize()?.takeIf { it.isNotBlank() }
                ?: localizedContext.getString(R.string.NotificationBarManager_call_in_progress)
            val isIncoming = type == TYPE_INCOMING_RINGING || type == TYPE_INCOMING_PRE_OFFER
            val isOngoing = type == TYPE_ESTABLISHED
            val status = localizedContext.getString(
                when (type) {
                    TYPE_INCOMING_PRE_OFFER, TYPE_INCOMING_RINGING -> R.string.NotificationBarManager__incoming_signal_call
                    TYPE_OUTGOING_RINGING, TYPE_INCOMING_CONNECTING -> R.string.CallNotificationBuilder_connecting
                    TYPE_SCREEN_ON -> R.string.CallNotificationBuilder_screen_on
                    else -> R.string.call_notification_ongoing
                }
            )
            val isDarkTheme = isPhoneInDarkTheme()
            val themedContext = colorContext(localizedContext, isDarkTheme)
            val cardColor = ContextCompat.getColor(themedContext, R.color.reply_draft_card_background)
            val nameColor = ContextCompat.getColor(themedContext, R.color.chat_header_title)
            val statusColor = ContextCompat.getColor(themedContext, R.color.call_notification_status_text)
            val answerColor = ContextCompat.getColor(themedContext, R.color.home_row_timestamp_unread)
            val avatar = getAvatarBitmap(localizedContext, recipient, ContextCompat.getColor(themedContext, R.color.attachment_tray_border), isDarkTheme)
            val timerBase = SystemClock.elapsedRealtime()

            val collapsedView = RemoteViews(context.packageName, R.layout.call_notification_collapsed)
            val expandedView = RemoteViews(context.packageName, R.layout.call_notification_expanded)
            if (needsOwnHeader()) {
                // Figma header: BChat logo, "BChat" and the call type above a divider.
                expandedView.setViewVisibility(R.id.callNotificationHeader, View.VISIBLE)
                expandedView.setTextViewText(R.id.callNotificationAppName, localizedContext.getString(R.string.SingleRecipientNotificationBuilder_signal))
                expandedView.setTextViewText(R.id.callNotificationCallType, localizedContext.getString(R.string.voice_call))
                expandedView.setTextColor(R.id.callNotificationAppName, ContextCompat.getColor(themedContext, R.color.contact_card_action_text))
                expandedView.setTextColor(R.id.callNotificationCallType, ContextCompat.getColor(themedContext, R.color.chat_input_hint))
                expandedView.setInt(R.id.callNotificationDivider, "setBackgroundColor", ContextCompat.getColor(themedContext, R.color.call_notification_divider))
            }

            for (view in listOf(collapsedView, expandedView)) {
                // Colours are set here because layout colours resolve against the phone's theme.
                view.setInt(R.id.callNotificationRoot, "setBackgroundColor", cardColor)
                view.setTextColor(R.id.callNotificationName, nameColor)
                view.setTextColor(R.id.callNotificationStatus, statusColor)
                view.setTextColor(R.id.callNotificationTimer, statusColor)
                view.setImageViewBitmap(R.id.callNotificationAvatar, avatar)
                view.setTextViewText(R.id.callNotificationName, callerName)
                if (isOngoing) {
                    // "Ongoing call · 0:01"
                    view.setTextViewText(R.id.callNotificationStatus, "$status · ")
                    view.setViewVisibility(R.id.callNotificationTimer, View.VISIBLE)
                    view.setChronometer(R.id.callNotificationTimer, timerBase, null, true)
                } else {
                    view.setTextViewText(R.id.callNotificationStatus, status)
                }
            }

            if (isIncoming) {
                val declineIntent = Intent(context, WebRtcCallService::class.java)
                    .setAction(WebRtcCallService.ACTION_DENY_CALL)
                val declinePendingIntent = PendingIntent.getService(context, 0, declineIntent, PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val answerIntent = Intent(context, WebRTCComposeActivity::class.java)
                    .setAction(if (type == TYPE_INCOMING_PRE_OFFER) WebRTCComposeActivity.ACTION_PRE_OFFER else WebRTCComposeActivity.ACTION_ANSWER)
                val answerPendingIntent = PendingIntent.getActivity(context, 0, answerIntent, PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                expandedView.setInt(R.id.callNotificationDecline, "setBackgroundResource",
                    if (isDarkTheme) R.drawable.call_notification_decline_button else R.drawable.call_notification_decline_button_light)
                expandedView.setInt(R.id.callNotificationAnswer, "setBackgroundResource",
                    if (isDarkTheme) R.drawable.call_notification_answer_button else R.drawable.call_notification_answer_button_light)
                expandedView.setInt(R.id.callNotificationAnswerIcon, "setColorFilter", answerColor)
                expandedView.setTextColor(R.id.callNotificationAnswerLabel, answerColor)
                expandedView.setTextViewText(R.id.callNotificationDeclineLabel, localizedContext.getString(R.string.decline))
                expandedView.setTextViewText(R.id.callNotificationAnswerLabel, localizedContext.getString(R.string.answer))
                expandedView.setOnClickPendingIntent(R.id.callNotificationDecline, declinePendingIntent)
                expandedView.setOnClickPendingIntent(R.id.callNotificationAnswer, answerPendingIntent)
            } else {
                expandedView.setViewVisibility(R.id.callNotificationDecline, View.GONE)
                expandedView.setViewVisibility(R.id.callNotificationAnswer, View.GONE)
                expandedView.setViewVisibility(R.id.callNotificationHangup, View.VISIBLE)
                expandedView.setInt(R.id.callNotificationHangup, "setBackgroundResource",
                    if (isDarkTheme) R.drawable.call_notification_hangup_button else R.drawable.call_notification_hangup_button_light)
                expandedView.setTextViewText(R.id.callNotificationHangupLabel, localizedContext.getString(R.string.hang_up))
                expandedView.setOnClickPendingIntent(R.id.callNotificationHangup, getLocalHangupPendingIntent(context))
            }

            val builder = NotificationCompat.Builder(localizedContext, NotificationChannels.CALLS)
                .setSound(null)
                .setSmallIcon(R.drawable.ic_baseline_call_24)
                .setContentIntent(pendingIntent)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setContentTitle(callerName)
                .setContentText(status)
                .setSubText(localizedContext.getString(R.string.voice_call))
                .setCustomContentView(collapsedView)
                .setCustomHeadsUpContentView(expandedView)
                .setCustomBigContentView(expandedView)
                .setColorized(true)
                .setColor(cardColor)
                .setPriority(if (isIncoming) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH)

            if (isIncoming) {
                if (IncomingCallBanner.isHostVisible) {
                    // BChat is open and shows the Figma in-app call card, so don't also pop up the system one.
                    builder.setSilent(true)
                } else {
                    // Only a ringing call should pop up / open full screen.
                    builder.setFullScreenIntent(getFullScreenPendingIntent(context), true)
                }
            }

            return builder.build()
        }

        /**
         * Android 12-15 draws its own header (app icon, name, call type) above custom notifications. Older versions,
         * Android 16 (icon only, no name or call type) and Xiaomi's MIUI/HyperOS don't, so the layout shows the
         * Figma header itself there.
         */
        private fun needsOwnHeader(): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                Build.VERSION.SDK_INT >= ANDROID_16 ||
                Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true)

        /** The notification sits in the system shade, so it follows the phone's Light/Dark theme like other notifications. */
        private fun isPhoneInDarkTheme(): Boolean =
            (Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        /** A context whose resources resolve dark (values) or light (values-notnight) colours. */
        private fun colorContext(context: Context, isDarkTheme: Boolean): Context {
            val configuration = Configuration(context.resources.configuration)
            val nightBit = if (isDarkTheme) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            configuration.uiMode = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightBit
            return context.createConfigurationContext(configuration)
        }

        private fun getLocalHangupPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, WebRtcCallService::class.java)
                .setAction(WebRtcCallService.ACTION_LOCAL_HANGUP)
            return PendingIntent.getService(context, 0, intent, PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        /** Corner-cut avatar with border; also used by the in-app incoming call card. */
        internal fun getAvatarBitmap(context: Context, recipient: Recipient?, @ColorInt borderColor: Int, isDarkTheme: Boolean? = null): Bitmap {
            val sizeInPX = context.resources.getDimensionPixelSize(R.dimen.extra_large_profile_picture_size)
            val placeholder = AvatarPlaceholderGenerator.generate(
                context,
                sizeInPX,
                recipient?.address.toString(),
                recipient?.name.toString(),
                isDarkTheme
            ).bitmap
            val photo = recipient?.contactPhoto?.let { contactPhoto ->
                try {
                    contactPhoto.openInputStream(context, true)?.use { decodeStream(it) }
                } catch (e: Exception) {
                    null
                }
            }
            return toNotchedBitmap(toSquareBitmap(photo ?: placeholder, AVATAR_SIZE_PX), borderColor)
        }

        /** Centre-crops to a small square: notification bitmaps are sent to the system, so keep them light. */
        private fun toSquareBitmap(source: Bitmap, sizePx: Int): Bitmap {
            val size = minOf(source.width, source.height)
            val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val left = (source.width - size) / 2
            val top = (source.height - size) / 2
            Canvas(output).drawBitmap(source, Rect(left, top, left + size, top + size), Rect(0, 0, sizePx, sizePx), Paint(Paint.FILTER_BITMAP_FLAG))
            return output
        }

        /**
         * Avatar with the Revamp_2026 top-right corner cut (Figma: 11px on a 46px avatar) and a border in the same
         * shape, so the default (initials) picture stays outlined against the card.
         */
        private fun toNotchedBitmap(source: Bitmap, @ColorInt borderColor: Int): Bitmap {
            val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val width = source.width.toFloat()
            val height = source.height.toFloat()
            val cut = width * (11f / 46f)
            val paint = Paint().apply { isAntiAlias = true }
            canvas.drawPath(notchedPath(width, height, cut, 0f), paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(source, Rect(0, 0, source.width, source.height), Rect(0, 0, source.width, source.height), paint)
            // 1dp border on a 46dp avatar, drawn inside the edge so it isn't clipped.
            val strokeWidth = width / 46f
            val borderPaint = Paint().apply {
                isAntiAlias = true
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
                color = borderColor
            }
            canvas.drawPath(notchedPath(width, height, cut, strokeWidth / 2f), borderPaint)
            return output
        }

        private fun notchedPath(width: Float, height: Float, cut: Float, inset: Float): Path = Path().apply {
            moveTo(inset, inset)
            lineTo(width - cut, inset)
            lineTo(width - inset, cut)
            lineTo(width - inset, height - inset)
            lineTo(inset, height - inset)
            close()
        }

        private fun calculateButtonTextSize(context: Context, hangUpText: String, answerText: String): Float {
            val displayMetrics = context.resources.displayMetrics
            val buttonWidthPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 80f, displayMetrics)
            val paint = Paint()
            val maxText = if (hangUpText.length > answerText.length) hangUpText else answerText
            val startSize = 11f
            val minSize = 8f
            var size = startSize
            while (size > minSize) {
                paint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, size, displayMetrics)
                val textWidth = paint.measureText(maxText)
                if (textWidth <= buttonWidthPx) break
                size -= 0.5f
            }
            return maxOf(size, minSize)
        }

        private fun getServiceNotificationAction(context: Context, action: String, iconResId: Int, titleResId: Int): NotificationCompat.Action {
            val intent = Intent(context, WebRtcCallService::class.java)
                .setAction(action)

            val pendingIntent = PendingIntent.getService(context, 0, intent, PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE)

            return NotificationCompat.Action(iconResId, context.getString(titleResId), pendingIntent)
        }

        private fun getFullScreenPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, WebRTCComposeActivity::class.java)
                // When launching the call activity do NOT keep it in the history when finished, as it does not pass through CALL_DISCONNECTED
                // if the call was denied outright, and without this the "dead" activity will sit around in the history when the device is unlocked.
                .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
                .setAction(WebRTCComposeActivity.ACTION_FULL_SCREEN_INTENT)

            return PendingIntent.getActivity(context, 1, intent, PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun getActivityNotificationAction(context: Context, action: String,
                                                  @DrawableRes iconResId: Int, @StringRes titleResId: Int): NotificationCompat.Action {
            val intent = Intent(context, WebRTCComposeActivity::class.java)
                .setAction(action)

            val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE)

            return NotificationCompat.Action(iconResId, context.getString(titleResId), pendingIntent)
        }

    }
}