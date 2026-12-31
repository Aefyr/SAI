package com.aefyr.sai.viewmodels

import android.app.Application
import android.content.res.AssetManager
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.aefyr.sai.BuildConfig
import com.aefyr.sai.model.licenses.License
import com.aefyr.sai.utils.IOUtils
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.Collections

class LicensesViewModel(application: Application) : AndroidViewModel(application) {

    private val mLicenses: MutableLiveData<List<License>> = MutableLiveData()
    private val mAreLicensesLoading: MutableLiveData<Boolean> = MutableLiveData()

    init {
        mLicenses.setValue(Collections.emptyList())
        mAreLicensesLoading.setValue(false)

        loadLicences()
    }

    fun getLicenses(): LiveData<List<License>> {
        return mLicenses
    }

    fun getAreLicensesLoading(): LiveData<Boolean> {
        return mAreLicensesLoading
    }

    private fun loadLicences() {
        if (mAreLicensesLoading.getValue()!!)
            return

        mAreLicensesLoading.setValue(true)

        Thread {
            try {
                val assetManager = getApplication<Application>().getAssets()
                val licenses = ArrayList<License>()

                addLicensesForFlavor(assetManager, licenses, "common")
                addLicensesForFlavor(assetManager, licenses, BuildConfig.FLAVOR)

                Collections.sort(licenses) { license1, license2 -> license1.subject.compareTo(license2.subject, ignoreCase = true) }

                mLicenses.postValue(licenses)
                mAreLicensesLoading.postValue(false)
            } catch (e: Exception) {
                Log.wtf("Licenses", e)
                mAreLicensesLoading.postValue(false)
            }
        }.start()
    }

    private fun addLicensesForFlavor(assetManager: AssetManager, licenses: MutableList<License>, flavor: String) {
        val licensesDir = "licenses/$flavor"

        val rawLicenses = assetManager.list(licensesDir)
        if (rawLicenses == null || rawLicenses.isEmpty())
            return

        for (rawLicense in rawLicenses)
            licenses.add(License(rawLicense, IOUtils.readStream(assetManager.open(licensesDir + "/" + rawLicense), StandardCharsets.UTF_8)))
    }
}
