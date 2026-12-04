package com.kopru.app.routenote

import android.content.Context
import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.settings.ArtistSettings
import org.json.JSONObject

/**
 * Short-lived, on-device metadata handoff. Never stores RouteNote credentials or session data.
 */
object RouteNoteHandoffSession {
    private const val PREFS = "routenote_handoff"
    private const val KEY_FIELDS = "release_fields"
    private const val KEY_CREATED = "created_at"

    fun stage(context: Context, release: ReleaseBatchEntity, profile: ArtistSettings) {
        val fields = JSONObject().apply {
            put("release_title", release.title)
            put("release_artist", release.primaryArtist.ifBlank { profile.artistName })
            put("contact_email", profile.contactEmail)
            put("label", release.labelName.ifBlank { profile.labelName })
            put("p_line", release.phonogramCopyright.ifBlank { profile.phonogramCopyright })
            put("c_line", release.copyright.ifBlank { profile.copyright })
            put("genre", release.genre)
            put("language", release.language)
            put("upc", release.upc.orEmpty())
            put("explicit", if (release.isExplicit) "Yes" else "No")
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_FIELDS, fields.toString())
            .putLong(KEY_CREATED, System.currentTimeMillis())
            .apply()
    }

    fun fields(context: Context): JSONObject? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val created = prefs.getLong(KEY_CREATED, 0L)
        if (created == 0L || System.currentTimeMillis() - created > 30 * 60 * 1000L) {
            clear(context)
            return null
        }
        return prefs.getString(KEY_FIELDS, null)?.let { runCatching { JSONObject(it) }.getOrNull() }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_FIELDS).remove(KEY_CREATED).apply()
    }
}
