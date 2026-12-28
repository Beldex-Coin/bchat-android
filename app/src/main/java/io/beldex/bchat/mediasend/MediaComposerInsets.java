package io.beldex.bchat.mediasend;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;

import io.beldex.bchat.R;
import io.beldex.bchat.components.KeyboardAwareLinearLayout;

/**
 * Where the media preview's bottom composer begins, so a photo or video page can fit its media
 * between the toolbar and the composer, and anchor the playback controls just above it.
 */
public final class MediaComposerInsets {

  private static int lastComposerTop = -1;

  private MediaComposerInsets() {}

  /**
   * Screen y of the top of the composer block (the per-photo caption when shown, else the bordered
   * composer), or -1 when it is hidden. While the keyboard is open the value from before it opened is
   * kept, so the media does not jump while a caption is typed.
   */
  public static int composerTopOnScreen(@Nullable Activity activity) {
    if (activity == null) return -1;
    View block    = activity.findViewById(R.id.mediasend_caption_and_rail);
    View composer = activity.findViewById(R.id.mediasend_compose_container);
    if (block == null || composer == null || !block.isShown() || !composer.isShown() || composer.getHeight() == 0) {
      return -1;
    }
    View hud = activity.findViewById(R.id.mediasend_hud);
    if (hud instanceof KeyboardAwareLinearLayout && ((KeyboardAwareLinearLayout) hud).isKeyboardOpen()) {
      return lastComposerTop;
    }
    View caption = activity.findViewById(R.id.mediasend_caption);
    View top     = caption != null && caption.isShown() ? caption : composer;
    int[] location = new int[2];
    top.getLocationOnScreen(location);
    int marginTop = top == composer && composer.getLayoutParams() instanceof ViewGroup.MarginLayoutParams
        ? ((ViewGroup.MarginLayoutParams) composer.getLayoutParams()).topMargin : 0;
    lastComposerTop = location[1] - marginTop;
    return lastComposerTop;
  }
}
