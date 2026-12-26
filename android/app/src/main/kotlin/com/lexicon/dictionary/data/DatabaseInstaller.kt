package com.lexicon.dictionary.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream

/**
 * Extracts the compressed bundled dictionary database (`assets/lexicon.sqlite.gz`)
 * into internal app storage atomically on first launch.
 */
object DatabaseInstaller {
    private const val ASSET_NAME = "lexicon.sqlite.gz"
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

        context.assets.open(ASSET_NAME).use { raw ->
            GZIPInputStream(raw, 64 * 1024).use { gzip ->
                FileOutputStream(tempFile).use { out ->
                    gzip.copyTo(out, bufferSize = 64 * 1024)
                    out.fd.sync()
                }
            }
        }

        if (dbFile.exists()) dbFile.delete()
        if (!tempFile.renameTo(dbFile)) {
            tempFile.copyTo(dbFile, overwrite = true)
            tempFile.delete()
        }
        versionFile.writeText(SCHEMA_VERSION)
        dbFile
    }
}
