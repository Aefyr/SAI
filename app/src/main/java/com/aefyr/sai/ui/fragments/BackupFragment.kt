package com.aefyr.sai.ui.fragments

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView

import androidx.appcompat.widget.PopupMenu
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentContainerView
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

import com.aefyr.flexfilter.builtin.DefaultFilterConfigViewHolderFactory
import com.aefyr.flexfilter.config.core.ComplexFilterConfig
import com.aefyr.flexfilter.ui.FilterDialog
import com.aefyr.sai.R
import com.aefyr.sai.adapters.BackupPackagesAdapter
import com.aefyr.sai.adapters.selection.Selection
import com.aefyr.sai.backup2.BackupApp
import com.aefyr.sai.ui.activities.BackupManageAppActivity
import com.aefyr.sai.ui.activities.BackupSettingsActivity
import com.aefyr.sai.ui.dialogs.BatchBackupDialogFragment
import com.aefyr.sai.ui.dialogs.DonationSuggestionDialogFragment
import com.aefyr.sai.ui.dialogs.OneTimeWarningDialogFragment
import com.aefyr.sai.ui.dialogs.SimpleAlertDialogFragment
import com.aefyr.sai.ui.recycler.RecyclerPaddingDecoration
import com.aefyr.sai.utils.MathUtils
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.utils.PreferencesKeys
import com.aefyr.sai.utils.Utils
import com.aefyr.sai.viewmodels.BackupViewModel
import com.google.android.material.button.MaterialButton

import java.util.ArrayList
import java.util.Locale

class BackupFragment : SaiBaseFragment(), BackupPackagesAdapter.OnItemInteractionListener, FilterDialog.OnApplyConfigListener, SharedPreferences.OnSharedPreferenceChangeListener, BatchBackupDialogFragment.OnBatchBackupEnqueuedListener {

    private lateinit var mViewModel: BackupViewModel

    private lateinit var mAdapter: BackupPackagesAdapter

    private lateinit var mSearchBar: CardView
    private var mSearchBarOffset = 0
    private var mSearchBarScrollResponsePaused = false

    private var mFocusedItemIndex = -1

    private var mStorageConfigFragment: Fragment? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mViewModel = ViewModelProvider(this)[BackupViewModel::class.java]


        val recyclerView: RecyclerView = findViewById(R.id.rv_packages)
        recyclerView.setLayoutManager(LinearLayoutManager(context))
        val padding = requireContext().resources.getDimensionPixelSize(R.dimen.backup_recycler_top_bottom_padding)
        recyclerView.addItemDecoration(RecyclerPaddingDecoration(0, padding, 0, padding))

        recyclerView.recycledViewPool.setMaxRecycledViews(0, 24)

        mAdapter = BackupPackagesAdapter(mViewModel.getSelection(), getViewLifecycleOwner(), requireContext())
        mAdapter.setInteractionListener(this)
        recyclerView.setAdapter(mAdapter)

        setupToolbar()

        findViewById<View>(R.id.button_backup_action).setOnClickListener { _ ->
            val selection: Selection<String> = mViewModel.getSelection()
            if (!selection.hasSelection()) {
                FilterDialog.newInstance(getString(R.string.backup_filter), mViewModel.getRawFilterConfig(), DefaultFilterConfigViewHolderFactory::class.java).show(getChildFragmentManager(), null)
            } else {
                BatchBackupDialogFragment.newInstance(ArrayList<String>(mViewModel.getSelection().getSelectedKeys())).show(getChildFragmentManager(), null)
            }
        }

        invalidateAppFeaturesVisibility()
        mViewModel.getPackages().observe(getViewLifecycleOwner()) { apps -> mAdapter.setData(apps) }

        val indexingOverlay: ViewGroup = findViewById(R.id.overlay_backup_indexing)
        val indexingProgressBar: ProgressBar = findViewById(R.id.progress_backup_indexing)
        val indexingStatusText: TextView = findViewById(R.id.tv_backup_indexing_status)
        mViewModel.getIndexingStatus().observe(getViewLifecycleOwner()) { status ->
            if (status.isInProgress()) {
                indexingOverlay.visibility = View.VISIBLE
                indexingStatusText.text =
                    getString(R.string.backup_indexing, status.progress(), status.goal())

                indexingProgressBar.setMax(status.goal())
                indexingProgressBar.progress = status.progress()

            } else {
                indexingOverlay.visibility = View.GONE
            }
        }

