package io.beldex.bchat.conversation.v2.input_bar

import android.animation.FloatEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import io.beldex.bchat.util.DateUtils
import io.beldex.bchat.util.disableClipping
import io.beldex.bchat.R
import io.beldex.bchat.databinding.ViewInputBarRecordingBinding
import java.util.Date
import android.content.res.ColorStateList

class InputBarRecordingView : RelativeLayout {
    private lateinit var binding: ViewInputBarRecordingBinding
    private var startTimestamp = 0L
    private val snHandler = Handler(Looper.getMainLooper())
    private var dotViewAnimation: ValueAnimator? = null
    private var pulseAnimation: ValueAnimator? = null
    var delegate: InputBarRecordingViewDelegate? = null
    private val sendButton by lazy { InputBarButton(context, R.drawable.send, true, isMessageBox = true) }
    private var sendButtonLastClickTime: Long = 0

    val lockView: LinearLayout
        get() = binding.lockView

    val lockIconContainer: LinearLayout
        get() = binding.lockIconContainer

    val chevronImageView: ImageView
        get() = binding.inputBarChevronImageView

    val slideToCancelTextView: TextView
        get() = binding.inputBarSlideToCancelTextView

    val recordButtonOverlay: RelativeLayout
        get() = binding.recordButtonOverlay

    var isTimerRunning = false
    var isLocked = false
    var isPaused = false
        private set
    private var pausedAt = 0L

    /** Length of audio recorded so far, not counting time spent paused. */
    val recordedMillis: Long
        get() = (if (isPaused) pausedAt else Date().time) - startTimestamp

    constructor(context: Context) : super(context) { initialize() }
    constructor(context: Context, attrs: AttributeSet) : super(context, attrs) { initialize() }
    constructor(context: Context, attrs: AttributeSet, defStyleAttr: Int) : super(context, attrs, defStyleAttr) { initialize() }

    private fun initialize() {
        binding = ViewInputBarRecordingBinding.inflate(LayoutInflater.from(context), this, true)
        binding.inputBarMiddleContentContainer.disableClipping()
//        binding.inputBarCancelButton.setOnClickListener { hide() }
        binding.microphoneOrSendButtonContainer.addView(sendButton)
        sendButton.layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        sendButton.onUp = {
            if (SystemClock.elapsedRealtime() - sendButtonLastClickTime >= 500){
                sendButtonLastClickTime = SystemClock.elapsedRealtime()
                delegate?.sendVoiceMessage()
            }
        }
        binding.deleteView.setOnClickListener {
            delegate?.cancelVoiceMessage()
        }
        binding.lockedSendButton.setOnClickListener {
            if (SystemClock.elapsedRealtime() - sendButtonLastClickTime >= 500) {
                sendButtonLastClickTime = SystemClock.elapsedRealtime()
                delegate?.sendVoiceMessage()
            }
        }
    }

    fun clearWaveform() {
        binding.audioWaveForm.clear()
    }

    fun show() {
        val wasTimerRunning = isTimerRunning
        isTimerRunning = true
        isLocked = false
        if (!wasTimerRunning) {
            startTimestamp = Date().time
            isPaused = false
        }
        dotViewAnimation?.cancel()
        pulseAnimation?.cancel()
        binding.recordButtonOverlayImageView.setImageDrawable(ResourcesCompat.getDrawable(resources, R.drawable.ic_record_mic, context.theme))
        binding.recordButtonOverlay.setOnClickListener(null)
        binding.microphoneOrSendButtonContainer.isVisible = false
        binding.lockedSendButton.isVisible = false
        binding.pulseGroup.isVisible = true
        binding.audioWaveForm.visibility = View.VISIBLE
        binding.inputBarMiddleContentContainer.isVisible = false
        binding.dotView.visibility = View.VISIBLE
        binding.dotView.setImageResource(R.drawable.recording_indicator)
        binding.dotView.setOnClickListener(null)
        val dotSize = (18 * resources.displayMetrics.density).toInt()
        binding.dotView.layoutParams = binding.dotView.layoutParams.apply { width = dotSize; height = dotSize }
        binding.deleteView.visibility = View.GONE
//        binding.inputBarCancelButton.alpha = 0.0f
        binding.inputBarMiddleContentContainer.alpha = 1.0f
        binding.lockView.alpha = 1.0f
        isVisible = true
        alpha = 0.0f
        val animation = ValueAnimator.ofObject(FloatEvaluator(), 0.0f, 1.0f)
        animation.duration = 250L
        animation.addUpdateListener { animator ->
            alpha = animator.animatedValue as Float
        }
        binding.pulseView.backgroundTintList = ColorStateList.valueOf(0xFF3C3C3C.toInt())
        binding.recordButtonOverlay.backgroundTintList = null
        animation.start()
        animateDotView()
        pulse()
        animateLockViewUp()
        updateTimer()
    }

    fun hide() {
        alpha = 1.0f
        val animation = ValueAnimator.ofObject(FloatEvaluator(), 1.0f, 0.0f)
        animation.duration = 250L
        animation.addUpdateListener { animator ->
            alpha = animator.animatedValue as Float
            if (animator.animatedFraction == 1.0f) {
                isVisible = false
                dotViewAnimation?.repeatCount = 0
                pulseAnimation?.removeAllUpdateListeners()
            }
        }
        animation.start()
        delegate?.handleVoiceMessageUIHidden()
        isTimerRunning = false
        isLocked = false
        isPaused = false
    }

