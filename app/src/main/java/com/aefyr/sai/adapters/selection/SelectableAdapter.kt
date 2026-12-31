package com.aefyr.sai.adapters.selection

import android.annotation.SuppressLint
import android.util.Log
import androidx.annotation.CallSuper
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.recyclerview.widget.RecyclerView

@SuppressLint("NotifyDataSetChanged")
abstract class SelectableAdapter<Key, ViewHolder : RecyclerView.ViewHolder>(
    selection: Selection<Key>,
    lifecycleOwner: LifecycleOwner
) : RecyclerView.Adapter<ViewHolder>() {

    private val mSelection: Selection<Key> = selection
    private val mKeyToPosition: HashMap<Any?, Int> = HashMap()
    @SuppressLint("UseSparseArrays")
    private val mPositionToKey: HashMap<Int, Any?> = HashMap()

    private val mSelectionObserver: Selection.Observer<Key> = object : Selection.Observer<Key> {
        override fun onKeySelectionChanged(selection: Selection<Key>, key: Key, selected: Boolean) {
            val position = mKeyToPosition[key]
            if (position != null)
                notifyItemChanged(position)
        }

        override fun onCleared(selection: Selection<Key>) {
            clearKeysMapping()
            notifyDataSetChanged()
        }

        override fun onMultipleKeysSelectionChanged(selection: Selection<Key>, keys: Collection<Key>, selected: Boolean) {
            val positionsToUpdate: MutableSet<Int> = HashSet()
            for (key in keys) {
                val position = mKeyToPosition[key]
                if (position != null)
                    positionsToUpdate.add(position)
            }

            //Apparently calling notifyItemChanged for every item is a bit laggy when a lot of bound positions require updating, notifyDataSetChanged works better in that case
            if (positionsToUpdate.size > mKeyToPosition.size / 2) {
                Log.d(TAG, "onMultipleKeysSelectionChanged: Update of more than a half of bound positions required, using notifyDataSetChanged")
                notifyDataSetChanged()
            } else {
                for (position in positionsToUpdate)
                    notifyItemChanged(position)
            }
        }
    }

    private val mAdapterObserver: RecyclerView.AdapterDataObserver = object : RecyclerView.AdapterDataObserver() {
        override fun onChanged() {
            clearKeysMapping()
        }

        override fun onItemRangeChanged(positionStart: Int, itemCount: Int) {
            for (i in positionStart until positionStart + itemCount)
                mKeyToPosition.remove(mPositionToKey.remove(i))
        }

        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
            //TODO optimize this
            notifyDataSetChanged()
        }

        override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) {
            //TODO optimize this
            notifyDataSetChanged()
        }

        override fun onItemRangeMoved(fromPosition: Int, toPosition: Int, itemCount: Int) {
            //TODO optimize this
            notifyDataSetChanged()
        }
    }

    private var mRecycler: RecyclerView? = null

    init {
        if (lifecycleOwner.lifecycle.currentState != Lifecycle.State.DESTROYED) {
            lifecycleOwner.lifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) {
                    unregisterObservers()
                }
            })
        }
    }

    fun getSelection(): Selection<Key> {
        return mSelection
    }

    protected fun isSelected(key: Key): Boolean {
        return mSelection.isSelected(key)
    }

    protected fun setSelected(key: Key, selected: Boolean) {
        mSelection.setSelected(key, selected)
    }

    protected fun switchSelection(key: Key): Boolean {
        return mSelection.switchSelection(key)
    }

    protected abstract fun getKeyForPosition(position: Int): Key

    @CallSuper
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val key = getKeyForPosition(position)
        mKeyToPosition[key] = position
        mPositionToKey[position] = key
    }

    @CallSuper
    override fun onViewRecycled(holder: ViewHolder) {
        val adapterPosition = holder.bindingAdapterPosition
        if (adapterPosition == RecyclerView.NO_POSITION)
            return

        //onViewRecycled calls seem to be batched after onBindViewHolder calls, that will lead to clearing an actually required key without this check
        if (mRecycler!!.findViewHolderForAdapterPosition(adapterPosition) == null) {
            val key = mPositionToKey.remove(adapterPosition)
            if (key != null)
                mKeyToPosition.remove(key)
        }
    }

    @CallSuper
    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        mRecycler = recyclerView
        registerObservers()
    }

    @CallSuper
    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        unregisterObservers()
        mRecycler = null
    }

    private fun clearKeysMapping() {
        mPositionToKey.clear()
        mKeyToPosition.clear()
    }

    private fun registerObservers() {
        mSelection.addObserver(mSelectionObserver)
        registerAdapterDataObserver(mAdapterObserver)
    }

    private fun unregisterObservers() {
        mSelection.removeObserver(mSelectionObserver)
        unregisterAdapterDataObserver(mAdapterObserver)
    }

    companion object {
        private const val TAG = "SelectableAdapter"
    }
}
