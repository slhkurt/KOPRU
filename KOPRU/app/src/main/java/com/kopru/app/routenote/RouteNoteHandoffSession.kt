package com.kopru.app.routenote

import android.content.Context
import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.data.settings.ArtistSettings
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Short-lived on-device RouteNote metadata handoff. No credentials or session tokens. */
object RouteNoteHandoffSession {
    private const val PREFS = "routenote_handoff"
    private const val KEY_FIELDS = "release_fields"
    private const val KEY_TRACKS = "track_fields"
    private const val KEY_CREATED = "created_at"

    fun stage(context: Context, release: ReleaseBatchEntity, profile: ArtistSettings, tracks: List<TrackItemEntity>) {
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
            put("release_date", SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(release.releaseDateEpoch)))
            put("explicit", if (release.isExplicit) "Yes" else "No")
        }
        val trackArray = JSONArray()
        tracks.sortedBy { it.trackNumber }.forEach { track ->
            trackArray.put(JSONObject().apply {
                put("number", track.trackNumber)
                put("title", track.title)
                put("version", track.version)
                put("primary_artist", track.primaryArtist.ifBlank { release.primaryArtist.ifBlank { profile.artistName } })
                put("featuring_artists", track.featuringArtists)
                put("isrc", track.isrc.orEmpty())
                put("composers", track.composers.ifBlank { profile.defaultComposer })
                put("lyricists", track.lyricists.ifBlank { profile.defaultLyricist })
                put("producers", track.producers)
                put("explicit", if (release.isExplicit) "Yes" else "No")
                put("language", release.language)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_FIELDS, fields.toString())
            .putString(KEY_TRACKS, trackArray.toString())
            .putLong(KEY_CREATED, System.currentTimeMillis())
            .apply()
    }

    fun fields(context: Context): JSONObject? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (isExpired(prefs.getLong(KEY_CREATED, 0L))) { clear(context); return null }
        return prefs.getString(KEY_FIELDS, null)?.let { runCatching { JSONObject(it) }.getOrNull() }
    }

    fun tracks(context: Context): JSONArray? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (isExpired(prefs.getLong(KEY_CREATED, 0L))) { clear(context); return null }
        return prefs.getString(KEY_TRACKS, null)?.let { runCatching { JSONArray(it) }.getOrNull() }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_FIELDS).remove(KEY_TRACKS).remove(KEY_CREATED).apply()
    }

    private fun isExpired(created: Long): Boolean =
        created == 0L || System.currentTimeMillis() - created > 30 * 60 * 1000L
}
