package com.aira.ai

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject

object Tools {
    const val COUNTRY = "+92" // 03xx... -> +923xx...

    private fun def(n: String, d: String, vararg p: Triple<String, String, String>, req: List<String> = emptyList()): JSONObject {
        val props = JSONObject()
        p.forEach { props.put(it.first, JSONObject().put("type", it.second).put("description", it.third)) }
        return JSONObject().put("name", n).put("description", d)
            .put("input_schema", JSONObject().put("type", "object").put("properties", props).put("required", JSONArray(req)))
    }

    val defs: JSONArray by lazy {
        JSONArray().apply {
            put(def("read_screen", "Phone ki maujuda screen ke elements index ke saath parho."))
            put(def("tap", "Screen ke index wale element ko dabao. Naya screen wapas milta hai.", Triple("index", "integer", "read_screen wala index"), req = listOf("index")))
            put(def("type_text", "Text field mein likho (purana text badal jata hai). index na do to focused field mein.", Triple("text", "string", "likhne ka text"), Triple("index", "integer", "field ka index (optional)"), req = listOf("text")))
            put(def("submit", "Focused field mein Enter/Search/Send dabao."))
            put(def("scroll", "down = neeche ka content ya agli video, up = upar ya pichli video, left/right.", Triple("direction", "string", "down|up|left|right"), req = listOf("direction")))
            put(def("back", "Peeche jao."))
            put(def("home", "Home screen par jao."))
            put(def("open_app", "Naam se app kholo.", Triple("app", "string", "app ka naam"), req = listOf("app")))
            put(def("open_url", "Link ya search browser/app mein kholo (jaise YouTube search URL).", Triple("url", "string", "https://..."), req = listOf("url")))
            put(def("whatsapp_send", "Contact ya number ko WhatsApp message likh kar bhejo.", Triple("to", "string", "naam ya number"), Triple("text", "string", "message"), req = listOf("to", "text")))
            put(def("call", "Contact ya number ko call karo.", Triple("to", "string", "naam ya number"), req = listOf("to")))
            put(def("send_sms", "SMS bhejo.", Triple("to", "string", "naam ya number"), Triple("text", "string", "message"), req = listOf("to", "text")))
            put(def("set_alarm", "Alarm lagao (24 ghante ka waqt).", Triple("hour", "integer", "0-23"), Triple("minute", "integer", "0-59"), Triple("label", "string", "naam"), req = listOf("hour", "minute")))
            put(def("read_notifications", "Haal hi ke notifications parho."))
            put(def("generate_image", "AI se tasveer banao aur gallery mein save karo.", Triple("prompt", "string", "English mein tafseeli description"), Triple("style", "string", "optional: Realistic, Anime, 3D, Cinematic, Painting"), Triple("ratio", "string", "1:1, 16:9, 9:16, 4:3"), req = listOf("prompt")))
            put(def("battery_status", "Battery kitni hai."))
            put(def("flashlight", "Torch on/off.", Triple("on", "boolean", "true = on"), req = listOf("on")))
            put(def("set_volume", "Media volume set karo.", Triple("level", "integer", "0-100"), req = listOf("level")))
            put(def("screenshot", "Screenshot lo."))
            put(def("lock_screen", "Phone lock karo."))
            put(def("wait", "Kuch second intezar karo.", Triple("seconds", "integer", "1-10"), req = listOf("seconds")))
        }
    }

