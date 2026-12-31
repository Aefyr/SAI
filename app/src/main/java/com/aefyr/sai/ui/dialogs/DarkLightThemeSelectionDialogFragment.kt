package com.aefyr.sai.ui.dialogs

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup

import androidx.annotation.IntDef
import androidx.annotation.Nullable
import androidx.lifecycle.ViewModelProvider

import com.aefyr.sai.R
import com.aefyr.sai.ui.dialogs.base.BaseBottomSheetDialogFragment
import com.aefyr.sai.utils.Theme
import com.aefyr.sai.utils.Utils
import com.aefyr.sai.view.ThemeView
import com.aefyr.sai.viewmodels.DarkLightThemeSelectionViewModel

class DarkLightThemeSelectionDialogFragment : BaseBottomSheetDialogFragment(), ThemeSelectionDialogFragment.OnThemeChosenListener {

    @IntDef(flag = true, value = [MODE_APPLY, MODE_CHOOSE])
    annotation class Mode

    private var mMode = MODE_CHOOSE

    private lateinit var mViewModel: DarkLightThemeSelectionViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val args = getArguments()
        if (args != null) {
            mMode = args.getInt(EXTRA_MODE, MODE_CHOOSE)
        }

        mViewModel = ViewModelProvider(this).get(DarkLightThemeSelectionViewModel::class.java)
    }

    @Nullable
    override fun onCreateContentView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.dialog_dark_light_theme_selection, container, false)
    }

    override fun onContentViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onContentViewCreated(view, savedInstanceState)

        setTitle(R.string.auto_theme_title)

        getNegativeButton().setOnClickListener { v -> dismiss() }
        getPositiveButton().setOnClickListener { v ->
            if (mMode == MODE_CHOOSE) {
                val listener = Utils.getParentAs(this, OnDarkLightThemesChosenListener::class.java)
                if (listener != null)
                    listener.onThemesChosen(getTag(), mViewModel.getLightTheme().getValue()!!, mViewModel.getDarkTheme().getValue()!!)
            } else {
                val theme = Theme.getInstance(requireContext())
                theme.setLightTheme(mViewModel.getLightTheme().getValue()!!)
                theme.setDarkTheme(mViewModel.getDarkTheme().getValue()!!)
            }

            dismiss()
        }

        val lightThemeView = view.findViewById<ThemeView>(R.id.themeview_dl_selection_light)
        val darkThemeView = view.findViewById<ThemeView>(R.id.themeview_dl_selection_dark)

        lightThemeView.setMessage(R.string.auto_theme_selection_hint)
        darkThemeView.setMessage(R.string.auto_theme_selection_hint)

        lightThemeView.setOnClickListener { v -> ThemeSelectionDialogFragment.newInstance(ThemeSelectionDialogFragment.MODE_CHOOSE).show(getChildFragmentManager(), TAG_CHOOSE_LIGHT_THEME) }
        darkThemeView.setOnClickListener { v -> ThemeSelectionDialogFragment.newInstance(ThemeSelectionDialogFragment.MODE_CHOOSE).show(getChildFragmentManager(), TAG_CHOOSE_DARK_THEME) }

        mViewModel.getLightTheme().observe(this) { lightTheme ->
            lightThemeView.setTheme(lightTheme)
        }
        mViewModel.getDarkTheme().observe(this) { darkTheme ->
            darkThemeView.setTheme(darkTheme)
        }

        view.requestFocus()

        revealBottomSheet()
    }

    override fun onThemeChosen(tag: String?, theme: Theme.ThemeDescriptor) {
        if (TAG_CHOOSE_LIGHT_THEME == tag) {
            mViewModel.setLightTheme(theme)
        } else if (TAG_CHOOSE_DARK_THEME == tag) {
            mViewModel.setDarkTheme(theme)
        }
    }

    interface OnDarkLightThemesChosenListener {
        fun onThemesChosen(tag: String?, lightTheme: Theme.ThemeDescriptor, darkTheme: Theme.ThemeDescriptor)
    }

    companion object {
        private const val TAG_CHOOSE_LIGHT_THEME = "choose_light"
        private const val TAG_CHOOSE_DARK_THEME = "choose_dark"

        const val MODE_APPLY = 0
        const val MODE_CHOOSE = 1

        private const val EXTRA_MODE = "mode"

        /**
         * Same as [newInstance] with [MODE_CHOOSE]
         *
         * @return
         */
        @JvmStatic
        fun newInstance(): DarkLightThemeSelectionDialogFragment {
            return newInstance(MODE_CHOOSE)
        }

        @JvmStatic
        fun newInstance(@Mode mode: Int): DarkLightThemeSelectionDialogFragment {
            val fragment = DarkLightThemeSelectionDialogFragment()

            val args = Bundle()
            args.putInt(EXTRA_MODE, mode)

            fragment.setArguments(args)
            return fragment
        }
    }
}
