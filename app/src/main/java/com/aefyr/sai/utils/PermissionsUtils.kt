package com.aefyr.sai.utils

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment

class PermissionsUtils {
    companion object {
        const val REQUEST_CODE_STORAGE_PERMISSIONS = 322
        const val REQUEST_CODE_POST_NOTIFICATIONS = 323
        const val REQUEST_CODE_SHIZUKU = 1337

        @JvmStatic
        fun checkAndRequestStoragePermissions(a: Activity): Boolean {
            return checkAndRequestPermissions(a, arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE), REQUEST_CODE_STORAGE_PERMISSIONS)
        }

        @JvmStatic
        fun checkAndRequestStoragePermissions(f: Fragment): Boolean {
            return checkAndRequestPermissions(f, arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE), REQUEST_CODE_STORAGE_PERMISSIONS)
        }

        @JvmStatic
        fun checkAndRequestShizukuPermissions(a: Activity): Boolean {
            return checkAndRequestPermissions(a, arrayOf("moe.shizuku.manager.permission.API_V23"), REQUEST_CODE_SHIZUKU)
        }

        @JvmStatic
        fun checkAndRequestShizukuPermissions(f: Fragment): Boolean {
            return checkAndRequestPermissions(f, arrayOf("moe.shizuku.manager.permission.API_V23"), REQUEST_CODE_SHIZUKU)
        }

        @JvmStatic
        fun checkAndRequestNotificationPermission(a: Activity): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU)
                return true

            return checkAndRequestPermissions(a, arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_CODE_POST_NOTIFICATIONS)
        }

        private fun checkAndRequestPermissions(a: Activity, permissions: Array<String>, requestCode: Int): Boolean {
            if (Build.VERSION.SDK_INT < 23)
                return true

            for (permission in permissions) {
                if (ActivityCompat.checkSelfPermission(a, permission) == PackageManager.PERMISSION_DENIED) {
                    a.requestPermissions(permissions, requestCode)
                    return false
                }
            }
            return true
        }

        private fun checkAndRequestPermissions(f: Fragment, permissions: Array<String>, requestCode: Int): Boolean {
            if (Build.VERSION.SDK_INT < 23)
                return true

            for (permission in permissions) {
                if (ActivityCompat.checkSelfPermission(f.requireContext(), permission) == PackageManager.PERMISSION_DENIED) {
                    f.requestPermissions(permissions, requestCode)
                    return false
                }
            }
            return true
        }
    }

}
