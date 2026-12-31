package com.aefyr.sai.ui.dialogs

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.aefyr.sai.R
import com.aefyr.sai.adapters.SplitApkSourceMetaAdapter
import com.aefyr.sai.installerx.resolver.urimess.UriHostFactory
import com.aefyr.sai.ui.dialogs.base.BaseBottomSheetDialogFragment
import com.aefyr.sai.utils.AlertsUtils
import com.aefyr.sai.utils.PermissionsUtils
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.utils.Utils
import com.aefyr.sai.view.ViewSwitcherLayout
import com.aefyr.sai.viewmodels.InstallerXDialogViewModel
import com.aefyr.sai.viewmodels.factory.InstallerXDialogViewModelFactory
import com.github.angads25.filepicker.model.DialogConfigs
import com.github.angads25.filepicker.model.DialogProperties
import java.io.File
import java.util.Collections

class InstallerXDialogFragment : BaseBottomSheetDialogFragment(), FilePickerDialogFragment.OnFilesSelectedListener, SimpleAlertDialogFragment.OnDismissListener {

    private lateinit var mViewModel: InstallerXDialogViewModel

    private lateinit var mHelper: PreferencesHelper

    private var mActionAfterGettingStoragePermissions: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val args = getArguments()

        var uriHostFactory: UriHostFactory? = null
        if (args != null) {
            val uriHostFactoryClass = args.getString(ARG_URI_HOST_FACTORY)
            if (uriHostFactoryClass != null) {
                try {
                    uriHostFactory = Class.forName(uriHostFactoryClass).getConstructor().newInstance() as UriHostFactory
                } catch (e: Exception) {
                    throw RuntimeException(e)
                }
            }
        }

        mHelper = PreferencesHelper.getInstance(requireContext())
        mViewModel = ViewModelProvider(this, InstallerXDialogViewModelFactory(requireContext(), uriHostFactory)).get(InstallerXDialogViewModel::class.java)

        if (args == null)
            return

