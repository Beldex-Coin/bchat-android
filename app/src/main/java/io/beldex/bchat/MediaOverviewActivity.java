/*
 * Copyright (C) 2015 Open Whisper Systems
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package io.beldex.bchat;

import io.beldex.bchat.util.BChatToast;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.ActionMode;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentStatePagerAdapter;
import androidx.loader.app.LoaderManager;
import androidx.loader.content.Loader;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.ViewPager;

import com.beldex.libbchat.messaging.messages.control.DataExtractionNotification;
import com.beldex.libbchat.messaging.sending_receiving.MessageSender;
import com.beldex.libbchat.mnode.MnodeAPI;
import com.beldex.libbchat.utilities.Address;
import com.beldex.libbchat.utilities.ViewUtil;
import com.beldex.libbchat.utilities.recipients.Recipient;
import com.beldex.libbchat.utilities.task.ProgressDialogAsyncTask;
import com.bumptech.glide.Glide;
import com.codewaves.stickyheadergrid.StickyHeaderGridLayoutManager;
import com.google.android.material.tabs.TabLayout;
import io.beldex.bchat.compose_utils.ui.ComposeMessageDialogFragment;
import kotlin.Unit;

import java.util.Collection;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

import io.beldex.bchat.conversation.v2.ConversationActivityV2;
import io.beldex.bchat.database.CursorRecyclerViewAdapter;
import io.beldex.bchat.database.MediaDatabase;
import io.beldex.bchat.database.loaders.BucketedThreadMediaLoader;
import io.beldex.bchat.database.loaders.BucketedThreadMediaLoader.BucketedThreadMedia;
import io.beldex.bchat.database.loaders.ThreadMediaLoader;
import io.beldex.bchat.permissions.Permissions;
import io.beldex.bchat.util.AttachmentUtil;
import io.beldex.bchat.util.GridSpaceItemDecoration;
import io.beldex.bchat.util.SaveAttachmentTask;
import io.beldex.bchat.util.StickyHeaderDecoration;

import android.Manifest;

/**
 * Activity for displaying media attachments in-app
 */
public class MediaOverviewActivity extends PassphraseRequiredActionBarActivity {

  @SuppressWarnings("unused")
  private final static String TAG = MediaOverviewActivity.class.getSimpleName();

  public static final String ADDRESS_EXTRA   = "address";

  private Toolbar      toolbar;
  private TabLayout    tabLayout;
  private ViewPager    viewPager;
  private Recipient    recipient;

  @Override
  protected void onCreate(Bundle bundle, boolean ready) {
    WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
    setContentView(R.layout.media_overview_activity);
    initializeResources();
    initializeToolbar();
    WindowInsetsUtil.INSTANCE.applyTopInset(findViewById(R.id.overview_toolbar_container));

    this.viewPager.setAdapter(new MediaOverviewPagerAdapter(getSupportFragmentManager()));
    this.tabLayout.setupWithViewPager(viewPager);
    useFixedSizeTabLabels();
    centerTabLabels();
  }

  /**
   * TabLayout drops a label to its small 2-line size when a measure pass is briefly too narrow
   * (e.g. in landscape) and never grows it back, so each tab gets its own single-line label.
   */
  private void useFixedSizeTabLabels() {
    for (int index = 0; index < tabLayout.getTabCount(); index++) {
      TabLayout.Tab tab = tabLayout.getTabAt(index);
      if (tab == null) continue;
      TextView label = new TextView(this);
      TextViewCompat.setTextAppearance(label, R.style.TextAppearance_Bchat_MediaOverviewTab);
      label.setTextColor(tabLayout.getTabTextColors());
      label.setGravity(Gravity.CENTER);
      label.setSingleLine(true);
      label.setEllipsize(TextUtils.TruncateAt.END);
      label.setText(tab.getText());
      tab.setCustomView(label);
    }
  }

