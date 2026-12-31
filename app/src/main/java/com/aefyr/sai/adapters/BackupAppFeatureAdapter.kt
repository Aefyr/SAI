package com.aefyr.sai.adapters

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.aefyr.sai.R
import com.aefyr.sai.model.common.AppFeature
import com.google.android.material.chip.Chip

@SuppressLint("NotifyDataSetChanged")
class BackupAppFeatureAdapter(context: Context) : RecyclerView.Adapter<BackupAppFeatureAdapter.ViewHolder>() {

    private var mFeatures: List<AppFeature>? = null

    private var mInflater: LayoutInflater = LayoutInflater.from(context)

    fun setFeatures(features: List<AppFeature>?) {
        mFeatures = features
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(mInflater.inflate(R.layout.item_backup_app_feature, parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(mFeatures!![position])
    }

    override fun getItemCount(): Int {
        return mFeatures?.size ?: 0
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private var mChip: Chip

        init {
            itemView.setFocusable(false)

            mChip = itemView as Chip
        }

        fun bind(feature: AppFeature) {
            mChip.text = feature.toText()
        }
    }

}
