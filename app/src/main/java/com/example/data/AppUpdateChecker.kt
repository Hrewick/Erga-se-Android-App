package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

data class AppVersionInfo(
    val installedVersionCode: Long,
    val installedVersionName: String,
    val latestVersionCode: Long,
    val latestVersionName: String,
    val notes: String,
    val downloadUrl: String,
    val forceUpdate: Boolean
)

object AppUpdateChecker {
    private const val TAG = "AppUpdateChecker"
    private const val FETCH_TIMEOUT_MS = 8_000L

    fun getInstalledVersion(context: Context): Pair<Long, String> {
        return runCatching {
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
            val name = pkgInfo.versionName?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
            code to name
        }.getOrElse {
            BuildConfig.VERSION_CODE.toLong() to BuildConfig.VERSION_NAME
        }
    }

    fun isValidHttpsUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() || it.isISOControl() }) {
            return false
        }
        return runCatching {
            val uri = Uri.parse(trimmed)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    /**
     * Reads public read-only document `app_config/version` from the app's configured Firestore database.
     * Silently returns null when offline, missing, invalid, or already up to date.
     */
    suspend fun checkForUpdate(context: Context): AppVersionInfo? {
        return try {
            if (FirebaseApp.getApps(context).isEmpty()) return null

            val dbId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)

            val doc = withTimeoutOrNull(FETCH_TIMEOUT_MS) {
                db.collection("app_config")
                    .document("version")
                    .get()
                    .await()
            } ?: return null

            if (!doc.exists()) return null

            val rawCode = doc.get("latestVersionCode")
            val latestCode = when (rawCode) {
                is Number -> rawCode.toLong()
                is String -> rawCode.trim().toLongOrNull() ?: 0L
                else -> 0L
            }
            if (latestCode <= 0L) return null

            val (installedCode, installedName) = getInstalledVersion(context)
            if (latestCode <= installedCode) return null

            val latestName = (doc.get("latestVersionName") as? String)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.take(32)
                ?: "v$latestCode"

            val notes = (doc.get("notes") as? String)
                ?.trim()
                .orEmpty()
                .take(400)

            val rawUrl = (doc.get("downloadUrl") as? String)?.trim().orEmpty()
            val safeDownloadUrl = if (isValidHttpsUrl(rawUrl)) rawUrl else ""

            val forceUpdate = doc.get("forceUpdate") as? Boolean ?: false

            AppVersionInfo(
                installedVersionCode = installedCode,
                installedVersionName = installedName,
                latestVersionCode = latestCode,
                latestVersionName = latestName,
                notes = notes,
                downloadUrl = safeDownloadUrl,
                forceUpdate = forceUpdate
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Silent version check skip: ${e.javaClass.simpleName}")
            null
        }
    }
}
