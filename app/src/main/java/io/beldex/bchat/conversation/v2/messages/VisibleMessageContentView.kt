package io.beldex.bchat.conversation.v2.messages

import io.beldex.bchat.util.BChatToast
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.ColorFilter
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.BackgroundColorSpan
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.text.style.URLSpan
import android.text.util.Linkify
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.res.ResourcesCompat
import androidx.core.text.getSpans
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.beldex.libbchat.messaging.MessagingModuleConfiguration
import com.beldex.libbchat.messaging.sending_receiving.attachments.AttachmentTransferProgress
import com.beldex.libbchat.messaging.sending_receiving.attachments.DatabaseAttachment
import com.beldex.libbchat.messaging.utilities.UpdateMessageData
import com.beldex.libbchat.utilities.Address
import com.beldex.libbchat.utilities.TextSecurePreferences
import com.beldex.libbchat.utilities.modifyLayoutParams
import com.beldex.libbchat.utilities.recipients.Recipient
import com.beldex.libsignal.utilities.Log
import com.codewaves.stickyheadergrid.StickyHeaderGridLayoutManager
import com.google.android.material.card.MaterialCardView
import io.beldex.bchat.conversation.v2.ModalUrlBottomSheet
import io.beldex.bchat.conversation.v2.utilities.MentionUtilities
import io.beldex.bchat.conversation.v2.utilities.ModalURLSpan
import io.beldex.bchat.conversation.v2.utilities.TextUtilities.getIntersectedModalSpans
import io.beldex.bchat.database.model.MessageRecord
import io.beldex.bchat.database.model.MmsMessageRecord
import io.beldex.bchat.util.MediaUtil
import io.beldex.bchat.mms.PartAuthority
import com.bumptech.glide.RequestManager
import io.beldex.bchat.util.ActivityDispatcher
import io.beldex.bchat.util.DateUtils
import io.beldex.bchat.util.SearchUtil
import io.beldex.bchat.util.UiModeUtilities
import io.beldex.bchat.util.getColorWithID
import io.beldex.bchat.util.isSharedContact
import io.beldex.bchat.R
import io.beldex.bchat.compose_utils.BChatTheme
import io.beldex.bchat.conversation.v2.ConversationActivityV2
import io.beldex.bchat.conversation.v2.ViewUtil.dpToPx
import io.beldex.bchat.conversation.v2.contact_sharing.ContactModel
import io.beldex.bchat.conversation.v2.contact_sharing.SharedContactView
import io.beldex.bchat.conversation.v2.search.SearchViewModel
import io.beldex.bchat.databinding.ViewVisibleMessageContentBinding
import io.beldex.bchat.textformatter.TextFormatter
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.Locale
import kotlin.math.roundToInt
import android.graphics.Canvas
import android.graphics.Color
import io.beldex.bchat.mms.GifSlide

