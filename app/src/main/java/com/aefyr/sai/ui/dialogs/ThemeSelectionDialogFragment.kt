package com.aefyr.sai.ui.dialogs

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.IntDef
import androidx.annotation.Nullable
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import com.aefyr.sai.R
import com.aefyr.sai.adapters.ThemeAdapter
import com.aefyr.sai.billing.BillingManager
import com.aefyr.sai.billing.DefaultBillingManager
import com.aefyr.sai.billing.DonationStatus
import com.aefyr.sai.ui.activities.DonateActivity
import com.aefyr.sai.ui.dialogs.base.BaseBottomSheetDialogFragment
import com.aefyr.sai.utils.Theme
import com.aefyr.sai.utils.Utils

class ThemeSelectionDialogFragment : BaseBottomSheetDialogFragment(), ThemeAdapter.OnThemeInteractionListener {

    @Retention(AnnotationRetention.SOURCE)
    @IntDef(flag = true, value = [MODE_APPLY, MODE_CHOOSE])
    annotation class Mode

    private lateinit var mBillingManager: BillingManager

    private var mMode: Int = MODE_APPLY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val args = getArguments()
        if (args != null) {
            mMode = args.getInt(EXTRA_MODE, MODE_APPLY)
        }

        mBillingManager = DefaultBillingManager.getInstance(requireContext())
    }

    @Nullable
    override fun onCreateContentView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val recyclerView = RecyclerView(requireContext())
        recyclerView.setOverScrollMode(RecyclerView.OVER_SCROLL_NEVER)
        return recyclerView
    }

    override fun onContentViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onContentViewCreated(view, savedInstanceState)

        setTitle(R.string.installer_select_theme)
        getPositiveButton().setVisibility(View.GONE)
        getNegativeButton().setOnClickListener { dismiss() }

        val recycler = view as RecyclerView
        recycler.setLayoutManager(StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL))

        val adapter = ThemeAdapter(requireContext())
        adapter.setThemes(Theme.getInstance(requireContext()).getThemes())
        adapter.setOnThemeInteractionListener(this)
        mBillingManager.getDonationStatus().observe(this) { donationStatus ->
            adapter.setDonationStatus(donationStatus)
        }
        recycler.setAdapter(adapter)

        revealBottomSheet()
    }

    override fun onThemeClicked(theme: Theme.ThemeDescriptor) {
        val donationStatus = mBillingManager.getDonationStatus().getValue()
        if (theme.isDonationRequired() && !donationStatus!!.unlocksThemes()) {
            DonateActivity.start(requireContext())
            return
        }

        when (mMode) {
            MODE_APPLY -> {
                Theme.getInstance(requireContext()).setConcreteTheme(theme)
                dismiss()
            }
            MODE_CHOOSE -> {
                val listener = Utils.getParentAs(this, OnThemeChosenListener::class.java)
                if (listener != null)
                    listener.onThemeChosen(getTag(), theme)

                dismiss()
            }
            else -> throw IllegalStateException("Unknown mode")
        }
    }

    fun interface OnThemeChosenListener {
        fun onThemeChosen(tag: String?, theme: Theme.ThemeDescriptor)
    }

    companion object {
        const val MODE_APPLY = 0
        const val MODE_CHOOSE = 1

        private const val EXTRA_MODE = "mode"

        /**
         * Same as newInstance(int) with MODE_APPLY
         */
        @JvmStatic
        fun newInstance(context: Context): ThemeSelectionDialogFragment {
            return newInstance(MODE_APPLY)
        }

        @JvmStatic
        fun newInstance(@Mode mode: Int): ThemeSelectionDialogFragment {
            val fragment = ThemeSelectionDialogFragment()

            val args = Bundle()
            args.putInt(EXTRA_MODE, mode)

            fragment.setArguments(args)

            return fragment
        }
    }
}
