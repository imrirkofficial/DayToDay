package com.robin.daytoday.util

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Rotating local backups in the app's private files directory. A new ZIP is
 * written at most once per configured interval (checked on app start/background)
 * and only the newest [MAX_BACKUPS] copies are kept.
 */
object AutoBackupManager {

    const val MAX_BACKUPS = 7
    const val INTERVAL_DAILY = 24L
    const val INTERVAL_WEEKLY = 168L

    private const val DIR_NAME = "auto_backups"

    fun backupDir(context: Context): File = File(context.filesDir, DIR_NAME)

    fun backups(context: Context): List<File> {
        val dir = backupDir(context)
        if (!dir.exists()) return emptyList()
        return dir.listFiles { f -> f.isFile && f.name.endsWith(".zip") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    fun lastBackupTime(context: Context): Long =
        backups(context).firstOrNull()?.lastModified() ?: 0L

    /** Writes a fresh backup right now and prunes old copies. */
    suspend fun backupNow(context: Context): Result<File> {
        val dir = backupDir(context)
        dir.mkdirs()
        // Called from several coroutines; keep the formatter local (it is not thread-safe).
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT)
        val file = File(dir, "daytoday-auto-${stamp.format(Date())}.zip")
        return BackupManager.backupToFile(context, file).map {
            prune(dir)
            // Refresh mtime ordering after pruning.
            file
        }
    }

    /** Runs a backup if the newest copy is older than [intervalHours]. */
    suspend fun maybeRun(context: Context, intervalHours: Long): Boolean {
        val last = lastBackupTime(context)
        val now = System.currentTimeMillis()
        if (last > 0L && now - last < intervalHours * 60L * 60L * 1000L) return false
        if (last <= 0L && backups(context).isNotEmpty()) return false
        return backupNow(context).isSuccess
    }

    private fun prune(dir: File) {
        val all = backups(dir)
        all.drop(MAX_BACKUPS).forEach { runCatching { it.delete() } }
    }

    private fun backups(dir: File): List<File> =
        dir.listFiles { f -> f.isFile && f.name.endsWith(".zip") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
}
