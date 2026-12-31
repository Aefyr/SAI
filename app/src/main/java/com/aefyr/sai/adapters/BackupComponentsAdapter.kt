package com.aefyr.sai.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.recyclerview.widget.RecyclerView
import com.aefyr.sai.R
import com.aefyr.sai.backup2.BackupComponent
import com.aefyr.sai.backup2.impl.components.StandardComponentTypes
import com.aefyr.sai.utils.Utils
import com.google.android.material.chip.Chip

class BackupComponentsAdapter(context: Context) : RecyclerView.Adapter<BackupComponentsAdapter.ViewHolder>() {

    private var mComponents: List<BackupComponent>? = null

    private var mInflater: LayoutInflater = LayoutInflater.from(context)
    private var mComponentRenderer: ComponentRenderer = DefaultComponentRenderer(context)

    fun setComponents(components: List<BackupComponent>?) {
        mComponents = components
        notifyDataSetChanged()
    }

    fun setComponentRenderer(renderer: ComponentRenderer) {
        mComponentRenderer = renderer
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(mInflater.inflate(R.layout.item_backup_component, parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(mComponents!![position])
    }

    override fun getItemCount(): Int {
        return mComponents?.size ?: 0
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private var mChip: Chip

        init {
            itemView.setFocusable(false)

            mChip = itemView as Chip
        }

        fun bind(component: BackupComponent) {
            mChip.setText(mComponentRenderer.render(component))
        }
    }

    interface ComponentRenderer {

        fun render(component: BackupComponent): String
    }

    class DefaultComponentRenderer(context: Context) : ComponentRenderer {

        private var mContext: Context = context

        override fun render(component: BackupComponent): String {
            when (component.type()) {
                StandardComponentTypes.TYPE_APK_FILES -> return formatWithSize(R.string.backup_component_apk_files, component.size())
            }

            return formatWithSize(mContext.getString(R.string.backup_component_unknown, component.type()), component.size())
        }

        private fun formatWithSize(@StringRes stringId: Int, size: Long): String {
            return formatWithSize(mContext.getString(stringId), size)
        }

        private fun formatWithSize(s: String, size: Long): String {
            return s + " (" + Utils.formatSize(mContext, size) + ")"
        }
    }
}
