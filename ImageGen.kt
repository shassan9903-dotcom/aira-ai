package com.aira.ai

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.random.Random

object UiImage { @Volatile var sink: ((Bitmap) -> Unit)? = null }

/** Tasveer banana: Pollinations (muft, key nahi chahiye). Chahein to yahan koi aur service (OpenAI, Stability, Imagen) laga sakte hain. */
object ImageGen {
    fun generateSync(c: Context, prompt: String, style: String, ratio: String, model: String): Bitmap? {
        return try {
            val (w, h) = when (ratio) { "16:9" -> 1280 to 720; "9:16" -> 720 to 1280; "4:3" -> 1024 to 768; "3:4" -> 768 to 1024; else -> 1024 to 1024 }
            val full = if (style.isBlank()) prompt else "$prompt, ${style.lowercase()} style"
            val url = "https://image.pollinations.ai/prompt/${Uri.encode(full)}?width=$w&height=$h&model=$model&nologo=true&seed=${Random.nextInt(1_000_000)}"
            val con = URL(url).openConnection() as HttpURLConnection
            con.connectTimeout = 20000; con.readTimeout = 120000
            if (con.responseCode != 200) return null
            val bytes = con.inputStream.readBytes()
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            save(c, bytes)
            bmp
        } catch (e: Exception) { null }
    }

    private fun save(c: Context, bytes: ByteArray) {
        val name = "aira_${System.currentTimeMillis()}.jpg"
        try {
            val cv = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Aira")
            }
            val u = c.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)!!
            c.contentResolver.openOutputStream(u)!!.use { it.write(bytes) }
        } catch (e: Exception) {
            try { File(c.getExternalFilesDir(null), name).writeBytes(bytes) } catch (e2: Exception) {}
        }
    }
}
