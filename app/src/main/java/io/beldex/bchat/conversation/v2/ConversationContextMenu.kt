package io.beldex.bchat.conversation.v2

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.PopupWindow
import io.beldex.bchat.R
import io.beldex.bchat.util.GlassLayout

import io.beldex.bchat.components.menu.ActionItem
import io.beldex.bchat.components.menu.ContextMenuList
/**
 * The context menu shown after long pressing a message in ConversationActivity.
 */
class ConversationContextMenu(private val anchor: View, items: List<ActionItem>) : PopupWindow(
    LayoutInflater.from(anchor.context).inflate(R.layout.context_menu, null),
    ViewGroup.LayoutParams.WRAP_CONTENT,
    ViewGroup.LayoutParams.WRAP_CONTENT,
) {
    val context : Context=anchor.context
    private val contextMenuList=ContextMenuList(
        recyclerView=contentView.findViewById(R.id.context_menu_list),
        onItemClick={ dismiss() },
        context
    )

    init {
        setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        animationStyle=R.style.ConversationContextMenuAnimation
        isFocusable=false
        isOutsideTouchable=true
        elevation=20f
        contentView.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view : View) {
                val radius=view.resources.getDimension(R.dimen.context_menu_corner_radius)
                view.rootView.outlineProvider=object : ViewOutlineProvider() {
                    override fun getOutline(frame : View, outline : Outline) {
                        outline.setRoundRect(0, 0, frame.width, frame.height, radius)
                        outline.alpha=1f
                    }
                }
            }

            override fun onViewDetachedFromWindow(view : View) {}
        })
        setTouchInterceptor { _, event ->
            event.action == MotionEvent.ACTION_OUTSIDE
        }
        contextMenuList.setItems(items)
        contentView.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
    }

    fun setBackdrop(bitmap : Bitmap?, screenX : Int, screenY : Int, scale : Float) {
        contentView.findViewById<GlassLayout>(R.id.context_menu_glass)?.setSnapshot(bitmap, screenX, screenY, scale)
    }

    fun getMaxWidth() : Int=contentView.measuredWidth
    fun getMaxHeight() : Int=contentView.measuredHeight
    fun show(offsetX : Int, offsetY : Int) {
        showAsDropDown(anchor, offsetX, offsetY, Gravity.TOP or Gravity.START)
    }
}