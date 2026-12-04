package com.kopru.app.routenote

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import org.json.JSONArray

/**
 * Opt-in metadata assistant for RouteNote in supported mobile browsers and the
 * official RouteNote Android app. It only fills a focused, labelled text field.
 * It never handles credentials, payment, legal declarations, media uploads or submission.
 */
class RouteNoteAssistAccessibilityService : AccessibilityService() {
    private val supportedPackages = setOf(
        "com.android.chrome", "com.sec.android.app.sbrowser",
        "org.mozilla.firefox", "com.microsoft.emmx", "com.routenote.app"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_VIEW_FOCUSED) return
        val packageName = event.packageName?.toString() ?: return
        if (packageName !in supportedPackages) return
        val root = rootInActiveWindow ?: return
        if (packageName != "com.routenote.app" &&
            !collectVisibleText(root).contains("routenote", ignoreCase = true)
        ) return

        val releaseFields = RouteNoteHandoffSession.fields(this) ?: return
        val trackFields = RouteNoteHandoffSession.tracks(this) ?: JSONArray()
        val focused = findFocusedEditable(root) ?: return
        try {
            if (focused.isPassword || !focused.isEditable || !focused.isVisibleToUser) return
            val label = describeField(focused).lowercase()
            if (isSensitiveField(label)) return
            val trackIndex = findTrackIndex(focused, trackFields.length())
            val trackKey = matchTrackField(label)
            val releaseKey = matchReleaseField(label)
            val value = when {
                trackIndex != null && trackKey != null ->
                    trackFields.optJSONObject(trackIndex)?.optString(trackKey, "") ?: return
                releaseKey != null -> releaseFields.optString(releaseKey, "")
                else -> return
            }
            if (value.isBlank()) return
            val args = android.os.Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value)
            }
            focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        } finally {
            focused.recycle()
        }
    }

    private fun collectVisibleText(node: AccessibilityNodeInfo): String {
        val result = StringBuilder()
        result.append(node.text ?: "").append(' ')
        result.append(node.contentDescription ?: "").append(' ')
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            result.append(collectVisibleText(child)).append(' ')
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

    private fun describeField(node: AccessibilityNodeInfo): String {
        val parts = mutableListOf<String>()
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 4) {
            current.text?.toString()?.let { parts.add(it) }
            current.hintText?.toString()?.let { parts.add(it) }
            current.contentDescription?.toString()?.let { parts.add(it) }
            for (index in 0 until current.childCount.coerceAtMost(12)) {
                val child = current.getChild(index) ?: continue
                child.text?.toString()?.let { parts.add(it) }
                child.contentDescription?.toString()?.let { parts.add(it) }
                child.recycle()
            }
            current = current.parent
            depth++
        }
        return parts.joinToString(" ")
    }

    private fun findTrackIndex(node: AccessibilityNodeInfo, count: Int): Int? {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        val pattern = Regex("(?:track|song|par[cç]a)\\s*#?\\s*(\\d+)", RegexOption.IGNORE_CASE)
        while (current != null && depth < 3) {
            val ancestor = current
            val text = buildString {
                append(ancestor.text ?: "").append(' ')
                append(ancestor.contentDescription ?: "").append(' ')
                for (index in 0 until ancestor.childCount.coerceAtMost(16)) {
                    val child = ancestor.getChild(index) ?: continue
                    append(child.text ?: "").append(' ')
                    append(child.contentDescription ?: "").append(' ')
                    child.recycle()
                }
            }
            val number = pattern.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (number != null && number in 1..count) return number - 1
            current = ancestor.parent
            depth++
        }
        return null
    }

    private fun matchReleaseField(label: String): String? = when {
        "contact email" in label || "email address" in label || "e-mail" in label || "e-posta" in label -> "contact_email"
        "upc" in label || "ean" in label || "barcode" in label -> "upc"
        "release date" in label || "original release date" in label || "originally released" in label || "yayın tarihi" in label -> "release_date"
        "release title" in label || "album title" in label || "release name" in label || "yayın adı" in label || "albüm adı" in label -> "release_title"
        "primary artist" in label || "release artist" in label || "main artist" in label || "artist name" in label || "sanatçı" in label -> "release_artist"
        "label name" in label || "record label" in label || "plak şirket" in label -> "label"
        "p-line" in label || "phonogram" in label || "sound recording copyright" in label || "fonogram" in label -> "p_line"
        "c-line" in label || "composition copyright" in label || "copyright" in label || "telif" in label -> "c_line"
        "genre" in label || "music style" in label || "primary genre" in label || "müzik türü" in label -> "genre"
        "language" in label || "dil" in label -> "language"
        "explicit" in label || "parental advisory" in label -> "explicit"
        else -> null
    }

    private fun matchTrackField(label: String): String? = when {
        "isrc" in label -> "isrc"
        "track title" in label || "song title" in label || "track name" in label || "parça adı" in label -> "title"
        "title version" in label || "track version" in label -> "version"
        "featuring" in label || "featured artist" in label || "feat." in label -> "featuring_artists"
        "track artist" in label || "primary artist" in label || "performer" in label -> "primary_artist"
        "composer" in label || "composers" in label || "besteci" in label -> "composers"
        "lyricist" in label || "lyricists" in label || "songwriter" in label || "söz yazarı" in label -> "lyricists"
        "producer" in label || "producers" in label || "yapımcı" in label -> "producers"
        "explicit" in label || "parental advisory" in label -> "explicit"
        "audio language" in label || "track language" in label -> "language"
        else -> null
    }

    private fun isSensitiveField(label: String): Boolean =
        listOf("password", "şifre", "otp", "verification code", "two-factor", "2fa",
            "card number", "payment", "billing", "iban", "agreement", "terms",
            "rights declaration", "ownership", "i own", "i have the rights",
            "submit", "publish", "send", "distribution fee").any(label::contains)

    override fun onInterrupt() = Unit
}
