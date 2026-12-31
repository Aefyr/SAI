package com.aefyr.sai.utils

import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.app.UiModeManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.inputmethod.InputMethodManager
import androidx.annotation.AttrRes
import androidx.annotation.Nullable
import androidx.fragment.app.Fragment
import com.aefyr.sai.R
import com.bumptech.glide.Glide
import com.bumptech.glide.request.FutureTarget
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.PrintWriter
import java.io.StringWriter
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry

class Utils {
    companion object {
        private const val TAG = "SAIUtils"

        @Nullable
        @JvmStatic
        fun getAppLabel(c: Context, packageName: String): String? {
            try {
                val pm = c.getPackageManager()
                val appInfo = pm.getApplicationInfo(packageName, 0)
                return pm.getApplicationLabel(appInfo).toString()
            } catch (e: Exception) {
                return null
            }
        }

        @JvmStatic
        fun throwableToString(throwable: Throwable): String {
            val sw = StringWriter(1024)
            val pw = PrintWriter(sw)

            throwable.printStackTrace(pw)
            pw.close()

            return sw.toString()
        }

        @SuppressLint("PrivateApi")
        @Nullable
        @JvmStatic
        fun getSystemProperty(key: String): String? {
            try {
                return Class.forName("android.os.SystemProperties")
                    .getDeclaredMethod("get", String::class.java)
                    .invoke(null, key) as String?
            } catch (e: Exception) {
                Log.w("SAIUtils", "Unable to use SystemProperties.get", e)
                return null
            }
        }

        @JvmStatic
        fun copyTextToClipboard(c: Context, text: CharSequence) {
            val clipboardManager = c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboardManager.setPrimaryClip(ClipData.newPlainText("text", text))
        }

        @JvmStatic
        fun getFileNameFromZipEntry(zipEntry: ZipEntry): String {
            val path = zipEntry.getName()
            val lastIndexOfSeparator = path.lastIndexOf("/")
            if (lastIndexOfSeparator == -1)
                return path
            return path.substring(lastIndexOfSeparator + 1)
        }

        @JvmStatic
        fun apiIsAtLeast(sdkInt: Int): Boolean {
            return Build.VERSION.SDK_INT >= sdkInt
        }

        @JvmStatic
        fun hideKeyboard(activity: Activity) {
            val inputMethodManager = activity.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            inputMethodManager.hideSoftInputFromWindow(activity.getWindow().getDecorView().getWindowToken(), 0)
        }

        @JvmStatic
        fun hideKeyboard(fragment: Fragment) {
            val activity = fragment.getActivity()
            if (activity != null) {
                hideKeyboard(activity)
                return
            }

            val inputMethodManager = fragment.requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            inputMethodManager.hideSoftInputFromWindow(fragment.requireView().getWindowToken(), 0)
        }

        @JvmStatic
        fun escapeFileName(name: String): String {
            return name.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        }

        private var sSizeDecimalFormat: DecimalFormat? = null

        @JvmStatic
        fun formatSize(c: Context, bytes: Long): String {
            val decimalFormat = sSizeDecimalFormat ?: DecimalFormat("#.##").also { format ->
                format.setDecimalFormatSymbols(DecimalFormatSymbols.getInstance(Locale.US))
                sSizeDecimalFormat = format
            }

            val units = c.getResources().getStringArray(R.array.size_units)

            for (i in units.indices) {

                val size = bytes.toFloat() / Math.pow(1024.0, i.toDouble()).toFloat()

                if (size < 1024)
                    return String.format("%s %s", decimalFormat.format(size.toDouble()), units[i])

            }

            return bytes.toString() + " B"
        }

        @JvmStatic
        fun getThemeColor(c: Context, @AttrRes attribute: Int): Int {
            val typedValue = TypedValue()
            c.getTheme().resolveAttribute(attribute, typedValue, true)
            return typedValue.data
        }

        private var sMainThreadHandler: Handler = Handler(Looper.getMainLooper())

        @JvmStatic
        fun onMainThread(r: Runnable) {
            sMainThreadHandler.post(r)
        }

        @Nullable
        @JvmStatic
        fun getExtension(fileName: String): String? {
            val lastDotIndex = fileName.lastIndexOf('.')
            if (lastDotIndex == -1)
                return null

            return fileName.substring(lastDotIndex + 1)
        }

        @Nullable
        @JvmStatic
        fun getFileNameWithoutExtension(fileName: String): String? {
            val lastDotIndex = fileName.lastIndexOf('.')
            if (lastDotIndex == -1)
                return null

            return fileName.substring(0, lastDotIndex)
        }

        @JvmStatic
        fun softRestartApp(c: Context) {
            val activityManager = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            for (task in activityManager.getAppTasks())
                task.finishAndRemoveTask()

            val intent = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName())
            c.startActivity(intent)
        }

