package com.kopru.app.data.settings
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
private val Context.artistSettingsDataStore by preferencesDataStore(name = "artist_settings")
data class ArtistSettings(
    val artistName: String = "NOKTASIZ",
    val labelName: String = "",
    val phonogramCopyright: String = "",
    val copyright: String = "",
    val isrcPrefix: String = "",
    val currencyCode: String = "TRY",
    val transferEndpoint: String = "",
    val transferHeaderNotes: String = ""
)
class ArtistSettingsStore(private val context: Context) {
    private object Keys {
        val artist = stringPreferencesKey("artist_name")
        val label = stringPreferencesKey("label_name")
        val p = stringPreferencesKey("phonogram_copyright")
        val c = stringPreferencesKey("copyright")
        val isrc = stringPreferencesKey("isrc_prefix")
        val currency = stringPreferencesKey("currency_code")
        val endpoint = stringPreferencesKey("transfer_endpoint")
        val headers = stringPreferencesKey("transfer_header_notes")
    }
    val settings: Flow<ArtistSettings> = context.artistSettingsDataStore.data.map { p ->
        ArtistSettings(
            artistName = p[Keys.artist] ?: "NOKTASIZ",
            labelName = p[Keys.label] ?: "",
            phonogramCopyright = p[Keys.p] ?: "",
            copyright = p[Keys.c] ?: "",
            isrcPrefix = p[Keys.isrc] ?: "",
            currencyCode = p[Keys.currency] ?: "TRY",
            transferEndpoint = p[Keys.endpoint] ?: "",
            transferHeaderNotes = p[Keys.headers] ?: ""
        )
    }
    suspend fun update(value: ArtistSettings) {
        require(value.artistName.isNotBlank()) { "Sanatçı adı boş olamaz." }
        require(value.currencyCode == "TRY") { "Bu sürümde para birimi TRY olmalıdır." }
        context.artistSettingsDataStore.edit { p ->
            p[Keys.artist] = value.artistName.trim()
            p[Keys.label] = value.labelName.trim()
            p[Keys.p] = value.phonogramCopyright.trim()
            p[Keys.c] = value.copyright.trim()
            p[Keys.isrc] = value.isrcPrefix.trim()
            p[Keys.currency] = value.currencyCode
            p[Keys.endpoint] = value.transferEndpoint.trim()
            p[Keys.headers] = value.transferHeaderNotes.trim()
        }
    }
}
