package io.beldex.bchat.components;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;

import io.beldex.bchat.R;

/**
 * Figma "Scan_QR" (7609:3710): paints the page background, a bordered card with a radial fill and a
 * square scan window with green corner marks. Only the window is left transparent, so the camera
 * preview underneath shows through it alone.
 */
public class ShapeScrim extends View {

  /** Figma: 357dp card on a 390dp screen, 294dp window inside it, 52dp corner marks. */
  private static final float WINDOW_TO_CARD  = 294f / 357f;
  private static final float MARK_TO_WINDOW  = 52f / 294f;
  private static final float CARD_SIDE_MARGIN_DP = 16.5f;
  private static final float CARD_MAX_DP     = 420f;

  private final Paint    eraser     = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint    cardPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint    borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint    markPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Drawable pageBackground;
  private final int      cardCenterColor;
  private final int      cardEdgeColor;

  private final RectF windowArea = new RectF();
  private boolean     hasWindowArea = false;
  private final RectF card   = new RectF();
  private final RectF window = new RectF();

  private Bitmap scrim;
  private Canvas scrimCanvas;

  public ShapeScrim(Context context) {
    this(context, null);
  }

  public ShapeScrim(Context context, AttributeSet attrs) {
    this(context, attrs, 0);
  }

  public ShapeScrim(Context context, AttributeSet attrs, int defStyleAttr) {
    super(context, attrs, defStyleAttr);

    eraser.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));

    pageBackground  = ContextCompat.getDrawable(context, R.drawable.default_bchat_background);
    cardCenterColor = ContextCompat.getColor(context, R.color.reply_draft_card_background);
    cardEdgeColor   = ContextCompat.getColor(context, R.color.home_screen_background);

    borderPaint.setStyle(Paint.Style.STROKE);
    borderPaint.setStrokeWidth(dpToPx(1));
    borderPaint.setColor(ContextCompat.getColor(context, R.color.attachment_tray_border));

    markPaint.setStyle(Paint.Style.STROKE);
    markPaint.setStrokeWidth(dpToPx(1));
    markPaint.setColor(ContextCompat.getColor(context, R.color.button_green));
  }

  /** The part of this view (in its own coordinates) the card is centred in, e.g. above the bottom panel. */
  public void setWindowArea(float left, float top, float right, float bottom) {
    if (hasWindowArea && windowArea.left == left && windowArea.top == top
        && windowArea.right == right && windowArea.bottom == bottom) return;
    windowArea.set(left, top, right, bottom);
    hasWindowArea = true;
    invalidate();
  }

  @Override
  public void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
    super.onSizeChanged(width, height, oldWidth, oldHeight);
    if (width > 0 && height > 0) {
      scrim       = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
      scrimCanvas = new Canvas(scrim);
    }
  }

  @Override
  public void onDraw(Canvas canvas) {
    super.onDraw(canvas);
    if (scrimCanvas == null || getWidth() == 0 || getHeight() == 0) return;

    RectF area = hasWindowArea ? windowArea : new RectF(0, 0, getWidth(), getHeight());
    float margin   = dpToPx(CARD_SIDE_MARGIN_DP);
    float cardSize = Math.min(Math.min(area.width(), area.height()) - 2 * margin, dpToPx(CARD_MAX_DP));
    if (cardSize <= 0) cardSize = Math.min(area.width(), area.height());
    float cx = area.centerX();
    float cy = area.centerY();
    card.set(cx - cardSize / 2, cy - cardSize / 2, cx + cardSize / 2, cy + cardSize / 2);

    float windowSize = cardSize * WINDOW_TO_CARD;
    window.set(cx - windowSize / 2, cy - windowSize / 2, cx + windowSize / 2, cy + windowSize / 2);

    scrim.eraseColor(Color.TRANSPARENT);
    if (pageBackground != null) {
      pageBackground.setBounds(0, 0, getWidth(), getHeight());
      pageBackground.draw(scrimCanvas);
    }

    cardPaint.setShader(new RadialGradient(cx, cy, cardSize * 0.71f, cardCenterColor, cardEdgeColor, Shader.TileMode.CLAMP));
    scrimCanvas.drawRect(card, cardPaint);
    float half = borderPaint.getStrokeWidth() / 2f;
    scrimCanvas.drawRect(card.left + half, card.top + half, card.right - half, card.bottom - half, borderPaint);

    scrimCanvas.drawRect(window, eraser);
    drawCornerMarks(scrimCanvas, window);

    canvas.drawBitmap(scrim, 0, 0, null);
  }

  /** Figma: four green L-shaped marks, 1dp, on the corners of the scan window. */
  private void drawCornerMarks(Canvas canvas, RectF r) {
    float h   = markPaint.getStrokeWidth() / 2f;
    float l   = r.left + h, t = r.top + h, rt = r.right - h, b = r.bottom - h;
    float len = r.width() * MARK_TO_WINDOW;
    canvas.drawLine(l, t, l + len, t, markPaint);
    canvas.drawLine(l, t, l, t + len, markPaint);
    canvas.drawLine(rt, t, rt - len, t, markPaint);
    canvas.drawLine(rt, t, rt, t + len, markPaint);
    canvas.drawLine(l, b, l + len, b, markPaint);
    canvas.drawLine(l, b, l, b - len, markPaint);
    canvas.drawLine(rt, b, rt - len, b, markPaint);
    canvas.drawLine(rt, b, rt, b - len, markPaint);
  }

  private float dpToPx(float dp) {
    return dp * getResources().getDisplayMetrics().density;
  }
}
