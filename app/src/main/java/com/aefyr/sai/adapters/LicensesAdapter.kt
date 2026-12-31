package com.aefyr.sai.adapters

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.aefyr.sai.R
import com.aefyr.sai.model.licenses.License

@SuppressLint("NotifyDataSetChanged")
class LicensesAdapter(c: Context) : RecyclerView.Adapter<LicensesAdapter.ViewHolder>() {

    private var mInflater: LayoutInflater = LayoutInflater.from(c)

    private var mLicenses: List<License>? = null

    fun setLicenses(licenses: List<License>?) {
        mLicenses = licenses
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(mInflater.inflate(R.layout.item_license, parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(mLicenses!![position])
    }

    override fun getItemCount(): Int {
        return mLicenses?.size ?: 0
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private var mSubject: TextView = itemView.findViewById(R.id.tv_subject)
        private var mText: TextView = itemView.findViewById(R.id.tv_text)

        fun bind(license: License) {
            mSubject.text = license.subject
            mText.text = license.text
        }
    }

}
