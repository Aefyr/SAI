package com.aefyr.sai.adapters

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Resources
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.AppCompatImageView
import androidx.lifecycle.LifecycleOwner
import androidx.recyclerview.widget.RecyclerView
import com.aefyr.sai.R
import com.aefyr.sai.adapters.selection.SelectableAdapter
import com.aefyr.sai.adapters.selection.Selection
import com.aefyr.sai.backup2.BackupApp
import com.aefyr.sai.backup2.BackupStatus
import com.aefyr.sai.model.backup.BackupPackagesFilterConfig
import com.aefyr.sai.model.backup.SimpleAppFeature
import com.aefyr.sai.model.common.AppFeature
import com.aefyr.sai.model.common.PackageMeta
import com.bumptech.glide.Glide
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import java.text.SimpleDateFormat
import java.util.ArrayList
import java.util.Collections
import java.util.Locale

@SuppressLint("NotifyDataSetChanged")
class BackupPackagesAdapter(selection: Selection<String>, lifecycleOwner: LifecycleOwner, c: Context) :
    SelectableAdapter<String, BackupPackagesAdapter.ViewHolder>(selection, lifecycleOwner) {

    private var mInflater: LayoutInflater = LayoutInflater.from(c)
    private var mApps: List<BackupApp>? = null

    private var mListener: OnItemInteractionListener? = null

    private var mFilterConfig: BackupPackagesFilterConfig? = null

    private var mFeatureViewPool: RecyclerView.RecycledViewPool

    private var mInstallOrUpdateDateSdf: SimpleDateFormat = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault())

    init {
        setHasStableIds(true)

        mFeatureViewPool = RecyclerView.RecycledViewPool()
        mFeatureViewPool.setMaxRecycledViews(0, 16)
    }

    fun setData(packages: List<BackupApp>) {
        mApps = packages
        notifyDataSetChanged()
    }

    fun setFilterConfig(config: BackupPackagesFilterConfig?, applyNow: Boolean) {
        mFilterConfig = config

        if (applyNow)
            notifyDataSetChanged()
    }

    fun setInteractionListener(listener: OnItemInteractionListener) {
        mListener = listener
    }

    @Suppress("unused", "UNUSED_PARAMETER")
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(mInflater.inflate(R.layout.item_backup_package, parent, false))
    }

    override fun getKeyForPosition(position: Int): String {
        return mApps!![position].packageMeta().packageName!!
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        super.onBindViewHolder(holder, position)

        val backupApp = mApps!![position]
        holder.bindTo(backupApp)
    }

    override fun onViewRecycled(holder: ViewHolder) {
        super.onViewRecycled(holder)
        holder.recycle()
    }

    override fun getItemCount(): Int {
        return mApps?.size ?: 0
    }

    override fun getItemId(position: Int): Long {
        return mApps!![position].packageMeta().packageName.hashCode().toLong()
    }

    // setRecycledViewPool cannot use property syntax in Kotlin here: recycledViewPool is read-only.
    @Suppress("UsePropertyAccessSyntax")
    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private var mAppName: TextView = itemView.findViewById(R.id.tv_app_name)
        private var mAppVersion: TextView = itemView.findViewById(R.id.tv_app_version)
        private var mAppPackage: TextView = itemView.findViewById(R.id.tv_app_package)
        private var mAppIcon: AppCompatImageView = itemView.findViewById(R.id.iv_app_icon)
        private var mSelectionOverlay: View = itemView.findViewById(R.id.overlay_backup_package_selection)
        private var mBackupStatus: ImageView = itemView.findViewById(R.id.iv_backup_status)

        private var mFeatureAdapter: BackupAppFeatureAdapter

        init {

            itemView.findViewById<View>(R.id.container_backup_package).setOnFocusChangeListener { v, hasFocus ->
                val adapterPosition = bindingAdapterPosition
                if (adapterPosition == RecyclerView.NO_POSITION)
                    return@setOnFocusChangeListener

                mListener?.onItemFocusChanged(hasFocus, adapterPosition)
            }

            itemView.findViewById<View>(R.id.container_backup_package).setOnLongClickListener { v ->
                val adapterPosition = bindingAdapterPosition
                if (adapterPosition == RecyclerView.NO_POSITION)
                    return@setOnLongClickListener false

                val item = mApps!![adapterPosition]
                val selected = switchSelection(item.packageMeta().packageName!!)
                mSelectionOverlay.visibility = if (selected) View.VISIBLE else View.GONE

                return@setOnLongClickListener true
            }

            itemView.findViewById<View>(R.id.container_backup_package).setOnClickListener { v ->
                val adapterPosition = bindingAdapterPosition
                if (adapterPosition == RecyclerView.NO_POSITION)
                    return@setOnClickListener

                if (!getSelection().hasSelection()) {
                    mListener?.onBackupButtonClicked(mApps!![adapterPosition])
                } else {
                    val item = mApps!![adapterPosition]
                    val selected = switchSelection(item.packageMeta().packageName!!)
                    mSelectionOverlay.visibility = if (selected) View.VISIBLE else View.GONE
                }
            }

            val featureRecycler = itemView.findViewById<RecyclerView>(R.id.rv_backup_app_features)
            val layoutManager = FlexboxLayoutManager(itemView.context, FlexDirection.ROW, FlexWrap.WRAP)
            layoutManager.justifyContent = JustifyContent.FLEX_START
            featureRecycler.setLayoutManager(layoutManager)

            featureRecycler.setRecycledViewPool(mFeatureViewPool)

            mFeatureAdapter = BackupAppFeatureAdapter(itemView.context)
            featureRecycler.setAdapter(mFeatureAdapter)
            featureRecycler.setFocusable(false)
        }

        @SuppressLint("DefaultLocale")
        fun bindTo(app: BackupApp) {
            val packageMeta = app.packageMeta()

            mAppName.setText(packageMeta.label)
            if (!app.isInstalled()) {
                mAppName.paintFlags = mAppName.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                mAppName.paintFlags = mAppName.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }

            if (app.backupStatus() == BackupStatus.NO_BACKUP) {
                mBackupStatus.setVisibility(View.GONE)
            } else {
                mBackupStatus.setImageResource(app.backupStatus().getIconRes())
                mBackupStatus.setVisibility(View.VISIBLE)
            }

            mAppVersion.text = String.format("%s (%d)", packageMeta.versionName, packageMeta.versionCode)
            mAppPackage.setText(packageMeta.packageName)

            Glide.with(mAppIcon)
                .load(packageMeta.iconUri ?: R.drawable.placeholder_app_icon)
                .placeholder(R.drawable.placeholder_app_icon)
                .into(mAppIcon)

            mFeatureAdapter.setFeatures(createContextualFeatures(packageMeta))

            mSelectionOverlay.visibility = if (isSelected(packageMeta.packageName!!)) View.VISIBLE else View.GONE
        }

        private fun createContextualFeatures(packageMeta: PackageMeta): List<AppFeature> {
            val filterConfig = mFilterConfig ?: return Collections.emptyList()

            val features = ArrayList<AppFeature>()

            val res: Resources = itemView.resources

            when (filterConfig.getSort()) {
                BackupPackagesFilterConfig.SortMode.NAME -> {
                }
                BackupPackagesFilterConfig.SortMode.INSTALL_TIME -> {
                    features.add(SimpleAppFeature(res.getString(R.string.backup_app_feature_install_date, mInstallOrUpdateDateSdf.format(packageMeta.installTime))))
                }
                BackupPackagesFilterConfig.SortMode.UPDATE_TIME -> {
                    features.add(SimpleAppFeature(res.getString(R.string.backup_app_feature_update_date, mInstallOrUpdateDateSdf.format(packageMeta.updateTime))))
                }
            }

            if (filterConfig.getSplitApkFilter() == BackupPackagesFilterConfig.SimpleFilterMode.WHATEVER && packageMeta.hasSplits)
                features.add(SimpleAppFeature(res.getString(R.string.backup_app_feature_split)))

            if (filterConfig.getSystemAppFilter() == BackupPackagesFilterConfig.SimpleFilterMode.WHATEVER && packageMeta.isSystemApp)
                features.add(SimpleAppFeature(res.getString(R.string.backup_app_feature_system_app)))

            return features
        }

        fun recycle() {
            Glide.with(mAppIcon)
                .clear(mAppIcon)

            mFeatureAdapter.setFeatures(null)
        }
    }

    interface OnItemInteractionListener {
        fun onBackupButtonClicked(backupApp: BackupApp)

        fun onItemFocusChanged(hasFocus: Boolean, index: Int)
    }
}
