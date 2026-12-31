package com.aefyr.sai.ui.dialogs

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView

import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView

import com.aefyr.sai.R
import com.aefyr.sai.adapters.BackupNameFormatBuilderPartsAdapter
import com.aefyr.sai.model.backup.BackupNameFormatBuilder
import com.aefyr.sai.ui.dialogs.base.BaseBottomSheetDialogFragment
import com.aefyr.sai.utils.BackupNameFormat
import com.aefyr.sai.utils.Utils
import com.aefyr.sai.viewmodels.NameFormatBuilderViewModel
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent

import java.util.ArrayList
import java.util.Arrays

class NameFormatBuilderDialogFragment : BaseBottomSheetDialogFragment() {

    private lateinit var mViewModel: NameFormatBuilderViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val format = requireArguments().getString(EXTRA_FORMAT)

        mViewModel = ViewModelProvider(this, NameFormatBuilderViewModel.Factory(requireContext(), format!!)).get(NameFormatBuilderViewModel::class.java)
    }

    protected override fun onCreateContentView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.dialog_name_format_builder, container, false)
    }

    protected override fun onContentViewCreated(view: View, savedInstanceState: Bundle?) {
        revealBottomSheet()
        setTitle(R.string.name_format_builder_title)

        getNegativeButton().setOnClickListener { dismiss() }
        getPositiveButton().setOnClickListener {
            deliverFormatAndDismiss(mViewModel.getFormat().getValue()!!.build())
        }

        val recycler = view.findViewById<RecyclerView>(R.id.rv_name_builder)

        val layoutManager = FlexboxLayoutManager(requireContext(), FlexDirection.ROW, FlexWrap.WRAP)
        layoutManager.setJustifyContent(JustifyContent.SPACE_AROUND)
        recycler.setLayoutManager(layoutManager)

        val adapter = BackupNameFormatBuilderPartsAdapter(mViewModel.getSelection(), this, requireContext())
        adapter.setData(ArrayList(Arrays.asList(*BackupNameFormatBuilder.Part.values())))
        recycler.setAdapter(adapter)

        val preview = view.findViewById<TextView>(R.id.tv_name_builder_sample)

        mViewModel.getSelection().asLiveData().observe(this) { selection -> getPositiveButton().setEnabled(selection.hasSelection()) }
        mViewModel.getFormat().observe(this) { format ->
            preview.setText(if (format.getParts().isEmpty()) getString(R.string.name_format_builder_preview_empty) else getString(R.string.name_format_builder_preview, BackupNameFormat.format(format.build(), mViewModel.getOwnMeta())))
        }
    }

    private fun deliverFormatAndDismiss(format: String) {
        val listener = Utils.getParentAs(this, OnFormatBuiltListener::class.java)
        if (listener != null)
            listener.onFormatBuilt(getTag(), format)

        dismiss()
    }

    interface OnFormatBuiltListener {

        fun onFormatBuilt(tag: String?, format: String)

    }

    companion object {
        private const val EXTRA_FORMAT = "format"

        @JvmStatic
        fun newInstance(format: String?): NameFormatBuilderDialogFragment {
            val fragment = NameFormatBuilderDialogFragment()

            val args = Bundle()
            args.putString(EXTRA_FORMAT, format)

            fragment.setArguments(args)
            return fragment
        }
    }
}
