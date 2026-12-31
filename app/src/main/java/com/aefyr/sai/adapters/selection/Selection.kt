package com.aefyr.sai.adapters.selection

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

class Selection<Key>(keyStorage: KeyStorage<Key>) {

    private val mKeyStorage: KeyStorage<Key> = keyStorage

    private val mObservers: MutableSet<Observer<Key>> = HashSet()
    private val mLiveSelection: MutableLiveData<Selection<Key>> = MutableLiveData(this)

    fun setSelected(key: Key, selected: Boolean) {
        val currentlySelected = mKeyStorage.isStored(key)
        if ((currentlySelected && selected) || (!currentlySelected && !selected))
            return

        if (selected)
            mKeyStorage.store(key)
        else
            mKeyStorage.remove(key)

        for (observer in mObservers) {
            observer.onKeySelectionChanged(this, key, selected)
        }
        mLiveSelection.value = this
    }

    /**
     * Select/deselect all keys in given collection. Useful when you want to change selection for a lot of keys, but don't want to trigger observer for every key.
     *
     * @param keys     keys to change selection for
     * @param selected new selection status of given keys
     */
    fun batchSetSelected(keys: Collection<Key>, selected: Boolean) {
        if (selected)
            mKeyStorage.storeAll(keys)
        else
            mKeyStorage.removeAll(keys)

        for (observer in mObservers) {
            observer.onMultipleKeysSelectionChanged(this, keys, selected)
        }
        mLiveSelection.value = this
    }

    fun switchSelection(key: Key): Boolean {
        val isSelected = isSelected(key)
        setSelected(key, !isSelected)
        return !isSelected
    }

    fun isSelected(key: Key): Boolean {
        return mKeyStorage.isStored(key)
    }

    fun getSelectedKeys(): Collection<Key> {
        return mKeyStorage.getAllStoredKeys()
    }

    fun size(): Int {
        return mKeyStorage.getStoredKeysCount()
    }

    fun hasSelection(): Boolean {
        return size() > 0
    }

    fun clear() {
        mKeyStorage.clear()

        for (observer in mObservers) {
            observer.onCleared(this)
        }
        mLiveSelection.value = this
    }

    fun observe(lifecycleOwner: LifecycleOwner, observer: Observer<Key>) {
        if (lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED)
            return

        addObserver(observer)
        lifecycleOwner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            @Suppress("unused", "UNUSED_PARAMETER")
            override fun onDestroy(owner: LifecycleOwner) {
                removeObserver(observer)
            }
        })
    }

    fun addObserver(observer: Observer<Key>) {
        mObservers.add(observer)
    }

    fun removeObserver(observer: Observer<Key>) {
        mObservers.remove(observer)
    }

    fun asLiveData(): LiveData<Selection<Key>> {
        return mLiveSelection
    }

    // The selection parameter is part of the observer callback contract used by adapters/viewmodels.
    @Suppress("unused", "UNUSED_PARAMETER")
    interface Observer<Key> {

        fun onKeySelectionChanged(selection: Selection<Key>, key: Key, selected: Boolean)

        fun onCleared(selection: Selection<Key>)

        /**
         * Called when selection has been changed via batch methods such as batchSetSelected(Collection, boolean)
         * Note, that when selection is cleared, this method won't be called, onCleared(Selection) will be called instead.
         *
         * @param selection selection that has been changed
         * @param keys      keys that has been changed. Note that these keys may not have actually been in this selection before
         * @param selected  whether these keys has been selected or deselected
         */
        fun onMultipleKeysSelectionChanged(selection: Selection<Key>, keys: Collection<Key>, selected: Boolean)

    }

    interface KeyStorage<K> {
        fun store(key: K)

        fun remove(key: K)

        fun storeAll(keys: Collection<K>)

        fun removeAll(keys: Collection<K>)

        fun isStored(key: K): Boolean

        fun getAllStoredKeys(): Collection<K>

        fun getStoredKeysCount(): Int

        fun clear()
    }

}
