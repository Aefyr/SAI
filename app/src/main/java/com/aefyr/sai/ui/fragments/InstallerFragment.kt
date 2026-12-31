package com.aefyr.sai.ui.fragments

import android.net.Uri

abstract class InstallerFragment : SaiBaseFragment() {

    abstract fun handleActionView(uri: Uri)

}
