package com.example.ui.theme

import android.content.Context
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

enum class VazirmatnDownloadState {
    BUNDLED_OFFLINE,
    DOWNLOADING,
    DOWNLOADED,
}

object VazirmatnFontManager {

    private val downloadMutex = Mutex()
    private const val MAX_FONT_BYTES = 2 * 1024 * 1024 // 2 MB safety cap per TTF file

    private data class FontWeightAsset(
        val fileName: String,
        val weight: FontWeight,
        val primaryUrl: String,
        val fallbackUrl: String,
    )

    private val ASSETS = listOf(
        FontWeightAsset(
            fileName = "Vazirmatn-Regular.ttf",
            weight = FontWeight.Normal,
            primaryUrl = "https://cdn.jsdelivr.net/gh/rastikerdar/vazirmatn@v33.003/fonts/ttf/Vazirmatn-Regular.ttf",
            fallbackUrl = "https://raw.githubusercontent.com/rastikerdar/vazirmatn/v33.003/fonts/ttf/Vazirmatn-Regular.ttf",
        ),
        FontWeightAsset(
            fileName = "Vazirmatn-Medium.ttf",
            weight = FontWeight.Medium,
            primaryUrl = "https://cdn.jsdelivr.net/gh/rastikerdar/vazirmatn@v33.003/fonts/ttf/Vazirmatn-Medium.ttf",
            fallbackUrl = "https://raw.githubusercontent.com/rastikerdar/vazirmatn/v33.003/fonts/ttf/Vazirmatn-Medium.ttf",
        ),
        FontWeightAsset(
            fileName = "Vazirmatn-Bold.ttf",
            weight = FontWeight.Bold,
            primaryUrl = "https://cdn.jsdelivr.net/gh/rastikerdar/vazirmatn@v33.003/fonts/ttf/Vazirmatn-Bold.ttf",
            fallbackUrl = "https://raw.githubusercontent.com/rastikerdar/vazirmatn/v33.003/fonts/ttf/Vazirmatn-Bold.ttf",
        ),
        FontWeightAsset(
            fileName = "Vazirmatn-ExtraBold.ttf",
            weight = FontWeight.ExtraBold,
            primaryUrl = "https://cdn.jsdelivr.net/gh/rastikerdar/vazirmatn@v33.003/fonts/ttf/Vazirmatn-ExtraBold.ttf",
            fallbackUrl = "https://raw.githubusercontent.com/rastikerdar/vazirmatn/v33.003/fonts/ttf/Vazirmatn-ExtraBold.ttf",
        ),
    )

    private fun fontDir(context: Context): File = File(context.filesDir, "fonts/vazirmatn")

    fun isDownloaded(context: Context): Boolean {
        val dir = fontDir(context)
        return ASSETS.all { asset ->
            val f = File(dir, asset.fileName)
            f.exists() && f.length() > 16_384L
        }
    }

    fun loadCachedFontFamily(context: Context): FontFamily? {
        if (!isDownloaded(context)) return null
        val dir = fontDir(context)
        return try {
            val fonts = ASSETS.map { asset ->
                val f = File(dir, asset.fileName)
                // Verify each font file can be decoded by Android Skia before exposing to Compose
                Typeface.createFromFile(f)
                Font(file = f, weight = asset.weight)
            }
            FontFamily(fonts)
        } catch (_: Exception) {
            null
        }
    }

    fun isInternetAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun downloadIfNeeded(context: Context): FontFamily? = downloadMutex.withLock {
        loadCachedFontFamily(context)?.let { return@withLock it }
        if (!isInternetAvailable(context)) return@withLock null

        withContext(Dispatchers.IO) {
            val dir = fontDir(context)
            if (!dir.exists()) dir.mkdirs()

            var allOk = true
            for (asset in ASSETS) {
                val targetFile = File(dir, asset.fileName)
                if (targetFile.exists() && targetFile.length() > 16_384L) continue
                val ok = downloadSingleFont(asset.primaryUrl, targetFile) ||
                    downloadSingleFont(asset.fallbackUrl, targetFile)
                if (!ok) {
                    allOk = false
                    break
                }
            }

            if (allOk) loadCachedFontFamily(context) else null
        }
    }

    fun observeFirstInternetConnection(
        context: Context,
        onConnected: () -> Unit,
    ): () -> Unit {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return {}

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                onConnected()
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                if (networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                    onConnected()
                }
            }
        }

        return try {
            cm.registerDefaultNetworkCallback(callback)
            val unregister: () -> Unit = {
                try {
                    cm.unregisterNetworkCallback(callback)
                } catch (_: Exception) {
                }
            }
            unregister
        } catch (_: Exception) {
            {}
        }
    }

    private fun downloadSingleFont(urlString: String, targetFile: File): Boolean {
        val tmpFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            if (url.protocol != "https") return false
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                requestMethod = "GET"
            }
            if (conn.responseCode !in 200..299) return false

            var totalBytes = 0
            conn.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalBytes += read
                        if (totalBytes > MAX_FONT_BYTES) {
                            tmpFile.delete()
                            return false
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }

            if (totalBytes < 16_384 || !hasValidFontHeader(tmpFile)) {
                tmpFile.delete()
                return false
            }

            // Validate via Android Typeface parser before committing
            Typeface.createFromFile(tmpFile)

            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
            true
        } catch (_: Exception) {
            tmpFile.delete()
            false
        } finally {
            conn?.disconnect()
        }
    }

    private fun hasValidFontHeader(file: File): Boolean {
        return try {
            val header = ByteArray(4)
            file.inputStream().use { if (it.read(header) < 4) return false }
            val isTrueType = header[0] == 0x00.toByte() &&
                header[1] == 0x01.toByte() &&
                header[2] == 0x00.toByte() &&
                header[3] == 0x00.toByte()
            val isOpenType = header[0] == 'O'.code.toByte() &&
                header[1] == 'T'.code.toByte() &&
                header[2] == 'T'.code.toByte() &&
                header[3] == 'O'.code.toByte()
            isTrueType || isOpenType
        } catch (_: Exception) {
            false
        }
    }
}
