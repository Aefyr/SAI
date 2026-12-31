package com.aefyr.sai.ui.fragments

import android.os.Bundle
import android.view.View

import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

import com.aefyr.sai.R
import com.aefyr.sai.adapters.DonateAdapter
import com.aefyr.sai.billing.BillingManager
import com.aefyr.sai.billing.BillingProduct
import com.aefyr.sai.billing.DefaultBillingManager

class DonateFragment : SaiBaseFragment(), DonateAdapter.OnProductInteractionListener {

    private lateinit var mBillingManager: BillingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mBillingManager = DefaultBillingManager.getInstance(requireContext())
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recycler = findViewById<RecyclerView>(R.id.rv_donate)
        recycler.setLayoutManager(LinearLayoutManager(requireContext()))

        val adapter = DonateAdapter(requireContext(), mBillingManager.getDonationStatusRenderer())
        adapter.setOnProductInteractionListener(this)
        recycler.setAdapter(adapter)

        mBillingManager.getDonationStatus().observe(getViewLifecycleOwner()) { donationStatus ->
            adapter.setDonationStatus(donationStatus)
        }
        mBillingManager.getPurchasableProducts().observe(getViewLifecycleOwner()) { products ->
            adapter.setProducts(products)
        }
    }

    override fun layoutId(): Int {
        return R.layout.fragment_donate
    }

    override fun onProductClicked(product: BillingProduct) {
        mBillingManager.launchBillingFlow(requireActivity(), product)
    }
}
