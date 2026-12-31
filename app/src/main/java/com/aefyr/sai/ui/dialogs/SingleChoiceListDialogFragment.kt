package com.aefyr.sai.ui.dialogs

import android.os.Bundle
import android.os.Parcel
import android.os.Parcelable
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.TextView
import androidx.annotation.ArrayRes
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.aefyr.sai.R
import com.aefyr.sai.ui.dialogs.base.BaseBottomSheetDialogFragment
import java.util.Objects

open class SingleChoiceListDialogFragment : BaseBottomSheetDialogFragment() {

    private lateinit var mParams: DialogParams

    fun interface OnItemSelectedListener {
        fun onItemSelected(dialogTag: String, selectedItemIndex: Int)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val args = getArguments()
        if (args == null)
            return

        mParams = Objects.requireNonNull<DialogParams>(args.getParcelable<DialogParams>(ARG_PARAMS), "params must not be null")
        mParams.tag = getTag()
    }

    @Nullable
    override fun onCreateContentView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val recyclerView = RecyclerView(requireContext())
        recyclerView.setOverScrollMode(RecyclerView.OVER_SCROLL_NEVER)
        return recyclerView
    }

    override fun onContentViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onContentViewCreated(view, savedInstanceState)

        setTitle(mParams.title)
        getPositiveButton().setVisibility(View.GONE)
        getNegativeButton().setOnClickListener { dismiss() }

        val recyclerView = view as RecyclerView
        recyclerView.setOverScrollMode(RecyclerView.OVER_SCROLL_NEVER)
        recyclerView.setLayoutManager(LinearLayoutManager(requireContext()))
        recyclerView.setAdapter(ItemsAdapter())

        revealBottomSheet()
    }

    protected open fun deliverSelectionResult(tag: String?, selectedItemIndex: Int) {
        try {
            val listener: OnItemSelectedListener?
            if (getParentFragment() != null)
                listener = getParentFragment() as OnItemSelectedListener
            else
                listener = getActivity() as OnItemSelectedListener

            if (listener != null)
                listener.onItemSelected(tag!!, selectedItemIndex)

            dismiss()
        } catch (e: Exception) {
            throw IllegalStateException("Activity/Fragment that uses SingleChoiceListDialogFragment must implement SingleChoiceListDialogFragment.OnItemSelectedListener")
        }
    }

    private inner class ItemsAdapter : RecyclerView.Adapter<ItemsAdapter.ViewHolder>() {

        private val mInflater: LayoutInflater = LayoutInflater.from(requireContext())

        private val mItems: Array<String> = getResources().getStringArray(mParams.itemsArrayRes)

        @NonNull
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = mInflater.inflate(R.layout.item_single_choice_dialog, parent, false)
            v.requestFocus()
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bindTo(mItems[position], mParams.checkedItem != -1, position == mParams.checkedItem)
        }

        override fun getItemCount(): Int {
            return mItems.size
        }

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {

            private val mRadioButton: RadioButton = itemView.findViewById(R.id.rb_single_choice_item)
            private val mText: TextView = itemView.findViewById(R.id.tv_single_choice_item)

            init {
                itemView.setOnClickListener { v ->
                    val adapterPosition = getAdapterPosition()
                    if (adapterPosition == RecyclerView.NO_POSITION)
                        return@setOnClickListener

                    deliverSelectionResult(mParams.tag!!, adapterPosition)
                }
            }

            internal fun bindTo(item: String, checkingEnabled: Boolean, checked: Boolean) {
                mText.setText(item)

                if (checkingEnabled) {
                    mRadioButton.setVisibility(View.VISIBLE)
                    mRadioButton.setChecked(checked)
                } else {
                    mRadioButton.setVisibility(View.GONE)
                }
            }
        }

    }

    protected class DialogParams : Parcelable {
        internal var tag: String? = null
        internal var title: CharSequence
        internal var itemsArrayRes: Int
        internal var checkedItem: Int

        internal constructor(title: CharSequence, @ArrayRes itemsArrayRes: Int, checkedItem: Int) {
            this.title = title
            this.itemsArrayRes = itemsArrayRes
            this.checkedItem = checkedItem
        }

        internal constructor(title: CharSequence, @ArrayRes itemsArrayRes: Int) {
            this.title = title
            this.itemsArrayRes = itemsArrayRes
            this.checkedItem = -1
        }

        internal constructor(inParcel: Parcel) {
            tag = inParcel.readString()
            title = TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(inParcel)
            itemsArrayRes = inParcel.readInt()
            checkedItem = inParcel.readInt()
        }

        protected fun setTag(tag: String?) {
            this.tag = tag
        }

        override fun describeContents(): Int {
            return 0
        }

        override fun writeToParcel(dest: Parcel, flags: Int) {
            dest.writeString(tag)
            TextUtils.writeToParcel(title, dest, 0)
            dest.writeInt(itemsArrayRes)
            dest.writeInt(checkedItem)
        }

        companion object {
            @JvmField
            val CREATOR: Parcelable.Creator<DialogParams> = object : Parcelable.Creator<DialogParams> {
                override fun createFromParcel(inParcel: Parcel): DialogParams {
                    return DialogParams(inParcel)
                }

                override fun newArray(size: Int): Array<DialogParams?> {
                    return arrayOfNulls(size)
                }
            }
        }
    }

    companion object {
        protected const val ARG_PARAMS = "params"

        /**
         * Create a SingleChoiceListDialogFragment with item checking
         *
         * @param title
         * @param items
         * @param checkedItem
         * @return
         */
        @JvmStatic
        fun newInstance(title: CharSequence, @ArrayRes items: Int, checkedItem: Int): SingleChoiceListDialogFragment {
            val fragment = SingleChoiceListDialogFragment()

            val args = Bundle()
            args.putParcelable(ARG_PARAMS, DialogParams(title, items, checkedItem))
            fragment.setArguments(args)
            return fragment
        }

        /**
         * Create a SingleChoiceListDialogFragment without item checking
         *
         * @param title
         * @param items
         * @return
         */
        @JvmStatic
        fun newInstance(title: CharSequence, @ArrayRes items: Int): SingleChoiceListDialogFragment {
            val fragment = SingleChoiceListDialogFragment()

            val args = Bundle()
            args.putParcelable(ARG_PARAMS, DialogParams(title, items))
            fragment.setArguments(args)
            return fragment
        }
    }
}
