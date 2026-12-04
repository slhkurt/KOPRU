package com.kopru.app.routenote

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Opt-in assist: fills a focused RouteNote release-metadata field only.
 * It never reads or fills passwords, OTPs, payment data, rights declarations or submit controls.
 */
class RouteNoteAssistAccessibilityService : AccessibilityService() {
    private val supportedBrowsers = setOf(
        "com.android.chrome",
        "com.sec.android.app.sbrowser",
        "org.mozilla.firefox",
        "com.microsoft.emmx"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_VIEW_FOCUSED) return
        if (event.packageName?.toString() !in supportedBrowsers) return

        val root = rootInActiveWindow ?: return
        val pageText = collectVisibleText(root).lowercase()
        if (!pageText.contains("routenote")) return

        val fields = RouteNoteHandoffSession.fields(this) ?: return
        val focused = findFocusedEditable(root) ?: return
        if (focused.isPassword || !focused.isEditable) return

        val label = buildString {
            append(focused.hintText ?: "")
            append(" ")
            append(focused.contentDescription ?: "")
            append(" ")
            append(focused.text ?: "")
            focused.parent?.let { parent ->
                append(" ")
                append(parent.text ?: "")
                for (index in 0 until parent.childCount.coerceAtMost(8)) {
                    append(" ")
                    append(parent.getChild(index)?.text ?: "")
                }
            }
        }.lowercase()

        val key = matchField(label) ?: return
        val value = fields.optString(key, "")
        if (value.isBlank()) return

        val args = android.os.Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value)
        }
        focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    private fun collectVisibleText(node: AccessibilityNodeInfo): String {
        val result = StringBuilder()
        result.append(node.text ?: "")
        result.append(" ")
        result.append(node.contentDescription ?: "")
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            result.append(" ")
            result.append(collectVisibleText(child))
            child.recycle()
        }
        return result.toString()
    }

    private fun findFocusedEditable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isFocused && node.isEditable) return AccessibilityNodeInfo.obtain(node)
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            val match = findFocusedEditable(child)
            child.recycle()
            if (match != null) return match
        }
        return null
    }

    private fun matchField(label: String): String? {
        if (listOf("password", "şifre", "otp", "verification", "card", "payment", "iban",
                "agreement", "terms", "rights", "ownership", "submit", "publish", "send")
                .any(label::contains)) return null

        return when {
            "email" in label || "e-posta" in label || "contact" in label -> "contact_email"
            "upc" in label || "ean" in label || "barcode" in label -> "upc"
            "release title" in label || "album title" in label || "release name" in label ||
                "yayın adı" in label || "albüm adı" in label -> "release_title"
            "artist" in label || "sanatçı" in label -> "release_artist"
            "label" in label || "plak şirket" in label -> "label"
            "p-line" in label || "phonogram" in label || "fonogram" in label -> "p_line"
            "c-line" in label || "copyright" in label || "telif" in label -> "c_line"
            "genre" in label || "music style" in label || "tür" in label -> "genre"
            "language" in label || "dil" in label -> "language"
            else -> null
        }
    }

    override fun onInterrupt() = Unit
}
