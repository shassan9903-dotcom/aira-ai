package com.aira.ai

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.*
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** Hamesha sunne wali service: "Aira ..." sun kar command chalati hai. */
class AiraService : Service() {
    companion object {
        @Volatile var active = false
        @Volatile var startedAt = 0L
        @Volatile var instance: AiraService? = null
        /** UI ka mic: agli baat ko bina "Aira" kahe command samjho. */
        fun listenNow() { instance?.let { it.awaitUntil = SystemClock.elapsedRealtime() + 8000; it.beep() } }
    }
    private var rec: SpeechRecognizer? = null
    private val h = Handler(Looper.getMainLooper())
    @Volatile private var paused = false
    private var running = false
    @Volatile private var awaitUntil = 0L
    private val wake = listOf("aira", "ayra", "aera", "ایرا", "آئرا", "ایرہ", "اے را", "ائرا")

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i?.action == "STOP") { stopSelf(); return START_NOT_STICKY }
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("aira", "Aira", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 0, Intent(this, AiraService::class.java).setAction("STOP"), PendingIntent.FLAG_IMMUTABLE)
        @Suppress("DEPRECATION")
        val n = Notification.Builder(this, "aira").setContentTitle("Aira sun rahi hai")
            .setContentText("\"Aira\" bol kar command dein").setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .addAction(android.R.drawable.ic_media_pause, "Band karein", stop).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE) else startForeground(1, n)
        running = true; active = true; startedAt = SystemClock.elapsedRealtime(); instance = this
        Voice.init(this); startListening()
        return START_STICKY
    }

    private fun startListening() {
        if (!running || paused) return
        if (rec == null) {
            rec = SpeechRecognizer.createSpeechRecognizer(this)
            rec!!.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(p: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(v: Float) {}
                override fun onBufferReceived(b: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(b: Bundle?) {}
                override fun onEvent(t: Int, b: Bundle?) {}
                override fun onError(e: Int) {
                    if (!paused) h.postDelayed({ rec?.cancel(); startListening() }, if (e == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 1500 else 400)
                }
                override fun onResults(b: Bundle?) {
                    b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { handle(it) }
                    if (!paused) h.postDelayed({ startListening() }, 300)
                }
            })
        }
        val lang = getSharedPreferences("aira", 0).getString("lang", "ur-PK")
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
        try { rec!!.startListening(i) } catch (e: Exception) { h.postDelayed({ startListening() }, 2000) }
    }

    private fun handle(text: String) {
        val t = text.lowercase()
        val hit = wake.map { it to t.indexOf(it) }.filter { it.second >= 0 }.minByOrNull { it.second }
        val now = SystemClock.elapsedRealtime()
        if (hit != null) {
            val cmd = text.substring(minOf(text.length, hit.second + hit.first.length)).trim(' ', ',', '،', '.', '!')
            if (cmd.length > 2) runCmd(cmd) else { awaitUntil = now + 8000; beep() }
        } else if (now < awaitUntil) { awaitUntil = 0; runCmd(text) }
    }

    private fun runCmd(cmd: String) {
        paused = true; rec?.cancel()
        Agent.command(this, cmd) { reply ->
            Voice.speak(this, reply) {
                h.post {
                    val r = reply.trimEnd()
                    if (r.endsWith("?") || r.endsWith("؟")) awaitUntil = SystemClock.elapsedRealtime() + 10000
                    paused = false; startListening()
                }
            }
        }
    }

    private fun beep() { try { ToneGenerator(AudioManager.STREAM_MUSIC, 80).startTone(ToneGenerator.TONE_PROP_BEEP, 150) } catch (e: Exception) {} }

    override fun onDestroy() {
        running = false; active = false; instance = null; h.removeCallbacksAndMessages(null)
        rec?.destroy(); rec = null; Voice.stop(); super.onDestroy()
    }
}