    private fun animateDotView() {
        val animation = ValueAnimator.ofObject(FloatEvaluator(), 1.0f, 0.0f)
        dotViewAnimation = animation
        animation.duration = 500L
        animation.addUpdateListener { animator ->
            binding.dotView.alpha = animator.animatedValue as Float
        }
        animation.repeatCount = ValueAnimator.INFINITE
        animation.repeatMode = ValueAnimator.REVERSE
        animation.start()
    }

    private fun pulse() {
//        val collapsedSize = toPx(64.0f, resources)
//        val expandedSize = toPx(72.0f, resources)
//        binding.pulseView.animateSizeChange(collapsedSize, expandedSize, 1000)
        val animation = ValueAnimator.ofObject(FloatEvaluator(), 0.5, 0.0f)
        pulseAnimation = animation
        animation.duration = 1000L
        animation.addUpdateListener { animator ->
            binding.pulseView.alpha = animator.animatedValue as Float
            if (animator.animatedFraction == 1.0f && isVisible) { pulse() }
        }
        animation.start()
    }

    private fun animateLockViewUp() {
//        val startMarginBottom = toPx(32, resources)
//        val endMarginBottom = toPx(72, resources)
//        val layoutParams = binding.lockView.layoutParams as LayoutParams
//        layoutParams.bottomMargin = startMarginBottom
//        binding.lockView.layoutParams = layoutParams
//        val animation = ValueAnimator.ofObject(IntEvaluator(), startMarginBottom, endMarginBottom)
//        animation.duration = 250L
//        animation.addUpdateListener { animator ->
//            layoutParams.bottomMargin = animator.animatedValue as Int
//            binding.lockView.layoutParams = layoutParams
//        }
//        animation.start()
    }

    private fun updateTimer() {
        if(isTimerRunning) {
            val duration = recordedMillis / 1000L
            binding.recordingViewDurationTextView.text = DateUtils.formatElapsedTime(duration)
            snHandler.postDelayed({ updateTimer() }, 500)
        }
    }

    fun addAmplitude(amp: Float) {
        binding.audioWaveForm.addAmplitude(amp)
    }

    fun lock() {
        isLocked = true
        val fadeOutAnimation = ValueAnimator.ofObject(FloatEvaluator(), 1.0f, 0.0f)
        fadeOutAnimation.duration = 250L
        fadeOutAnimation.addUpdateListener { animator ->
            binding.inputBarMiddleContentContainer.alpha = animator.animatedValue as Float
            binding.lockView.alpha = animator.animatedValue as Float
            /*binding.pulseView.alpha = animator.animatedValue as Float
            binding.recordButtonOverlay.alpha = animator.animatedValue as Float
            pulseAnimation?.removeAllUpdateListeners()*/
        }
        fadeOutAnimation.start()
        val fadeInAnimation = ValueAnimator.ofObject(FloatEvaluator(), 0.0f, 1.0f)
        fadeInAnimation.duration = 250L
       /* fadeInAnimation.addUpdateListener { animator ->
            binding.inputBarCancelButton.alpha = animator.animatedValue as Float
        }*/
        fadeInAnimation.start()
        applyLockedVisualState()
    }

    fun restoreLockedState() {
        isLocked = true
        isTimerRunning = true
        binding.inputBarMiddleContentContainer.alpha = 0.0f
        binding.lockView.alpha = 0.0f
        binding.pulseView.alpha = 0.5f
        isVisible = true
        alpha = 1.0f
        applyLockedVisualState()
    }

    private fun applyLockedVisualState() {
        binding.recordButtonOverlay.setOnClickListener(null)
        binding.pulseGroup.isVisible = false
        pulseAnimation?.removeAllUpdateListeners()
        binding.microphoneOrSendButtonContainer.isVisible = false
        binding.lockedSendButton.isVisible = true
        binding.audioWaveForm.visibility = View.VISIBLE
        dotViewAnimation?.cancel()
        binding.dotView.setImageResource(if (isPaused) R.drawable.ic_record_play else R.drawable.ic_record_pause)
        binding.dotView.alpha = 1f
        // Locked recording: the pause button pauses the recording and turns into play, which resumes it.
        binding.dotView.setOnClickListener { togglePause() }
        val iconSize = (24 * resources.displayMetrics.density).toInt()
        binding.dotView.layoutParams = binding.dotView.layoutParams.apply { width = iconSize; height = iconSize }
        binding.dotView.visibility = View.VISIBLE
        dotViewAnimation?.repeatCount = 0
        binding.deleteView.visibility = View.VISIBLE
    }

    private fun togglePause() {
        if (!isLocked || !isTimerRunning) return
        if (isPaused) {
            // Shift the start so the timer carries on from where it stopped.
            startTimestamp += Date().time - pausedAt
            isPaused = false
            binding.dotView.setImageResource(R.drawable.ic_record_pause)
            delegate?.resumeVoiceMessage()
        } else {
            pausedAt = Date().time
            isPaused = true
            binding.dotView.setImageResource(R.drawable.ic_record_play)
            delegate?.pauseVoiceMessage()
        }
    }
}

interface InputBarRecordingViewDelegate {

    fun handleVoiceMessageUIHidden()
    fun sendVoiceMessage()
    fun cancelVoiceMessage()
    fun pauseVoiceMessage()
    fun resumeVoiceMessage()
}
