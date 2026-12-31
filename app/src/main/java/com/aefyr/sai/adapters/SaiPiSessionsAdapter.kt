package com.aefyr.sai.adapters

import android.annotation.SuppressLint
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

@SuppressLint("NotifyDataSetChanged")
class SaiPiSessionsAdapter(c: Context) : RecyclerView.Adapter<SaiPiSessionsAdapter.ViewHolder>() {

    private var mContext: Context = c
    private var mInflater: LayoutInflater = LayoutInflater.from(c)

    private var mSessions: List<SaiPiSessionState>? = null

    private var mActionDelegate: ActionDelegate? = null

    init {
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
        holder.bindTo(mSessions!![position])
    }

    override fun getItemId(position: Int): Long {
        return mSessions!![position].sessionId().hashCode().toLong()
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

        private var mContainer: ViewGroup = itemView.findViewById(R.id.container_item_installer_session)
        private var mShimmer: ShimmerFrameLayout = itemView.findViewById(R.id.shimmer_item_installer_session)
        private var mName: TextView = itemView.findViewById(R.id.tv_session_name)
        private var mStatus: TextView = itemView.findViewById(R.id.tv_session_status)
        private var mAppIcon: ImageView = itemView.findViewById(R.id.iv_app_icon)
        private var mActionIcon: ImageView = itemView.findViewById(R.id.iv_installed_app_action)

        init {

            mContainer.setOnClickListener { v ->
                val adapterPosition = bindingAdapterPosition
                if (adapterPosition == RecyclerView.NO_POSITION)
                    return@setOnClickListener

                val state = mSessions!![adapterPosition]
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
                mName.text = mContext.getString(R.string.installer_unknown_app)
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

            mStatus.text = state.status().getReadableName(mContext)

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
