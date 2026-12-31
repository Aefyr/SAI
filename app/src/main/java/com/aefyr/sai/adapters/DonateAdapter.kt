package com.aefyr.sai.adapters

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import androidx.appcompat.content.res.AppCompatResources
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.AppCompatImageView
import androidx.recyclerview.widget.RecyclerView
import com.aefyr.sai.R
import com.aefyr.sai.billing.BillingProduct
import com.aefyr.sai.billing.DonationStatus
import com.aefyr.sai.billing.DonationStatusRenderer
import com.bumptech.glide.Glide

@SuppressLint("NotifyDataSetChanged")
class DonateAdapter(context: Context, donationStatusRenderer: DonationStatusRenderer) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var mInflater: LayoutInflater = LayoutInflater.from(context)

    private var mDonationStatus: DonationStatus? = null
    private var mDonationStatusRenderer: DonationStatusRenderer = donationStatusRenderer
    private var mProducts: List<BillingProduct>? = null

    private var mProductInteractionListener: OnProductInteractionListener? = null

    init {
        setHasStableIds(true)
    }

    fun setDonationStatus(donationStatus: DonationStatus) {
        mDonationStatus = donationStatus
        notifyDataSetChanged()
    }

    fun setProducts(products: List<BillingProduct>) {
        mProducts = products
        notifyDataSetChanged()
    }

    fun setOnProductInteractionListener(listener: OnProductInteractionListener) {
        mProductInteractionListener = listener
    }

    private fun getBillingProductAt(adapterPosition: Int): BillingProduct {
        return mProducts!![if (mDonationStatus == null) adapterPosition else adapterPosition - 1]
    }

    override fun getItemViewType(position: Int): Int {
        return if (position == 0) VH_TYPE_HEADER else VH_TYPE_PRODUCT
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        if (viewType == VH_TYPE_HEADER)
            return HeaderViewHolder(mInflater.inflate(R.layout.item_donate_header, parent, false))

        if (viewType == VH_TYPE_PRODUCT)
            return ProductViewHolder(mInflater.inflate(R.layout.item_donate_product, parent, false))

        throw IllegalArgumentException("Unknown view type")
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is HeaderViewHolder) {
            holder.bindTo(mDonationStatus!!)
            return
        }

        if (holder is ProductViewHolder) {
            holder.bindTo(getBillingProductAt(position))
            return
        }

        throw IllegalArgumentException("Unknown ViewHolder class - " + holder.javaClass.canonicalName)
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is ProductViewHolder) {
            holder.recycle()
            return
        }
    }

    override fun getItemCount(): Int {
        return (if (mDonationStatus != null) 1 else 0) + (mProducts?.size ?: 0)
    }

    override fun getItemId(position: Int): Long {
        if (position == 0 && mDonationStatus != null)
            return 0

        return getBillingProductAt(position).getId().hashCode().toLong()
    }

    private inner class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private var mMessage: TextView = itemView.findViewById(R.id.tv_donate_header)
        private var mIcon: AppCompatImageView = itemView.findViewById(R.id.iv_donate_header)

        fun bindTo(status: DonationStatus) {
            mMessage.text = mDonationStatusRenderer.getText(itemView.context, status)
            mIcon.setImageDrawable(mDonationStatusRenderer.getIcon(itemView.context, status))
        }
    }

    interface OnProductInteractionListener {
        fun onProductClicked(product: BillingProduct)
    }

    private inner class ProductViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private var mTitle: TextView = itemView.findViewById(R.id.tv_donate_product_title)
        private var mDesc: TextView = itemView.findViewById(R.id.tv_donate_product_desc)
        private var mPrice: TextView = itemView.findViewById(R.id.tv_donate_product_price)

        private var mIcon: ImageView = itemView.findViewById(R.id.iv_donate_product_icon)

        private var mContainer: ViewGroup = itemView.findViewById(R.id.container_donate_product)

        init {

            mContainer.setOnClickListener { v ->
                val adapterPosition = bindingAdapterPosition
                if (adapterPosition == RecyclerView.NO_POSITION)
                    return@setOnClickListener

                mProductInteractionListener?.onProductClicked(getBillingProductAt(adapterPosition))
            }
        }

        fun bindTo(product: BillingProduct) {
            mTitle.text = product.getTitle()
            mDesc.setText(product.getDescription())
            mPrice.text = product.getPrice()

            val placeholder: Drawable? = AppCompatResources.getDrawable(itemView.context, R.drawable.placeholder_donate_product)
            Glide.with(mIcon)
                .load(if (!TextUtils.isEmpty(product.getIconUrl())) product.getIconUrl() else placeholder)
                .placeholder(placeholder)
                .into(mIcon)
        }

        fun recycle() {
            Glide.with(mIcon).clear(mIcon)
        }
    }

    companion object {
        private const val VH_TYPE_HEADER = 0
        private const val VH_TYPE_PRODUCT = 1
    }
}
