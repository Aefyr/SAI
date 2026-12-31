package com.aefyr.sai.ui.activities

import android.os.Bundle
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.aefyr.sai.R
import com.aefyr.sai.adapters.LicensesAdapter
import com.aefyr.sai.viewmodels.LicensesViewModel

class LicensesActivity : ThemedActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_licenses)

        val recyclerView = findViewById<RecyclerView>(R.id.rv_licenses)

        recyclerView.setLayoutManager(LinearLayoutManager(this))
        recyclerView.getRecycledViewPool().setMaxRecycledViews(0, 16)

        val adapter = LicensesAdapter(this)
        recyclerView.setAdapter(adapter)

        val viewModel = ViewModelProvider(this).get(LicensesViewModel::class.java)
        viewModel.getLicenses().observe(this) { licenses -> adapter.setLicenses(licenses) }
    }
}
