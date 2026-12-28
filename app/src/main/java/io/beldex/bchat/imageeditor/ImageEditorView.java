package io.beldex.bchat.imageeditor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.PointF;
import android.graphics.RectF;
import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.GestureDetectorCompat;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.widget.FrameLayout;

import io.beldex.bchat.imageeditor.model.EditorElement;
import io.beldex.bchat.imageeditor.model.EditorModel;
import io.beldex.bchat.imageeditor.model.ThumbRenderer;
import io.beldex.bchat.imageeditor.renderers.BezierDrawingRenderer;
import io.beldex.bchat.imageeditor.renderers.TextRenderer;

/**
 * ImageEditorView
 * <p>
 * Android {@link android.view.View} that allows manipulation of a base image, rotate/flip/crop and
 * addition and manipulation of text/drawing/and other image layers that move with the base image.
 * <p>
 * Drawing
 * <p>
 * Drawing is achieved by setting the {@link #color} and putting the view in {@link Mode#Draw}.
 * Touch events are then passed to a new {@link BezierDrawingRenderer} on a new {@link EditorElement}.
 * <p>
 * New images
 * <p>
 * To add new images to the base image add via the {@link EditorModel#addElementCentered(EditorElement, float)}
 * which centers the new item in the current crop area.
 */
public final class ImageEditorView extends FrameLayout {

  private HiddenEditText editText;

  @NonNull
  private Mode mode = Mode.MoveAndResize;

  @ColorInt
  private int color = 0xff000000;

  private float thickness = 0.02f;

  @NonNull
  private Paint.Cap cap = Paint.Cap.ROUND;

  private boolean erasedInGesture;

  private EditorModel model;

  private GestureDetectorCompat doubleTap;

  @Nullable
  private DrawingChangedListener drawingChangedListener;

  @Nullable
  private UndoRedoStackListener undoRedoStackListener;

  private final Matrix viewMatrix      = new Matrix();
  private final RectF  viewPort        = Bounds.newFullBounds();
  private final RectF  visibleViewPort = Bounds.newFullBounds();
  private final RectF  screen          = new RectF();

  private int contentInsetTop;
  private int contentInsetBottom;

  private TapListener     tapListener;
  private RendererContext rendererContext;

  @Nullable
  private EditBchat editBchat;
  private boolean     moreThanOnePointerUsedInBchat;

  @Nullable
  private Runnable drawListener;

  public ImageEditorView(Context context) {
    super(context);
    init();
  }

  public ImageEditorView(Context context, @Nullable AttributeSet attrs) {
    super(context, attrs);
    init();
  }

