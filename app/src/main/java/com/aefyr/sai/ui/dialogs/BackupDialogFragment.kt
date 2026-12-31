package com.aefyr.sai.ui.dialogs

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Switch

import androidx.annotation.Nullable
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

import com.aefyr.sai.R
import com.aefyr.sai.adapters.BackupSplitPartsAdapter
import com.aefyr.sai.model.common.PackageMeta
import com.aefyr.sai.ui.dialogs.base.BaseBottomSheetDialogFragment
import com.aefyr.sai.view.ViewSwitcherLayout
import com.aefyr.sai.viewmodels.BackupDialogViewModel

class BackupDialogFragment : BaseBottomSheetDialogFragment() {

    private lateinit var mPackage: PackageMeta
    private lateinit var mViewModel: BackupDialogViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mViewModel = ViewModelProvider(this).get(BackupDialogViewModel::class.java)

        val args = getArguments()
        if (args == null)
            return
        mPackage = requireNotNull(args.getParcelable<PackageMeta>(ARG_PACKAGE))

        if (savedInstanceState == null)
            mViewModel.setPackage(mPackage)
    }

    @Nullable
    override fun onCreateContentView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.dialog_backup, container, false)
    }

    override fun onContentViewCreated(view: View, savedInstanceState: Bundle?) {
        setTitle(R.string.backup_dialog_title)

        val enqueueButton = getPositiveButton()
        enqueueButton.setText(R.string.backup_enqueue)
        enqueueButton.setOnClickListener { v ->
            mViewModel.enqueueBackup()
            dismiss()
        }

        val cancelButton = getNegativeButton()
        cancelButton.setOnClickListener { v -> dismiss() }

        val partsRecycler = view.findViewById<RecyclerView>(R.id.rv_backup_dialog)
        partsRecycler.setLayoutManager(LinearLayoutManager(getContext()))

        val adapter = BackupSplitPartsAdapter(mViewModel.getSelection(), this, requireContext())
        partsRecycler.setAdapter(adapter)

        val viewSwitcher = view.findViewById<ViewSwitcherLayout>(R.id.container_backup_dialog)

        mViewModel.getLoadingState().observe(this) { state ->
            when (state) {
                BackupDialogViewModel.LoadingState.EMPTY,
                BackupDialogViewModel.LoadingState.LOADING -> {
                    viewSwitcher.setShownView(R.id.container_backup_dialog_loading)
                    enqueueButton.setVisibility(View.GONE)
                }
                BackupDialogViewModel.LoadingState.LOADED -> {
                    viewSwitcher.setShownView(R.id.container_backup_dialog_config)
                    enqueueButton.setVisibility(View.VISIBLE)
                }
                BackupDialogViewModel.LoadingState.FAILED -> {
                    viewSwitcher.setShownView(R.id.container_backup_dialog_error)
                    enqueueButton.setVisibility(View.GONE)
                }
            }
        }
        mViewModel.getSplitParts().observe(this) { parts ->
            adapter.setData(parts)
            revealBottomSheet()
        }
        mViewModel.getSelection().asLiveData().observe(this) { selection ->
            enqueueButton.setEnabled(selection.hasSelection())
        }


        val apkExportContainer = view.findViewById<ViewGroup>(R.id.container_backup_dialog_apk_export)
        val apkExportSwitch = view.findViewById<Switch>(R.id.switch_backup_dialog_apk_export)

        apkExportContainer.setOnClickListener { v ->
            mViewModel.setApkExportEnabled(!(mViewModel.getIsApkExportEnabled().getValue()!!))
        }

        mViewModel.getIsApkExportOptionAvailable().observe(this) { available ->
            apkExportContainer.setVisibility(if (available == true) View.VISIBLE else View.GONE)
        }
        mViewModel.getIsApkExportEnabled().observe(this) { apkExportEnabled ->
            apkExportSwitch.setChecked(apkExportEnabled == true)
        }
    }

    companion object {
        private const val ARG_PACKAGE = "package"

        @JvmStatic
        fun newInstance(packageMeta: PackageMeta): BackupDialogFragment {
            val args = Bundle()
            args.putParcelable(ARG_PACKAGE, packageMeta)

            val fragment = BackupDialogFragment()
            fragment.setArguments(args)
            return fragment
        }
    }
}
