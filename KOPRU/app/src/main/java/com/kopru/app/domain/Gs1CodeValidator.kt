package com.kopru.app.domain

/**
 * Validates the GS1 check digit for GTIN-8, UPC-A (GTIN-12),
 * EAN-13 and GTIN-14 identifiers. This checks format/check digit only;
 * it does not establish ownership or registration of the code.
 */
object Gs1CodeValidator {
    fun normalize(value: String): String {
        val code = value.filterNot(Char::isWhitespace).trim()
        require(code.isNotEmpty()) { "Barkod boş olamaz." }
        require(code.all(Char::isDigit)) { "Barkod yalnızca rakamlardan oluşmalıdır." }
        require(code.length in setOf(8, 12, 13, 14)) {
            "GTIN 8, 12, 13 veya 14 haneli olmalıdır."
        }
        return code
    }

    fun isValid(value: String): Boolean {
        val code = runCatching { normalize(value) }.getOrNull() ?: return false
        val digits = code.map { it.digitToInt() }
        val body = digits.dropLast(1)
        val weightedSum = body.reversed().mapIndexed { index, digit ->
            digit * if (index % 2 == 0) 3 else 1
        }.sum()
        val expectedCheckDigit = (10 - weightedSum % 10) % 10
        return digits.last() == expectedCheckDigit
    }

    fun requireValid(value: String): String {
        val normalized = normalize(value)
        require(isValid(normalized)) { "Barkod kontrol hanesi geçersiz." }
        return normalized
    }
}
