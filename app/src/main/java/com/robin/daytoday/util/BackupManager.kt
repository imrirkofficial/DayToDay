package com.robin.daytoday.util

import android.content.Context
import android.net.Uri
import com.robin.daytoday.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Whole-database backup and restore through the Storage Access Framework, so the
 * user can pick a local folder, an SD card, or Google Drive in the system picker.
 * No network permission and no OAuth client are involved.
 */
object BackupManager {

    private const val DB_NAME = "daytoday.db"
    private val DB_FILES = listOf(DB_NAME, "$DB_NAME-wal", "$DB_NAME-shm")
    private const val RECEIPTS_DIR = "receipts"
    private const val RECEIPTS_PREFIX = "$RECEIPTS_DIR/"

    suspend fun backup(context: Context, target: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var count = 0
            context.contentResolver.openOutputStream(target)?.use { stream ->
                count = writeZip(context, stream)
            } ?: error("Could not open the selected file")
            count
        }
    }

    /** Writes the checkpointed database to a local file (used by auto-backup). */
    suspend fun backupToFile(context: Context, file: File): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                file.parentFile?.mkdirs()
                val temp = File(file.parentFile, file.name + ".tmp")
                val count = temp.outputStream().use { stream -> writeZip(context, stream) }
                if (file.exists()) file.delete()
                if (!temp.renameTo(file)) {
                    temp.copyTo(file, overwrite = true)
                    temp.delete()
                }
                count
            }
        }

    private fun writeZip(context: Context, stream: OutputStream): Int {
        AppDatabase.checkpoint()
        val dbFile = context.getDatabasePath(DB_NAME)
        require(dbFile.exists()) { "Database file not found" }

        var count = 0
        ZipOutputStream(BufferedOutputStream(stream)).use { zip ->
            DB_FILES
                .map { File(dbFile.parentFile, it) }
                .filter { it.exists() && it.length() > 0 }
                .forEach { file ->
                    zip.putNextEntry(ZipEntry(file.name))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                    count++
                }
            val receiptsDir = File(context.applicationContext.filesDir, RECEIPTS_DIR)
            receiptsDir.listFiles()
                ?.filter { it.isFile && !it.name.startsWith(".") }
                ?.sortedBy { it.name }
                ?.forEach { file ->
                    zip.putNextEntry(ZipEntry("$RECEIPTS_PREFIX${file.name}"))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                    count++
                }
            zip.putNextEntry(ZipEntry("manifest.txt"))
            zip.write(
                buildString {
                    appendLine("app=daytoday")
                    appendLine("format=2")
                    appendLine("created=${System.currentTimeMillis()}")
                }.toByteArray()
            )
            zip.closeEntry()
        }
        return count
    }

    suspend fun restore(context: Context, source: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(source)?.use { stream ->
                restoreFromStream(context, stream)
            } ?: error("Could not read the selected file")
        }
    }

    private fun restoreFromStream(context: Context, stream: java.io.InputStream): Int {
        AppDatabase.close()
        val dbFile = context.getDatabasePath(DB_NAME)
        val dir = dbFile.parentFile ?: error("Database directory unavailable")
        dir.mkdirs()
        // Remove every current database sidecar first, otherwise an old -wal
        // could survive a backup that only contains the main database file.
        DB_FILES.forEach { File(dir, it).delete() }
        val receiptsDir = File(context.applicationContext.filesDir, RECEIPTS_DIR)
        receiptsDir.deleteRecursively()

        var restored = 0
        ZipInputStream(BufferedInputStream(stream)).use { zip ->
            var entry: ZipEntry? = zip.nextEntry
            while (entry != null) {
                val entryName = entry.name.replace('\\', '/')
                val baseName = entryName.substringAfterLast('/')
                if (!entry.isDirectory && baseName.isNotBlank()) {
                    if (entryName in DB_FILES) {
                        File(dir, baseName).outputStream().use { zip.copyTo(it) }
                        restored++
                    } else if (entryName.startsWith(RECEIPTS_PREFIX)) {
                        val safeName = File(baseName).name
                        if (safeName.isNotBlank() && !safeName.startsWith(".")) {
                            if (!receiptsDir.exists()) receiptsDir.mkdirs()
                            File(receiptsDir, safeName).outputStream().use { zip.copyTo(it) }
                            restored++
                        }
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        if (restored == 0) error("That file is not a Day to Day backup")
        return restored
    }
}