class VisibleMessageContentView : MaterialCardView {
    private val binding: ViewVisibleMessageContentBinding by lazy { ViewVisibleMessageContentBinding.bind(this) }
    var onContentDoubleTap: (() -> Unit)? = null
    var delegate: VisibleMessageViewDelegate? = null
    var indexInAdapter: Int = -1
    private var data: UpdateMessageData.Kind.OpenGroupInvitation? = null
    private var documentViewLastClickTime: Long = 0
    var onLongPress: (() -> Unit)? = null
    var chatWithContact: ((ContactModel) -> Unit)? = null
    private var bindToken = 0

    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet, defStyleAttr: Int) : super(context, attrs, defStyleAttr)
    // endregion

    // region Updating
    fun bind(
        message : MessageRecord,
        isStartOfMessageCluster : Boolean,
        isEndOfMessageCluster : Boolean,
        glide : RequestManager,
        thread : Recipient,
        searchQuery : String?,
        contactIsTrusted : Boolean,
        onAttachmentNeedsDownload : (Long, Long) -> Unit,
        isSocialGroupRecipient : Boolean,
        delegate : VisibleMessageViewDelegate,
        visibleMessageView : VisibleMessageView,
        position : Int,
        messageSelected : () -> Boolean,
        searchViewModel : SearchViewModel?,
        isSelectionMode : Boolean = false
    ) {
        // Background — Revamp_2026 Bubble BG in both themes (dark 7546:10376/10427, white 7762:14149/14133):
        // corner-cut gradient bubble with a gradient hairline; colours come from bubbleColors().
        val token = ++bindToken
        val background = bubbleGradientBackground(message.isOutgoing, isStartOfMessageCluster, isEndOfMessageCluster)
        binding.tailSendView.visibility = GONE
        binding.tailReceiveView.visibility = GONE
        setBackground(background)

        val mediaThumbnailMessage =
            contactIsTrusted && message is MmsMessageRecord && message.slideDeck.thumbnailSlide != null

        // reset visibilities / containers
        onContentClick.clear()
        binding.albumThumbnailView.root.clearViews()
        binding.stickerMessageView.root.isVisible = false
        onContentDoubleTap = null

        if (message.isDeleted) {
            binding.deletedMessageView.root.isVisible = true
            binding.deletedMessageView.root.bind(message, getTextColor(context, message))
            binding.bodyTextView.isVisible = false
            binding.bodyTextViewLayout.isVisible = false
            binding.quoteBodyTextView.isVisible = false
            binding.quoteBodyTextViewLayout.isVisible = false
            binding.quoteView.root.isVisible = false
            binding.linkPreviewView.root.isVisible = false
            binding.untrustedView.root.isVisible = false
            binding.voiceMessageView.root.isVisible = false
            binding.documentView.root.isVisible = false
            binding.albumThumbnailView.root.isVisible = false
            binding.openGroupInvitationView.root.isVisible = false
            binding.sharedContactView.isVisible = false
            resetQuoteContainerWidth()
            return
        } else {
            binding.deletedMessageView.root.isVisible = false
        }

        // clear the
        binding.bodyTextView.text = null
        binding.quoteBodyTextView.text = null

        binding.quoteView.root.isVisible = message is MmsMessageRecord && message.quote != null

        binding.linkPreviewView.root.isVisible =
            message is MmsMessageRecord && message.linkPreviews.isNotEmpty()
        binding.linkPreviewView.root.bodyTextView = binding.bodyTextView

        binding.untrustedView.root.isVisible =
            !contactIsTrusted && message is MmsMessageRecord && message.quote == null && message.linkPreviews.isEmpty()
        binding.voiceMessageView.root.isVisible =
            contactIsTrusted && message is MmsMessageRecord && message.slideDeck.audioSlide != null
        binding.documentView.root.isVisible =
            contactIsTrusted && message is MmsMessageRecord && message.slideDeck.documentSlide != null
        binding.albumThumbnailView.root.isVisible = mediaThumbnailMessage
        binding.openGroupInvitationView.root.isVisible = message.isOpenGroupInvitation
        //Payment Tag
        binding.paymentCardView.isVisible = message.isPayment
        //shared contact
        binding.sharedContactView.isVisible = message.isSharedContact

        var hideBody = false
        var showQuoteBody = false

        if (message is MmsMessageRecord && message.quote != null) {
            if(contactIsTrusted || message.isOutgoing) {
                val params = binding.quoteContainer.layoutParams

                when {
                    message.slideDeck.audioSlide != null -> {
                        binding.voiceMessageView.root.post {
                            if (token == bindToken) {
                                params.width = binding.voiceMessageView.root.measuredWidth
                                binding.quoteContainer.layoutParams = params
                            }
                        }
                    }
                    message.slideDeck.documentSlide != null -> {
                        binding.documentView.root.post {
                            if (token == bindToken) {
                                params.width = binding.documentView.root.measuredWidth
                                binding.quoteContainer.layoutParams = params
                            }
                        }
                    }
                    message.slideDeck.asAttachments().isNotEmpty() -> {
                        binding.albumContainer.post {
                            if (token == bindToken) {
                                params.width = binding.albumContainer.measuredWidth
                                binding.quoteContainer.layoutParams = params
                            }
                        }
                    }
                    isSharedContact(message.body) -> {
                        binding.sharedContactView.post {
                            if (token == bindToken) {
                                params.width = binding.sharedContactView.measuredWidth
                                binding.quoteContainer.layoutParams = params
                            }
                        }
                    }
                    else -> {
                        params.width = ViewGroup.LayoutParams.WRAP_CONTENT
                        binding.quoteContainer.layoutParams = params
                    }
                }
                binding.quoteView.root.layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
                binding.quoteContainer.layoutParams = params
                binding.quoteContainer.requestLayout()
            } else {
                if (message.slideDeck.audioSlide != null || message.slideDeck.documentSlide != null || message.slideDeck.asAttachments().isNotEmpty()) {
                    binding.quoteView.root.layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
                    val params = binding.quoteContainer.layoutParams
                    binding.untrustedView.root.post {
                        if (token == bindToken) {
                            params.width = binding.untrustedView.root.measuredWidth
                            binding.quoteContainer.layoutParams = params
                        }
                    }
                    binding.quoteContainer.layoutParams = params
                    binding.quoteContainer.requestLayout()
                } else {
                    resetQuoteContainerWidth()
                }
            }
            hideBody = true
            showQuoteBody = true

            /*dynamic width calculation of quote message to set the quote content width dynamically*/
            var textWidth = 0f
            val text: Spannable?
            val paint = Paint()
            paint.textSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                14f,
                context.resources.displayMetrics
            )
            text = getBodySpans(context, message, searchQuery)
            textWidth = paint.measureText(text.toString())

            binding.quoteView.root.isVisible = true
            val quote = message.quote!!
            val quoteText = if (quote.isOriginalMissing) {
                context.getString(R.string.QuoteView_original_missing)
            } else {
                quote.text
            }
            binding.quoteView.root.bind(
                quote.author.toString(), quoteText, quote.attachment, thread,
                message.isOutgoing, message.isOpenGroupInvitation, message.isPayment,
                message.isOutgoing, message.threadId, quote.isOriginalMissing, glide, textWidth.toInt()
            )
            onContentClick.add { event ->
                val r = Rect()
                binding.quoteView.root.getGlobalVisibleRect(r)
                if (r.contains(event.rawX.roundToInt(), event.rawY.roundToInt())) {
                    delegate.scrollToMessageIfPossible(quote.id)
                }
            }
        } else {
            binding.quoteView.root.layoutParams.width = ViewGroup.LayoutParams.WRAP_CONTENT
            resetQuoteContainerWidth()
        }

        if (message is MmsMessageRecord) {
            message.slideDeck.asAttachments().forEach { attach ->
                val dbAttachment = attach as? DatabaseAttachment ?: return@forEach
                val attachmentId = dbAttachment.attachmentId.rowId
                if (attach.transferState == AttachmentTransferProgress.TRANSFER_PROGRESS_PENDING
                    && MessagingModuleConfiguration.shared.storage.getAttachmentUploadJob(attachmentId) == null) {
                    onAttachmentNeedsDownload(attachmentId, dbAttachment.mmsId)
                }
            }
            message.linkPreviews.forEach { preview ->
                val previewThumbnail = preview.getThumbnail().orNull() as? DatabaseAttachment ?: return@forEach
                val attachmentId = previewThumbnail.attachmentId.rowId
                if (previewThumbnail.transferState == AttachmentTransferProgress.TRANSFER_PROGRESS_PENDING
                    && MessagingModuleConfiguration.shared.storage.getAttachmentUploadJob(attachmentId) == null) {
                    onAttachmentNeedsDownload(attachmentId, previewThumbnail.mmsId)
                }
            }
        }

        when {
            //Link Preview
            message is MmsMessageRecord && message.linkPreviews.isNotEmpty() -> {
                showQuoteBody=false
                binding.linkPreviewView.root.bind(
                    message,
                    glide,
                    isStartOfMessageCluster,
                    isEndOfMessageCluster
                )
                onContentClick.add { event ->
                    binding.linkPreviewView.root.calculateHit(event)
                }
                // Body text view is inside the link preview for layout convenience
            }
            //Audio
            message is MmsMessageRecord && message.slideDeck.audioSlide != null -> {
                hideBody=true
                showQuoteBody=false

                // Audio attachment
                if (contactIsTrusted || message.isOutgoing) {
                    binding.voiceMessageView.root.indexInAdapter=indexInAdapter
                    binding.voiceMessageView.root.delegate=context as? ConversationActivityV2
                    binding.voiceMessageView.root.bind(
                        message,
                        isStartOfMessageCluster,
                        isEndOfMessageCluster,
                        delegate,
                        isSelectionMode
                    )
                    // We have to use onContentClick (rather than a click listener directly on the voice
                    // message view) so as to not interfere with all the other gestures.
                    onContentClick.add {
                        if (message.quote == null) {
                            binding.voiceMessageView.root.togglePlayback(isSelectionMode)
                        }
                    }
                    onContentDoubleTap={ binding.voiceMessageView.root.handleDoubleTap() }
                } else {
                    binding.untrustedView.root.visibility=VISIBLE
                    updateUntrustedTopMargin(message.quote != null)
                    binding.untrustedView.root.bind(
                        message,
                        message.quote,
                        UntrustedAttachmentView.AttachmentType.AUDIO,
                        getTextColor(context, message)
                    )
                    onContentClick.add {
                        if (message.quote == null) {
                            binding.untrustedView.root.showTrustDialog(message.individualRecipient)
                        }
                    }
                }
            }
            //Document
            message is MmsMessageRecord && message.slideDeck.documentSlide != null -> {
                hideBody=false
                showQuoteBody=false
                // Document attachment
                if (contactIsTrusted || message.isOutgoing) {
                    binding.documentView.root.bind(
                        message,
                        getTextColor(context, message)
                    )
                    binding.documentView.root.setOnClickListener {
                        if (SystemClock.elapsedRealtime() - documentViewLastClickTime < 500) {
                            return@setOnClickListener
                        }

                        documentViewLastClickTime = SystemClock.elapsedRealtime()

                        val documentSlide = message.slideDeck.documentSlide

                        if (documentSlide?.uri == null) {
                            BChatToast.makeText(
                                context,
                                context.getString(R.string.please_wait_until_file_downloaded),
                                Toast.LENGTH_SHORT
                            ).show()
                            return@setOnClickListener
                        }

                        try {
                            val publicUri = PartAuthority.getAttachmentPublicUri(documentSlide.uri)

                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(publicUri, documentSlide.contentType)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }

                            context.startActivity(intent)

                        } catch (e: ActivityNotFoundException) {

                            Log.w(
                                StickyHeaderGridLayoutManager.TAG,
                                "No activity existed to view the media.",
                                e
                            )

                            BChatToast.error(
                                context,
                                R.string.ConversationItem_unable_to_open_media,
                                Toast.LENGTH_LONG
                            ).show()

                        } catch (e: Exception) {

                            Log.e(
                                StickyHeaderGridLayoutManager.TAG,
                                "Failed to open document",
                                e
                            )
                        }
                    }
                } else {
                    binding.untrustedView.root.visibility=VISIBLE
                    updateUntrustedTopMargin(message.quote != null)
                    binding.untrustedView.root.bind(
                        message,
                        message.quote,
                        UntrustedAttachmentView.AttachmentType.DOCUMENT,
                        getTextColor(context, message)
                    )
                    onContentClick.add {
                        if (message.quote == null) {
                            binding.untrustedView.root.showTrustDialog(message.individualRecipient)
                        }
                    }
                }
            }
            message is MmsMessageRecord && (contactIsTrusted || message.isOutgoing) && message.isStickerMessage() -> {
                hideBody=true
                showQuoteBody=false
                binding.albumThumbnailView.root.isVisible=false
                binding.stickerMessageView.root.isVisible=true
                binding.stickerMessageView.stickerFooter.isVisible=false
                binding.stickerMessageView.stickerThumbnail.root.apply {
                    setBackgroundColor(Color.TRANSPARENT)
                    setImageResource(glide, message.slideDeck.thumbnailSlide!!, false, message)
                }
                binding.tailSendView.visibility=GONE
                binding.tailReceiveView.visibility=GONE
                setBackground(null)
            }
            //Image / Video
            message is MmsMessageRecord && message.slideDeck.asAttachments().isNotEmpty() -> {
                /*
             *    Images / Video attachment
             */
                if (contactIsTrusted || message.isOutgoing) {
                    hideBody=true
                    showQuoteBody=true
                    // isStart and isEnd of cluster needed for calculating the mask for full bubble image groups
                    // bind after add view because views are inflated and calculated during bind
                    binding.albumMessageTime.isVisible=false // time is shown under the bubble (VisibleMessageView)
                    binding.albumMessageTime.text=
                        DateUtils.getTimeStamp(context, Locale.getDefault(), message.timestamp)
                    binding.albumMessageTime.setTextColor(
                        getTimeTextColor(
                            context,
                            message.isOutgoing
                        )
                    )

                    binding.albumThumbnailView.root.bind(
                        glideRequests=glide,
                        message=message,
                        isStart=isStartOfMessageCluster,
                        isEnd=isEndOfMessageCluster
                    )
                    binding.albumContainer.modifyLayoutParams<ConstraintLayout.LayoutParams> {
                        horizontalBias=if (message.isOutgoing) 1f else 0f
                        topMargin=if (message.quote != null) 10 else 0
                    }
                    onContentClick.add { event ->
                        binding.albumThumbnailView.root.calculateHitObject(
                            event,
                            message,
                            thread,
                            onAttachmentNeedsDownload
                        )
                    }
                } else {
                    hideBody=true
                    showQuoteBody=false
                    binding.albumThumbnailView.root.clearViews()
                    binding.untrustedView.root.visibility=VISIBLE
                    updateUntrustedTopMargin(message.quote != null)
                    binding.untrustedView.root.bind(
                        message,
                        message.quote,
                        UntrustedAttachmentView.AttachmentType.MEDIA, getTextColor(context, message)
                    )
                    onContentClick.add {
                        if (message.quote == null) {
                            binding.untrustedView.root.showTrustDialog(message.individualRecipient)
                        }
                    }
                }
            }

            message.isOpenGroupInvitation -> {
                hideBody=true
                showQuoteBody=false
                val umd=UpdateMessageData.fromJSON(message.body)!!
                val data=umd.kind as UpdateMessageData.Kind.OpenGroupInvitation
                this.data=data
                binding.openGroupInvitationView.root.bind(
                    message, getTextColor(context, message)
                )
            }

            message.isPayment -> { //Payment Tag
                val umd=UpdateMessageData.fromJSON(message.body)!!
                hideBody=true
                showQuoteBody=false
                binding.paymentCardView.bind(
                    message, getTextColor(context, message)
                )
            }

            message.isSharedContact -> {
                hideBody=true
                showQuoteBody=false
                setContactView(message, messageSelected,searchQuery, searchViewModel)
            }
        }


        binding.bodyTextView.isVisible = message.body.isNotEmpty() && !hideBody
        binding.bodyTextViewLayout.isVisible = message.body.isNotEmpty() && !hideBody
        binding.shortMessageTime.text = DateUtils.getTimeStamp(context, Locale.getDefault(), message.timestamp)
        binding.shortMessageTime.setTextColor(getTimeTextColor(context, message.isOutgoing))
        binding.quoteBodyTextView.isVisible = message.body.isNotEmpty() && showQuoteBody
        binding.quoteBodyTextViewLayout.isVisible = message.body.isNotEmpty() && showQuoteBody
        binding.quoteShortMessageTime.text = DateUtils.getTimeStamp(context, Locale.getDefault(), message.timestamp)
        binding.quoteShortMessageTime.setTextColor(getTimeTextColor(context, message.isOutgoing))


        if(binding.albumThumbnailView.root.isVisible){
            val params: ConstraintLayout.LayoutParams = binding.bodyTextViewLayout.layoutParams as ConstraintLayout.LayoutParams
            params.width = binding.albumContainer.width
            params.topMargin = 4
            val params1: RelativeLayout.LayoutParams = binding.bodyTextView.layoutParams as RelativeLayout.LayoutParams
            params1.width = RelativeLayout.LayoutParams.MATCH_PARENT
        } else if(binding.linkPreviewView.root.isVisible){
            val params = binding.bodyTextViewLayout.layoutParams
            params.width = binding.albumContainer.width
            val params1: RelativeLayout.LayoutParams = binding.bodyTextView.layoutParams as RelativeLayout.LayoutParams
            params1.width = RelativeLayout.LayoutParams.MATCH_PARENT
        }else{
            val params: ConstraintLayout.LayoutParams = binding.bodyTextViewLayout.layoutParams as ConstraintLayout.LayoutParams
            params.width = ConstraintLayout.LayoutParams.WRAP_CONTENT
            params.topMargin = -4
            val params1: RelativeLayout.LayoutParams = binding.bodyTextView.layoutParams as RelativeLayout.LayoutParams
            params1.width = RelativeLayout.LayoutParams.WRAP_CONTENT
        }

        // set it to use constraints if not only a text message, otherwise wrap content to whatever width it wants
        val fontSize = TextSecurePreferences.getChatFontSize(context)
        binding.bodyTextView.textSize = fontSize!!.toFloat()
        binding.quoteBodyTextView.textSize = fontSize!!.toFloat()

        if (message.body.isNotEmpty() && !hideBody) {
            val color = getTextColor(context, message)
            binding.bodyTextView.setTextColor(color)
            binding.bodyTextView.setLinkTextColor(color)
            val body = getBodySpans(context, message, searchQuery)
            binding.bodyTextView.setText(body, TextView.BufferType.SPANNABLE)

            val isList= isListMessage(message.body)

            binding.bodyTextView.setPadding(
                binding.bodyTextView.paddingStart,
                binding.bodyTextView.paddingTop,
                dpToPx(12),
                if (isList) dpToPx(12) else dpToPx(6)
            )

            if (binding.bodyTextView.text.trim().length > 705) {
                addReadMore(binding.bodyTextView.text.trim(), binding.bodyTextView, message, delegate, visibleMessageView, position)
            }
            onContentClick.add { e: MotionEvent ->
                binding.bodyTextView.getIntersectedModalSpans(e).iterator().forEach { span ->
                    span.onClick(binding.bodyTextView)
                }
            }
        }
        if (message.body.isNotEmpty() && showQuoteBody) {
            if (isSharedContact(message.body)) {
                binding.sharedContactView.visibility = VISIBLE
                setContactView(
                    message,
                    messageSelected,
                    searchQuery,
                    searchViewModel
                )
            } else {
                setBodyForQuotedMessage(message, searchQuery,delegate, visibleMessageView, position)
            }
        }
    }

    private fun setBodyForQuotedMessage(message: MessageRecord, searchQuery: String?,delegate : VisibleMessageViewDelegate,visibleMessageView : VisibleMessageView, position : Int) {
        binding.quoteBodyTextViewLayout.isVisible = true
        binding.quoteBodyTextView.isVisible = true
        binding.quoteShortMessageTime.isVisible = false
            val color = getTextColor(context, message)
            binding.quoteBodyTextView.setTextColor(color)
            binding.quoteBodyTextView.setLinkTextColor(color)
            val body = getBodySpans(context, message, searchQuery)
            //New Line
            binding.quoteBodyTextView.text = body
            if (binding.quoteBodyTextView.text.trim().length > 705) {
                addReadMore(
                    binding.quoteBodyTextView.text.trim(),
                    binding.quoteBodyTextView,
                    message,
                    delegate,
                    visibleMessageView,
                    position
                )
            }
            onContentClick.add { e: MotionEvent ->
                binding.quoteBodyTextView.getIntersectedModalSpans(e).iterator().forEach { span ->
                    span.onClick(binding.quoteBodyTextView)
                }
            }
    }

    private fun setContactView(
        message : MessageRecord,
        messageSelected : () -> Boolean,
        searchQuery : String?,
        viewModel : SearchViewModel?
    ) {
        val isQuoteView : Boolean=message is MmsMessageRecord && message.quote != null

        if (isQuoteView) {
            binding.quoteView.root.layoutParams.width=ViewGroup.LayoutParams.MATCH_PARENT
            binding.quoteContainer.layoutParams.width=binding.sharedContactView.width
        }
        binding.quoteShortMessageTime.isVisible = false
        binding.sharedContactView.setContent {
            key(message.id) {
                BChatTheme {
                    val lifecycleOwner = LocalLifecycleOwner.current
                    var hadResult by remember {
                        mutableStateOf(false)
                    }
                    viewModel?.hasSearchResults?.observe(lifecycleOwner){ value ->
                        hadResult = value
                    }

                    val umd=UpdateMessageData.fromJSON(message.body)!!
                    val data=umd.kind as UpdateMessageData.Kind.SharedContact
                    val contact=ContactModel(
                        address=Address.fromSerialized(data.address),
                        name=data.name
                    )
                    val cardBackgroundColor by remember(message) {
                        val backgroundColor=when {
                            message.isOutgoing && !isQuoteView -> R.color.outgoing_call_background
                            message.isOutgoing && isQuoteView -> R.color.outgoing_call_background
                            !message.isOutgoing && !isQuoteView -> R.color.received_call_card_background
                            !message.isOutgoing && isQuoteView -> R.color.quote_view_background
                            else -> R.color.outgoing_call_background
                        }
                        mutableIntStateOf(
                            backgroundColor
                        )
                    }

                    SharedContactView(
                        contacts=listOf(
                            contact
                        ),
                        backgroundColor=colorResource(cardBackgroundColor),
                        timeStamp=DateUtils.getTimeStamp(
                            context,
                            Locale.getDefault(),
                            message.timestamp
                        ),
                        isQuoted=isQuoteView,
                        isOutgoing=message.isOutgoing,
                        titleColor = colorResource(R.color.disappear_icon_color),
                        subtitleColor = colorResource(R.color.chat_meta_text),
                        columnModifier=Modifier
                            .padding(bottom=4.dp)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onLongPress={
                                        onLongPress?.let { it1 -> it1() }
                                    },
                                    onTap={
                                        if (messageSelected()) {
                                            onLongPress?.let { it1 -> it1() }
                                        } else {
                                            chatWithContact?.let { it1 -> it1(contact) }

                                        }
                                    },
                                )
                            },
                        searchQuery=searchQuery ?: "",
                        hasResult = hadResult,
                        showTimestamp = false
                    )
                }
            }
        }
    }

    val onContentClick: MutableList<((event: MotionEvent) -> Unit)> = mutableListOf()

    fun onContentClick(event: MotionEvent) {
        onContentClick.forEach { clickHandler -> clickHandler.invoke(event) }
    }

    private fun ViewVisibleMessageContentBinding.barrierViewsGone(): Boolean =
        listOf<View>(
            albumThumbnailView.root,
            linkPreviewView.root,
            voiceMessageView.root,
            quoteView.root
        ).none { it.isVisible }

    /**
     * Figma's `Bubble BG` fill (7546:10498) is a left-to-right linear gradient with uneven stop
     * positions — 0 / 42.8% / 100% for incoming, 0 / 38.5% / 100% for outgoing — not the even 0 /
     * 50% / 100% spacing `GradientDrawable`'s multi-color constructor always produces (the
     * previously "approximate" gradient this replaces). `GradientDrawable` has no API for custom
     * stop positions, so this draws the gradient with a `LinearGradient` shader instead, which
     * also lets it honor the real per-message-cluster corner radii (start/middle/end/alone) that
     * the flat `cornerRadius` this replaced ignored.
     */
    // Revamp_2026 bubble (Figma 7546:10376/10427): a rectangle with one cut corner at the bottom
    // (left for incoming, right for outgoing), gradient fill and a thin gradient border.
    private class GradientBubbleDrawable(
        private val colors: IntArray,
        private val positions: FloatArray,
        private val strokeColors: IntArray,
        private val strokeWidth: Float,
        private val cutX: Float,
        private val cutY: Float,
        private val cutBottomRight: Boolean
    ) : Drawable() {
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val path = Path()

        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.width() <= 0 || b.height() <= 0) return
            val inset = strokeWidth / 2f
            val l = b.left + inset; val t = b.top + inset; val r = b.right - inset; val btm = b.bottom - inset
            val cx = minOf(cutX, (r - l) / 2f); val cy = minOf(cutY, (btm - t) / 2f)
            path.reset()
            path.moveTo(l, t)
            path.lineTo(r, t)
            if (cutBottomRight) {
                path.lineTo(r, btm - cy); path.lineTo(r - cx, btm); path.lineTo(l, btm)
            } else {
                path.lineTo(r, btm); path.lineTo(l + cx, btm); path.lineTo(l, btm - cy)
            }
            path.close()
            fillPaint.shader = LinearGradient(l, t, r, t, colors, positions, Shader.TileMode.CLAMP)
            canvas.drawPath(path, fillPaint)
            strokePaint.strokeWidth = strokeWidth
            strokePaint.shader = LinearGradient(l, t, r, t, strokeColors, null, Shader.TileMode.CLAMP)
            canvas.drawPath(path, strokePaint)
        }

        override fun setAlpha(alpha: Int) { fillPaint.alpha = alpha; strokePaint.alpha = alpha }
        override fun setColorFilter(colorFilter: ColorFilter?) { fillPaint.colorFilter = colorFilter; strokePaint.colorFilter = colorFilter }
        @Deprecated("Deprecated in Java", ReplaceWith("PixelFormat.TRANSLUCENT", "android.graphics.PixelFormat"))
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    @Suppress("UNUSED_PARAMETER")
    private fun bubbleGradientBackground(
        isOutgoing: Boolean,
        isStartOfMessageCluster: Boolean,
        isEndOfMessageCluster: Boolean
    ): Drawable {
        val (colors, positions, strokeColors) = bubbleColors(context, isOutgoing)
        val density = resources.displayMetrics.density
        return GradientBubbleDrawable(
            colors, positions, strokeColors,
            strokeWidth = 0.75f * density,
            cutX = 13f * density,
            cutY = 15f * density,
            cutBottomRight = isOutgoing
        )
    }

    private fun getBackground(
        isOutgoing: Boolean,
        isStartOfMessageCluster: Boolean,
        isEndOfMessageCluster: Boolean
    ): Drawable {
        val isSingleMessage = (isStartOfMessageCluster && isEndOfMessageCluster)
        @DrawableRes val backgroundID = when {
            isSingleMessage -> {
                if (isOutgoing) {
                    binding.tailSendView.visibility = VISIBLE
                    binding.tailReceiveView.visibility = GONE
                    R.drawable.message_bubble_background_sent_end
                } else {
                    binding.tailSendView.visibility = GONE
                    binding.tailReceiveView.visibility = VISIBLE
                    R.drawable.message_bubble_background_received_end
                }
            }
            isStartOfMessageCluster -> {
                if (isOutgoing) {
                    binding.tailSendView.visibility = GONE
                    binding.tailReceiveView.visibility = GONE
                    R.drawable.message_bubble_background_sent_alone
                } else {
                    binding.tailSendView.visibility = GONE
                    binding.tailReceiveView.visibility = GONE
                    R.drawable.message_bubble_background_sent_alone
                }
            }
            isEndOfMessageCluster -> {
                if (isOutgoing) {
                    binding.tailSendView.visibility = VISIBLE
                    binding.tailReceiveView.visibility = GONE
                    R.drawable.message_bubble_background_sent_end
                } else {
                    binding.tailSendView.visibility = GONE
                    binding.tailReceiveView.visibility = VISIBLE
                    R.drawable.message_bubble_background_received_end
                }
            }
            else -> {
                if (isOutgoing) {
                    binding.tailSendView.visibility = GONE
                    binding.tailReceiveView.visibility = GONE
                    R.drawable.message_bubble_background_sent_alone
                } else {
                    binding.tailSendView.visibility = GONE
                    binding.tailReceiveView.visibility = GONE
                    R.drawable.message_bubble_background_sent_alone
                }
            }
        }
        return ResourcesCompat.getDrawable(resources, backgroundID, context.theme)!!
    }

    //Original Code
    /* private fun getBackground(isOutgoing: Boolean, isStartOfMessageCluster: Boolean, isEndOfMessageCluster: Boolean): Drawable {
         val isSingleMessage = (isStartOfMessageCluster && isEndOfMessageCluster)
         @DrawableRes val backgroundID = when {
             isSingleMessage -> {
                 if (isOutgoing) R.drawable.message_bubble_background_sent_alone else R.drawable.message_bubble_background_received_alone
             }
             isStartOfMessageCluster -> {
                 if (isOutgoing) R.drawable.message_bubble_background_sent_start else R.drawable.message_bubble_background_received_start
             }
             isEndOfMessageCluster -> {
                 if (isOutgoing) R.drawable.message_bubble_background_sent_end else R.drawable.message_bubble_background_received_end
             }
             else -> {
                 if (isOutgoing) R.drawable.message_bubble_background_sent_middle else R.drawable.message_bubble_background_received_middle
             }
         }
         return ResourcesCompat.getDrawable(resources, backgroundID, context.theme)!!
     }*/
    
    private fun updateUntrustedTopMargin(hasQuote: Boolean) {
        binding.untrustedView.root.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = if (hasQuote) resources.getDimensionPixelSize(R.dimen.small_spacing) else 0
        }
    }

    private fun resetQuoteContainerWidth() {
        val params = binding.quoteContainer.layoutParams
        if (params.width != LayoutParams.WRAP_CONTENT) {
            params.width = LayoutParams.WRAP_CONTENT
            binding.quoteContainer.layoutParams = params
        }
    }

    fun recycle() {
        bindToken++
        resetQuoteContainerWidth()
        arrayOf(
            binding.deletedMessageView.root,
            binding.untrustedView.root,
            binding.voiceMessageView.root,
            binding.openGroupInvitationView.root,
            binding.paymentCardView, //Payment Tag
            binding.documentView.root,
            binding.quoteView.root,
            binding.linkPreviewView.root,
            binding.albumThumbnailView.root,
            binding.albumMessageTime,
            binding.bodyTextView,
            binding.bodyTextViewLayout,
            binding.sharedContactView
        ).forEach { view:View -> view.isVisible = false }
    }

    fun playVoiceMessage(isSelectionMode : Boolean) {
        binding.voiceMessageView.root.togglePlayback(isSelectionMode)
    }

    fun stopVoiceMessage(){
        binding.voiceMessageView.root.stoppedVoiceMessage()
    }

    fun voiceMessageViewRecycle() {
        binding.voiceMessageView.root.recycle()
    }

    // endregion

    // region Convenience
    companion object {
        fun bubbleColors(context: Context, isOutgoing: Boolean): Triple<IntArray, FloatArray, IntArray> {
            val white = UiModeUtilities.isDayUiMode(context)
            val colors = when {
                white && isOutgoing -> intArrayOf(0x6BD8ECDC, 0x8FD8ECDC.toInt(), 0x6BD8ECDC)
                white -> intArrayOf(0x60CCCCCC, 0x60C0C0C0, 0x60CCCCCC)
                isOutgoing -> intArrayOf(0xB30D1C0D.toInt(), 0xB30A2E0A.toInt(), 0xB30C190C.toInt())
                else -> intArrayOf(0x60333333, 0x60444444, 0x60333333)
            }
            val positions = if (isOutgoing) floatArrayOf(0f, 0.385f, 1f) else floatArrayOf(0f, 0.428f, 1f)
            val strokeColors = when {
                white && isOutgoing -> intArrayOf(0xFF078720.toInt(), 0xFF77BD84.toInt())
                white -> intArrayOf(0xFFE6E6E6.toInt(), 0xFFDDDDDD.toInt())
                isOutgoing -> intArrayOf(0xFF005417.toInt(), 0xFF003200.toInt())
                else -> intArrayOf(0xFF222222.toInt(), 0xFF333333.toInt())
            }
            return Triple(colors, positions, strokeColors)
        }
        fun bubbleBackground(context: Context, isOutgoing: Boolean): Drawable {
            val (colors, positions, strokeColors) = bubbleColors(context, isOutgoing)
            val density = context.resources.displayMetrics.density
            return GradientBubbleDrawable(
                colors, positions, strokeColors,
                strokeWidth = 0.75f * density,
                cutX = 13f * density,
                cutY = 15f * density,
                cutBottomRight = isOutgoing
            )
        }

        fun getBodySpans(
            context: Context,
            message: MessageRecord,
            searchQuery: String?
        ): SpannableStringBuilder {
            var formatted = TextFormatter.formatForSentMessage(context, message.body)

            formatted  = MentionUtilities.highlightMentionsSpannableString(
                formatted ,
                message.threadId,
                context
            )
            Linkify.addLinks(formatted, Linkify.WEB_URLS)

            // replace URLSpans with ModalURLSpans
            formatted.getSpans<URLSpan>(0, formatted.length).toList().forEach { urlSpan ->
                val updatedUrl = urlSpan.url.let { it.toHttpUrlOrNull().toString() }
                val replacementSpan = ModalURLSpan(updatedUrl) { url ->
                    ActivityDispatcher.get(context)?.showBottomSheetDialog(ModalUrlBottomSheet(url),
                        OPEN_URL_DIALOG)
                }
                val start = formatted.getSpanStart(urlSpan)
                val end = formatted.getSpanEnd(urlSpan)
                val flags = formatted.getSpanFlags(urlSpan)
                formatted.removeSpan(urlSpan)
                formatted.setSpan(replacementSpan, start, end, flags)
            }

            formatted = SearchUtil.getHighlightedSpanBuilder(Locale.getDefault(),
                { BackgroundColorSpan(context.getColor(R.color.chat_search_highlight)) }, formatted, searchQuery
            )

            formatted = SearchUtil.getHighlightedSpanBuilder(Locale.getDefault(),
                { ForegroundColorSpan(context.getColor(R.color.text_color_dark)) }, formatted, searchQuery
            )
            return formatted
        }

        @ColorInt
        fun getTextColor(context: Context, message: MessageRecord): Int  = context.resources.getColorWithID(
            if (message.isOutgoing) R.color.sent_message_text_color else R.color.received_message_text_color,context.theme
        )

        @ColorInt
        fun getTimeTextColor(context: Context, isOutGoing: Boolean): Int {
            val colorID = if (isOutGoing) {
                R.color.sent_message_time_color
            } else {
                R.color.received_message_time_color
            }
            return context.resources.getColorWithID(colorID, context.theme)
        }

        fun isListMessage(text: String): Boolean {
            val lines = text.lines().map { it.trim() }

            return lines.any {
                it.matches(Regex("^(\\d+\\.|•|-).*"))
            }
        }

        const val JOIN_SOCIAL_GROUP_POPUP = "Join Open Group Dialog"
        const val OPEN_URL_DIALOG = "Open URL Dialog"
        const val UNTRUSTED_DIALOG = "Un Trusted Dialog"
    }
    // endregion

    private fun addReadMore(
        fullText: CharSequence,
        textView: TextView,
        message: MessageRecord,
        delegate: VisibleMessageViewDelegate,
        visibleMessageView: VisibleMessageView,
        position: Int
    ) {
        val suffix = context.getString(R.string.read_more_suffix)

        if (fullText.length <= 705) {
            textView.text = fullText
            return
        }

        val result = SpannableStringBuilder(fullText.subSequence(0, 705)).append(suffix)
        val leadingSkip = suffix.indexOfFirst { it.isLetterOrDigit() }
        val spanStart = result.length - suffix.length + (if (leadingSkip >= 0) leadingSkip else 0)

        val clickableSpan = object : ClickableSpan() {
            override fun onClick(view: View) {
                addReadLess(fullText, textView, message, delegate, visibleMessageView, position)
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.isUnderlineText = false
                ds.isFakeBoldText = true

                // Green accent so the link reads on both the green (sent) and grey (received) bubbles.
                ds.color = if (UiModeUtilities.isDayUiMode(context)) 0xFF078720.toInt() else 0xFF00BD40.toInt()
            }
        }

        result.setSpan(
            clickableSpan,
            spanStart,
            result.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        textView.text = result
        textView.movementMethod = LinkMovementMethod.getInstance()
        textView.setOnLongClickListener {
            delegate.onItemLongPress(message, visibleMessageView, position)
            true
        }
    }

    private fun addReadLess(
        fullText: CharSequence,
        textView: TextView,
        message: MessageRecord,
        delegate: VisibleMessageViewDelegate,
        visibleMessageView: VisibleMessageView,
        position: Int
    ) {
        val suffix = context.getString(R.string.read_less_suffix)
        val result = SpannableStringBuilder(fullText).append(suffix)

        val clickableSpan = object : ClickableSpan() {
            override fun onClick(view: View) {
                addReadMore(fullText, textView, message, delegate, visibleMessageView, position)
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.isUnderlineText = false
                ds.isFakeBoldText = true

                // Green accent so the link reads on both the green (sent) and grey (received) bubbles.
                ds.color = if (UiModeUtilities.isDayUiMode(context)) 0xFF078720.toInt() else 0xFF00BD40.toInt()
            }
        }

        result.setSpan(
            clickableSpan,
            result.length - suffix.length,
            result.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        textView.text = result
        textView.movementMethod = LinkMovementMethod.getInstance()
        textView.setOnLongClickListener {
            delegate.onItemLongPress(message, visibleMessageView, position)
            true
        }
    }

    interface VisibleMessageContentViewDelegate {
        fun scrollToMessageIfPossible(timestamp: Long)
    }
}

internal fun MessageRecord.isStickerMessage(): Boolean {
    if (this !is MmsMessageRecord) return false
    if (body.isNotEmpty() || quote != null || linkPreviews.isNotEmpty()) return false
    val slides = slideDeck.slides
    if (slides.size != 1) return false
    val slide = slides[0]
    return slide.fileName.orNull() == GifSlide.STICKER_FILE_NAME ||
        slide.contentType.equals("image/webp", ignoreCase = true)
}

internal fun MessageRecord.mediaLabelRes(): Int? {
    if (this !is MmsMessageRecord || isDeleted) return null
    if (isStickerMessage()) return R.string.message_label_sticker
    val slides = slideDeck.slides
    if (slides.size == 1 && MediaUtil.isGif(slides[0].contentType)) return R.string.attachment_type_selector__gif
    return null
}
