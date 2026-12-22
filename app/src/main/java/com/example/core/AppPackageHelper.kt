package com.example.core

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class ApkBuildInfo(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Int,
    val buildDateMvt: String,
    val apkSizeLabel: String,
    val minSdk: Int,
    val targetSdk: Int,
)

object AppPackageHelper {
    fun readBuildInfo(context: Context): ApkBuildInfo {
        val sourceFile = runCatching { File(context.applicationInfo.sourceDir) }.getOrNull()
        val bytes = if (sourceFile != null && sourceFile.exists()) sourceFile.length() else 0L
        val sizeMb = if (bytes > 0L) {
            String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        } else {
            "Unavailable"
        }
        return ApkBuildInfo(
            appName = "Grow Group HVAC",
            packageName = context.packageName,
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            buildDateMvt = BuildConfig.BUILD_DATE_MVT,
            apkSizeLabel = sizeMb,
            minSdk = 24,
            targetSdk = 37,
        )
    }

    /**
     * Copies the real currently installed APK file to cache/apk/GROW_GROUP_HVAC.apk
     * and launches the Android Share / Save menu. Never uses a placeholder or fake file.
     */
    suspend fun shareInstalledApk(context: Context): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val source = File(context.applicationInfo.sourceDir)
            check(source.exists() && source.canRead()) {
                "Installed APK file is not accessible on this device."
            }
            val outDir = File(context.cacheDir, "apk").apply { mkdirs() }
            val dest = File(outDir, "GROW_GROUP_HVAC.apk")
            source.copyTo(dest, overwrite = true)

            withContext(Dispatchers.Main) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    dest,
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.android.package-archive"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "GROW_GROUP_HVAC.apk (v${BuildConfig.VERSION_NAME})")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Download / Share GROW_GROUP_HVAC.apk"))
            }
            dest
        }
    }
}