  private void centerTabLabels() {
    ViewGroup tabStrip = (ViewGroup) tabLayout.getChildAt(0);
    if (tabStrip == null) return;

    for (int index = 0; index < tabStrip.getChildCount(); index++) {
      View tab = tabStrip.getChildAt(index);
      if (tab instanceof LinearLayout) {
        ((LinearLayout) tab).setGravity(Gravity.CENTER);
      }
      centerTabText(tab);
    }
  }

  private void centerTabText(View view) {
    if (view instanceof TextView) {
      ((TextView) view).setGravity(Gravity.CENTER);
      ((TextView) view).setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    } else if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int index = 0; index < group.getChildCount(); index++) {
        centerTabText(group.getChildAt(index));
      }
    }
  }

  @Override
  public boolean onOptionsItemSelected(MenuItem item) {
    super.onOptionsItemSelected(item);

    switch (item.getItemId()) {
      case android.R.id.home: finish(); return true;
    }

    return false;
  }

  @Override
  public void onConfigurationChanged(Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    WindowInsetsUtil.INSTANCE.applyTopInset(findViewById(R.id.overview_toolbar_container));
  }

  private void initializeResources() {
    Address address = getIntent().getParcelableExtra(ADDRESS_EXTRA);

    this.viewPager = ViewUtil.findById(this, R.id.pager);
    this.toolbar   = ViewUtil.findById(this, R.id.overview_toolbar);
    this.tabLayout = ViewUtil.findById(this, R.id.tab_layout);
    this.recipient = Recipient.from(this, address, true);
  }

  private void initializeToolbar() {
    setSupportActionBar(toolbar);
    ActionBar actionBar = getSupportActionBar();
    if (actionBar != null) {
      actionBar.setTitle(R.string.all_media);
      actionBar.setDisplayHomeAsUpEnabled(true);
      actionBar.setHomeAsUpIndicator(R.drawable.ic_back_arrow);
    }
    setTitle(R.string.all_media);
  }

  public void onEnterMultiSelect() {
    tabLayout.setEnabled(false);
    viewPager.setEnabled(false);
  }

  public void onExitMultiSelect() {
    tabLayout.setEnabled(true);
    viewPager.setEnabled(true);
  }

  private class MediaOverviewPagerAdapter extends FragmentStatePagerAdapter {

    MediaOverviewPagerAdapter(FragmentManager fragmentManager) {
      super(fragmentManager);
    }

    @Override
    public Fragment getItem(int position) {
      Fragment fragment;

      if      (position == 0) fragment = new MediaOverviewGalleryFragment();
      else if (position == 1) fragment = new MediaOverviewDocumentsFragment();
      else                    throw new AssertionError();

      Bundle args = new Bundle();
      args.putString(MediaOverviewGalleryFragment.ADDRESS_EXTRA, recipient.getAddress().serialize());
      Locale appLocale = getResources().getConfiguration().getLocales().get(0);
      args.putSerializable(MediaOverviewGalleryFragment.LOCALE_EXTRA, appLocale);

      fragment.setArguments(args);

      return fragment;
    }

    @Override
    public int getCount() {
      return 2;
    }

    @Override
    public CharSequence getPageTitle(int position) {
      if      (position == 0) return getString(R.string.MediaOverviewActivity_Media);
      else if (position == 1) return getString(R.string.MediaOverviewActivity_Documents);
      else                    throw new AssertionError();
    }
  }

  public static abstract class MediaOverviewFragment<T> extends Fragment implements LoaderManager.LoaderCallbacks<T> {

    public static final String ADDRESS_EXTRA = "address";
    public static final String LOCALE_EXTRA  = "locale_extra";

    protected LinearLayout noMedia;
    protected Recipient    recipient;
    protected RecyclerView recyclerView;
    protected Locale       locale;

    @Override
    public void onCreate(Bundle bundle) {
      super.onCreate(bundle);

      String       address      = getArguments().getString(ADDRESS_EXTRA);
      Locale       locale       = (Locale)getArguments().getSerializable(LOCALE_EXTRA);

      if (address == null)      throw new AssertionError();
      if (locale == null)       throw new AssertionError();

      this.recipient    = Recipient.from(getContext(), Address.fromSerialized(address), true);
      this.locale       = locale;

      getLoaderManager().initLoader(0, null, this);
    }
  }

  public static class MediaOverviewGalleryFragment
      extends MediaOverviewFragment<BucketedThreadMedia>
      implements MediaGalleryAdapter.ItemClickListener
  {

    private StickyHeaderGridLayoutManager gridManager;
    private ActionMode                    actionMode;
    private ActionModeCallback            actionModeCallback = new ActionModeCallback();

    private static int getColumnCount(@NonNull Resources resources) {
      if (resources.getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE) {
        int screenWidthDp = resources.getConfiguration().screenWidthDp;
        int portraitWidthDp = resources.getConfiguration().smallestScreenWidthDp;
        int portraitCols = resources.getInteger(R.integer.media_overview_cols);
        int targetColWidth = portraitWidthDp / portraitCols;
        return Math.max(portraitCols, screenWidthDp / targetColWidth);
      }
      return resources.getInteger(R.integer.media_overview_cols);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
      View view = inflater.inflate(R.layout.media_overview_gallery_fragment, container, false);

      this.recyclerView = ViewUtil.findById(view, R.id.media_grid);
      this.noMedia      = ViewUtil.findById(view, R.id.no_images);
      int columns = getColumnCount(getResources());
      this.gridManager  = new StickyHeaderGridLayoutManager(columns);

      this.recyclerView.setAdapter(new MediaGalleryAdapter(getContext(),
                                                           Glide.with(this),
                                                           new BucketedThreadMedia(getContext()),
                                                           locale,
                                                           this));
      GridSpaceItemDecoration itemDecoration = new GridSpaceItemDecoration(getContext(), R.dimen.item_offset);
      this.recyclerView.setLayoutManager(gridManager);
      this.recyclerView.addItemDecoration(itemDecoration);
      this.recyclerView.setHasFixedSize(true);

      return view;
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
      super.onConfigurationChanged(newConfig);
      if (gridManager != null) {
        int columns = getColumnCount(getResources());
        this.gridManager = new StickyHeaderGridLayoutManager(columns);
        this.recyclerView.setLayoutManager(gridManager);
      }
    }

    @Override
    public @NonNull Loader<BucketedThreadMedia> onCreateLoader(int i, Bundle bundle) {
      return new BucketedThreadMediaLoader(getContext(), recipient.getAddress());
    }

    @Override
    public void onLoadFinished(@NonNull Loader<BucketedThreadMedia> loader, BucketedThreadMedia bucketedThreadMedia) {
      ((MediaGalleryAdapter) recyclerView.getAdapter()).setMedia(bucketedThreadMedia);
      ((MediaGalleryAdapter) recyclerView.getAdapter()).notifyAllSectionsDataSetChanged();

      noMedia.setVisibility(recyclerView.getAdapter().getItemCount() > 0 ? View.GONE : View.VISIBLE);
      getActivity().invalidateOptionsMenu();
    }

    @Override
    public void onLoaderReset(@NonNull Loader<BucketedThreadMedia> cursorLoader) {
      ((MediaGalleryAdapter) recyclerView.getAdapter()).setMedia(new BucketedThreadMedia(getContext()));
    }

    @Override
    public void onMediaClicked(@NonNull MediaDatabase.MediaRecord mediaRecord) {
      if (actionMode != null) {
        handleMediaMultiSelectClick(mediaRecord);
      } else {
        handleMediaPreviewClick(mediaRecord);
      }
    }

    private void handleMediaMultiSelectClick(@NonNull MediaDatabase.MediaRecord mediaRecord) {
      MediaGalleryAdapter adapter = getListAdapter();

      adapter.toggleSelection(mediaRecord);
      if (adapter.getSelectedMediaCount() == 0) {
        actionMode.finish();
      } else {
        actionMode.setTitle(getString(R.string.messages_selected_count, adapter.getSelectedMediaCount()));
      }
    }

    //SetDataAndType
    ActivityResultLauncher resultLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result->{
      if (result.getResultCode() == Activity.RESULT_OK) {
        Bundle extras = new Bundle();
        assert result.getData() != null;
        extras.putParcelable(ConversationActivityV2.ADDRESS,result.getData().getParcelableExtra(ConversationActivityV2.ADDRESS));
        extras.putLong(ConversationActivityV2.THREAD_ID, result.getData().getLongExtra(ConversationActivityV2.THREAD_ID,-1));
        extras.putParcelable(ConversationActivityV2.URI,result.getData().getParcelableExtra(ConversationActivityV2.URI));
        Intent intent = new Intent();
        intent.putExtra(Intent.EXTRA_TEXT,result.getData().getCharSequenceExtra(Intent.EXTRA_TEXT));
        intent.putExtra(ConversationActivityV2.TYPE,result.getData().getStringExtra(ConversationActivityV2.TYPE));
        intent.putExtras(extras);
        requireActivity().setResult(RESULT_OK,intent);
        requireActivity().finish();
      }
    });

    private void handleMediaPreviewClick(@NonNull MediaDatabase.MediaRecord mediaRecord) {
      if (mediaRecord.getAttachment().getDataUri() == null) {
        return;
      }

      Context context = getContext();
      if (context == null) {
        return;
      }

      Intent intent = new Intent(context, MediaPreviewActivity.class);
      intent.putExtra(MediaPreviewActivity.DATE_EXTRA, mediaRecord.getDate());
      intent.putExtra(MediaPreviewActivity.SIZE_EXTRA, mediaRecord.getAttachment().getSize());
      intent.putExtra(MediaPreviewActivity.ADDRESS_EXTRA, recipient.getAddress());
      intent.putExtra(MediaPreviewActivity.OUTGOING_EXTRA, mediaRecord.isOutgoing());
      intent.putExtra(MediaPreviewActivity.LEFT_IS_RECENT_EXTRA, true);

      intent.setDataAndType(mediaRecord.getAttachment().getDataUri(), mediaRecord.getContentType());
      resultLauncher.launch(intent);
    }

    @Override
    public void onMediaLongClicked(MediaDatabase.MediaRecord mediaRecord) {
      if (actionMode == null) {
        ((MediaGalleryAdapter) recyclerView.getAdapter()).toggleSelection(mediaRecord);
        recyclerView.getAdapter().notifyDataSetChanged();

        enterMultiSelect();
      }
    }

    @SuppressWarnings("CodeBlock2Expr")
    @SuppressLint({"InlinedApi", "StaticFieldLeak"})
    private void handleSaveMedia(@NonNull Collection<MediaDatabase.MediaRecord> mediaRecords) {
      final Context context = requireContext();

      SaveAttachmentTask.showWarningDialog(context, mediaRecords.size(), () -> {
        Permissions.with(this)
                .request(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                .maxSdkVersion(Build.VERSION_CODES.P)
                .withPermanentDenialDialog(getString(R.string.MediaPreviewActivity_signal_needs_the_storage_permission_in_order_to_write_to_external_storage_but_it_has_been_permanently_denied))
                .onAnyDenied(() -> BChatToast.error(getContext(), R.string.MediaPreviewActivity_unable_to_write_to_external_storage_without_permission, Toast.LENGTH_LONG).show())
                .onAllGranted(() -> {
                  new ProgressDialogAsyncTask<Void, Void, List<SaveAttachmentTask.Attachment>>(
                          context,
                          R.string.MediaOverviewActivity_collecting_attachments,
                          R.string.please_wait) {
                    @Override
                    protected List<SaveAttachmentTask.Attachment> doInBackground(Void... params) {
                      List<SaveAttachmentTask.Attachment> attachments = new LinkedList<>();

                      for (MediaDatabase.MediaRecord mediaRecord : mediaRecords) {
                        if (mediaRecord.getAttachment().getDataUri() != null) {
                          attachments.add(new SaveAttachmentTask.Attachment(mediaRecord.getAttachment().getDataUri(),
                                  mediaRecord.getContentType(),
                                  mediaRecord.getDate(),
                                  mediaRecord.getAttachment().getFileName()));
                        }
                      }

                      return attachments;
                    }

                    @Override
                    protected void onPostExecute(List<SaveAttachmentTask.Attachment> attachments) {
                      super.onPostExecute(attachments);
                      SaveAttachmentTask saveTask = new SaveAttachmentTask(context, attachments.size());
                      saveTask.executeOnExecutor(THREAD_POOL_EXECUTOR,
                              attachments.toArray(new SaveAttachmentTask.Attachment[attachments.size()]));
                      actionMode.finish();
                      boolean containsIncoming = mediaRecords.parallelStream().anyMatch(m -> !m.isOutgoing());
                      if (containsIncoming) {
                        sendMediaSavedNotificationIfNeeded();
                      }
                    }
                  }.execute();
                })
                .execute();
        return Unit.INSTANCE;
      });
    }

    private void sendMediaSavedNotificationIfNeeded() {
      if (recipient.isGroupRecipient()) return;
      DataExtractionNotification message = new DataExtractionNotification(new DataExtractionNotification.Kind.MediaSaved(MnodeAPI.getNowWithOffset()));
      MessageSender.send(message, recipient.getAddress());
    }

    @SuppressLint("StaticFieldLeak")
    private void handleDeleteMedia(@NonNull Collection<MediaDatabase.MediaRecord> mediaRecords) {
      int recordCount       = mediaRecords.size();
      Resources res         = getContext().getResources();
      String confirmTitle   = res.getQuantityString(R.plurals.ConversationFragment_delete_selected_messages,
                                                    recordCount,
                                                    recordCount);
      String confirmMessage = res.getQuantityString(R.plurals.ConversationFragment_this_will_permanently_delete_all_n_selected_messages,
                                                    recordCount,
                                                    recordCount);

      // Revamp_2026: same confirmation popup as deleting selected messages in a chat
      // (ComposeMessageDialogFragment, destructive red "Delete" button).
      ComposeMessageDialogFragment.show(
              getChildFragmentManager(),
              confirmTitle,
              confirmMessage,
              getString(R.string.delete),
              getString(android.R.string.cancel),
              true,
              () -> {
                new ProgressDialogAsyncTask<MediaDatabase.MediaRecord, Void, Void>(getContext(),
                        R.string.MediaOverviewActivity_Media_delete_progress_title,
                        R.string.MediaOverviewActivity_Media_delete_progress_message)
                {
                  @Override
                  protected Void doInBackground(MediaDatabase.MediaRecord... records) {
                    if (records == null || records.length == 0) {
                      return null;
                    }

                    for (MediaDatabase.MediaRecord record : records) {
                      AttachmentUtil.deleteAttachment(getContext(), record.getAttachment());
                    }
                    return null;
                  }

                }.execute(mediaRecords.toArray(new MediaDatabase.MediaRecord[mediaRecords.size()]));
                return Unit.INSTANCE;
              },
              null
      );
    }

    private void handleSelectAllMedia() {
      getListAdapter().selectAllMedia();
      actionMode.setTitle(getString(R.string.messages_selected_count, getListAdapter().getSelectedMediaCount()));
    }

    private MediaGalleryAdapter getListAdapter() {
      return (MediaGalleryAdapter) recyclerView.getAdapter();
    }

    private void enterMultiSelect() {
      actionMode = ((AppCompatActivity) getActivity()).startSupportActionMode(actionModeCallback);
      ((MediaOverviewActivity) getActivity()).onEnterMultiSelect();
    }

    private class ActionModeCallback implements ActionMode.Callback {

      private int originalStatusBarColor;
      private boolean selectedStatus = false;

      @Override
      public boolean onCreateActionMode(ActionMode mode, Menu menu) {
        mode.getMenuInflater().inflate(R.menu.media_overview_context, menu);
        mode.setTitle(getString(R.string.messages_selected_count, 1));

        FragmentActivity activity = getActivity();
        if (activity == null) return false;
        Window window = activity.getWindow();
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
          originalStatusBarColor = window.getStatusBarColor();
          window.setStatusBarColor(ContextCompat.getColor(activity, R.color.action_mode_status_bar));
        }

        return true;
      }

      @Override
      public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
        return false;
      }

      @Override
      public boolean onActionItemClicked(ActionMode mode, MenuItem menuItem) {
        switch (menuItem.getItemId()) {
          case R.id.save:
            handleSaveMedia(getListAdapter().getSelectedMedia());
            return true;
          case R.id.delete:
            if(actionMode != null) {
              handleDeleteMedia(getListAdapter().getSelectedMedia());
              actionMode.finish();
            }
            return true;
          case R.id.select_all:

            //New Line
            if(selectedStatus && actionMode != null) {
              selectedStatus = false;
              menuItem.setIcon(R.drawable.ic_select_all);
              getListAdapter().clearSelection();
              actionMode.finish();
            }else {
              if(actionMode != null) {
                selectedStatus = true;
                menuItem.setIcon(R.drawable.ic_select_all_new);
                handleSelectAllMedia();
              }
            }

            //handleSelectAllMedia();
            return true;
        }
        return false;
      }

      @Override
      public void onDestroyActionMode(ActionMode mode) {
        //New Line
        selectedStatus = false;

        actionMode = null;
        getListAdapter().clearSelection();

        MediaOverviewActivity activity = ((MediaOverviewActivity) getActivity());
        if(activity == null) return;
        activity.onExitMultiSelect();
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
          activity.getWindow().setStatusBarColor(originalStatusBarColor);
        }
      }
    }
  }

  public static class MediaOverviewDocumentsFragment extends MediaOverviewFragment<Cursor> {

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
      View                  view    = inflater.inflate(R.layout.media_overview_documents_fragment, container, false);
      MediaDocumentsAdapter adapter = new MediaDocumentsAdapter(getContext(), null, locale);

      this.recyclerView  = ViewUtil.findById(view, R.id.recycler_view);
      this.noMedia       = ViewUtil.findById(view, R.id.no_documents);

      this.recyclerView.setAdapter(adapter);
      this.recyclerView.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false));
      this.recyclerView.addItemDecoration(new StickyHeaderDecoration(adapter, false, true));
      this.recyclerView.addItemDecoration(new DividerItemDecoration(getContext(), DividerItemDecoration.VERTICAL));

      return view;
    }

    @Override
    public @NonNull Loader<Cursor> onCreateLoader(int id, Bundle args) {
      return new ThreadMediaLoader(getContext(), recipient.getAddress(), false);
    }

    @Override
    public void onLoadFinished(@NonNull Loader<Cursor> loader, Cursor data) {
      ((CursorRecyclerViewAdapter)this.recyclerView.getAdapter()).changeCursor(data);
      getActivity().invalidateOptionsMenu();

      this.noMedia.setVisibility(data.getCount() > 0 ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onLoaderReset(@NonNull Loader<Cursor> loader) {
      ((CursorRecyclerViewAdapter)this.recyclerView.getAdapter()).changeCursor(null);
      getActivity().invalidateOptionsMenu();
    }
  }
}
