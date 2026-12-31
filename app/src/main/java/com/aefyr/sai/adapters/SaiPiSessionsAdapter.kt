package com.aefyr.sai.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.aefyr.sai.R
import com.aefyr.sai.installer2.base.model.SaiPiSessionState
import com.aefyr.sai.installer2.base.model.SaiPiSessionStatus
import com.aefyr.sai.model.common.PackageMeta
import com.bumptech.glide.Glide
import com.facebook.shimmer.ShimmerFrameLayout

class SaiPiSessionsAdapter(c: Context) : RecyclerView.Adapter<SaiPiSessionsAdapter.ViewHolder>() {

    private var mContext: Context
    private var mInflater: LayoutInflater

    private var mSessions: List<SaiPiSessionState>? = null

    private var mActionDelegate: ActionDelegate? = null

    init {
        mContext = c
        mInflater = LayoutInflater.from(c)
        setHasStableIds(true)
    }

    fun setData(data: List<SaiPiSessionState>) {
        mSessions = data
        notifyDataSetChanged()
    }

    fun setActionsDelegate(delegate: ActionDelegate) {
        mActionDelegate = delegate
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(mInflater.inflate(R.layout.item_installer_session, parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bindTo(mSessions!!.get(position))
    }

    override fun getItemId(position: Int): Long {
        return mSessions!!.get(position).sessionId().hashCode().toLong()
    }

    override fun getItemCount(): Int {
        return mSessions?.size ?: 0
    }

    override fun onViewRecycled(holder: ViewHolder) {
        holder.recycle()
    }

    private fun launchApp(packageName: String) {
        mActionDelegate?.launchApp(packageName)
    }

    private fun showException(shortError: String, fullError: String) {
        mActionDelegate?.showError(shortError, fullError)
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private lateinit var mContainer: ViewGroup
        private lateinit var mShimmer: ShimmerFrameLayout
        private lateinit var mName: TextView
        private lateinit var mStatus: TextView
        private lateinit var mAppIcon: ImageView
        private lateinit var mActionIcon: ImageView

        init {
            mContainer = itemView.findViewById(R.id.container_item_installer_session)
            mShimmer = itemView.findViewById(R.id.shimmer_item_installer_session)
            mName = itemView.findViewById(R.id.tv_session_name)
            mStatus = itemView.findViewById(R.id.tv_session_status)
            mAppIcon = itemView.findViewById(R.id.iv_app_icon)
            mActionIcon = itemView.findViewById(R.id.iv_installed_app_action)

            mContainer.setOnClickListener { v ->
                val adapterPosition = getAdapterPosition()
                if (adapterPosition == RecyclerView.NO_POSITION)
                    return@setOnClickListener

                val state = mSessions!!.get(adapterPosition)
                when (state.status()) {
                    SaiPiSessionStatus.INSTALLATION_SUCCEED -> launchApp(state.packageName()!!)
                    SaiPiSessionStatus.INSTALLATION_FAILED -> showException(state.shortError()!!, state.fullError()!!)
                    else -> {
                    }
                }
            }
        }

        fun bindTo(state: SaiPiSessionState) {
            val packageMeta: PackageMeta? = state.packageMeta()
            if (packageMeta != null) {
                mName.setText(packageMeta.label)
            } else if (state.appTempName() != null) {
                mName.setText(state.appTempName())
            } else {
                mName.setText(mContext.getString(R.string.installer_unknown_app))
            }

            if (packageMeta != null) {
                Glide.with(mAppIcon)
                    .load(packageMeta.iconUri ?: R.drawable.placeholder_app_icon)
                    .placeholder(R.drawable.placeholder_app_icon)
                    .into(mAppIcon)
            } else {
                Glide.with(mAppIcon)
                    .load(R.drawable.placeholder_app_icon)
                    .placeholder(R.drawable.placeholder_app_icon)
                    .into(mAppIcon)
            }

            mStatus.setText(state.status().getReadableName(mContext))

            when (state.status()) {
                SaiPiSessionStatus.INSTALLATION_SUCCEED -> {
                    mActionIcon.setImageResource(R.drawable.ic_launch)
                    mActionIcon.setVisibility(if (state.packageName() != null) View.VISIBLE else View.GONE)
                    mContainer.setEnabled(state.packageName() != null)

                    mShimmer.hideShimmer()
                }
                SaiPiSessionStatus.INSTALLATION_FAILED -> {
                    mActionIcon.setImageResource(R.drawable.ic_error)
                    mActionIcon.setVisibility(if (state.shortError() != null) View.VISIBLE else View.GONE)
                    mContainer.setEnabled(state.shortError() != null)

                    mShimmer.hideShimmer()
                }
                else -> {
                    mActionIcon.setVisibility(View.GONE)
                    mContainer.setEnabled(false)

                    mShimmer.showShimmer(true)
                    mShimmer.startShimmer() //for some reason it doesn't start via showShimmer(true)
                }
            }
        }

        fun recycle() {
            Glide.with(mAppIcon).clear(mAppIcon)
        }
    }

    interface ActionDelegate {

        fun launchApp(packageName: String)

        fun showError(shortError: String, fullError: String)
    }
}
