package com.aira.ai

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class AiraAccessibility : AccessibilityService() {
    companion object { @Volatile var instance: AiraAccessibility? = null }
    private val nodes = ArrayList<AccessibilityNodeInfo>()

    override fun onServiceConnected() { instance = this }
    override fun onUnbind(intent: android.content.Intent?): Boolean { instance = null; return super.onUnbind(intent) }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    /** Screen ke kaam ke elements ko index ke saath text mein likhta hai (AI ye parhta hai). */
    @Synchronized fun dump(): String {
        nodes.clear()
        val root = rootInActiveWindow ?: return "Screen available nahi (lock ya khali)."
        val sb = StringBuilder("App: ${root.packageName}\n")
        walk(root, sb, 0)
        return sb.toString().take(6000)
    }

    private fun walk(n: AccessibilityNodeInfo?, sb: StringBuilder, d: Int) {
        if (n == null || d > 40 || nodes.size > 150) return
        if (n.isVisibleToUser) {
            val txt = if (n.isPassword) "(password)" else (n.text ?: n.contentDescription)?.toString()?.replace("\n", " ")?.take(60)
            if (!txt.isNullOrBlank() || n.isClickable || n.isEditable || n.isScrollable) {
                val flags = buildList {
                    if (n.isClickable) add("tap"); if (n.isEditable) add("edit"); if (n.isScrollable) add("scroll"); if (n.isChecked) add("checked")
                }.joinToString(",")
                sb.append("[${nodes.size}] ${n.className?.toString()?.substringAfterLast('.')} \"${txt ?: ""}\" $flags\n")
                nodes.add(n)
            }
        }
        for (k in 0 until n.childCount) walk(n.getChild(k), sb, d + 1)
    }

    @Synchronized fun tap(index: Int): Boolean {
        val n = nodes.getOrNull(index) ?: return false
        var x: AccessibilityNodeInfo? = n
        while (x != null && !x.isClickable) x = x.parent
        if (x != null && x.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        val r = Rect(); n.getBoundsInScreen(r)
        return swipe(r.exactCenterX(), r.exactCenterY(), r.exactCenterX(), r.exactCenterY(), 60)
    }

    @Synchronized fun typeText(text: String, index: Int?): Boolean {
        val t = index?.let { nodes.getOrNull(it) }
            ?: rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: nodes.firstOrNull { it.isEditable } ?: return false
        t.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val b = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text) }
        return t.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b)
    }

    fun submit(): Boolean {
        if (Build.VERSION.SDK_INT < 30) return false
        val t = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
        return t.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
    }

    /** direction: down = neeche ka content / agli video, up = upar / pichli video. */
    fun scroll(direction: String): Boolean {
        val m = resources.displayMetrics; val w = m.widthPixels.toFloat(); val h = m.heightPixels.toFloat()
        return when (direction) {
            "up" -> swipe(w / 2, h * 0.3f, w / 2, h * 0.75f, 300)
            "left" -> swipe(w * 0.2f, h / 2, w * 0.8f, h / 2, 300)
            "right" -> swipe(w * 0.8f, h / 2, w * 0.2f, h / 2, 300)
            else -> swipe(w / 2, h * 0.75f, w / 2, h * 0.3f, 300)
        }
    }

    private fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, ms: Long): Boolean {
        val p = Path().apply { moveTo(x1, y1); lineTo(x2, y2) }
        return dispatchGesture(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(p, 0, ms)).build(), null, null)
    }

    fun back() = performGlobalAction(GLOBAL_ACTION_BACK)
    fun home() = performGlobalAction(GLOBAL_ACTION_HOME)

    /** WhatsApp chat khulne ke baad Send dabata hai. Background thread se bulayen. */
    fun sendWhatsApp(): Boolean {
        repeat(10) { i ->
            Thread.sleep(if (i == 0) 2500 else 800)
            val root = rootInActiveWindow ?: return@repeat
            val n = root.findAccessibilityNodeInfosByViewId("com.whatsapp:id/send").firstOrNull()
                ?: listOf("Send", "بھیجیں", "ارسال").firstNotNullOfOrNull { root.findAccessibilityNodeInfosByText(it).firstOrNull() }
            if (n != null) {
                var x: AccessibilityNodeInfo? = n
                while (x != null && !x.isClickable) x = x.parent
                if (x?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) return true
            }
        }
        return false
    }
}
