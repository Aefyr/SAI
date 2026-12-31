package com.aefyr.sai.adapters

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.lifecycle.LifecycleOwner
import androidx.recyclerview.widget.RecyclerView
import com.aefyr.sai.R
import com.aefyr.sai.adapters.selection.SelectableAdapter
import com.aefyr.sai.adapters.selection.Selection
import com.aefyr.sai.model.backup.SplitApkPart
import com.aefyr.sai.utils.Utils

@SuppressLint("NotifyDataSetChanged")
class BackupSplitPartsAdapter(selection: Selection<String>, lifecycleOwner: LifecycleOwner, c: Context) :
    SelectableAdapter<String, BackupSplitPartsAdapter.ViewHolder>(selection, lifecycleOwner) {

    private var mContext: Context = c
    private var mInflater: LayoutInflater = LayoutInflater.from(c)
    private var mParts: List<SplitApkPart>? = null

    init {
        setHasStableIds(true)
    }

    fun setData(data: List<SplitApkPart>?) {
        mParts = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(mInflater.inflate(R.layout.item_backup_dialog_split_part, parent, false))
    }

    override fun getKeyForPosition(position: Int): String {
        return mParts!![position].toKey()
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        super.onBindViewHolder(holder, position)
        holder.bind(mParts!![position])
    }

    override fun getItemCount(): Int {
        return mParts?.size ?: 0
    }

    override fun getItemId(position: Int): Long {
        return mParts!![position].getPath().hashCode().toLong()
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private var mName: TextView = itemView.findViewById(R.id.tv_split_part_name)
        private var mSize: TextView = itemView.findViewById(R.id.tv_split_part_size)
        private var mPath: TextView = itemView.findViewById(R.id.tv_split_part_path)

        private var mCheck: CheckBox = itemView.findViewById(R.id.check_split_apk_part)

        init {
            itemView.setOnClickListener { _ ->
                val adapterPosition = bindingAdapterPosition
                if (adapterPosition == RecyclerView.NO_POSITION)
                    return@setOnClickListener

                val item = mParts!![adapterPosition]
                val selected = switchSelection(item.toKey())
                mCheck.setChecked(selected)
            }
        }

        fun bind(part: SplitApkPart) {
            mName.text = part.getName()
            mSize.text = Utils.formatSize(mContext, part.getSize())
            mPath.text = part.getPath().getName()

            mCheck.setChecked(isSelected(part.toKey()))
        }
    }

}
