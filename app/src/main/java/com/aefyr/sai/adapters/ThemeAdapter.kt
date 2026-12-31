package com.aefyr.sai.adapters

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.aefyr.sai.R
import com.aefyr.sai.billing.DonationStatus
import com.aefyr.sai.utils.Theme
import com.aefyr.sai.view.ThemeView

@SuppressLint("NotifyDataSetChanged")
class ThemeAdapter(c: Context) : RecyclerView.Adapter<ThemeAdapter.ViewHolder>() {

    private var mThemes: List<Theme.ThemeDescriptor>? = null
    private var mDonationStatus: DonationStatus? = null

    private var mInflater: LayoutInflater = LayoutInflater.from(c)

    private var mListener: OnThemeInteractionListener? = null

    init {
        setHasStableIds(true)
    }

    fun setThemes(themes: List<Theme.ThemeDescriptor>?) {
        mThemes = themes
        notifyDataSetChanged()
    }

    fun setDonationStatus(donationStatus: DonationStatus?) {
        mDonationStatus = donationStatus
        notifyDataSetChanged()
    }

    fun setOnThemeInteractionListener(listener: OnThemeInteractionListener?) {
        mListener = listener
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(mInflater.inflate(R.layout.item_theme, parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bindTo(mThemes!![position])
    }

    override fun getItemCount(): Int {
        return mThemes?.size ?: 0
    }

    override fun getItemId(position: Int): Long {
        return mThemes!![position].getTheme().toLong()
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private var mThemeView: ThemeView = itemView.findViewById(R.id.themeview_theme_item)

        init {
            itemView.requestFocus()

            mThemeView.setOnClickListener { v ->
                val adapterPosition = bindingAdapterPosition
                if (adapterPosition == RecyclerView.NO_POSITION)
                    return@setOnClickListener

                if (mListener != null)
                    mListener!!.onThemeClicked(mThemes!![adapterPosition])
            }
        }

        fun bindTo(theme: Theme.ThemeDescriptor) {
            mThemeView.setTheme(theme)

            if (theme.isDonationRequired() && mDonationStatus?.unlocksThemes() != true) {
                mThemeView.setMessage(R.string.donate_donate_only_theme)
            } else {
                mThemeView.setMessage(null as CharSequence?)
            }
        }
    }

    interface OnThemeInteractionListener {

        fun onThemeClicked(theme: Theme.ThemeDescriptor)
    }
}
