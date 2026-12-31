package com.aefyr.sai.ui.dialogs.base

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView

import androidx.annotation.StringRes

import com.aefyr.sai.R
import com.aefyr.sai.utils.Theme
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

open class BaseBottomSheetDialogFragment : BottomSheetDialogFragment() {

    private var mDialog: BottomSheetDialog? = null

    private var mPositiveButton: Button? = null
    private var mNegativeButton: Button? = null

    @SuppressLint("InflateParams")
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = BottomSheetDialog(requireContext(), if (Theme.getInstance(requireContext()).getCurrentTheme().isDark()) R.style.SAIBottomSheetDialog_Backup else R.style.SAIBottomSheetDialog_Backup_Light)
        mDialog = dialog

        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_bottom_sheet_base, null)
        mPositiveButton = dialogView.findViewById(R.id.button_bottom_sheet_dialog_base_ok)
        mNegativeButton = dialogView.findViewById(R.id.button_bottom_sheet_dialog_base_cancel)
        dialog.setContentView(dialogView)

        val container = dialogView.findViewById<FrameLayout>(R.id.container_bottom_sheet_dialog_base_content)
        val contentView = onCreateContentView(LayoutInflater.from(requireContext()), container, savedInstanceState)
        if (contentView != null) {
            onContentViewCreated(contentView, savedInstanceState)
            container.addView(contentView)
        }

        return dialog
    }

    final override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return super.onCreateView(inflater, container, savedInstanceState)
    }

    final override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
    }

    @Suppress("unused", "UNUSED_PARAMETER")
    protected open fun onCreateContentView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return null
    }

    @Suppress("unused", "UNUSED_PARAMETER")
    protected open fun onContentViewCreated(view: View, savedInstanceState: Bundle?) {

    }

    protected open fun getPositiveButton(): Button {
        return mPositiveButton!!
    }

    protected open fun getNegativeButton(): Button {
        return mNegativeButton!!
    }

    open fun setTitle(@StringRes title: Int) {
        setTitle(getString(title))
    }

    open fun setTitle(title: CharSequence) {
        (mDialog!!.findViewById<TextView>(R.id.tv_bottom_sheet_dialog_base_title)!!).text = title
    }

    protected open fun revealBottomSheet() {
        val bottomSheet = mDialog!!.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)!!
        val bottomSheetBehavior = BottomSheetBehavior.from(bottomSheet)
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED)
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)

        val parent: Any = parentFragment ?: requireActivity()

        val tag = getTag()
        if (parent is OnDismissListener && tag != null)
            parent.onDialogDismissed(tag)

    }

    fun interface OnDismissListener {

        fun onDialogDismissed(dialogTag: String)

    }
}
