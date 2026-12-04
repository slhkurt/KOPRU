package com.kopru.app.domain

/**
 * Deterministic integrity inventory for binary assets inside a local KÖPRÜ staging ZIP.
 * This is an integrity aid, not a DDEX signature or proof of provider acceptance.
 */
data class PackageAssetDigest(
    val path: String,
    val sizeBytes: Long,
    val sha256: String
)

object PackageIntegrityManifestBuilder {
    fun build(assets: List<PackageAssetDigest>): String {
        require(assets.isNotEmpty()) { "Paket bütünlük listesi boş olamaz." }
        require(assets.map { it.path }.distinct().size == assets.size) {
            "Paket içinde yinelenen dosya yolu var."
        }
        assets.forEach { asset ->
            require(asset.path.isNotBlank() && !asset.path.startsWith("/") &&
                !asset.path.split('/').any { it.isBlank() || it == "." || it == ".." }) {
                "Paket dosya yolu güvenli değil: ${asset.path}"
            }
            require(asset.sizeBytes > 0) { "Paket dosyası boş olamaz: ${asset.path}" }
            require(asset.sha256.matches(Regex("^[a-f0-9]{64}$"))) {
                "SHA-256 özeti geçersiz: ${asset.path}"
            }
        }
        return buildString {
            appendLine("{")
            appendLine("  \"format\": \"KOPRU_PACKAGE_INTEGRITY_V1\",")
            appendLine("  \"algorithm\": \"SHA-256\",")
            appendLine("  \"assets\": [")
            assets.sortedBy { it.path }.forEachIndexed { index, asset ->
                appendLine("    {")
                appendLine("      \"path\": \"${escape(asset.path)}\",")
                appendLine("      \"sizeBytes\": ${asset.sizeBytes},")
                append("      \"sha256\": \"${asset.sha256}\"")
                append("    }")
                if (index != assets.lastIndex) append(',')
                appendLine()
            }
            appendLine("  ]")
            appendLine("}")
        }
    }

    private fun escape(value: String): String = buildString {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
    }
}
