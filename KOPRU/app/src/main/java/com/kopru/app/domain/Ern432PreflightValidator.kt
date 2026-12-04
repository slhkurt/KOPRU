package com.kopru.app.domain

import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.data.settings.ArtistSettings

data class Ern432PreflightIssue(
    val code: String,
    val message: String,
    val blocking: Boolean = true
)

data class Ern432PreflightReport(val issues: List<Ern432PreflightIssue>) {
    val blockerCount: Int get() = issues.count { it.blocking }
    val warningCount: Int get() = issues.count { !it.blocking }
    val canCreateMessageDraft: Boolean get() = blockerCount == 0
}

/** Local metadata preflight only; not an XSD, AVS, profile or DSP acceptance validator. */
object Ern432PreflightValidator {
    const val NAMESPACE = "http://ddex.net/xml/ern/432"
    const val SCHEMA_LOCATION = "http://ddex.net/xml/ern/432/release-notification.xsd"
    const val AVS_VERSION_ID = "6"

    private val dpidPattern = Regex("^PADPIDA[A-Z0-9]+$")
    private val languagePattern = Regex(
        "^[a-zA-Z]{2,3}(-[a-zA-Z]+)?(-[a-zA-Z]{2}|-[0-9]{3})?(-[a-zA-Z][a-zA-Z0-9]{4}[a-zA-Z0-9]*)?$"
    )

    fun isValidDpid(value: String): Boolean = dpidPattern.matches(value.trim().uppercase())

    fun isValidLanguageAndScriptCode(value: String): Boolean =
        languagePattern.matches(value.trim())

    fun validate(
        release: ReleaseBatchEntity,
        tracks: List<TrackItemEntity>,
        settings: ArtistSettings
    ): Ern432PreflightReport {
        val issues = mutableListOf<Ern432PreflightIssue>()
        fun block(code: String, message: String) { issues += Ern432PreflightIssue(code, message, true) }
        fun warn(code: String, message: String) { issues += Ern432PreflightIssue(code, message, false) }

        if (!isValidDpid(settings.ddexSenderDpid)) {
            block("ern.sender.dpid", "Gönderen DPID eksik veya PADPIDA biçimine uymuyor.")
        }
        if (!isValidDpid(settings.ddexRecipientDpid)) {
            block("ern.recipient.dpid", "Alıcı DSP DPID eksik veya PADPIDA biçimine uymuyor.")
        }
        if (settings.ddexSenderDpid.isNotBlank() &&
            settings.ddexSenderDpid.trim().equals(settings.ddexRecipientDpid.trim(), ignoreCase = true)
        ) {
            block("ern.parties.same", "Gönderen ve alıcı DPID aynı olamaz.")
        }
        if (!isValidLanguageAndScriptCode(settings.ddexLanguageAndScriptCode)) {
            block("ern.language", "Mesaj dili geçerli bir BCP 47 dil etiketi olmalıdır (örn. en veya tr).")
        }

        val local = ReleaseReadinessValidator.validate(release, tracks)
        local.issues.forEach { issue ->
            if (issue.severity == ReadinessSeverity.BLOCKER) block("local." + issue.code, issue.message)
            else warn("local." + issue.code, issue.message)
        }

        if (release.ddexReleaseType.isNullOrBlank() || release.ddexReleaseType !in Ern432NewReleaseMessageBuilder.RELEASE_TYPES) {
            block("ern.release.type", "ERN 4.3.2 için ReleaseType seçin (Single, EP, Album veya SingleResourceRelease).")
        }
        if (release.upc.isNullOrBlank() || !Gs1CodeValidator.isValid(release.upc)) {
            block("ern.release.icpn", "ERN ReleaseId için geçerli UPC/EAN zorunludur.")
        }
        if (release.labelName.isBlank()) block("ern.release.label", "ERN ReleaseLabelReference için label adı zorunludur.")
        if (release.genre.isBlank()) block("ern.release.genre", "ERN DisplayGenre için tür bilgisi zorunludur.")
        if (tracks.any { runCatching { TrackMetadataValidator.normalizeIsrc(it.isrc.orEmpty()) }.getOrNull() == null }) {
            block("ern.track.isrc", "Her ses kaydı için geçerli ISRC zorunludur.")
        }
        if (tracks.any { it.audioMimeType.isNullOrBlank() }) {
            block("ern.audio.mime", "En az bir parçanın ses MIME türü eksik.")
        }
        if (tracks.any { it.audioDurationMs == null || it.audioDurationMs <= 0 }) {
            block("ern.audio.duration", "En az bir parçanın geçerli ses süresi yok.")
        }
        if (tracks.any { it.sampleRateHz == null || it.channelCount == null }) {
            warn("ern.audio.technical", "Sample rate / kanal sayısı bilgileri tüm parçalarda mevcut değil.")
        }
        if (release.aiDisclosure == "NOT_DECLARED") {
            warn("ern.ai.disclosure", "AI beyanı netleştirilmedi; ERN 4.3.1+ AI alan eşlemesi için karar gerekiyor.")
        } else {
            warn("ern.ai.mapping", "AI beyanı bu temel XML serializer aşamasında henüz ERN alanlarına yazılmıyor.")
        }
        if (release.isExplicit) {
            warn("ern.explicit.mapping", "Explicit işareti bu temel XML serializer aşamasında ParentalWarningType alanına henüz yazılmıyor.")
        }
        warn("ern.artwork.mapping", "Kapak görseli ZIP arşivinde bulunur ancak bu XML taslağında Image resource olarak eşlenmez.")
        warn("ern.profile", "DSP'ye özel ERN Release Profile ve profile variant henüz seçilmedi.")
        warn("ern.deal", "DSP ile kararlaştırılmış DealTerms, territory ve kullanım koşulları henüz yapılandırılmadı.")
        warn("ern.schema", "Bu ön kontrol resmi XSD/AVS/Schematron doğrulaması değildir.")

        return Ern432PreflightReport(issues)
    }
}
