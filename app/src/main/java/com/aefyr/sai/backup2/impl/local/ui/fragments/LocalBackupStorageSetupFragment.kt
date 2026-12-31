package com.aefyr.sai.backup2.impl.local.ui.fragments

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.lifecycle.ViewModelProvider
import com.aefyr.sai.R
import com.aefyr.sai.backup2.impl.local.ui.viewmodels.LocalBackupStorageSetupViewModel
import com.aefyr.sai.ui.dialogs.UriDirectoryPickerDialogFragment
import com.aefyr.sai.ui.fragments.SaiBaseFragment

class LocalBackupStorageSetupFragment : SaiBaseFragment(), UriDirectoryPickerDialogFragment.OnDirectoryPickedListener {
    private lateinit var mViewModel: LocalBackupStorageSetupViewModel

    protected override fun layoutId(): Int {
        return R.layout.fragment_local_backup_storage_setup
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mViewModel = ViewModelProvider(this).get(LocalBackupStorageSetupViewModel::class.java)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val selectDirButton = findViewById<Button>(R.id.button_lbs_select_dir)
        selectDirButton.setOnClickListener { selectBackupDir() }
        selectDirButton.requestFocus() //TV fix
    }

    private fun selectBackupDir() {
        UriDirectoryPickerDialogFragment.newInstance(requireContext()).show(getChildFragmentManager(), "backup_dir")
    }

    override fun onDirectoryPicked(tag: String?, dirUri: Uri) {
        if (tag == null)
            return

        when (tag) {
            "backup_dir" -> {
                mViewModel.setBackupDir(dirUri)
            }
        }
    }

    companion object {
        @JvmStatic
        fun newInstance(): LocalBackupStorageSetupFragment {
            return LocalBackupStorageSetupFragment()
        }
    }
}