    private fun after(): String { Thread.sleep(900); return AiraAccessibility.instance?.dump() ?: "ok" }
    private fun launch(c: Context, i: Intent) { (AiraAccessibility.instance ?: c).startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    private fun has(c: Context, p: String) = ContextCompat.checkSelfPermission(c, p) == PackageManager.PERMISSION_GRANTED

    fun run(c: Context, name: String, a: JSONObject): String {
        val acc = AiraAccessibility.instance
        if (name in setOf("read_screen", "tap", "type_text", "submit", "scroll", "back", "home") && acc == null)
            return "Accessibility service on nahi hai. User se kaho Settings mein Aira on kare."
        return when (name) {
            "read_screen" -> acc!!.dump()
            "tap" -> if (acc!!.tap(a.getInt("index"))) after() else "Ye index nahi mila, read_screen dobara karo."
            "type_text" -> if (acc!!.typeText(a.getString("text"), if (a.has("index")) a.getInt("index") else null)) after() else "Text field nahi mila."
            "submit" -> if (acc!!.submit()) after() else "Enter nahi chala; keyboard/search ka button tap karo."
            "scroll" -> { acc!!.scroll(a.getString("direction")); after() }
            "back" -> { acc!!.back(); after() }
            "home" -> { acc!!.home(); after() }
            "open_app" -> {
                val pm = c.packageManager; val q = a.getString("app")
                val app = pm.getInstalledApplications(0).firstOrNull { pm.getApplicationLabel(it).toString().contains(q, true) }
                val i = app?.let { pm.getLaunchIntentForPackage(it.packageName) }
                if (i == null) "App nahi mili: $q" else { launch(c, i); after() }
            }
            "open_url" -> { launch(c, Intent(Intent.ACTION_VIEW, Uri.parse(a.getString("url")))); after() }
            "whatsapp_send" -> {
                val num = number(c, a.getString("to")) ?: return "Contact nahi mila: ${a.getString("to")}"
                val uri = Uri.parse("https://wa.me/${num.drop(1)}?text=${Uri.encode(a.getString("text"))}")
                launch(c, Intent(Intent.ACTION_VIEW, uri).setPackage("com.whatsapp"))
                if (acc == null) "WhatsApp khul gaya magar Accessibility off hai, Send nahi dab saka."
                else if (acc.sendWhatsApp()) "Message bhej diya." else "Chat khuli magar Send button nahi mila."
            }
            "call" -> {
                if (!has(c, Manifest.permission.CALL_PHONE)) return "Call ki ijazat nahi di gayi."
                val num = number(c, a.getString("to")) ?: return "Number nahi mila."
                launch(c, Intent(Intent.ACTION_CALL, Uri.parse("tel:$num"))); "Call lag gayi: $num"
            }
            "send_sms" -> {
                if (!has(c, Manifest.permission.SEND_SMS)) return "SMS ki ijazat nahi di gayi."
                val num = number(c, a.getString("to")) ?: return "Number nahi mila."
                @Suppress("DEPRECATION")
                val sm = if (Build.VERSION.SDK_INT >= 31) c.getSystemService(SmsManager::class.java) else SmsManager.getDefault()
                sm.sendMultipartTextMessage(num, null, sm.divideMessage(a.getString("text")), null, null)
                "SMS bhej diya: $num"
            }
            "set_alarm" -> {
                launch(c, Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, a.getInt("hour"))
                    .putExtra(AlarmClock.EXTRA_MINUTES, a.getInt("minute")).putExtra(AlarmClock.EXTRA_MESSAGE, a.optString("label", "Aira"))
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true)); "Alarm laga diya."
            }
            "read_notifications" -> AiraNotifications.summary()
            "generate_image" -> {
                val bmp = ImageGen.generateSync(c, a.getString("prompt"), a.optString("style", ""), a.optString("ratio", "1:1"), "flux")
                if (bmp == null) "Tasveer nahi ban saki, dobara koshish karo."
                else { UiImage.sink?.invoke(bmp); "Tasveer ban gayi aur gallery (Pictures/Aira) mein save ho gayi." }
            }
            "battery_status" -> {
                val bm = c.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager
                "Battery ${bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)}%" + if (bm.isCharging) ", charge ho rahi hai" else ""
            }
            "flashlight" -> {
                val cm = c.getSystemService(Context.CAMERA_SERVICE) as android.hardware.camera2.CameraManager
                val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } ?: return "Flash nahi mila."
                cm.setTorchMode(id, a.optBoolean("on", true)); "ok"
            }
            "set_volume" -> {
                val am = c.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
                val mx = am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
                am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, a.getInt("level").coerceIn(0, 100) * mx / 100, 0); "ok"
            }
            "screenshot" -> if (acc?.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT) == true) "Screenshot le liya." else "Screenshot nahi le saki (Accessibility ya Android 9+ chahiye)."
            "lock_screen" -> if (acc?.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN) == true) "Phone lock ho gaya." else "Lock nahi kar saki."
            "wait" -> { Thread.sleep(a.optInt("seconds", 2).coerceIn(1, 10) * 1000L); "ok" }
            else -> "Unknown tool"
        }
    }

    private fun number(c: Context, to: String): String? {
        val d = to.filter { it.isDigit() || it == '+' }
        if (d.count { it.isDigit() } >= 7) return norm(d)
        if (!has(c, Manifest.permission.READ_CONTACTS)) return null
        c.contentResolver.query(Phone.CONTENT_URI, arrayOf(Phone.NUMBER), "${Phone.DISPLAY_NAME} LIKE ?", arrayOf("%$to%"), null)?.use {
            if (it.moveToFirst()) return norm(it.getString(0))
        }
        return null
    }

    private fun norm(n: String): String {
        val x = n.filter { it.isDigit() || it == '+' }
        return when { x.startsWith("+") -> x; x.startsWith("00") -> "+" + x.drop(2); x.startsWith("0") -> COUNTRY + x.drop(1); else -> "+$x" }
    }
}