        mStorageConfigFragment = getChildFragmentManager().findFragmentByTag(FRAGMENT_TAG_DEFAULT_STORAGE_SETUP)
        val storageConfigOverlay: FragmentContainerView = findViewById(R.id.fragment_container_backup_storage_setup)
        mViewModel.getDefaultStorageProvider().getIsSetupLiveData().observe(getViewLifecycleOwner()) { isConfigured ->
            if (isConfigured == true) {
                storageConfigOverlay.visibility = View.GONE

                val storageConfigFragment = mStorageConfigFragment
                if (storageConfigFragment != null) {
                    getChildFragmentManager().beginTransaction()
                            .remove(storageConfigFragment)
                            .commitNow()

                    mStorageConfigFragment = null
                }

                OneTimeWarningDialogFragment.showIfNeeded(requireContext(), getChildFragmentManager(), R.string.help, R.string.backup_warning, "backup_faq")
            } else {
                storageConfigOverlay.visibility = View.VISIBLE

                if (mStorageConfigFragment == null) {
                    val storageConfigFragment = mViewModel.getDefaultStorageProvider().createSetupFragment()
                    mStorageConfigFragment = storageConfigFragment

                    getChildFragmentManager().beginTransaction()
                            .add(R.id.fragment_container_backup_storage_setup, storageConfigFragment, FRAGMENT_TAG_DEFAULT_STORAGE_SETUP)
                            .commitNow()
                }
            }
        }


