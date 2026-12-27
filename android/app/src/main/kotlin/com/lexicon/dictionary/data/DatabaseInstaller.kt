package com.lexicon.dictionary.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.PushbackInputStream
import java.util.zip.GZIPInputStream

/**
 * Extracts the bundled dictionary database from APK assets into internal storage
 * atomically on first launch.
 *
 * Stored as `lexicon.sqlite.bin` to prevent Android's aapt2 from stripping `.gz`
 * extensions during packaging. Also inspects GZIP magic bytes (0x1F 0x8B) so it
 * handles both compressed and uncompressed assets gracefully.
 */
object DatabaseInstaller {
    private val CANDIDATE_ASSETS = listOf("lexicon.sqlite.bin", "lexicon.sqlite.gz", "lexicon.sqlite")
    private const val DB_NAME = "lexicon.sqlite"
    private const val VERSION_FILE = "lexicon.version"
    private const val SCHEMA_VERSION = "1"

    suspend fun ensureInstalled(context: Context): File = withContext(Dispatchers.IO) {
        val dbFile = File(context.filesDir, DB_NAME)
        val versionFile = File(context.filesDir, VERSION_FILE)
        val upToDate = dbFile.exists() &&
            dbFile.length() > 10_000_000L &&
            versionFile.exists() &&
            versionFile.readText().trim() == SCHEMA_VERSION

        if (upToDate) return@withContext dbFile

        val tempFile = File(context.filesDir, "$DB_NAME.tmp")
        if (tempFile.exists()) tempFile.delete()

        val assetName = resolveAssetName(context)
        context.assets.open(assetName).use { raw ->
            val pb = PushbackInputStream(BufferedInputStream(raw, 64 * 1024), 2)
            val header = ByteArray(2)
            val read = pb.read(header)
            if (read > 0) pb.unread(header, 0, read)
            val isGzip = read == 2 && header[0] == 0x1F.toByte() && header[1] == 0x8B.toByte()

            val source = if (isGzip) GZIPInputStream(pb, 64 * 1024) else pb
            source.use { input ->
                FileOutputStream(tempFile).use { out ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                    out.fd.sync()
                }
            }
        }

        if (tempFile.length() < 10_000_000L) {
            tempFile.delete()
            error("Extracted dictionary database is incomplete (${tempFile.length()} bytes).")
        }

        if (dbFile.exists()) dbFile.delete()
        if (!tempFile.renameTo(dbFile)) {
            tempFile.copyTo(dbFile, overwrite = true)
            tempFile.delete()
        }
        versionFile.writeText(SCHEMA_VERSION)
        dbFile
    }

    private fun resolveAssetName(context: Context): String {
        val rootAssets = context.assets.list("").orEmpty().toSet()
        for (candidate in CANDIDATE_ASSETS) {
            if (candidate in rootAssets) return candidate
        }
        error("Bundled dictionary asset not found. Available root assets: ${rootAssets.joinToString()}")
    }
}
