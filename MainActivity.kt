package com.aira.ai

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences("aira", Context.MODE_PRIVATE) }
    private val h = Handler(Looper.getMainLooper())
    private lateinit var small: TextView
    private lateinit var big: TextView
    private lateinit var img: ImageView
    private lateinit var input: EditText
    private lateinit var voice: FrameLayout
    private lateinit var sheet: LinearLayout
    private lateinit var timer: TextView
    private lateinit var speakerBtn: TextView
    private var styleI = 0; private var ratioI = 0; private var modelI = 0
    private val styles = listOf("Realistic", "Anime", "3D", "Cinematic", "Painting", "Sketch")
    private val ratios = listOf("1:1", "16:9", "9:16", "4:3")
    private val models = listOf("Flux", "Turbo")
    private val langs = listOf("ur-PK", "en-US", "hi-IN")
    private val PURPLE = 0xFFB13CFF.toInt(); private val PINK = 0xFFFF2D75.toInt()
    private val SURF = 0xFF17171A.toInt(); private val EDGE = 0xFF2B2B30.toInt()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, r: Int, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(r).toFloat(); if (stroke != 0) setStroke(dp(1), stroke)
    }
    private fun grad(o: GradientDrawable.Orientation, vararg c: Int, oval: Boolean = false, r: Int = 0) =
        GradientDrawable(o, c).apply { if (oval) shape = GradientDrawable.OVAL else cornerRadius = dp(r).toFloat() }
    private fun spacer() = View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) }
    private fun circleBtn(t: String, size: Int = 46, click: () -> Unit) = TextView(this).apply {
        text = t; gravity = Gravity.CENTER; textSize = 18f; setTextColor(Color.WHITE)
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xFF1E1E22.toInt()); setStroke(dp(1), EDGE) }
        layoutParams = LinearLayout.LayoutParams(dp(size), dp(size)); setOnClickListener { click() }
    }
    private fun micBtn(size: Int, click: () -> Unit) = TextView(this).apply {
        text = "🎤"; gravity = Gravity.CENTER; textSize = 20f
        background = grad(GradientDrawable.Orientation.TOP_BOTTOM, PURPLE, PINK, oval = true)
        layoutParams = LinearLayout.LayoutParams(dp(size), dp(size)); setOnClickListener { click() }
    }
    private fun chip(label: String, click: (TextView) -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.WHITE); setPadding(dp(14), dp(10), dp(14), dp(10))
        background = rounded(SURF, 20, EDGE)
        layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(8) }
        setOnClickListener { click(this) }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE, Manifest.permission.SEND_SMS)
        if (Build.VERSION.SDK_INT >= 33) perms.add(Manifest.permission.POST_NOTIFICATIONS)
        ActivityCompat.requestPermissions(this, perms.toTypedArray(), 1)
        Voice.init(this)

        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }

        // ---------- HOME ----------
        val home = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(20), dp(16), dp(12)) }
        speakerBtn = circleBtn(if (prefs.getBoolean("mute", false)) "🔇" else "🔊") {
            val m = !prefs.getBoolean("mute", false); prefs.edit().putBoolean("mute", m).apply()
            speakerBtn.text = if (m) "🔇" else "🔊"; if (m) Voice.stop()
        }
        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(8), dp(18), dp(8)); background = rounded(SURF, 26, EDGE)
            addView(TextView(context).apply { text = "✦"; textSize = 20f; setTextColor(PURPLE); setPadding(0, 0, dp(10), 0) })
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply { text = "Aira"; textSize = 15f; setTextColor(Color.WHITE); setTypeface(typeface, android.graphics.Typeface.BOLD) })
                addView(TextView(context).apply { text = "AI Assistant"; textSize = 11f; setTextColor(0xFF8E8E93.toInt()) })
            })
        }
        home.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(circleBtn("☰") { openSettings() }); addView(spacer()); addView(pill); addView(spacer()); addView(speakerBtn)
        })
        home.addView(OrbView(this).apply { layoutParams = LinearLayout.LayoutParams(dp(260), dp(260)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(8) } })
        small = TextView(this).apply { text = "Assalam o alaikum, main Aira hun!"; textSize = 14f; setTextColor(0xFF9A9AA0.toInt()); gravity = Gravity.CENTER }
        big = TextView(this).apply { text = "Main aapki kya madad karun?"; textSize = 28f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(dp(12), dp(6), dp(12), 0) }
        img = ImageView(this).apply {
            visibility = View.GONE; adjustViewBounds = true; scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(-1, dp(260)).apply { topMargin = dp(12) }
            setOnClickListener { visibility = View.GONE }
        }
        home.addView(ScrollView(this).apply {
            addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; addView(small); addView(big); addView(img) })
        }, LinearLayout.LayoutParams(-1, 0, 1f))

        input = EditText(this).apply {
            hint = "Message…"; setHintTextColor(0xFF77777C.toInt()); setTextColor(Color.WHITE); background = null
            setSingleLine(); imeOptions = EditorInfo.IME_ACTION_SEND
            setOnEditorActionListener { _, a, _ -> if (a == EditorInfo.IME_ACTION_SEND) { val t = text.toString(); setText(""); send(t); true } else false }
        }
        fun fill(p: String) { input.setText(p); input.setSelection(p.length); input.requestFocus(); (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(input, 0) }
        val chips1 = LinearLayout(this).apply {
            addView(chip(if (prefs.getBoolean("fast", false)) "⚡ Fast ✓" else "⚡ Fast") { c ->
                val f = !prefs.getBoolean("fast", false); prefs.edit().putBoolean("fast", f).apply()
                c.text = if (f) "⚡ Fast ✓" else "⚡ Fast"
                Toast.makeText(this@MainActivity, if (f) "Tez mode (Haiku)" else "Smart mode (Sonnet)", Toast.LENGTH_SHORT).show()
            })
            addView(chip("📚 Homework") { fill("Mere homework mein madad karo: ") })
            addView(chip("🎨 AI Creation") { sheet.visibility = View.VISIBLE })
            addView(chip("👁 Read Screen") { send("Meri screen par kya hai, mukhtasar batao") })
            addView(chip("🌐 Translate") { fill("Is ka tarjuma karo: ") })
            addView(chip("🔔 Notifications") { send("Mere notifications parh kar sunao") })
        }
        val chips2 = LinearLayout(this).apply {
            addView(chip("💬 WhatsApp") { fill("WhatsApp par  ko likho: ") })
            addView(chip("📞 Call") { fill("Call karo: ") })
            addView(chip("🎬 Videos") { send("Is video ko scroll karke agli video par jao") })
            addView(chip("⏰ Alarm") { fill("Alarm lagao subah ") })
            addView(chip("🔋 Battery") { send("Battery kitni hai?") })
            addView(chip("🔦 Torch") { send("Torch on karo") })
        }
        home.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(chips1) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        home.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(chips2) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        home.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL; background = rounded(SURF, 32, EDGE); setPadding(dp(8), dp(8), dp(8), dp(8))
            addView(circleBtn("+", 40) { sheet.visibility = View.VISIBLE })
            addView(input, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8); marginEnd = dp(8) })
            addView(micBtn(48) { if (AiraService.active) showVoice() else startAira() })
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        root.addView(home, FrameLayout.LayoutParams(-1, -1))

        // ---------- VOICE SCREEN ----------
        voice = FrameLayout(this).apply { setBackgroundColor(Color.BLACK); visibility = View.GONE; isClickable = true }
        voice.addView(View(this).apply { background = grad(GradientDrawable.Orientation.TOP_BOTTOM, 0x00000000, 0xFF5A0A2A.toInt(), 0xFFFF2D55.toInt()) },
            FrameLayout.LayoutParams(-1, dp(340), Gravity.BOTTOM))
        voice.addView(WaveView(this), FrameLayout.LayoutParams(-1, dp(220)).apply { topMargin = dp(130) })
        timer = TextView(this).apply { text = "00:00"; textSize = 22f; setTextColor(Color.WHITE); gravity = Gravity.CENTER }
        voice.addView(timer, FrameLayout.LayoutParams(-1, -2).apply { topMargin = dp(360) })
        voice.addView(TextView(this).apply { text = "Aira sun rahi hai. Bolein: \"Aira, ...\""; textSize = 13f; setTextColor(0xFFCCCCCC.toInt()); gravity = Gravity.CENTER },
            FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { bottomMargin = dp(150) })
        voice.addView(circleBtn("←") { hideVoice() }, FrameLayout.LayoutParams(dp(46), dp(46)).apply { topMargin = dp(40); marginStart = dp(20) })
        voice.addView(circleBtn("⚙") { openSettings() }, FrameLayout.LayoutParams(dp(46), dp(46), Gravity.END).apply { topMargin = dp(40); marginEnd = dp(20) })
        voice.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(circleBtn("⏸", 42) { stopService(Intent(this@MainActivity, AiraService::class.java)); hideVoice(); toast("Aira band ho gayi") })
            addView(spacer()); addView(micBtn(76) { AiraService.listenNow() }); addView(spacer())
            addView(circleBtn("✕", 42) { hideVoice() })
        }, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { bottomMargin = dp(40); marginStart = dp(24); marginEnd = dp(24) })
        root.addView(voice, FrameLayout.LayoutParams(-1, -1))

        // ---------- IMAGE SHEET ----------
        sheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE; setPadding(dp(18), dp(16), dp(18), dp(20))
            background = GradientDrawable().apply { setColor(0xFF141416.toInt()); val r = dp(28).toFloat(); cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f) }
        }
        val tImg = TextView(this).apply { text = "Image"; setTextColor(Color.WHITE); textSize = 13f; setPadding(dp(14), dp(6), dp(14), dp(6)); background = rounded(PURPLE, 14) }
        val tVid = TextView(this).apply { text = "Video"; setTextColor(0xFF77777C.toInt()); textSize = 13f; setPadding(dp(14), dp(6), dp(14), dp(6)); setOnClickListener { toast("Video abhi available nahi") } }
        sheet.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(LinearLayout(context).apply { background = rounded(SURF, 16, EDGE); addView(tImg); addView(tVid) })
            addView(spacer()); addView(circleBtn("✕", 38) { sheet.visibility = View.GONE })
        })
        fun opt(label: String, next: (TextView) -> Unit) = chip(label) { next(it) }
        val oModel = opt("Model: ${models[0]}") { it.text = "Model: ${models[++modelI % models.size]}" }
        val oStyle = opt("Style: ${styles[0]}") { it.text = "Style: ${styles[++styleI % styles.size]}" }
        val oRatio = opt("Ratio ${ratios[0]}") { it.text = "Ratio ${ratios[++ratioI % ratios.size]}" }
        sheet.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(LinearLayout(context).apply { addView(oModel); addView(oStyle); addView(oRatio) }) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        val prompt = EditText(this).apply {
            hint = "Describe the image you want"; setHintTextColor(0xFF77777C.toInt()); setTextColor(Color.WHITE)
            gravity = Gravity.TOP; minLines = 4; background = rounded(0xFF0E0E10.toInt(), 16, EDGE); setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        sheet.addView(prompt, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        val gen = TextView(this).apply {
            text = "Generate Now"; textSize = 16f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = rounded(0xFFC13CFF.toInt(), 26)
        }
        gen.setOnClickListener {
            val p = prompt.text.toString().trim()
            if (p.isEmpty()) { toast("Pehle likhein kaisi tasveer chahiye"); return@setOnClickListener }
            if (gen.text.toString() != "Generate Now") return@setOnClickListener
            gen.text = "Ban rahi hai…"
            val st = styles[styleI % styles.size]; val ra = ratios[ratioI % ratios.size]; val mo = models[modelI % models.size].lowercase()
            Thread {
                val bmp = ImageGen.generateSync(this, p, st, ra, mo)
                runOnUiThread {
                    gen.text = "Generate Now"
                    if (bmp != null) { showImage(bmp); sheet.visibility = View.GONE; toast("Tasveer gallery mein save ho gayi") } else toast("Tasveer nahi ban saki, net check karein")
                }
            }.start()
        }
        sheet.addView(gen, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(14) })
        root.addView(sheet, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        setContentView(root)

        // Service/Agent se aane wale messages
        UiLog.sink = { s ->
            runOnUiThread {
                when {
                    s.startsWith("Aira: ") -> { small.text = "Aira"; big.text = s.removePrefix("Aira: "); big.textSize = 20f }
                    s.startsWith("Aap: ") -> { small.text = s; big.text = "Soch rahi hun…"; big.textSize = 22f }
                    s.startsWith("⚙") -> { small.text = "Aira kaam kar rahi hai… ${s.removePrefix("⚙ ")}" }
                    else -> {}
                }
            }
        }
        UiImage.sink = { bmp -> runOnUiThread { showImage(bmp) } }
    }

    private fun hasKey() = if (prefs.getString("provider", "anthropic") == "gemini") !prefs.getString("gkey", "").isNullOrBlank() else !prefs.getString("key", "").isNullOrBlank()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun showImage(b: Bitmap) { img.setImageBitmap(b); img.visibility = View.VISIBLE }

    private fun send(t: String) {
        if (t.isBlank()) return
        if (!hasKey()) { toast("Pehle menu mein API key daalein"); openSettings(); return }
        Agent.command(this, t) { r -> runOnUiThread { Voice.speak(this, r) {} } }
    }

    private fun startAira() {
        if (!hasKey()) { toast("Pehle menu mein API key daalein"); openSettings(); return }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 2); toast("Mic ki ijazat dein, phir dobara dabayein"); return
        }
        ContextCompat.startForegroundService(this, Intent(this, AiraService::class.java))
        showVoice()
    }

    private val tick = object : Runnable {
        override fun run() {
            if (voice.visibility == View.VISIBLE) {
                val s = if (AiraService.active) (SystemClock.elapsedRealtime() - AiraService.startedAt) / 1000 else 0
                timer.text = "%02d:%02d".format(s / 60, s % 60); h.postDelayed(this, 1000)
            }
        }
    }
    private fun showVoice() { voice.visibility = View.VISIBLE; h.post(tick) }
    private fun hideVoice() { voice.visibility = View.GONE }

    private fun openSettings() {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(10), dp(20), 0) }
        fun field(hint: String, k: String) = EditText(this).apply { this.hint = hint; setSingleLine(); setText(prefs.getString(k, "")) }.also { col.addView(it) }
        val k1 = field("Anthropic API key (sk-ant-...)", "key")
        val k2 = field("ElevenLabs API key (optional)", "xi_key")
        val k3 = field("ElevenLabs Voice ID (optional)", "xi_voice")
        val g1 = field("Google AI Studio key (AIza...)", "gkey")
        val g2 = field("Gemini model (khali = gemini-2.5-flash)", "gmodel")
        fun b(t: String, c: () -> Unit) = Button(this).apply { text = t; isAllCaps = false; setOnClickListener { c() } }.also { col.addView(it) }
        val pb = b("Brain: " + prefs.getString("provider", "anthropic")) {}
        pb.setOnClickListener { val n = if (prefs.getString("provider", "anthropic") == "gemini") "anthropic" else "gemini"; prefs.edit().putString("provider", n).apply(); pb.text = "Brain: $n" }
        b("1. Accessibility on karein") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        b("2. Notification access") { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        b("3. Overlay ijazat") { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        b("4. Battery: Unrestricted karein") { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        val lb = b("Zubaan: " + prefs.getString("lang", "ur-PK")) {}
        lb.setOnClickListener { val n = langs[(langs.indexOf(prefs.getString("lang", "ur-PK")) + 1) % langs.size]; prefs.edit().putString("lang", n).apply(); lb.text = "Zubaan: $n" }
        b("Hey Aira band karein") { stopService(Intent(this, AiraService::class.java)); toast("Aira band") }
        AlertDialog.Builder(this).setTitle("Aira settings").setView(ScrollView(this).apply { addView(col) })
            .setPositiveButton("Save") { _, _ ->
                prefs.edit().putString("key", k1.text.toString().trim()).putString("xi_key", k2.text.toString().trim()).putString("xi_voice", k3.text.toString().trim())
                    .putString("gkey", g1.text.toString().trim()).putString("gmodel", g2.text.toString().trim()).apply()
            }.show()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when { sheet.visibility == View.VISIBLE -> sheet.visibility = View.GONE; voice.visibility == View.VISIBLE -> hideVoice(); else -> super.onBackPressed() }
    }

    override fun onDestroy() { UiLog.sink = null; UiImage.sink = null; super.onDestroy() }
}
