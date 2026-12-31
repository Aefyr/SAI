package com.aefyr.sai.viewmodels

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.aefyr.sai.adapters.selection.Selection
import com.aefyr.sai.adapters.selection.SimpleKeyStorage
import com.aefyr.sai.model.backup.BackupNameFormatBuilder
import com.aefyr.sai.model.common.PackageMeta

class NameFormatBuilderViewModel(appContext: Context, format: String) : ViewModel(), Selection.Observer<BackupNameFormatBuilder.Part> {

    private val mOwnMeta: PackageMeta = requireNotNull(PackageMeta.forPackage(appContext, appContext.getPackageName()))
    private val mSelection: Selection<BackupNameFormatBuilder.Part> = Selection(SimpleKeyStorage<BackupNameFormatBuilder.Part>())

    private val mBackupNameFormatBuilder: BackupNameFormatBuilder
    private var mLiveFormat: MutableLiveData<BackupNameFormatBuilder>

    init {
        mBackupNameFormatBuilder = BackupNameFormatBuilder.fromFormatString(format)
        for (part in mBackupNameFormatBuilder.getParts())
            mSelection.setSelected(part, true)

        mLiveFormat = MutableLiveData(mBackupNameFormatBuilder)

        mSelection.addObserver(this)
    }

    fun getSelection(): Selection<BackupNameFormatBuilder.Part> {
        return mSelection
    }

    fun getOwnMeta(): PackageMeta {
        return mOwnMeta
    }

    fun getFormat(): LiveData<BackupNameFormatBuilder> {
        return mLiveFormat
    }

    override fun onCleared() {
        mSelection.removeObserver(this)
    }

    override fun onKeySelectionChanged(selection: Selection<BackupNameFormatBuilder.Part>, key: BackupNameFormatBuilder.Part, selected: Boolean) {
        if (selected)
            mBackupNameFormatBuilder.addPart(key)
        else
            mBackupNameFormatBuilder.removePart(key)

        mLiveFormat.setValue(mBackupNameFormatBuilder)
    }

    override fun onCleared(selection: Selection<BackupNameFormatBuilder.Part>) {
        mBackupNameFormatBuilder.getParts().clear()
        mLiveFormat.setValue(mBackupNameFormatBuilder)
    }

    override fun onMultipleKeysSelectionChanged(selection: Selection<BackupNameFormatBuilder.Part>, keys: Collection<BackupNameFormatBuilder.Part>, selected: Boolean) {
        if (selected) {
            for (part in keys)
                mBackupNameFormatBuilder.addPart(part)
        } else {
            for (part in keys)
                mBackupNameFormatBuilder.removePart(part)
        }

        mLiveFormat.setValue(mBackupNameFormatBuilder)
    }

    class Factory(context: Context, format: String) : ViewModelProvider.Factory {

        private val mAppContext: Context = context.getApplicationContext()
        private val mFormat: String = format

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NameFormatBuilderViewModel(mAppContext, mFormat) as T
        }
    }
}