  public ImageEditorView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
    super(context, attrs, defStyleAttr);
    init();
  }

  private void init() {
    setWillNotDraw(false);
    setModel(new EditorModel());

    editText = createAHiddenTextEntryField();

    doubleTap = new GestureDetectorCompat(getContext(), new DoubleTapGestureListener());

    setOnTouchListener((v, event) -> doubleTap.onTouchEvent(event));
  }

  private HiddenEditText createAHiddenTextEntryField() {
    HiddenEditText editText = new HiddenEditText(getContext());
    addView(editText);
    editText.clearFocus();
    editText.setOnEndEdit(this::doneTextEditing);
    return editText;
  }

  public void startTextEditing(@NonNull EditorElement editorElement, boolean incognitoKeyboardEnabled, boolean selectAll) {
    Renderer renderer = editorElement.getRenderer();
    if (renderer instanceof TextRenderer) {
      TextRenderer textRenderer = (TextRenderer) renderer;

      editText.setIncognitoKeyboardEnabled(incognitoKeyboardEnabled);
      editText.setCurrentTextEntity(textRenderer);
      if (selectAll) {
        editText.selectAll();
      }
      editText.requestFocus();
      // No zoom here: the image area already sits above the keyboard and the bottom panel. Zooming onto the new
      // (still empty) text box blew the photo up so far that it was no longer visible.
    }
  }

  public boolean isTextEditing() {
    return editText.getCurrentTextEntity() != null;
  }

  public void doneTextEditing() {
    getModel().zoomOut();
    if (editText.getCurrentTextEntity() != null) {
      editText.setCurrentTextEntity(null);
      editText.hideKeyboard();
    }
  }

  @Override
  protected void onDraw(Canvas canvas) {
    if (rendererContext == null || rendererContext.canvas != canvas) {
      rendererContext = new RendererContext(getContext(), canvas, rendererReady, rendererInvalidate);
    }
    int clipSave = canvas.save();
    if (contentInsetTop > 0 || contentInsetBottom > 0) {
      canvas.clipRect(0, contentInsetTop, getWidth(), getHeight() - contentInsetBottom);
    }
    rendererContext.save();
    try {
      rendererContext.canvasMatrix.initial(viewMatrix);
      model.draw(rendererContext);
    } finally {
      rendererContext.restore();
      canvas.restoreToCount(clipSave);
    }
    if (drawListener != null) {
      drawListener.run();
    }
  }

  public void setDrawListener(@Nullable Runnable drawListener) {
    this.drawListener = drawListener;
  }

  public @Nullable RectF getElementBoundsOnScreen(@NonNull EditorElement element) {
    Matrix inverse = model.findElementInverseMatrix(element, viewMatrix);
    if (inverse == null) return null;
    Matrix matrix = new Matrix();
    if (!inverse.invert(matrix)) return null;

    RectF bounds = new RectF(Bounds.FULL_BOUNDS);
    if (element.getRenderer() instanceof TextRenderer) {
      ((TextRenderer) element.getRenderer()).getContentBounds(bounds);
    }
    matrix.mapRect(bounds);
    return bounds;
  }

  private final RendererContext.Ready rendererReady = new RendererContext.Ready() {
    @Override
    public void onReady(@NonNull Renderer renderer, @Nullable Matrix cropMatrix, @Nullable Point size) {
      model.onReady(renderer, cropMatrix, size);
      invalidate();
    }
  };

  private final RendererContext.Invalidate rendererInvalidate = renderer -> invalidate();

  @Override
  protected void onSizeChanged(int w, int h, int oldw, int oldh) {
    super.onSizeChanged(w, h, oldw, oldh);
    updateViewMatrix();
  }


  public void setContentInsets(int top, int bottom) {
    if (contentInsetTop != top || contentInsetBottom != bottom) {
      contentInsetTop    = top;
      contentInsetBottom = bottom;
      if (getWidth() > 0 && getHeight() > 0) {
        updateViewMatrix();
      }
    }
  }

  private void updateViewMatrix() {
    screen.left   = 0;
    screen.top    = contentInsetTop;
    screen.right  = getWidth();
    screen.bottom = getHeight() - contentInsetBottom;
    if (screen.height() <= 0) {
      screen.top    = 0;
      screen.bottom = getHeight();
    }

    viewMatrix.setRectToRect(viewPort, screen, Matrix.ScaleToFit.FILL);

    float[] values = new float[9];
    viewMatrix.getValues(values);

    float scale = values[0] / values[4];

    RectF tempViewPort = Bounds.newFullBounds();
    if (scale < 1) {
      tempViewPort.top /= scale;
      tempViewPort.bottom /= scale;
    } else {
      tempViewPort.left *= scale;
      tempViewPort.right *= scale;
    }

    visibleViewPort.set(tempViewPort);

    viewMatrix.setRectToRect(visibleViewPort, screen, Matrix.ScaleToFit.CENTER);

    model.setVisibleViewPort(visibleViewPort);

    invalidate();
  }

  public void setModel(@NonNull EditorModel model) {
    if (this.model != model) {
      if (this.model != null) {
        this.model.setInvalidate(null);
        this.model.setUndoRedoStackListener(null);
      }
      this.model = model;
      this.model.setInvalidate(this::invalidate);
      this.model.setUndoRedoStackListener(this::onUndoRedoAvailabilityChanged);
      this.model.setVisibleViewPort(visibleViewPort);
      invalidate();
    }
  }

  @Override
  public boolean onTouchEvent(MotionEvent event) {
    if (mode == Mode.Erase) {
      return onEraseTouch(event);
    }
    switch (event.getActionMasked()) {
      case MotionEvent.ACTION_DOWN: {
        Matrix        inverse  = new Matrix();
        PointF        point    = getPoint(event);
        EditorElement selected = model.findElementAtPoint(point, viewMatrix, inverse);

        moreThanOnePointerUsedInBchat = false;
        model.pushUndoPoint();
        editBchat = startEdit(inverse, point, selected);

        if (tapListener != null && allowTaps()) {
          if (editBchat != null) {
            tapListener.onEntityDown(editBchat.getSelected());
          } else {
            tapListener.onEntityDown(null);
          }
        }

        return true;
      }
      case MotionEvent.ACTION_MOVE: {
        if (editBchat != null) {
          int historySize  = event.getHistorySize();
          int pointerCount = Math.min(2, event.getPointerCount());

          for (int h = 0; h < historySize; h++) {
            for (int p = 0; p < pointerCount; p++) {
              editBchat.movePoint(p, getHistoricalPoint(event, p, h));
            }
          }

          for (int p = 0; p < pointerCount; p++) {
            editBchat.movePoint(p, getPoint(event, p));
          }
          model.moving(editBchat.getSelected());
          invalidate();
          return true;
        }
        break;
      }
      case MotionEvent.ACTION_POINTER_DOWN: {
        if (editBchat != null && event.getPointerCount() == 2) {
          moreThanOnePointerUsedInBchat = true;
          editBchat.commit();
          model.pushUndoPoint();

          Matrix newInverse = model.findElementInverseMatrix(editBchat.getSelected(), viewMatrix);
          if (newInverse != null) {
            editBchat = editBchat.newPoint(newInverse, getPoint(event, event.getActionIndex()), event.getActionIndex());
          } else {
            editBchat = null;
          }
          if (editBchat == null) {
            dragDropRelease();
          }
          return true;
        }
        break;
      }
      case MotionEvent.ACTION_POINTER_UP: {
        if (editBchat != null && event.getActionIndex() < 2) {
          editBchat.commit();
          model.pushUndoPoint();
          dragDropRelease();

          Matrix newInverse = model.findElementInverseMatrix(editBchat.getSelected(), viewMatrix);
          if (newInverse != null) {
            editBchat = editBchat.removePoint(newInverse, event.getActionIndex());
          } else {
            editBchat = null;
          }
          return true;
        }
        break;
      }
      case MotionEvent.ACTION_UP: {
        if (editBchat != null) {
          editBchat.commit();
          dragDropRelease();

          editBchat = null;
          model.postEdit(moreThanOnePointerUsedInBchat);
          invalidate();
          return true;
        } else {
          model.postEdit(moreThanOnePointerUsedInBchat);
        }
        break;
      }
    }

    return super.onTouchEvent(event);
  }

  private @Nullable
  EditBchat startEdit(@NonNull Matrix inverse, @NonNull PointF point, @Nullable EditorElement selected) {
    if (mode == Mode.Draw) {
      return startADrawingBchat(point);
    } else {
      return startAMoveAndResizeBchat(inverse, point, selected);
    }
  }

  private EditBchat startADrawingBchat(@NonNull PointF point) {
    BezierDrawingRenderer renderer = new BezierDrawingRenderer(color, thickness * Bounds.FULL_BOUNDS.width(), cap, model.findCropRelativeToRoot());
    EditorElement element          = new EditorElement(renderer);
    model.addElementCentered(element, 1);

    Matrix elementInverseMatrix = model.findElementInverseMatrix(element, viewMatrix);

    return DrawingBchat.start(element, renderer, elementInverseMatrix, point);
  }

  private EditBchat startAMoveAndResizeBchat(@NonNull Matrix inverse, @NonNull PointF point, @Nullable EditorElement selected) {
    Matrix elementInverseMatrix;
    if (selected == null) return null;

    if (selected.getRenderer() instanceof ThumbRenderer) {
      ThumbRenderer thumb = (ThumbRenderer) selected.getRenderer();

      selected = getModel().findById(thumb.getElementToControl());

      if (selected == null) return null;

      elementInverseMatrix = model.findElementInverseMatrix(selected, viewMatrix);
      if (elementInverseMatrix != null) {
        return ThumbDragEditBchat.startDrag(selected, elementInverseMatrix, thumb.getControlPoint(), point);
      } else {
        return null;
      }
    }

    return ElementDragEditBchat.startDrag(selected, inverse, point);
  }

  public void setMode(@NonNull Mode mode) {
    this.mode = mode;
  }

  public void startDrawing(float thickness, @NonNull Paint.Cap cap) {
    this.thickness = thickness;
    this.cap       = cap;
    setMode(Mode.Draw);
  }

  /** ERASER tool: dragging over a pen or marker stroke removes that stroke. */
  public void startErasing(float radius) {
    this.thickness = radius;
    setMode(Mode.Erase);
  }

  private boolean onEraseTouch(@NonNull MotionEvent event) {
    switch (event.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        model.pushUndoPoint();
        erasedInGesture = false;
        eraseAt(getPoint(event));
        return true;
      case MotionEvent.ACTION_MOVE:
        for (int h = 0; h < event.getHistorySize(); h++) {
          eraseAt(getHistoricalPoint(event, 0, h));
        }
        eraseAt(getPoint(event));
        return true;
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        if (erasedInGesture) {
          model.postEdit(false);
          if (drawingChangedListener != null) drawingChangedListener.onDrawingChanged();
        }
        erasedInGesture = false;
        return true;
    }
    return true;
  }

  private void eraseAt(@NonNull PointF point) {
    EditorElement stroke = model.findDrawingNear(point, viewMatrix, thickness * Bounds.FULL_BOUNDS.width());
    if (stroke != null) {
      model.delete(stroke);
      erasedInGesture = true;
      invalidate();
    }
  }

  public void setDrawingBrushColor(int color) {
    this.color = color;
  }

  private void dragDropRelease() {
    model.dragDropRelease();
    if (drawingChangedListener != null) {
      drawingChangedListener.onDrawingChanged();
    }
  }

  private static PointF getPoint(MotionEvent event) {
    return getPoint(event, 0);
  }

  private static PointF getPoint(MotionEvent event, int p) {
    return new PointF(event.getX(p), event.getY(p));
  }

  private static PointF getHistoricalPoint(MotionEvent event, int p, int historicalIndex) {
    return new PointF(event.getHistoricalX(p, historicalIndex),
                      event.getHistoricalY(p, historicalIndex));
  }

  public EditorModel getModel() {
    return model;
  }

  public void setDrawingChangedListener(@Nullable DrawingChangedListener drawingChangedListener) {
    this.drawingChangedListener = drawingChangedListener;
  }

  public void setUndoRedoStackListener(@Nullable UndoRedoStackListener undoRedoStackListener) {
    this.undoRedoStackListener = undoRedoStackListener;
  }

  public void setTapListener(TapListener tapListener) {
    this.tapListener = tapListener;
  }

  public void deleteElement(@Nullable EditorElement editorElement) {
    if (editorElement != null) {
      model.pushUndoPoint();
      model.delete(editorElement);
      invalidate();
    }
  }

  private void onUndoRedoAvailabilityChanged(boolean undoAvailable, boolean redoAvailable) {
    if (undoRedoStackListener != null) {
      undoRedoStackListener.onAvailabilityChanged(undoAvailable, redoAvailable);
    }
  }

  private final class DoubleTapGestureListener extends GestureDetector.SimpleOnGestureListener {

    @Override
    public boolean onDoubleTap(MotionEvent e) {
      if (tapListener != null && editBchat != null && allowTaps()) {
        tapListener.onEntityDoubleTap(editBchat.getSelected());
      }
      return true;
    }

    @Override
    public void onLongPress(MotionEvent e) {}

    @Override
    public boolean onSingleTapUp(MotionEvent e) {
      if (tapListener != null && allowTaps()) {
        if (editBchat != null) {
          EditorElement selected = editBchat.getSelected();
          model.indicateSelected(selected);
          tapListener.onEntitySingleTap(selected);
        } else {
          tapListener.onEntitySingleTap(null);
        }
      }
      return true;
    }

    @Override
    public boolean onDown(MotionEvent e) {
      return false;
    }
  }

  private boolean allowTaps() {
    return !model.isCropping() && mode != Mode.Draw;
  }

  public enum Mode {
    MoveAndResize,
    Draw,
    Erase
  }

  public interface DrawingChangedListener {
    void onDrawingChanged();
  }

  public interface TapListener {

    void onEntityDown(@Nullable EditorElement editorElement);

    void onEntitySingleTap(@Nullable EditorElement editorElement);

    void onEntityDoubleTap(@NonNull EditorElement editorElement);
  }
}
