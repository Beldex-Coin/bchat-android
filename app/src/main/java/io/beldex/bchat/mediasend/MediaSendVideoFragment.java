package io.beldex.bchat.mediasend;

import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.format.Formatter;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.fragment.app.Fragment;
import androidx.media3.common.C;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.ui.LegacyPlayerControlView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.TextView;
import io.beldex.bchat.R;
import io.beldex.bchat.mms.VideoSlide;
import io.beldex.bchat.video.VideoPlayer;
import com.beldex.libsignal.utilities.Log;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

@OptIn(markerClass = UnstableApi.class)
public class MediaSendVideoFragment extends Fragment implements MediaSendPageFragment {

  private static final String TAG = MediaSendVideoFragment.class.getSimpleName();

  private static final String KEY_URI = "uri";

  private Uri uri;

  @Nullable private VideoPlayer videoPlayer;
  @Nullable private View        metaView;
  @Nullable private View        controlsView;

  // Figma: the video ends above the composer and its playback row sits right on top of the composer.
  private final ViewTreeObserver.OnGlobalLayoutListener composerLayoutListener = this::fitAboveComposer;

  public static MediaSendVideoFragment newInstance(@NonNull Uri uri) {
    Bundle args = new Bundle();
    args.putParcelable(KEY_URI, uri);

    MediaSendVideoFragment fragment = new MediaSendVideoFragment();
    fragment.setArguments(args);
    fragment.setUri(uri);
    return fragment;
  }

  @Override
  public @Nullable View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
    return inflater.inflate(R.layout.mediasend_video_fragment, container, false);
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    super.onViewCreated(view, savedInstanceState);

    uri         = getArguments().getParcelable(KEY_URI);
    videoPlayer = view.findViewById(R.id.mediasend_video_player);
    metaView    = LayoutInflater.from(view.getContext()).inflate(R.layout.mediasend_video_meta, (ViewGroup) view, false);

    VideoSlide slide = new VideoSlide(requireContext(), uri, 0);
    try {
      videoPlayer.setWindow(requireActivity().getWindow());
      videoPlayer.setVideoSource(slide, false);
    } catch (IOException e) {
      Log.w(TAG, "Failed to play video.", e);
    }

    Player player = videoPlayer.getPlayer();
    if (player == null) return;

    View                    playButton = view.findViewById(R.id.mediasend_video_play);
    LegacyPlayerControlView controls   = view.findViewById(R.id.mediasend_video_controls);
    TextView                meta       = metaView.findViewById(R.id.mediasend_video_meta);
    TextView                position   = controls.findViewById(R.id.mediasend_video_position);
    TextView                duration   = controls.findViewById(R.id.mediasend_video_duration);

    videoPlayer.setCenterControlEnabled(false);
    playButton.setOnClickListener(v -> {
      // After the video has ended, play() alone does nothing: start again from the beginning.
      if (player.getPlaybackState() == Player.STATE_ENDED) {
        player.seekTo(0);
      }
      player.play();
    });

    controlsView = controls;
    view.getViewTreeObserver().addOnGlobalLayoutListener(composerLayoutListener);

    controls.setPlayer(player);
    controls.show();
    // Position and length use the same mm:ss as the top chip (Media3 shows m:ss and rounds differently).
    position.setText(formatTime(0));
    controls.setProgressUpdateListener((positionMs, bufferedPositionMs) -> position.setText(formatTime(positionMs)));

    player.addListener(new Player.Listener() {
      @Override
      public void onIsPlayingChanged(boolean isPlaying) {
        playButton.setVisibility(isPlaying ? View.GONE : View.VISIBLE);
      }


      @Override
      public void onPlaybackStateChanged(int playbackState) {
        if (playbackState == Player.STATE_READY && player.getDuration() != C.TIME_UNSET) {
          meta.setText(formatMeta(player.getDuration()));
          meta.setVisibility(View.VISIBLE);
          duration.setText(formatTime(player.getDuration()));
        }
      }
    });
  }

  /** mm:ss, rounded to the nearest second, for the top chip and the playback row alike. */
  private static @NonNull String formatTime(long timeMs) {
    long totalSeconds = TimeUnit.MILLISECONDS.toSeconds(Math.max(0, timeMs) + 500);
    return String.format(Locale.getDefault(), "%02d:%02d", totalSeconds / 60, totalSeconds % 60);
  }

  private @NonNull String formatMeta(long durationMs) {
    String duration = formatTime(durationMs);
    long   size     = videoSize();
    return size > 0 ? duration + " · " + Formatter.formatShortFileSize(requireContext(), size) : duration;
  }

  private long videoSize() {
    if (uri == null) return -1;
    if ("file".equals(uri.getScheme()) && uri.getPath() != null) {
      return new File(uri.getPath()).length();
    }
    try (Cursor cursor = requireContext().getContentResolver().query(uri, new String[] { OpenableColumns.SIZE }, null, null, null)) {
      if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) {
        return cursor.getLong(0);
      }
    } catch (Exception e) {
      Log.w(TAG, "Failed to read video size.", e);
    }
    return -1;
  }

  /** Ends the video and anchors the playback row at the top of the composer, for every aspect ratio. */
  private void fitAboveComposer() {
    View root = getView();
    if (root == null || videoPlayer == null || controlsView == null || root.getHeight() == 0) return;
    int composerTop = MediaComposerInsets.composerTopOnScreen(getActivity());
    int bottomInset = 0;
    if (composerTop >= 0) {
      int[] location = new int[2];
      root.getLocationOnScreen(location);
      bottomInset = Math.max(0, location[1] + root.getHeight() - composerTop);
    }
    setBottomMargin(videoPlayer, bottomInset);
    setBottomMargin(controlsView, bottomInset);
  }

  private static void setBottomMargin(@NonNull View view, int margin) {
    ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
    if (params.bottomMargin != margin) {
      params.bottomMargin = margin;
      view.setLayoutParams(params);
    }
  }

  @Override
  public void onDestroyView() {
    View root = getView();
    if (root != null) root.getViewTreeObserver().removeOnGlobalLayoutListener(composerLayoutListener);
    controlsView = null;
    super.onDestroyView();

    if (videoPlayer != null) {
      videoPlayer.cleanup();
      videoPlayer = null;
    }
    metaView = null;
  }

  @Override
  public void setUri(@NonNull Uri uri) {
    this.uri = uri;
  }

  @Override
  public @NonNull Uri getUri() {
    return uri;
  }

  @Override
  public @Nullable View getPlaybackControls() {
    return metaView;
  }

  @Override
  public @Nullable Object saveState() {
    return null;
  }

  @Override
  public void restoreState(@NonNull Object state) { }
}
