package com.aefyr.sai.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.lifecycle.LifecycleOwner
import androidx.recyclerview.widget.RecyclerView
import com.aefyr.sai.R
import com.aefyr.sai.adapters.selection.SelectableAdapter
import com.aefyr.sai.adapters.selection.Selection
import com.aefyr.sai.installerx.common.SplitApkSourceMeta
import com.aefyr.sai.installerx.common.SplitCategory
import com.aefyr.sai.installerx.common.SplitPart
import com.aefyr.sai.installerx.resolver.appmeta.AppMeta
import com.aefyr.sai.installerx.resolver.meta.Notice
import com.bumptech.glide.Glide

class SplitApkSourceMetaAdapter(
    partsSelection: Selection<String>,
    lifecycleOwner: LifecycleOwner,
    context: Context
) : SelectableAdapter<String, SplitApkSourceMetaAdapter.BaseViewHolder<*>>(partsSelection, lifecycleOwner) {

    private val mContext: Context = context
    private val mInflater: LayoutInflater = LayoutInflater.from(mContext)

    private var mMeta: SplitApkSourceMeta? = null
    private var mFlattenedData: MutableList<Any>? = null

    fun setMeta(meta: SplitApkSourceMeta) {
        mMeta = meta
        val flattenedData = ArrayList<Any>()

        flattenedData.addAll(meta.notices())

        for (category in meta.splits()) {
            flattenedData.add(category)
            flattenedData.addAll(category.parts())
        }

        mFlattenedData = flattenedData

        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int {
        if (position == 0)
            return VH_TYPE_HEADER

        val obj: Any = getItemForAdapterPosition(position)

        if (obj is Notice)
            return VH_TYPE_NOTICE

        if (obj is SplitCategory)
            return VH_TYPE_CATEGORY
        else if (obj is SplitPart)
            return VH_TYPE_SPLIT_PART

        throw IllegalStateException("Unexpected object class in data - " + obj.javaClass.getCanonicalName())
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BaseViewHolder<*> {
        when (viewType) {
            VH_TYPE_HEADER -> return HeaderViewHolder(mInflater.inflate(R.layout.item_installerx_header, parent, false))
            VH_TYPE_NOTICE -> return NoticeViewHolder(mInflater.inflate(R.layout.item_installerx_notice, parent, false))
            VH_TYPE_CATEGORY -> return SplitCategoryViewHolder(mInflater.inflate(R.layout.item_installerx_split_category, parent, false))
            VH_TYPE_SPLIT_PART -> return SplitPartViewHolder(mInflater.inflate(R.layout.item_installerx_split_part, parent, false))
        }

        throw IllegalArgumentException("Unknown viewType " + viewType)
    }

    protected override fun getKeyForPosition(position: Int): String {
        if (position == 0)
            return "SplitApkSourceMetaAdapter.header"

        val obj: Any = getItemForAdapterPosition(position)

        if (obj is Notice)
            return "SplitApkSourceMetaAdapter.notice." + obj.hashCode()

        if (obj is SplitCategory)
            return obj.id()

        if (obj is SplitPart)
            return obj.localPath()

        throw IllegalStateException("Unexpected object class in data - " + obj.javaClass.getCanonicalName())
    }

    override fun onBindViewHolder(holder: BaseViewHolder<*>, position: Int) {
        super.onBindViewHolder(holder, position)
        if (holder is HeaderViewHolder) {
            holder.bindTo(mMeta!!)
            return
        }

        if (holder is NoticeViewHolder) {
            holder.bindTo(getItemForAdapterPosition<Notice>(position))
            return
        }

        if (holder is SplitCategoryViewHolder) {
            holder.bindTo(getItemForAdapterPosition<SplitCategory>(position))
            return
        }

        if (holder is SplitPartViewHolder) {
            holder.bindTo(getItemForAdapterPosition<SplitPart>(position))
            return
        }

        throw IllegalArgumentException("Unknown ViewHolder class - " + holder.javaClass.getCanonicalName())
    }

    override fun getItemCount(): Int {
        val flattenedData = mFlattenedData
        return if (flattenedData == null) 0 else 1 + flattenedData.size
    }

    override fun onViewRecycled(holder: BaseViewHolder<*>) {
        super.onViewRecycled(holder)
        holder.recycle()
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> getItemForAdapterPosition(adapterPosition: Int): T {
        return mFlattenedData!!.get(adapterPosition - 1) as T
    }

    abstract inner class BaseViewHolder<T>(itemView: View) : RecyclerView.ViewHolder(itemView) {

        internal abstract fun bindTo(t: T)

        internal abstract fun recycle()
    }

    protected inner class HeaderViewHolder(itemView: View) : BaseViewHolder<SplitApkSourceMeta>(itemView) {

        private val mAppIcon: ImageView = itemView.findViewById<ImageView>(R.id.iv_installerx_header_app_icon)
        private val mAppTitle: TextView = itemView.findViewById<TextView>(R.id.tv_installerx_header_app_title)
        private val mAppVersion: TextView = itemView.findViewById<TextView>(R.id.tv_installerx_header_app_version)

        init {
            itemView.requestFocus() //TV fix
        }

        override fun bindTo(meta: SplitApkSourceMeta) {
            val appMeta: AppMeta? = meta.appMeta()
            if (appMeta == null) {
                //TODO fill with some unknown data
                return
            }

            Glide.with(mAppIcon)
                .load(if (appMeta.iconUri != null) appMeta.iconUri else R.drawable.placeholder_app_icon)
                .placeholder(R.drawable.placeholder_app_icon)
                .into(mAppIcon)

            mAppTitle.setText(if (appMeta.appName != null) appMeta.appName else appMeta.packageName)

            mAppVersion.setVisibility(if (appMeta.versionName != null) View.VISIBLE else View.GONE)
            mAppVersion.setText(appMeta.versionName)
        }

        override fun recycle() {
            Glide.with(mAppIcon)
                .clear(mAppIcon)
        }
    }

    protected inner class NoticeViewHolder internal constructor(itemView: View) : BaseViewHolder<Notice>(itemView) {

        private val mNoticeText: TextView = itemView.findViewById<TextView>(R.id.tv_installerx_notice)

        override fun bindTo(notice: Notice) {
            mNoticeText.setText(notice.text())
        }

        override fun recycle() {

        }
    }

    protected inner class SplitCategoryViewHolder internal constructor(itemView: View) : BaseViewHolder<SplitCategory>(itemView) {

        private val mTitle: TextView = itemView.findViewById<TextView>(R.id.tv_installerx_split_category_title)
        private val mDesc: TextView = itemView.findViewById<TextView>(R.id.tv_installerx_split_category_desc)

        override fun bindTo(category: SplitCategory) {
            mTitle.setText(category.name())

            mDesc.setVisibility(if (category.description() != null) View.VISIBLE else View.GONE)
            mDesc.setText(category.description())
        }

        override fun recycle() {

        }
    }

    protected inner class SplitPartViewHolder internal constructor(itemView: View) : BaseViewHolder<SplitPart>(itemView) {

        private val mName: TextView = itemView.findViewById<TextView>(R.id.tv_split_part_name)
        private val mDescription: TextView = itemView.findViewById<TextView>(R.id.tv_split_part_description)

        private val mCheck: CheckBox = itemView.findViewById<CheckBox>(R.id.check_split_apk_part)

        init {
            itemView.setOnClickListener {
                val adapterPosition = getAdapterPosition()
                if (adapterPosition == RecyclerView.NO_POSITION)
                    return@setOnClickListener

                val item: SplitPart = getItemForAdapterPosition(adapterPosition)
                if (item.isRequired())
                    return@setOnClickListener

                val selected = switchSelection(item.localPath())
                mCheck.setChecked(selected)
            }
        }

        override fun bindTo(part: SplitPart) {
            mName.setText(part.name())

            if (part.description() != null) {
                mDescription.setText(part.description())
            } else {
                mDescription.setText(null)
                mDescription.setVisibility(View.GONE)
            }


            mCheck.setChecked(part.isRequired() || isSelected(part.localPath()))

            mCheck.setEnabled(!part.isRequired())
            itemView.setEnabled(!part.isRequired())
        }

        override fun recycle() {

        }
    }

    companion object {
        const val VH_TYPE_HEADER = 0
        const val VH_TYPE_NOTICE = 1
        const val VH_TYPE_CATEGORY = 2
        const val VH_TYPE_SPLIT_PART = 3
    }
}