        val apkSourceUri = args.getParcelable<Uri>(ARG_APK_SOURCE_URI)
        if (apkSourceUri != null)
            mViewModel.setApkSourceUris(Collections.singletonList(apkSourceUri))
    }

    @Nullable
    override fun onCreateContentView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.dialog_installerx, container, false)
    }

    override fun onContentViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onContentViewCreated(view, savedInstanceState)

        setTitle(R.string.installerx_dialog_title)
        getPositiveButton().setText(R.string.installerx_dialog_install)

        val viewSwitcher = view.findViewById<ViewSwitcherLayout>(R.id.container_dialog_installerx)

        val recycler = view.findViewById<RecyclerView>(R.id.rv_dialog_installerx_content)
        recycler.setLayoutManager(LinearLayoutManager(getContext()))
        recycler.getRecycledViewPool().setMaxRecycledViews(SplitApkSourceMetaAdapter.VH_TYPE_SPLIT_PART, 16)

        val adapter = SplitApkSourceMetaAdapter(mViewModel.getPartsSelection(), this, requireContext())
        recycler.setAdapter(adapter)

        getNegativeButton().setOnClickListener { dismiss() }
        getPositiveButton().setOnClickListener {
            mViewModel.enqueueInstallation()
            dismiss()
        }

        view.findViewById<View>(R.id.button_installerx_fp_internal).setOnClickListener { checkPermissionsAndPickFiles() }
        view.findViewById<View>(R.id.button_installerx_fp_saf).setOnClickListener { pickFilesWithSaf(false) }

        val warningTv = view.findViewById<TextView>(R.id.tv_installerx_warning)
        mViewModel.getState().observe(this) { state ->
            when (state) {
                InstallerXDialogViewModel.State.NO_DATA -> {
                    viewSwitcher.setShownView(R.id.container_installerx_no_data)
                    getPositiveButton().setVisibility(View.GONE)
                }
                InstallerXDialogViewModel.State.LOADING -> {
                    viewSwitcher.setShownView(R.id.container_installerx_loading)
                    getPositiveButton().setVisibility(View.GONE)
                }
                InstallerXDialogViewModel.State.LOADED -> {
                    viewSwitcher.setShownView(R.id.rv_dialog_installerx_content)
                    getPositiveButton().setVisibility(View.VISIBLE)
                }
                InstallerXDialogViewModel.State.WARNING -> {
                    viewSwitcher.setShownView(R.id.container_installerx_warning)
                    warningTv.setText(mViewModel.getWarning()!!.message())
                    getPositiveButton().setVisibility(if (mViewModel.getWarning()!!.canInstallAnyway()) View.VISIBLE else View.GONE)
                }
                InstallerXDialogViewModel.State.ERROR -> {
                    viewSwitcher.setShownView(R.id.container_installerx_error)
                    getPositiveButton().setVisibility(View.VISIBLE)
                }
            }
            revealBottomSheet()
        }

        mViewModel.getMeta().observe(this) { meta ->
            adapter.setMeta(meta)
            revealBottomSheet()
        }

        view.requestFocus() //TV fix
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)

        if (mViewModel.getState().getValue() == InstallerXDialogViewModel.State.LOADING)
            mViewModel.cancelParsing()
    }

    private fun checkPermissionsAndPickFiles() {
        if (!PermissionsUtils.checkAndRequestStoragePermissions(this)) {
            mActionAfterGettingStoragePermissions = PICK_WITH_INTERNAL_FILEPICKER
            return
        }


        val properties = DialogProperties()
        properties.selection_mode = DialogConfigs.MULTI_MODE
        properties.selection_type = DialogConfigs.FILE_SELECT
        properties.root = Environment.getExternalStorageDirectory()
        properties.offset = File(mHelper.getHomeDirectory())
        properties.extensions = arrayOf("zip", "apks", "xapk", "apk", "apkm")
        properties.sortBy = mHelper.getFilePickerSortBy()
        properties.sortOrder = mHelper.getFilePickerSortOrder()

        FilePickerDialogFragment.newInstance(null, getString(R.string.installer_pick_apks), properties).show(getChildFragmentManager(), "dialog_files_picker")
    }

    private fun pickFilesWithSaf(ignorePermissions: Boolean) {
        if (Utils.apiIsAtLeast(30) && !ignorePermissions) {
            if (requireContext().checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                SimpleAlertDialogFragment.newInstance(requireContext(), R.string.warning, R.string.installerx_thank_you_scoped_storage_very_cool).show(getChildFragmentManager(), DIALOG_TAG_Q_SAF_WARNING)
                return
            }
        }

        val getContentIntent = Intent(Intent.ACTION_GET_CONTENT)
        getContentIntent.setType("*/*")
        getContentIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        getContentIntent.putExtra(Intent.EXTRA_LOCAL_ONLY, true)
        getContentIntent.addCategory(Intent.CATEGORY_OPENABLE)
        startActivityForResult(Intent.createChooser(getContentIntent, getString(R.string.installer_pick_apks)), REQUEST_CODE_GET_FILES)

    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == PermissionsUtils.REQUEST_CODE_STORAGE_PERMISSIONS) {
            val permissionsGranted = !(grantResults.isEmpty() || grantResults[0] == PackageManager.PERMISSION_DENIED)

            when (mActionAfterGettingStoragePermissions) {
                PICK_WITH_INTERNAL_FILEPICKER -> {
                    if (!permissionsGranted)
                        AlertsUtils.showAlert(this, R.string.error, R.string.permissions_required_storage)
                    else
                        checkPermissionsAndPickFiles()
                }
                PICK_WITH_SAF -> {
                    pickFilesWithSaf(true)
                }
            }
        }

    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_CODE_GET_FILES) {
            if (resultCode != Activity.RESULT_OK || data == null)
                return

            val dataUri = data.getData()
            if (dataUri != null) {
                mViewModel.setApkSourceUris(Collections.singletonList(dataUri))
                return
            }

            val clipData = data.getClipData()
            if (clipData != null) {
                val apkUris: MutableList<Uri> = ArrayList(clipData.getItemCount())

                for (i in 0 until clipData.getItemCount())
                    apkUris.add(clipData.getItemAt(i).getUri())

                mViewModel.setApkSourceUris(apkUris)
            }
        }
    }

    override fun onFilesSelected(tag: String?, files: List<File>) {
        mViewModel.setApkSourceFiles(files)
    }

    override fun onDialogDismissed(dialogTag: String) {
        when (dialogTag) {
            DIALOG_TAG_Q_SAF_WARNING -> {
                mActionAfterGettingStoragePermissions = PICK_WITH_SAF
                if (PermissionsUtils.checkAndRequestStoragePermissions(this)) {
                    pickFilesWithSaf(false)
                }
            }
        }
    }

    companion object {
        /**
         * Create an instance of InstallerXDialogFragment with given apk source uri and UriHostFactory class.
         * If `apkSourceUri` is null, dialog will let user pick apk source file.
         * If `uriHostFactoryClass` is null, [com.aefyr.sai.installerx.resolver.urimess.impl.AndroidUriHost] will be used.
         *
         * @param apkSourceUri
         * @param uriHostFactoryClass
         * @return
         */
        @JvmStatic
        fun newInstance(apkSourceUri: Uri?, uriHostFactoryClass: Class<out UriHostFactory>?): InstallerXDialogFragment {
            val args = Bundle()
            if (apkSourceUri != null)
                args.putParcelable(ARG_APK_SOURCE_URI, apkSourceUri)

            if (uriHostFactoryClass != null)
                args.putString(ARG_URI_HOST_FACTORY, uriHostFactoryClass.getCanonicalName())

            val fragment = InstallerXDialogFragment()
            fragment.setArguments(args)

            return fragment
        }

        private const val REQUEST_CODE_GET_FILES = 337

        private const val ARG_APK_SOURCE_URI = "apk_source_uri"
        private const val ARG_URI_HOST_FACTORY = "uri_host_factory"

        private const val PICK_WITH_INTERNAL_FILEPICKER = 0
        private const val PICK_WITH_SAF = 1

        private const val DIALOG_TAG_Q_SAF_WARNING = "q_saf_warning"
    }
}
