package com.kopru.app.domain

import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

/**
 * Re-reads the completed archive and verifies every staged binary asset before it is
 * copied to the user-selected destination. This verifies bytes, not provider acceptance.
 */
object PackageArchiveVerifier {
    fun verify(archive: File, expectedAssets: List<PackageAssetDigest>) {
        require(archive.isFile && archive.length() > 0) { "Paket arşivi bulunamadı veya boş." }
        require(expectedAssets.isNotEmpty()) { "Doğrulanacak paket varlığı bulunamadı." }
        require(expectedAssets.map { it.path }.distinct().size == expectedAssets.size) {
            "Doğrulama listesinde yinelenen dosya yolu var."
        }

        ZipFile(archive).use { zip ->
            expectedAssets.forEach { expected ->
                val matches = zip.entries().asSequence().filter { it.name == expected.path }.toList()
                require(matches.size == 1 && !matches.single().isDirectory) {
                    "Arşiv girdisi eksik veya yinelenmiş: ${expected.path}"
                }
                val entry = matches.single()
                val digest = MessageDigest.getInstance("SHA-256")
                var actualSize = 0L
                zip.getInputStream(entry).buffered().use { input ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        actualSize += read
                        digest.update(buffer, 0, read)
                    }
                }
                val actualHash = digest.digest().joinToString("") { byte ->
                    "%02x".format(byte.toInt() and 0xff)
                }
                require(actualSize == expected.sizeBytes) {
                    "Arşiv dosya boyutu uyuşmuyor: ${expected.path}"
                }
                require(actualHash == expected.sha256) {
                    "Arşiv SHA-256 özeti uyuşmuyor: ${expected.path}"
                }
            }
        }
    }
}
