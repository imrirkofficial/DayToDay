package com.robin.daytoday.util

import android.content.Context
import android.net.Uri
import com.robin.daytoday.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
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

    suspend fun backup(context: Context, target: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            AppDatabase.checkpoint()
            val dbFile = context.getDatabasePath(DB_NAME)
            require(dbFile.exists()) { "Database file not found" }

            var count = 0
            context.contentResolver.openOutputStream(target)?.use { stream ->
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
                    zip.putNextEntry(ZipEntry("manifest.txt"))
                    zip.write(
                        buildString {
                            appendLine("app=daytoday")
                            appendLine("format=1")
                            appendLine("created=${System.currentTimeMillis()}")
                        }.toByteArray()
                    )
                    zip.closeEntry()
                }
            } ?: error("Could not open the selected file")
            count
        }
    }

    suspend fun restore(context: Context, source: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            AppDatabase.close()
            val dbFile = context.getDatabasePath(DB_NAME)
            val dir = dbFile.parentFile ?: error("Database directory unavailable")
            dir.mkdirs()

            var restored = 0
            context.contentResolver.openInputStream(source)?.use { stream ->
                ZipInputStream(BufferedInputStream(stream)).use { zip ->
                    var entry: ZipEntry? = zip.nextEntry
                    while (entry != null) {
                        val name = entry.name.substringAfterLast('/')
                        if (name in DB_FILES) {
                            File(dir, name).outputStream().use { zip.copyTo(it) }
                            restored++
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: error("Could not read the selected file")

            if (restored == 0) error("That file is not a Day to Day backup")
            restored
        }
    }
}
