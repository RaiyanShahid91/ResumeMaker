package co.resume.domain.backup

import android.content.Context
import android.net.Uri
import co.resume.data.local.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Whole-app backup/restore as a single zip: a checkpointed copy of the Room database
 * (`db/resume_maker.db`) plus everything under `filesDir` (profile photos, signatures, scans,
 * converted documents, …) under `files/`.
 *
 * Restore can't swap the database while Room has it open, so it's two-phase: [stageRestore]
 * validates the zip and unpacks it into `filesDir/restore_pending`, and [applyPendingRestore]
 * (called from `Application.onCreate`, before anything touches the database) moves it into
 * place on the next process start.
 *
 * Caveat: the database stores absolute image paths (`…/files/resume_images/x.jpg`). They stay
 * valid when restoring on the same app id, which is the supported case.
 */
object BackupManager {

    private const val DB_ENTRY = "db/${AppDatabase.DATABASE_NAME}"
    private const val FILES_PREFIX = "files/"
    private const val PENDING_DIR = "restore_pending"
    private val SQLITE_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.ISO_8859_1)

    class InvalidBackupException(message: String) : Exception(message)

    suspend fun createBackup(context: Context, db: AppDatabase, destination: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                // Fold the write-ahead log into the main file so the copy is self-contained.
                db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").close()
                val dbFile = context.getDatabasePath(AppDatabase.DATABASE_NAME)
                val out = context.contentResolver.openOutputStream(destination, "wt")
                    ?: error("Can't write to that location")
                ZipOutputStream(out.buffered()).use { zip ->
                    zip.putNextEntry(ZipEntry(DB_ENTRY))
                    dbFile.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                    context.filesDir.walkTopDown()
                        .filter { it.isFile && !it.relativeTo(context.filesDir).path.startsWith(PENDING_DIR) }
                        .forEach { file ->
                            zip.putNextEntry(ZipEntry(FILES_PREFIX + file.relativeTo(context.filesDir).invariantSeparatorsPath))
                            file.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                }
            }
        }

    /** Validates [source] and unpacks it for [applyPendingRestore]. The live data is untouched until restart. */
    suspend fun stageRestore(context: Context, db: AppDatabase, source: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            val pending = File(context.filesDir, PENDING_DIR)
            runCatching {
                pending.deleteRecursively()
                pending.mkdirs()
                var sawDb = false
                val input = context.contentResolver.openInputStream(source) ?: error("Can't read that file")
                ZipInputStream(input.buffered()).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        if (entry.isDirectory) continue
                        val isDb = entry.name == DB_ENTRY
                        if (!isDb && !entry.name.startsWith(FILES_PREFIX)) continue
                        val target = File(pending, entry.name)
                        // Zip-slip guard: never write outside the staging directory.
                        if (!target.canonicalPath.startsWith(pending.canonicalPath + File.separator)) {
                            throw InvalidBackupException("Unsafe path in backup")
                        }
                        target.parentFile?.mkdirs()
                        target.outputStream().use { zip.copyTo(it) }
                        if (isDb) sawDb = true
                    }
                }
                if (!sawDb) throw InvalidBackupException("Not a valid backup file")
                validateDatabase(File(pending, DB_ENTRY), db.openHelper.readableDatabase.version)
            }.onFailure { pending.deleteRecursively() }
        }

    private fun validateDatabase(file: File, currentVersion: Int) {
        val header = ByteArray(100)
        val read = file.inputStream().use { it.read(header) }
        if (read < 100 || !header.copyOfRange(0, SQLITE_MAGIC.size).contentEquals(SQLITE_MAGIC)) {
            throw InvalidBackupException("Not a valid backup file")
        }
        // SQLite header bytes 60..63 hold PRAGMA user_version, which Room uses as its schema version.
        val version = ((header[60].toInt() and 0xFF) shl 24) or ((header[61].toInt() and 0xFF) shl 16) or
            ((header[62].toInt() and 0xFF) shl 8) or (header[63].toInt() and 0xFF)
        if (version > currentVersion) throw InvalidBackupException("This backup is from a newer version of the app")
    }

    /** Call before the database is first used in a fresh process. No-op when nothing is staged. */
    fun applyPendingRestore(context: Context) {
        val pending = File(context.filesDir, PENDING_DIR)
        val stagedDb = File(pending, DB_ENTRY)
        if (!stagedDb.isFile) {
            pending.deleteRecursively()
            return
        }
        runCatching {
            val dbFile = context.getDatabasePath(AppDatabase.DATABASE_NAME)
            listOf(dbFile, File(dbFile.path + "-wal"), File(dbFile.path + "-shm")).forEach { it.delete() }
            dbFile.parentFile?.mkdirs()
            stagedDb.copyTo(dbFile, overwrite = true)

            val stagedFiles = File(pending, FILES_PREFIX.trimEnd('/'))
            stagedFiles.listFiles()?.forEach { top ->
                val dest = File(context.filesDir, top.name)
                if (dest.isDirectory) dest.deleteRecursively() else dest.delete()
                top.copyRecursively(dest, overwrite = true)
            }
        }
        pending.deleteRecursively()
    }
}
