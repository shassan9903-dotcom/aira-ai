package com.aira.ai

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** Awaaz: ElevenLabs key + Voice ID ho to realistic awaaz, warna phone ki TTS. */
object Voice {
    const val XI_MODEL = "eleven_multilingual_v2"
    private var tts: TextToSpeech? = null
    private var ready = false
    private var player: MediaPlayer? = null
    @Volatile var speaking = false

    fun init(c: Context) {
        if (tts != null) return
        tts = TextToSpeech(c.applicationContext) { s ->
            if (s == TextToSpeech.SUCCESS) {
                val t = tts!!
                val l = listOf(Locale("ur", "PK"), Locale("hi", "IN"), Locale.US).firstOrNull { t.isLanguageAvailable(it) >= TextToSpeech.LANG_AVAILABLE }
                if (l != null) t.language = l
                t.setPitch(1.1f); ready = true
            }
        }
    }

    fun speak(c: Context, text: String, done0: () -> Unit) {
        val p = c.getSharedPreferences("aira", 0)
        if (p.getBoolean("mute", false)) { done0(); return }
        speaking = true
        val done = { speaking = false; done0() }
        val key = p.getString("xi_key", "")?.trim().orEmpty()
        val voice = p.getString("xi_voice", "")?.trim().orEmpty()
        if (key.isEmpty() || voice.isEmpty()) { fallback(text, done); return }
        Thread {
            try {
                val con = URL("https://api.elevenlabs.io/v1/text-to-speech/$voice").openConnection() as HttpURLConnection
                con.requestMethod = "POST"; con.doOutput = true; con.connectTimeout = 15000; con.readTimeout = 30000
                con.setRequestProperty("xi-api-key", key)
                con.setRequestProperty("Content-Type", "application/json")
                con.setRequestProperty("Accept", "audio/mpeg")
                con.outputStream.use { it.write(JSONObject().put("text", text).put("model_id", XI_MODEL).toString().toByteArray()) }
                if (con.responseCode != 200) throw RuntimeException("xi ${con.responseCode}")
                val f = File(c.cacheDir, "aira.mp3"); f.writeBytes(con.inputStream.readBytes())
                player?.release()
                player = MediaPlayer().apply {
                    setDataSource(f.absolutePath)
                    setOnCompletionListener { it.release(); done() }
                    setOnErrorListener { m, _, _ -> m.release(); done(); true }
                    prepare(); start()
                }
            } catch (e: Exception) { fallback(text, done) }
        }.start()
    }

    private fun fallback(text: String, done: () -> Unit) {
        val t = tts
        if (t == null || !ready) { done(); return }
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { done() }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) { done() }
        })
        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aira")
    }

    fun stop() { tts?.stop(); player?.release(); player = null }
}
