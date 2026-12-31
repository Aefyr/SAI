package com.aefyr.sai.adapters

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.AppCompatImageView
import androidx.lifecycle.LifecycleOwner
import androidx.recyclerview.widget.RecyclerView
import com.aefyr.sai.R
import com.aefyr.sai.adapters.selection.SelectableAdapter
import com.aefyr.sai.adapters.selection.Selection
import com.aefyr.sai.backup2.Backup
import com.aefyr.sai.backup2.BackupApp
import com.aefyr.sai.backup2.BackupAppDetails
import com.aefyr.sai.backup2.BackupStatus
import com.aefyr.sai.model.common.PackageMeta
import com.bumptech.glide.Glide
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@SuppressLint("NotifyDataSetChanged")
class BackupAppDetailsAdapter(
    context: Context,
    selection: Selection<String>,
    lifecycleOwner: LifecycleOwner,
    private val mActionDelegate: ActionDelegate
) : SelectableAdapter<String, BackupAppDetailsAdapter.BaseViewHolder<*>>(selection, lifecycleOwner) {

    private val mContext: Context = context
    private val mInflater: LayoutInflater = LayoutInflater.from(context)

    private var mDetails: BackupAppDetails? = null

    private val mBackupTimeSdf: SimpleDateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault())

    private val mComponentViewPool: RecyclerView.RecycledViewPool = RecyclerView.RecycledViewPool().also {
        it.setMaxRecycledViews(0, 16)
    }

    init {
        setHasStableIds(true)
    }

    fun setDetails(details: BackupAppDetails?) {
        mDetails = details
        notifyDataSetChanged()
    }

    private fun getBackupForPosition(position: Int): Backup {
        return mDetails!!.backups()[position - 1]
    }

    override fun getKeyForPosition(position: Int): String {
        if (position == 0)
            return "BackupAppDetailsAdapter.Header"

        val backup = getBackupForPosition(position)

        return backup.uri().toString() + "@" + backup.storageId()
    }

    override fun getItemId(position: Int): Long {
        return getKeyForPosition(position).hashCode().toLong()
    }

    override fun getItemViewType(position: Int): Int {
        if (position == 0)
            return VH_TYPE_HEADER

        return VH_TYPE_BACKUP
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BaseViewHolder<*> {
        when (viewType) {
            VH_TYPE_HEADER -> return HeaderViewHolder(mInflater.inflate(R.layout.item_backup_app_details_header, parent, false))
            VH_TYPE_BACKUP -> return BackupViewHolder(mInflater.inflate(R.layout.item_backup_app_details_backup, parent, false))
        }

        throw IllegalArgumentException("Unknown viewType - $viewType")
    }

    override fun getItemCount(): Int {
        val details = mDetails ?: return 0

        return 1 + details.backups().size
    }

    override fun onBindViewHolder(holder: BaseViewHolder<*>, position: Int) {
        super.onBindViewHolder(holder, position)
        if (position == 0)
            (holder as HeaderViewHolder).bindTo(mDetails!!.app())
        else
            (holder as BackupViewHolder).bindTo(getBackupForPosition(position))
    }

    override fun onViewRecycled(holder: BaseViewHolder<*>) {
        super.onViewRecycled(holder)
        holder.recycle()
    }

    abstract class BaseViewHolder<T>(itemView: View) : RecyclerView.ViewHolder(itemView) {

        internal abstract fun bindTo(t: T)

        internal open fun recycle() {

        }
    }

    private inner class HeaderViewHolder(itemView: View) : BaseViewHolder<BackupApp>(itemView) {

        private val mAppIcon: ImageView = itemView.findViewById(R.id.iv_backup_app_details_header_app_icon)
        private val mAppTitle: TextView = itemView.findViewById(R.id.tv_backup_app_details_header_app_title)
        private val mAppPackage: TextView = itemView.findViewById(R.id.tv_backup_app_details_header_app_package)
        private val mAppVersion: TextView = itemView.findViewById(R.id.tv_backup_app_details_header_app_version)

        private val mBackupButton: Button = itemView.findViewById(R.id.button_backup_app_details_backup)
        private val mDeleteButton: Button = itemView.findViewById(R.id.button_backup_app_details_delete)
        private val mInstallButton: Button = itemView.findViewById(R.id.button_backup_app_details_install)

        init {
            mBackupButton.setOnClickListener { mActionDelegate.backupApp(mDetails!!.app()) }
            mDeleteButton.setOnClickListener { mActionDelegate.deleteApp(mDetails!!.app()) }
            mInstallButton.setOnClickListener { mActionDelegate.installApp() }
        }

        override fun bindTo(t: BackupApp) {

            val packageMeta: PackageMeta = t.packageMeta()
            Glide.with(mAppIcon)
                .load(if (packageMeta.iconUri != null) packageMeta.iconUri else R.drawable.placeholder_app_icon)
                .placeholder(R.drawable.placeholder_app_icon)
                .into(mAppIcon)

            mAppTitle.setText(if (packageMeta.label != null) packageMeta.label else packageMeta.packageName)
            if (!t.isInstalled()) {
                mAppTitle.paintFlags = mAppTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                mAppTitle.paintFlags = mAppTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }

            mAppVersion.visibility = if (packageMeta.versionName != null) View.VISIBLE else View.GONE
            mAppVersion.setText(packageMeta.versionName)
            mAppPackage.setText(packageMeta.packageName)

            val appInstalled = t.isInstalled()
            mBackupButton.visibility = if (appInstalled) View.VISIBLE else View.GONE
            mDeleteButton.visibility = if (appInstalled) View.VISIBLE else View.GONE
            mInstallButton.visibility = if (appInstalled) View.GONE else View.VISIBLE
        }

        override fun recycle() {

            Glide.with(mAppIcon)
                .clear(mAppIcon)
        }
    }

    // setRecycledViewPool cannot use property syntax in Kotlin here: recycledViewPool is read-only.
    @Suppress("UsePropertyAccessSyntax")
    private inner class BackupViewHolder(itemView: View) : BaseViewHolder<Backup>(itemView) {

        private val mBackupTitle: TextView = itemView.findViewById(R.id.tv_backup_title)
        private val mAppVersion: TextView = itemView.findViewById(R.id.tv_app_version)
        private val mBackupStatus: AppCompatImageView = itemView.findViewById(R.id.iv_backup_status)

        private val mRestoreButton: Button = itemView.findViewById(R.id.button_backup_restore_backup)
        private val mDeleteButton: Button = itemView.findViewById(R.id.button_backup_delete_backup)

        private val mIncompatibleVersionWarning: TextView = itemView.findViewById(R.id.tv_backup_incompatible_version_warning)

        private val mComponentsAdapter: BackupComponentsAdapter

        init {
            mRestoreButton.setOnClickListener {
                val adapterPosition = bindingAdapterPosition
                if (adapterPosition == RecyclerView.NO_POSITION)
                    return@setOnClickListener

                mActionDelegate.restoreBackup(getBackupForPosition(adapterPosition))
            }

            mDeleteButton.setOnClickListener {
                val adapterPosition = bindingAdapterPosition
                if (adapterPosition == RecyclerView.NO_POSITION)
                    return@setOnClickListener

                mActionDelegate.deleteBackup(getBackupForPosition(adapterPosition))
            }

            val componentsRecycler: RecyclerView = itemView.findViewById(R.id.rv_backup_components)
            val layoutManager = FlexboxLayoutManager(itemView.context, FlexDirection.ROW, FlexWrap.WRAP)
            layoutManager.justifyContent = JustifyContent.FLEX_START
            componentsRecycler.setLayoutManager(layoutManager)
            componentsRecycler.setRecycledViewPool(mComponentViewPool)
            mComponentsAdapter = BackupComponentsAdapter(mContext)
            componentsRecycler.setAdapter(mComponentsAdapter)
        }

        override fun bindTo(t: Backup) {
            mAppVersion.text = mContext.getString(R.string.backup_app_details_backup_version, t.versionName())
            mBackupTitle.text =
                mContext.getString(R.string.backup_app_details_backup_time, mBackupTimeSdf.format(Date(t.creationTime())))
            val backupStatus: BackupStatus = if (mDetails!!.app().isInstalled()) {
                BackupStatus.fromInstalledAppAndBackupVersions(mDetails!!.app().packageMeta().versionCode, t.versionCode())
            } else {
                BackupStatus.APP_NOT_INSTALLED
            }
            mBackupStatus.setImageResource(backupStatus.getIconRes())
            mRestoreButton.visibility = if (backupStatus.canBeInstalledOverExistingApp()) View.VISIBLE else View.GONE
            mIncompatibleVersionWarning.visibility = if (backupStatus.canBeInstalledOverExistingApp()) View.GONE else View.VISIBLE

            mComponentsAdapter.setComponents(t.components())
        }

        override fun recycle() {
            mComponentsAdapter.setComponents(null)
        }
    }

    interface ActionDelegate {

        fun backupApp(backupApp: BackupApp)

        fun deleteApp(backupApp: BackupApp)

        fun installApp()

        fun restoreBackup(backup: Backup)

        fun deleteBackup(backup: Backup)

    }

    companion object {
        private const val VH_TYPE_HEADER = 0
        private const val VH_TYPE_BACKUP = 1
    }
}
