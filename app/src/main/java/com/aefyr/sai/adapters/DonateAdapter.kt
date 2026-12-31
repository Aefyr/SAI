package com.aefyr.sai.adapters

import android.content.Context
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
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

class DonateAdapter(context: Context, donationStatusRenderer: DonationStatusRenderer) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var mInflater: LayoutInflater

    private var mDonationStatus: DonationStatus? = null
    private var mDonationStatusRenderer: DonationStatusRenderer
    private var mProducts: List<BillingProduct>? = null

    private var mProductInteractionListener: OnProductInteractionListener? = null

    init {
        mInflater = LayoutInflater.from(context)
        mDonationStatusRenderer = donationStatusRenderer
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
        return mProducts!!.get(if (mDonationStatus == null) adapterPosition else adapterPosition - 1)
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

        private lateinit var mMessage: TextView
        private lateinit var mIcon: AppCompatImageView

        init {
            mMessage = itemView.findViewById(R.id.tv_donate_header)
            mIcon = itemView.findViewById(R.id.iv_donate_header)
        }

        fun bindTo(status: DonationStatus) {
            mMessage.setText(mDonationStatusRenderer.getText(itemView.getContext(), status))
            mIcon.setImageDrawable(mDonationStatusRenderer.getIcon(itemView.getContext(), status))
        }
    }

    interface OnProductInteractionListener {
        fun onProductClicked(product: BillingProduct)
    }

    private inner class ProductViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private lateinit var mTitle: TextView
        private lateinit var mDesc: TextView
        private lateinit var mPrice: TextView

        private lateinit var mIcon: ImageView

        private lateinit var mContainer: ViewGroup

        init {
            mTitle = itemView.findViewById(R.id.tv_donate_product_title)
            mDesc = itemView.findViewById(R.id.tv_donate_product_desc)
            mPrice = itemView.findViewById(R.id.tv_donate_product_price)

            mIcon = itemView.findViewById(R.id.iv_donate_product_icon)

            mContainer = itemView.findViewById(R.id.container_donate_product)

            mContainer.setOnClickListener { v ->
                val adapterPosition = getAdapterPosition()
                if (adapterPosition == RecyclerView.NO_POSITION)
                    return@setOnClickListener

                mProductInteractionListener?.onProductClicked(getBillingProductAt(adapterPosition))
            }
        }

        fun bindTo(product: BillingProduct) {
            mTitle.setText(product.getTitle())
            mDesc.setText(product.getDescription())
            mPrice.setText(product.getPrice())

            val placeholder: Drawable? = itemView.getContext().getDrawable(R.drawable.placeholder_donate_product)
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