        PreferencesHelper.getInstance(requireContext()).getPrefs().registerOnSharedPreferenceChangeListener(this)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        PreferencesHelper.getInstance(requireContext()).getPrefs().unregisterOnSharedPreferenceChangeListener(this)
    }

    private var mViewStateRestored = false

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        mViewStateRestored = true
    }

    private fun setupToolbar() {
        //Search
        val editTextSearch: EditText = findViewById(R.id.et_search)
        editTextSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {

            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {

            }

            override fun afterTextChanged(s: Editable?) {
                if (mViewStateRestored)
                    mViewModel.search(s.toString())
            }
        })

        findViewById<View>(R.id.ib_backup_search_more).setOnClickListener { v ->
            val popupMenu = PopupMenu(requireContext(), v)
            popupMenu.menuInflater.inflate(R.menu.backup_fragment, popupMenu.menu)

            popupMenu.setOnMenuItemClickListener { menuItem ->
                val itemId = menuItem.itemId
                when (itemId) {
                    R.id.menu_export_all_split_apks -> {
                        exportAllSplitApks()
                    }
                    R.id.menu_backup_help -> {
                        SimpleAlertDialogFragment.newInstance(
                            requireContext(),
                            R.string.help,
                            R.string.backup_warning
                        ).show(getChildFragmentManager(), null)
                    }
                    R.id.menu_backup_reindex -> {
                        mViewModel.reindexBackups()
                    }
                    R.id.menu_backup_settings -> {
                        startActivity(Intent(requireContext(), BackupSettingsActivity::class.java))
                    }
                }
                true
            }

            popupMenu.show()
        }

        //Selection
        findViewById<View>(R.id.ib_backup_toolbar_action).setOnClickListener { _ ->
            if (mViewModel.getSelection().hasSelection())
                mViewModel.getSelection().clear()
        }
        findViewById<View>(R.id.ib_backup_select_all).setOnClickListener { _ -> mViewModel.selectAllApps() }

        //Selection/Search switching
        mSearchBar = findViewById(R.id.card_search)
        val searchBarContainer: View = findViewById(R.id.container_backup_search_bar)
        val selectionBarContainer: View = findViewById(R.id.container_backup_selection_bar)
        val selectionStatus: TextView = findViewById(R.id.tv_backup_selection_status)

        val toolbarActionButton: ImageButton = findViewById(R.id.ib_backup_toolbar_action)

        val actionButton: MaterialButton = findViewById(R.id.button_backup_action)
        mViewModel.getSelection().asLiveData().observe(getViewLifecycleOwner()) { selection ->
            if (selection.hasSelection()) {
                searchBarContainer.visibility = View.GONE
                selectionBarContainer.visibility = View.VISIBLE

                selectionStatus.text = String.format(Locale.getDefault(), "%d", selection.size())

                actionButton.setText(R.string.backup_enqueue)
                actionButton.setIconResource(R.drawable.ic_backup_enqueue)

                toolbarActionButton.isClickable = true
                toolbarActionButton.setImageResource(R.drawable.ic_clear_selection)
                toolbarActionButton.setColorFilter(Utils.getThemeColor(requireContext(), androidx.appcompat.R.attr.colorAccent))

                mSearchBarScrollResponsePaused = true
                mSearchBarOffset = 0
                mSearchBar.animate()
                        .setDuration(200)
                        .translationY(mSearchBarOffset.toFloat())
                        .start()
            } else {
                searchBarContainer.visibility = View.VISIBLE
                selectionBarContainer.visibility = View.GONE

                selectionStatus.text = "0"

                actionButton.setText(R.string.backup_filter)
                actionButton.setIconResource(R.drawable.ic_filter)

                toolbarActionButton.isClickable = false
                toolbarActionButton.setImageResource(R.drawable.ic_search)
                toolbarActionButton.setColorFilter(Utils.getThemeColor(requireContext(), android.R.attr.textColorSecondary))

                mSearchBarScrollResponsePaused = false
                mSearchBar.clearAnimation()
            }
        }

        //Hide on scroll
        if (!Utils.isTv(requireContext())) {
            val recyclerView: RecyclerView = findViewById(R.id.rv_packages)
            recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    if (mSearchBarScrollResponsePaused)
                        return

                    mSearchBarOffset = if (dy == 0)
                        0
                    else
                        MathUtils.clamp(mSearchBarOffset - dy, -mSearchBar.height, 0)

                    mSearchBar.translationY = mSearchBarOffset.toFloat()
                }

                override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                    if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                        if (mSearchBarScrollResponsePaused)
                            return

                        if (mSearchBarOffset != 0 && mSearchBarOffset != -mSearchBar.height)
                            recyclerView.smoothScrollBy(0, mSearchBarOffset - MathUtils.closest(mSearchBarOffset, 0, -mSearchBar.height))
                    }

                }
            })
        } else {
            val recyclerView: RecyclerView = findViewById(R.id.rv_packages)
            recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                    if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                        val yOffset = recyclerView.computeVerticalScrollOffset()
                        if (mFocusedItemIndex == 0 && yOffset != 0) {
                            recyclerView.smoothScrollBy(0, -yOffset)
                        } else if (mFocusedItemIndex == mAdapter.itemCount - 1) {
                            recyclerView.smoothScrollToPosition(mAdapter.itemCount - 1)
                        }
                    }

                }
            })
        }
    }

    private fun exportAllSplitApks() {
        BatchBackupDialogFragment.newInstance().show(getChildFragmentManager(), null)
    }

    private fun invalidateAppFeaturesVisibility() {
        if (PreferencesHelper.getInstance(requireContext()).shouldShowAppFeatures()) {
            mViewModel.getBackupFilterConfig().observe(getViewLifecycleOwner()) { config -> mAdapter.setFilterConfig(config, false) }
            mAdapter.setFilterConfig(mViewModel.getBackupFilterConfig().getValue(), true)
        } else {
            mViewModel.getBackupFilterConfig().removeObservers(getViewLifecycleOwner())
            mAdapter.setFilterConfig(null, true)
        }
    }

    override fun layoutId(): Int {
        return R.layout.fragment_backup
    }

    override fun onBackupButtonClicked(backupApp: BackupApp) {
        BackupManageAppActivity.start(requireContext(), backupApp.packageMeta().packageName)
    }

    override fun onItemFocusChanged(hasFocus: Boolean, index: Int) {
        if (hasFocus)
            mFocusedItemIndex = index
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (hidden)
            Utils.hideKeyboard(this)
    }

    override fun onApplyConfig(config: ComplexFilterConfig) {
        mViewModel.applyFilterConfig(config)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
        if (PreferencesKeys.SHOW_APP_FEATURES == key) {
            invalidateAppFeaturesVisibility()
        }
    }

    override fun onBatchBackupEnqueued() {
        mViewModel.getSelection().clear()
        DonationSuggestionDialogFragment.showIfNeeded(requireContext(), getChildFragmentManager())
    }

    companion object {
        private const val FRAGMENT_TAG_DEFAULT_STORAGE_SETUP = "default_storage_setup"
    }
}
