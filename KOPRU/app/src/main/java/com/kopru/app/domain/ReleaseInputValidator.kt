package com.kopru.app.domain

object ReleaseInputValidator {
    fun parseTrackTitles(raw: String): List<String> {
        val titles = raw.split("\n", ",", ";")
            .map(String::trim)
            .filter(String::isNotEmpty)
        require(titles.isNotEmpty()) { "En az bir parça adı girin." }
        require(titles.size <= 6) { "Bir yayında en fazla 6 parça olabilir." }
        require(titles.distinctBy { it.lowercase() }.size == titles.size) {
            "Aynı parça adı birden fazla kez girilemez."
        }
        return titles
    }
}
