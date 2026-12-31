package com.aefyr.sai.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup

import androidx.annotation.IdRes
import androidx.annotation.LayoutRes
import androidx.annotation.Nullable
import androidx.fragment.app.Fragment

abstract class SaiBaseFragment : Fragment() {

    @LayoutRes
    protected abstract fun layoutId(): Int

    protected fun <T : View> findViewById(@IdRes id: Int): T {
        return requireView().findViewById<T>(id)
    }

    @Nullable
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(layoutId(), container, false)
    }
}