        @JvmStatic
        fun hardRestartApp(c: Context) {
            val activityManager = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            for (task in activityManager.getAppTasks())
                task.finishAndRemoveTask()

            val intent = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName())
            c.startActivity(intent)
            System.exit(0)
        }

        @JvmStatic
        fun dpToPx(c: Context, dp: Int): Int {
            return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp.toFloat(), c.getResources().getDisplayMetrics()).toInt()
        }

        @JvmStatic
        fun spToPx(c: Context, dp: Int): Int {
            return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, dp.toFloat(), c.getResources().getDisplayMetrics()).toInt()
        }

        @JvmStatic
        fun isTv(c: Context): Boolean {
            val uiModeManager = c.getSystemService(Context.UI_MODE_SERVICE) as UiModeManager
            return uiModeManager.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION
        }

        @Nullable
        @JvmStatic
        fun <T> getParentAs(fragment: Fragment, asClass: Class<T>): T? {
            var parent: Any? = fragment.getParentFragment()
            if (parent == null)
                parent = fragment.getActivity()

            if (asClass.isInstance(parent))
                return asClass.cast(parent)

            return null
        }

        /**
         * Create a file within `dir` directory in app's cache directory. File will have a random name.
         * Even though this method is called createTEMPfile, created file won't be deleted automatically
         *
         * @param context
         * @param dir
         * @param extension
         * @return
         */
        @Nullable
        @JvmStatic
        fun createTempFileInCache(context: Context, dir: String, extension: String): File? {
            val directory = File(context.getCacheDir(), dir)
            if (!directory.exists() && !directory.mkdir())
                return null

            return createUniqueFileInDirectory(directory, extension)
        }

        @Nullable
        @JvmStatic
        fun createUniqueFileInDirectory(dir: File, extension: String): File? {
            if (!dir.exists() && !dir.mkdirs() && !dir.exists())
                return null

            if (!dir.canWrite())
                return null

            var file: File? = null
            while (file == null || file.exists())
                file = File(dir, UUID.randomUUID().toString() + "." + extension)

            return file
        }

        @JvmStatic
        @Throws(Exception::class)
        fun saveImageFromUriAsPng(context: Context, imageUri: Uri): File {
            val target: FutureTarget<Bitmap> = Glide.with(context)
                .asBitmap()
                .load(imageUri)
                .submit()

            try {
                val bitmap = target.get()

                val tempFile = createTempFileInCache(context, "Utils.saveImageFromUriAsPng", "png")
                    ?: throw IOException("Unable to create file for image")

                FileOutputStream(tempFile).use { outputStream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                }

                return tempFile
            } finally {
                Glide.with(context).clear(target)
            }
        }

        @JvmStatic
        @Throws(Exception::class)
        fun saveDrawableAsPng(drawable: Drawable, pngFile: File) {

            var bitmap: Bitmap? = null
            try {
                val bmp = Bitmap.createBitmap(drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight(), Bitmap.Config.ARGB_8888)
                bitmap = bmp
                val canvas = Canvas(bmp)
                drawable.setBounds(0, 0, drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight())
                drawable.draw(canvas)

                FileOutputStream(pngFile).use { outputStream ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                }

            } finally {
                bitmap?.recycle()
            }

        }

        private val HEX_ARRAY: CharArray = "0123456789ABCDEF".toCharArray()

        @JvmStatic
        fun bytesToHex(bytes: ByteArray): String {
            val hexChars = CharArray(bytes.size * 2)
            for (j in bytes.indices) {
                val v = bytes[j].toInt() and 0xFF
                hexChars[j * 2] = HEX_ARRAY[v ushr 4]
                hexChars[j * 2 + 1] = HEX_ARRAY[v and 0x0F]
            }
            return String(hexChars)
        }
    }
}
