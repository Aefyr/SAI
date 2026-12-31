package com.aefyr.sai.utils

import android.os.Bundle
import android.util.Log

import androidx.annotation.IdRes
import androidx.annotation.Nullable
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentTransaction

/**
 * Provides an easy way to add switching fragments
 */
class FragmentNavigator {

    private var mFragmentManager: FragmentManager
    private var mContainerId: Int
    private var mFragmentFactory: FragmentFactory

    private var mCurrentFragment: Fragment? = null

    private var mWasRestoreStateCalled: Boolean = false

    constructor(fragmentManager: FragmentManager, @IdRes containerId: Int, fragmentFactory: FragmentFactory) {
        mFragmentManager = fragmentManager
        mContainerId = containerId
        mFragmentFactory = fragmentFactory
    }

    constructor(savedInstanceState: Bundle?, fragmentManager: FragmentManager, @IdRes containerId: Int, fragmentFactory: FragmentFactory) : this(fragmentManager, containerId, fragmentFactory) {
        restoreState(savedInstanceState)
    }

    fun switchTo(tag: String) {
        ensureStateWasRestored()

        val currentFragment = mCurrentFragment
        if (currentFragment != null && tag == currentFragment.getTag())
            return

        val transaction: FragmentTransaction = mFragmentManager.beginTransaction()

        if (currentFragment != null) {
            transaction.hide(currentFragment)
        }

        val existingFragment = mFragmentManager.findFragmentByTag(tag)
        val newFragment: Fragment
        if (existingFragment != null) {
            transaction.show(existingFragment)
            newFragment = existingFragment
        } else {
            newFragment = mFragmentFactory.createFragment(tag)
            transaction.add(mContainerId, newFragment, tag)
        }

        mCurrentFragment = newFragment
        transaction.commitNow()
    }

    @Suppress("UNCHECKED_CAST")
    fun <T : Fragment> findFragmentByTag(tag: String): T? {
        ensureStateWasRestored()
        return mFragmentManager.findFragmentByTag(tag) as T?
    }

    /**
     * Write state of this FragmentNavigator to a Bundle, do this in activity/fragment onSaveInstanceState
     *
     * @param bundle
     */
    fun writeStateToBundle(bundle: Bundle) {
        bundle.putString("fragment_navigator_current_fragment", mCurrentFragment?.getTag())
    }

    /**
     * Restore state of a FragmentNavigator from a Bundle, do this in activity/fragment onCreate
     *
     * @param bundle
     */
    fun restoreState(bundle: Bundle?) {
        mWasRestoreStateCalled = true

        if (bundle == null)
            return

        val currentFragmentTag = bundle.getString("fragment_navigator_current_fragment", null)
        if (currentFragmentTag != null) {
            mCurrentFragment = mFragmentManager.findFragmentByTag(currentFragmentTag)
            Log.d("beb", "restored current fragment from bundle : " + mCurrentFragment?.getTag())
        }

    }

    private fun ensureStateWasRestored() {
        if (!mWasRestoreStateCalled)
            throw IllegalStateException("Please call restoreState before using this FragmentNavigator")
    }

    interface FragmentFactory {
        fun createFragment(tag: String): Fragment
    }
}
