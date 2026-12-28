package io.beldex.bchat.scribbles;

import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.TextView;
import android.widget.FrameLayout;

import io.beldex.bchat.R;
import io.beldex.bchat.mediasend.MediaComposerInsets;
import io.beldex.bchat.imageeditor.ColorableRenderer;
import io.beldex.bchat.imageeditor.ImageEditorView;
import io.beldex.bchat.imageeditor.Renderer;
import io.beldex.bchat.imageeditor.model.EditorElement;
import io.beldex.bchat.imageeditor.model.EditorModel;
import io.beldex.bchat.imageeditor.renderers.EmojiRenderer;
import io.beldex.bchat.imageeditor.renderers.TextRenderer;
import com.beldex.libsignal.utilities.Log;
import io.beldex.bchat.mediasend.MediaSendPageFragment;
import io.beldex.bchat.mms.MediaConstraints;
import io.beldex.bchat.mms.PushMediaConstraints;
import io.beldex.bchat.util.ParcelUtil;
import com.beldex.libbchat.utilities.TextSecurePreferences;

import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;

public final class ImageEditorFragment extends Fragment implements ImageEditorHud.EventListener,
        MediaSendPageFragment {

  private static final String TAG = Log.tag(ImageEditorFragment.class);

  private static final String KEY_IMAGE_URI = "image_uri";

  private static final int MAX_CROP_RESET_STEPS = 100;

  private EditorModel restoredModel;

  @Nullable
  private EditorElement currentSelection;
  private int           imageMaxHeight;
  private int           imageMaxWidth;
  private boolean       undoAvailable;

  @Nullable
  private byte[]              modeSnapshot;
  private ImageEditorHud.Mode currentMode = ImageEditorHud.Mode.NONE;

  private static final int IMAGE_TOP_GAP_DP    = 8;
  private static final int DELETE_LAYER_GAP_DP = 6;

  private int  imageBaseTopMargin;
  private int  rawBottomInset;
  private int  restingInsetTop;
  private int  restingInsetBottom;
  private static final float[] PEN_THICKNESS    = { 0.006f, 0.01f, 0.016f };
  private static final float[] MARKER_THICKNESS = { 0.02f, 0.03f, 0.045f };
  private static final float[] ERASER_RADIUS    = { 0.01f, 0.02f, 0.035f };
  private float straightenAngle;
  private int     textStyle      = TextRenderer.STYLE_CLASSIC;
  private int     textAlignment  = TextRenderer.ALIGN_CENTER;
  private boolean textBackground;
  private float   textSizeScale  = 1f;

  private final ViewTreeObserver.OnGlobalLayoutListener imageAreaLayoutListener = this::updateImageArea;

  private View     textScrim;
  private TextView textPreview;
  @Nullable
  private EditorElement hiddenTextElement;
  private View deleteLayer;

  public static class Data {
    private final Bundle bundle;

    Data(Bundle bundle) {
      this.bundle = bundle;
    }

    public Data() {
      this(new Bundle());
    }

    void writeModel(@NonNull EditorModel model) {
      byte[] bytes = ParcelUtil.serialize(model);
      bundle.putByteArray("MODEL", bytes);
    }

    @Nullable
    public EditorModel readModel() {
      byte[] bytes = bundle.getByteArray("MODEL");
      if (bytes == null) {
        return null;
      }
      return ParcelUtil.deserialize(bytes, EditorModel.CREATOR);
    }
  }

  private Uri             imageUri;
  private Controller      controller;
  private ImageEditorHud  imageEditorHud;
  private ImageEditorView imageEditorView;

  public static ImageEditorFragment newInstance(@NonNull Uri imageUri) {
    Bundle args = new Bundle();
    args.putParcelable(KEY_IMAGE_URI, imageUri);

    ImageEditorFragment fragment = new ImageEditorFragment();
    fragment.setArguments(args);
    fragment.setUri(imageUri);
    return fragment;
  }

  @Override
  public void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    if (!(getActivity() instanceof Controller)) {
      throw new IllegalStateException("Parent activity must implement Controller interface.");
    }
    controller = (Controller) getActivity();
    Bundle arguments = getArguments();
    if (arguments != null) {
      imageUri = arguments.getParcelable(KEY_IMAGE_URI);
    }

    if (imageUri == null) {
      throw new AssertionError("No KEY_IMAGE_URI supplied");
    }

    MediaConstraints mediaConstraints = new PushMediaConstraints();

    imageMaxWidth  = mediaConstraints.getImageMaxWidth(requireContext());
    imageMaxHeight = mediaConstraints.getImageMaxHeight(requireContext());
  }

  @Nullable
  @Override
  public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.image_editor_fragment, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);

    imageEditorHud  = view.findViewById(R.id.scribble_hud);
    imageEditorView = view.findViewById(R.id.image_editor_view);

    imageEditorHud.setEventListener(this);

    View scribbleCloseButton = view.findViewById(R.id.scribble_close_button);
    scribbleCloseButton.setOnClickListener(v -> requireActivity().getOnBackPressedDispatcher().onBackPressed());

    imageEditorView.setTapListener(selectionListener);
    imageEditorView.setUndoRedoStackListener(this::onUndoRedoAvailabilityChanged);

    deleteLayer = view.findViewById(R.id.scribble_delete_layer);
    deleteLayer.setOnClickListener(v -> deleteSelection());
    textScrim   = view.findViewById(R.id.scribble_text_scrim);
    textPreview = view.findViewById(R.id.scribble_text_preview);
    textPreview.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> positionTextPreview());
    imageEditorView.setDrawListener(() -> {
      updateTextEntry();
      updateDeleteLayer();
    });
    imageEditorHud.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> imageEditorHud.post(() -> {
      applyHudBottomInset();
      updateImageTopMargin();
      updateTextEntry();
    }));
    view.getViewTreeObserver().addOnGlobalLayoutListener(imageAreaLayoutListener);

    EditorModel editorModel = null;

    if (restoredModel != null) {
      editorModel = restoredModel;
      restoredModel = null;
    } else if (savedInstanceState != null) {
      editorModel = new Data(savedInstanceState).readModel();
    }

    if (editorModel == null) {
      editorModel = new EditorModel();
      EditorElement image = new EditorElement(new UriGlideRenderer(imageUri, true, imageMaxWidth, imageMaxHeight));
      image.getFlags().setSelectable(false).persist();
      editorModel.addElement(image);
    }

    imageEditorView.setModel(editorModel);

    ViewCompat.setOnApplyWindowInsetsListener(imageEditorHud, (v, insets) -> {
      Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
      Insets ime        = insets.getInsets(WindowInsetsCompat.Type.ime());
      v.setPadding(systemBars.left, 0, systemBars.right, 0);
      rawBottomInset = Math.max(systemBars.bottom, ime.bottom);
      applyHudBottomInset();
      imageEditorHud.post(this::applyHudBottomInset);
      return insets;
    });

    ViewCompat.setOnApplyWindowInsetsListener(imageEditorView, (v, insets) -> {
      imageBaseTopMargin = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top / 2;
      updateImageTopMargin();
      return insets;
    });
    ViewCompat.requestApplyInsets(imageEditorView);
  }

  @Override
  public void onSaveInstanceState(@NonNull Bundle outState) {
    super.onSaveInstanceState(outState);
    new Data(outState).writeModel(imageEditorView.getModel());
  }

  @Override
  public void setUri(@NonNull Uri uri) {
    this.imageUri = uri;
  }

  @NonNull
  @Override
  public Uri getUri() {
    return imageUri;
  }

  @Nullable
  @Override
  public View getPlaybackControls() {
    return null;
  }

  @Override
  public Object saveState() {
    Data data = new Data();
    data.writeModel(imageEditorView.getModel());
    return data;
  }

  @Override
  public void restoreState(@NonNull Object state) {
    if (state instanceof Data) {

      Data        data  = (Data) state;
      EditorModel model = data.readModel();

      if (model != null) {
        if (imageEditorView != null) {
          imageEditorView.setModel(model);
        } else {
          this.restoredModel = model;
        }
      }
    } else {
      Log.w(TAG, "Received a bad saved state. Received class: " + state.getClass().getName());
    }
  }

  private void changeEntityColor(int selectedColor) {
    if (currentSelection != null) {
      Renderer renderer = currentSelection.getRenderer();
      if (renderer instanceof ColorableRenderer) {
        ((ColorableRenderer) renderer).setColor(selectedColor);
      }
    }
  }

  private void startTextEntityEditing(@NonNull EditorElement textElement, boolean selectAll) {
    imageEditorView.startTextEditing(textElement, TextSecurePreferences.isIncognitoKeyboardEnabled(requireContext()), selectAll);
  }

  protected void addText() {
    String        initialText = "";
    int           color       = imageEditorHud.getActiveColor();
    TextRenderer  renderer    = new TextRenderer(initialText, color);
    renderer.setStyle(textStyle);
    renderer.setAlignment(textAlignment);
    renderer.setBackground(textBackground);
    renderer.setSizeScale(textSizeScale);
    EditorElement element     = new EditorElement(renderer);

    imageEditorView.getModel().addElementCentered(element, 1);
    imageEditorView.invalidate();

    currentSelection = element;

    startTextEntityEditing(element, true);
  }

  @Override
  public void onBottomPanelHeightChanged(int height) {
    if (imageEditorView != null) imageEditorView.post(this::updateImageArea);
  }

  private static boolean keepsImageFixed(@NonNull ImageEditorHud.Mode mode) {
    return mode == ImageEditorHud.Mode.NONE
        || mode == ImageEditorHud.Mode.TEXT
        || mode == ImageEditorHud.Mode.EMOJI
        || mode == ImageEditorHud.Mode.MOVE_DELETE;
  }

  private void updateImageBottomMargin() {
    updateImageArea();
  }

  @Override
  public void onEmojiSelected(@NonNull String emoji) {
    EditorElement element = new EditorElement(new EmojiRenderer(emoji));
    imageEditorView.getModel().addElementCentered(element, 0.2f);
    imageEditorView.invalidate();
    currentSelection = element;
  }

  private void enterHudMode(@NonNull ImageEditorHud.Mode mode) {
    trackMode(mode);
    imageEditorHud.enterMode(mode);
  }

  private void trackMode(@NonNull ImageEditorHud.Mode mode) {
    if (mode == ImageEditorHud.Mode.NONE) {
      modeSnapshot = null;
    } else if (currentMode == ImageEditorHud.Mode.NONE) {
      modeSnapshot = ParcelUtil.serialize(imageEditorView.getModel());
    }
    currentMode = mode;
    updateImageTopMargin();
    updateImageBottomMargin();
    updateDeleteLayer();
    if (imageEditorView != null) imageEditorView.post(this::updateTextEntry);
  }

  private void updateTextEntry() {
    if (textPreview == null || imageEditorView == null) return;

    EditorElement editing = imageEditorView.isTextEditing()
                            && currentSelection != null
                            && currentSelection.getRenderer() instanceof TextRenderer ? currentSelection : null;

    if (hiddenTextElement != null && hiddenTextElement != editing) {
      hiddenTextElement.getFlags().setVisible(true);
      hiddenTextElement = null;
      imageEditorView.invalidate();
    }

    if (editing == null) {
      if (textPreview.getVisibility() != View.GONE) textPreview.setVisibility(View.GONE);
      if (textScrim.getVisibility() != View.GONE) textScrim.setVisibility(View.GONE);
      return;
    }

    if (hiddenTextElement == null) {
      editing.getFlags().setVisible(false);
      hiddenTextElement = editing;
      imageEditorView.invalidate();
    }

    TextRenderer renderer = (TextRenderer) editing.getRenderer();
    if (!renderer.getText().contentEquals(textPreview.getText())) {
      textPreview.setText(renderer.getText());
    }
    // The typing copy shows the chosen style, alignment and background like the layer itself.
    int textColor = renderer.hasBackground()
                    ? (ColorUtils.calculateLuminance(renderer.getColor()) > 0.5 ? Color.BLACK : Color.WHITE)
                    : renderer.getColor();
    if (textPreview.getCurrentTextColor() != textColor) {
      textPreview.setTextColor(textColor);
    }
    textPreview.setBackgroundColor(renderer.hasBackground() ? renderer.getColor() : Color.TRANSPARENT);
    textPreview.setTypeface(renderer.getStyle() == TextRenderer.STYLE_MONO ? Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                            : renderer.getStyle() == TextRenderer.STYLE_BOLD ? Typeface.create("sans-serif-black", Typeface.NORMAL)
                            : Typeface.DEFAULT_BOLD);
    textPreview.setGravity(renderer.getAlignment() == TextRenderer.ALIGN_LEFT ? Gravity.START
                           : renderer.getAlignment() == TextRenderer.ALIGN_RIGHT ? Gravity.END
                           : Gravity.CENTER_HORIZONTAL);
    if (textScrim.getVisibility() != View.VISIBLE) textScrim.setVisibility(View.VISIBLE);
    if (textPreview.getVisibility() != View.VISIBLE) textPreview.setVisibility(View.VISIBLE);
    positionTextPreview();
  }

  /** Centres the text copy between the top tool bar and the bottom panel (which sits above the keyboard). */
  private void positionTextPreview() {
    if (textPreview == null || textPreview.getVisibility() != View.VISIBLE) return;
    int top    = imageEditorHud.getTopControlsBottom();
    int bottom = imageEditorHud.getBottomPanelTop();
    if (bottom <= top) bottom = imageEditorHud.getHeight();
    float translationY = (top + bottom) / 2f - textPreview.getHeight() / 2f;
    if (textPreview.getTranslationY() != translationY) {
      textPreview.setTranslationY(translationY);
    }
  }

  /**
   * While a tool is open, keep the photo below the top tool bar so the whole photo is visible between the tool bar
   * and the bottom panel (the bottom edge follows the panel in {@link #onBottomPanelHeightChanged}).
   */
  private void updateImageTopMargin() {
    updateImageArea();
  }


  private void applyHudBottomInset() {
    if (!isAdded() || imageEditorHud == null) return;
    int inset = rawBottomInset;
    if (imageEditorHud.getHeight() > 0) {
      int[] location = new int[2];
      imageEditorHud.getLocationInWindow(location);
      int spaceBelowHud = imageEditorHud.getRootView().getHeight() - (location[1] + imageEditorHud.getHeight());
      inset = Math.max(0, rawBottomInset - Math.max(0, spaceBelowHud));
    }
    imageEditorHud.setBottomInset(inset);
  }

  private void updateImageArea() {
    // Layout callbacks and posted runnables can still arrive after the fragment has been detached.
    if (!isAdded() || imageEditorView == null || imageEditorHud == null) return;

    // The photo view itself always fills the screen; only the area the photo is fitted into changes.
    FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) imageEditorView.getLayoutParams();
    if (layoutParams.topMargin != imageBaseTopMargin || layoutParams.bottomMargin != 0) {
      layoutParams.topMargin    = imageBaseTopMargin;
      layoutParams.bottomMargin = 0;
      imageEditorView.setLayoutParams(layoutParams);
    }

    int insetTop    = 0;
    int insetBottom = 0;
    int viewHeight  = imageEditorView.getHeight();

    if (currentMode == ImageEditorHud.Mode.NONE && viewHeight > 0 && imageEditorHud.getHeight() > 0) {
      // Figma: the photo fits between the toolbar and the bottom composer, never behind either.
      int[] viewInWindow = new int[2];
      int[] viewOnScreen = new int[2];
      imageEditorView.getLocationInWindow(viewInWindow);
      imageEditorView.getLocationOnScreen(viewOnScreen);
      int controlsBottom = imageEditorHud.getTopControlsBottomOnScreen() - viewInWindow[1];
      if (controlsBottom > 0) {
        insetTop = controlsBottom + dp(IMAGE_TOP_GAP_DP);
      }
      int composerTop = MediaComposerInsets.composerTopOnScreen(getActivity());
      if (composerTop >= 0) {
        int composerTopInView = composerTop - viewOnScreen[1];
        if (composerTopInView > insetTop && composerTopInView < viewHeight) {
          insetBottom = viewHeight - composerTopInView + dp(IMAGE_TOP_GAP_DP);
        }
      }
      restingInsetTop    = insetTop;
      restingInsetBottom = insetBottom;
    } else if (keepsImageFixed(currentMode)) {
      insetTop    = restingInsetTop;
      insetBottom = restingInsetBottom;
    } else if (viewHeight > 0 && imageEditorHud.getHeight() > 0) {
      int[] viewLocation = new int[2];
      int[] hudLocation  = new int[2];
      imageEditorView.getLocationInWindow(viewLocation);
      imageEditorHud.getLocationInWindow(hudLocation);

      int controlsBottom = imageEditorHud.getTopControlsBottomOnScreen() - viewLocation[1];
      if (controlsBottom > 0) {
        insetTop = controlsBottom + dp(IMAGE_TOP_GAP_DP);
      }

      int panelTop = hudLocation[1] + imageEditorHud.getBottomPanelTop() - viewLocation[1];
      if (panelTop > insetTop && panelTop < viewHeight) {
        insetBottom = viewHeight - panelTop;
      }
    }

    imageEditorView.setContentInsets(insetTop, insetBottom);
  }


  /** Keeps the delete button centred just under the selected text or emoji (Figma "Delete layer"). */
  private void updateDeleteLayer() {
    if (deleteLayer == null || imageEditorView == null) return;
    boolean deletable = currentSelection != null
                        && currentSelection != hiddenTextElement
                        && (currentMode == ImageEditorHud.Mode.TEXT
                            || currentMode == ImageEditorHud.Mode.MOVE_DELETE
                            || currentMode == ImageEditorHud.Mode.EMOJI)
                        && (currentSelection.getRenderer() instanceof TextRenderer
                            || currentSelection.getRenderer() instanceof EmojiRenderer);
    RectF bounds = deletable ? imageEditorView.getElementBoundsOnScreen(currentSelection) : null;
    if (bounds == null) {
      if (deleteLayer.getVisibility() != View.GONE) deleteLayer.setVisibility(View.GONE);
      return;
    }
    deleteLayer.setTranslationX(imageEditorView.getLeft() + bounds.centerX() - deleteLayer.getLayoutParams().width / 2f);
    deleteLayer.setTranslationY(imageEditorView.getTop() + bounds.bottom + dp(DELETE_LAYER_GAP_DP));
    if (deleteLayer.getVisibility() != View.VISIBLE) deleteLayer.setVisibility(View.VISIBLE);
  }

  private void deleteSelection() {
    if (currentSelection == null) return;
    imageEditorView.doneTextEditing();
    imageEditorView.deleteElement(currentSelection);
    currentSelection = null;
    imageEditorHud.finishMode();
  }

  @Override
  public void onDestroyView() {
    View view = getView();
    if (view != null) {
      view.getViewTreeObserver().removeOnGlobalLayoutListener(imageAreaLayoutListener);
    }
    super.onDestroyView();
  }

  // Uses the view's resources, so it never needs the fragment to be attached to a context.
  private int dp(int value) {
    View view = imageEditorView != null ? imageEditorView : getView();
    float density = view != null ? view.getResources().getDisplayMetrics().density
                                 : Resources.getSystem().getDisplayMetrics().density;
    return Math.round(value * density);
  }

  @Override
  public void onModeStarted(@NonNull ImageEditorHud.Mode mode) {
    trackMode(mode);
    imageEditorView.setMode(ImageEditorView.Mode.MoveAndResize);
    imageEditorView.doneTextEditing();

    controller.onTouchEventsNeeded(mode != ImageEditorHud.Mode.NONE);

    switch (mode) {
      case CROP:
        straightenAngle = 0;
        imageEditorView.getModel().startCrop();
      break;

      case DRAW:
      case HIGHLIGHT:
      case ERASE:
        applyBrush(mode, imageEditorHud.getBrushSize());
        break;

      case TEXT:
        imageEditorHud.setTextState(textStyle, textAlignment, textBackground, textSizeScale);
        addText();
        break;


      case NONE:
        imageEditorView.getModel().doneCrop();
        currentSelection = null;
        break;
    }
  }

  @Override
  public void onColorChange(int color) {
    imageEditorView.setDrawingBrushColor(color);
    changeEntityColor(color);
  }

  @Override
  public void onUndo() {
    imageEditorView.getModel().undo();
  }

  @Override
  public void onRedo() {
    imageEditorView.getModel().redo();
  }

  @Override
  public void onCancel() {
    if (modeSnapshot != null) {
      EditorModel model = ParcelUtil.deserialize(modeSnapshot, EditorModel.CREATOR);
      imageEditorView.doneTextEditing();
      imageEditorView.setModel(model);
      currentSelection = null;
    }
  }

  @Override
  public void onCropReset() {
    for (int i = 0; undoAvailable && i < MAX_CROP_RESET_STEPS; i++) {
      imageEditorView.getModel().undo();
    }
  }

  @Override
  public void onFlipHorizontal() {
    imageEditorView.getModel().flipHorizontal();
  }

  @Override
  public void onRotate90AntiClockwise() {
    imageEditorView.getModel().rotate90anticlockwise();
  }

  @Override
  public void onCropAspectRatio(float ratio) {
    imageEditorView.getModel().setCropAspectRatio(ratio);
  }

  @Override
  public void onStraightenStart() {
    imageEditorView.getModel().pushUndoPoint();
  }

  @Override
  public void onStraighten(float degrees) {
    imageEditorView.getModel().rotateMainImage(degrees - straightenAngle);
    straightenAngle = degrees;
  }

  @Override
  public void onStraightenEnd() {
    imageEditorView.getModel().postEdit(true);
  }

  @Override
  public void onBrushSize(int sizeIndex) {
    applyBrush(currentMode, sizeIndex);
  }

  private void applyBrush(@NonNull ImageEditorHud.Mode mode, int sizeIndex) {
    switch (mode) {
      case DRAW:      imageEditorView.startDrawing(PEN_THICKNESS[sizeIndex], Paint.Cap.ROUND);     break;
      case HIGHLIGHT: imageEditorView.startDrawing(MARKER_THICKNESS[sizeIndex], Paint.Cap.SQUARE); break;
      case ERASE:     imageEditorView.startErasing(ERASER_RADIUS[sizeIndex]);                      break;
    }
  }

  private @Nullable TextRenderer selectedTextRenderer() {
    return currentSelection != null && currentSelection.getRenderer() instanceof TextRenderer
           ? (TextRenderer) currentSelection.getRenderer() : null;
  }

  @Override
  public void onTextStyle(int style) {
    textStyle = style;
    TextRenderer renderer = selectedTextRenderer();
    if (renderer != null) renderer.setStyle(style);
    updateTextEntry();
  }

  @Override
  public void onTextAlignment(int alignment) {
    textAlignment = alignment;
    TextRenderer renderer = selectedTextRenderer();
    if (renderer != null) renderer.setAlignment(alignment);
    updateTextEntry();
  }

  @Override
  public void onTextBackground(boolean background) {
    textBackground = background;
    TextRenderer renderer = selectedTextRenderer();
    if (renderer != null) renderer.setBackground(background);
    updateTextEntry();
  }

  @Override
  public void onTextSize(float sizeScale) {
    textSizeScale = sizeScale;
    TextRenderer renderer = selectedTextRenderer();
    if (renderer != null) renderer.setSizeScale(sizeScale);
    updateTextEntry();
  }

  @Override
  public void onRequestFullScreen(boolean fullScreen) {
    controller.onRequestFullScreen(fullScreen);
  }

  private void onUndoRedoAvailabilityChanged(boolean undoAvailable, boolean redoAvailable) {
    this.undoAvailable = undoAvailable;
    imageEditorHud.setUndoAvailability(undoAvailable);
    imageEditorHud.setRedoAvailability(redoAvailable);
  }

   private final ImageEditorView.TapListener selectionListener = new ImageEditorView.TapListener() {

     @Override
     public void onEntityDown(@Nullable EditorElement editorElement) {
       if (editorElement != null) {
         controller.onTouchEventsNeeded(true);
       } else {
         currentSelection = null;
         controller.onTouchEventsNeeded(false);
         enterHudMode(ImageEditorHud.Mode.NONE);
         imageEditorView.doneTextEditing();
       }
     }

     @Override
     public void onEntitySingleTap(@Nullable EditorElement editorElement) {
       currentSelection = editorElement;
       if (currentSelection != null) {
         if (editorElement.getRenderer() instanceof TextRenderer) {
           setTextElement(editorElement, (ColorableRenderer) editorElement.getRenderer(), imageEditorView.isTextEditing());
         } else {
           enterHudMode(ImageEditorHud.Mode.MOVE_DELETE);
         }
       }
     }

     @Override
      public void onEntityDoubleTap(@NonNull EditorElement editorElement) {
        currentSelection = editorElement;
        if (editorElement.getRenderer() instanceof TextRenderer) {
          setTextElement(editorElement, (ColorableRenderer) editorElement.getRenderer(), true);
        }
      }

     private void setTextElement(@NonNull EditorElement editorElement,
                                 @NonNull ColorableRenderer colorableRenderer,
                                 boolean startEditing)
     {
       int color = colorableRenderer.getColor();
       enterHudMode(ImageEditorHud.Mode.TEXT);
       imageEditorHud.setActiveColor(color);
       if (colorableRenderer instanceof TextRenderer) {
         TextRenderer text = (TextRenderer) colorableRenderer;
         textStyle      = text.getStyle();
         textAlignment  = text.getAlignment();
         textBackground = text.hasBackground();
         textSizeScale  = text.getSizeScale();
         imageEditorHud.setTextState(textStyle, textAlignment, textBackground, textSizeScale);
       }
       if (startEditing) {
         startTextEntityEditing(editorElement, false);
       }
     }
   };

  public interface Controller {
    void onTouchEventsNeeded(boolean needed);

    void onRequestFullScreen(boolean fullScreen);
  }
}
