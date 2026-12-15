package com.genoma.blokora.game.account

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** The signed-in player's profile photo, kept as a file so it shows offline. */
interface ProfilePhotos {
    /** Where the photo is kept; it may not exist. */
    val file: File

    /** Downloads the photo at [url] and keeps it. Returns false if that failed. */
    suspend fun save(url: String): Boolean

    suspend fun clear()
}

/** [ProfilePhotos] in a file in the app's private storage, downloaded over HTTPS. */
class FileProfilePhotos(directory: File) : ProfilePhotos {

    override val file: File = File(directory, "profile_photo.png")

    override suspend fun save(url: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val bytes = download(largerGooglePhoto(url))
            // Decoding proves it's an image before it replaces the old one.
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext false
            val png = ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writeBytes(png)
            if (!temp.renameTo(file)) {
                file.delete()
                temp.renameTo(file)
            }
            true
        } catch (e: IOException) {
            Log.w(TAG, "Couldn't save the profile photo", e)
            false
        }
    }

    override suspend fun clear() {
        withContext(Dispatchers.IO) { file.delete() }
    }

    private fun download(url: String): ByteArray {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.instanceFollowRedirects = true
            if (connection.responseCode !in 200..299) throw IOException("HTTP ${connection.responseCode}")
            return connection.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    out.write(buffer, 0, read)
                    if (out.size() > MAX_BYTES) throw IOException("Photo too large")
                }
                out.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val TAG = "ProfilePhotos"
        const val TIMEOUT_MS = 10_000
        const val MAX_BYTES = 2 * 1024 * 1024

        /** Google photo URLs end in a size such as "=s96-c"; ask for one sharp enough for the profile. */
        fun largerGooglePhoto(url: String): String = url.replace(Regex("=s\\d+(-c)?$"), "=s256-c")
    }
}
