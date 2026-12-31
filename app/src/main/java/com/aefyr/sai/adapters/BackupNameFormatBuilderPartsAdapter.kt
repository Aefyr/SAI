package com.aefyr.sai.adapters

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.LifecycleOwner
import androidx.recyclerview.widget.RecyclerView
import com.aefyr.sai.R
import com.aefyr.sai.adapters.selection.SelectableAdapter
import com.aefyr.sai.adapters.selection.Selection
import com.aefyr.sai.model.backup.BackupNameFormatBuilder
import com.google.android.material.chip.Chip

@SuppressLint("NotifyDataSetChanged")
class BackupNameFormatBuilderPartsAdapter(selection: Selection<BackupNameFormatBuilder.Part>, lifecycleOwner: LifecycleOwner, c: Context) :
    SelectableAdapter<BackupNameFormatBuilder.Part, BackupNameFormatBuilderPartsAdapter.ViewHolder>(selection, lifecycleOwner) {

    private var mContext: Context = c
    private var mInflater: LayoutInflater = LayoutInflater.from(c)

    private var mParts: List<BackupNameFormatBuilder.Part>? = null

    init {
        setHasStableIds(true)
    }

    fun setData(data: List<BackupNameFormatBuilder.Part>?) {
        mParts = data
        notifyDataSetChanged()
    }

    override fun getKeyForPosition(position: Int): BackupNameFormatBuilder.Part {
        return mParts!![position]
    }

    override fun getItemId(position: Int): Long {
        return mParts!![position].hashCode().toLong()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(mInflater.inflate(R.layout.item_name_format_builder_chip, parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        super.onBindViewHolder(holder, position)
        holder.bindTo(mParts!![position])
    }

    override fun getItemCount(): Int {
        return mParts?.size ?: 0
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private var mPauseCheckedListener: Boolean = false

        init {
            itemView.requestFocus()

            (itemView as Chip).setOnCheckedChangeListener { buttonView, isChecked ->
                if (mPauseCheckedListener)
                    return@setOnCheckedChangeListener

                val adapterPosition = bindingAdapterPosition
                if (adapterPosition == RecyclerView.NO_POSITION)
                    return@setOnCheckedChangeListener

                setSelected(getKeyForPosition(adapterPosition), isChecked)
            }
        }

        fun bindTo(part: BackupNameFormatBuilder.Part) {
            (itemView as Chip).text = part.getDisplayName(mContext)

            mPauseCheckedListener = true
            (itemView as Chip).isChecked = isSelected(part)
            mPauseCheckedListener = false
        }
    }

}
