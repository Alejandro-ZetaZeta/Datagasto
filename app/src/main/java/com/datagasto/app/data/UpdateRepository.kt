package com.datagasto.app.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.datagasto.app.BuildConfig
import com.datagasto.app.util.ReleaseAsset
import com.datagasto.app.util.normalizeVersion
import com.datagasto.app.util.pickApkAsset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

const val UPDATE_REPO = "Alejandro-ZetaZeta/Datagasto"

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val version: String, val notes: String, val asset: ReleaseAsset) : UpdateState
    data class Downloading(val version: String, val progress: Float?) : UpdateState
    data class ReadyToInstall(val version: String, val apkPath: String) : UpdateState
    data class Failed(val message: String) : UpdateState
}

class UpdateException(message: String) : Exception(message)

data class LatestRelease(
    val version: String,
    val notes: String,
    val apk: ReleaseAsset?,
)

class UpdateRepository(context: Context) {
    private val appContext = context.applicationContext

    /** Devuelve null si el repositorio todavía no tiene releases publicadas. */
    suspend fun fetchLatestRelease(): LatestRelease? = withContext(Dispatchers.IO) {
        val connection = openConnection("https://api.github.com/repos/$UPDATE_REPO/releases/latest").apply {
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) return@withContext null
            if (code == 403) throw UpdateException("GitHub limitó las comprobaciones por ahora. Inténtalo más tarde.")
            if (code !in 200..299) throw UpdateException("GitHub respondió con error $code.")
            val json = JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
            val tag = json.optString("tag_name").trim()
            if (tag.isEmpty()) throw UpdateException("La última versión publicada no tiene un tag válido.")
            val assetsJson = json.optJSONArray("assets")
            val assets = buildList {
                if (assetsJson != null) {
                    for (i in 0 until assetsJson.length()) {
                        val item = assetsJson.optJSONObject(i) ?: continue
                        add(
                            ReleaseAsset(
                                name = item.optString("name"),
                                downloadUrl = item.optString("browser_download_url"),
                                sizeBytes = item.optLong("size"),
                            ),
                        )
                    }
                }
            }
            LatestRelease(
                version = normalizeVersion(tag),
                notes = json.optString("body").trim(),
                apk = pickApkAsset(assets),
            )
        } finally {
            connection.disconnect()
        }
    }

    suspend fun downloadApk(
        asset: ReleaseAsset,
        version: String,
        onProgress: (Float?) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(appContext.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val safeVersion = version.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "update" }
        val target = File(dir, "Datagasto-$safeVersion.apk")
        val partial = File(dir, "${target.name}.part")
        val connection = openConnection(asset.downloadUrl)
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw UpdateException("No se pudo descargar el APK (error $code).")
            val total = connection.contentLengthLong.takeIf { it > 0L } ?: asset.sizeBytes
            onProgress(0f)
            connection.inputStream.use { input ->
                partial.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var downloaded = 0L
                    var lastPercent = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0L) {
                            val percent = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent / 100f)
                            }
                        }
                    }
                }
            }
            if (asset.sizeBytes > 0L && partial.length() != asset.sizeBytes) {
                throw UpdateException("La descarga quedó incompleta. Inténtalo de nuevo.")
            }
            if (!partial.renameTo(target)) {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            }
            validateApk(target)
            onProgress(1f)
            target
        } catch (e: Throwable) {
            partial.delete()
            target.delete()
            throw e
        } finally {
            connection.disconnect()
        }
    }

    fun canInstallPackages(): Boolean = appContext.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            "package:${appContext.packageName}".toUri(),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(intent) }
    }

    fun installApk(file: File): Boolean {
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            clipData = ClipData.newRawUri("Datagasto", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { appContext.startActivity(intent) }.isSuccess
    }

    private fun openConnection(url: String): HttpURLConnection {
        if (!url.startsWith("https://")) throw UpdateException("La dirección de descarga no es segura.")
        return (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Datagasto/${BuildConfig.VERSION_NAME}")
        }
    }

    @Suppress("DEPRECATION")
    private fun validateApk(file: File) {
        val info = appContext.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
            ?: throw UpdateException("El archivo descargado no es un APK válido.")
        if (info.packageName != appContext.packageName) {
            throw UpdateException("El APK descargado no corresponde a Datagasto.")
        }
        if (info.longVersionCode <= BuildConfig.VERSION_CODE.toLong()) {
            throw UpdateException("El APK descargado no es más reciente que la versión instalada.")
        }
    }
}
