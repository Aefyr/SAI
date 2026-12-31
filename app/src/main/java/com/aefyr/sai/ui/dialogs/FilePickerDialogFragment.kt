package com.aefyr.sai.ui.dialogs

import android.app.Dialog
import android.content.Context
import android.os.Bundle

import androidx.annotation.NonNull
import androidx.fragment.app.DialogFragment

import com.aefyr.sai.utils.Theme
import com.github.angads25.filepicker.model.DialogProperties
import com.github.angads25.filepicker.view.FilePickerDialog

import java.io.File

class FilePickerDialogFragment : DialogFragment() {

    interface OnFilesSelectedListener {
        fun onFilesSelected(tag: String?, files: List<File>)
    }

    private var mListener: OnFilesSelectedListener? = null

    private var mTag: String? = null
    private var mTitle: String? = "Select files"
    private val mDialogProperties: DialogProperties = DialogProperties()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val args = getArguments()
        if (args == null)
            return

        mTag = args.getString(ARG_TAG)
        mTitle = args.getString(ARG_TITLE)

        mDialogProperties.selection_mode = args.getInt(ARG_SELECTION_MODE, mDialogProperties.selection_mode)
        mDialogProperties.selection_type = args.getInt(ARG_SELECTION_TYPE, mDialogProperties.selection_type)
        mDialogProperties.root = File(args.getString(ARG_ROOT_FOLDER, mDialogProperties.root.getAbsolutePath()))
        mDialogProperties.offset = File(args.getString(ARG_STARTING_FOLDER, mDialogProperties.offset.getAbsolutePath()))
        mDialogProperties.error_dir = File(args.getString(ARG_ERROR_FOLDER, mDialogProperties.error_dir.getAbsolutePath()))
        mDialogProperties.extensions = args.getStringArray(ARG_EXTENSIONS)
        mDialogProperties.sortBy = args.getInt(ARG_SORT_BY, mDialogProperties.sortBy)
        mDialogProperties.sortOrder = args.getInt(ARG_SORT_ORDER, mDialogProperties.sortOrder)
    }

    @NonNull
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = FilePickerDialog(getContext(), mDialogProperties, Theme.getInstance(requireContext()).getCurrentTheme().getTheme())
        dialog.setDialogSelectionListener { files ->
            val listener = mListener ?: return@setDialogSelectionListener

            val selectedFiles = ArrayList<File>(files.size)

            for (file in files)
                selectedFiles.add(File(file))

            listener.onFilesSelected(mTag, selectedFiles)
        }
        dialog.setTitle(mTitle)
        return dialog
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        try {
            if (getParentFragment() != null)
                mListener = getParentFragment() as OnFilesSelectedListener
            else
                mListener = getActivity() as OnFilesSelectedListener
        } catch (e: Exception) {
            throw IllegalStateException("Activity/Fragment that uses FilePickerDialogFragment must implement FilePickerDialogFragment.OnFilesSelectedListener")
        }
    }

    override fun onDetach() {
        super.onDetach()
        mListener = null
    }

    companion object {
        private const val ARG_TAG = "tag"
        private const val ARG_TITLE = "title"
        private const val ARG_SELECTION_MODE = "selection_mode"
        private const val ARG_SELECTION_TYPE = "selection_type"
        private const val ARG_ROOT_FOLDER = "root"
        private const val ARG_STARTING_FOLDER = "start"
        private const val ARG_ERROR_FOLDER = "error"
        private const val ARG_EXTENSIONS = "extensions"
        private const val ARG_SORT_BY = "sort_by"
        private const val ARG_SORT_ORDER = "sort_order"

        @JvmStatic
        fun newInstance(tag: String?, title: String, properties: DialogProperties): FilePickerDialogFragment {
            val fragment = FilePickerDialogFragment()

            val args = Bundle()
            args.putString(ARG_TAG, tag)
            args.putString(ARG_TITLE, title)
            args.putInt(ARG_SELECTION_MODE, properties.selection_mode)
            args.putInt(ARG_SELECTION_TYPE, properties.selection_type)
            args.putString(ARG_ROOT_FOLDER, properties.root.getAbsolutePath())
            args.putString(ARG_STARTING_FOLDER, properties.offset.getAbsolutePath())
            args.putString(ARG_ERROR_FOLDER, properties.error_dir.getAbsolutePath())
            args.putStringArray(ARG_EXTENSIONS, properties.extensions)
            args.putInt(ARG_SORT_BY, properties.sortBy)
            args.putInt(ARG_SORT_ORDER, properties.sortOrder)
            //properties.
            //args.putInt(ARG_SORT_BY, properties.);

            fragment.setArguments(args)

            return fragment
        }
    }
}
