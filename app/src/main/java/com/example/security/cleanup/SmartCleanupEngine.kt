package com.example.security.cleanup

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.data.local.SecurityAlertEntity
import com.example.data.local.SecurityDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.Locale

enum class CleanupCategory(val label: String, val subtitle: String) {
    CACHE("App & System Cache", "Temporary cached thumbnails, web assets & code cache"),
    TEMP_JUNK("Temp & Log Files", "Residual .tmp, .log, .bak and scratch files"),
    RESIDUAL_APK("Residual APK Files", "Old installer packages left in accessible storage"),
    DUPLICATE_PHOTOS("Duplicate Photos", "Exact SHA-256 duplicate photos identified from selected images")
}

data class CleanupItem(
    val id: String,
    val name: String,
    val pathOrUri: String,
    val sizeBytes: Long,
    val category: CleanupCategory,
    val isDeletable: Boolean = true,
    val isContentUri: Boolean = false,
    val duplicateOfName: String? = null
)

data class PhotoHashCandidate(
    val id: String,
    val name: String,
    val pathOrUri: String,
    val sizeBytes: Long,
    val sha256: String,
    val isContentUri: Boolean,
    val isDeletable: Boolean
)

data class DuplicatePhotoGroup(
    val sha256: String,
    val original: PhotoHashCandidate,
    val duplicates: List<PhotoHashCandidate>
) {
    val reclaimableBytes: Long
        get() = duplicates.sumOf { it.sizeBytes }
}

data class SmartCleanupReport(
    val items: List<CleanupItem> = emptyList(),
    val duplicateGroups: List<DuplicatePhotoGroup> = emptyList(),
    val totalDeviceBytes: Long = 0L,
    val availableDeviceBytes: Long = 0L,
    val scannedAt: Long = System.currentTimeMillis(),
    val lastFreedBytes: Long = 0L,
    val photosCheckedCount: Int = 0
) {
    val totalReclaimableBytes: Long
        get() = items.sumOf { it.sizeBytes }

    val usedDevicePercent: Float
        get() = if (totalDeviceBytes > 0L) {
            ((totalDeviceBytes - availableDeviceBytes).toFloat() / totalDeviceBytes.toFloat()).coerceIn(0f, 1f)
        } else 0f

    fun bytesForCategory(category: CleanupCategory): Long =
        items.filter { it.category == category }.sumOf { it.sizeBytes }

    fun countForCategory(category: CleanupCategory): Int =
        items.count { it.category == category }
}

data class CleanupExecutionResult(
    val deletedCount: Int,
    val bytesFreed: Long,
    val readOnlyClearedCount: Int
)

/**
 * Play-compliant Smart Cleanup engine:
 * - Scans real app cache, code cache, temp/log files, and accessible residual APKs with zero storage permissions.
 * - Detects exact duplicate photos using SHA-256 content hashes from user-picked Android Photo Picker URIs
 *   or user-selected Storage Access Framework (SAF) folders without requiring READ_EXTERNAL_STORAGE / READ_MEDIA_IMAGES.
 */
class SmartCleanupEngine(
    private val context: Context,
    private val dao: SecurityDao
) {
    private val protectedDirNames = setOf("sentinel_quarantine", "sentinel_vault", "databases", "datastore", "shared_prefs")
    private val junkExtensions = setOf("tmp", "temp", "log", "bak", "old", "cache", "dmp")
    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "heic", "bmp")

    suspend fun scanStorage(
        pickedPhotoUris: List<Uri> = emptyList(),
        safFolderUri: Uri? = null
    ): SmartCleanupReport = withContext(Dispatchers.IO) {
        val foundItems = mutableListOf<CleanupItem>()
        val photoCandidates = mutableListOf<PhotoHashCandidate>()

        // 1. Scan Cache Directories (internal cache, external cache, code cache)
        val cacheRoots = listOfNotNull(
            context.cacheDir,
            context.externalCacheDir,
            context.codeCacheDir
        ).distinctBy { it.absolutePath }

        cacheRoots.forEach { root ->
            walkFiles(root).forEach { file ->
                if (file.isFile && file.length() > 0L) {
                    foundItems.add(
                        CleanupItem(
                            id = "cache:${file.absolutePath}",
                            name = file.name,
                            pathOrUri = file.absolutePath,
                            sizeBytes = file.length(),
                            category = CleanupCategory.CACHE,
                            isDeletable = true
                        )
                    )
                }
            }
        }

        // 2. Scan App-Accessible Files Dir for Temp/Log files, Residual APKs, and local Photos
        val appRoots = listOfNotNull(
            context.filesDir,
            context.getExternalFilesDir(null)
        ).distinctBy { it.absolutePath }

        appRoots.forEach { root ->
            walkFiles(root).forEach { file ->
                if (!file.isFile || file.length() <= 0L) return@forEach
                val ext = file.extension.lowercase(Locale.US)
                when {
                    ext == "apk" -> {
                        foundItems.add(
                            CleanupItem(
                                id = "apk:${file.absolutePath}",
                                name = file.name,
                                pathOrUri = file.absolutePath,
                                sizeBytes = file.length(),
                                category = CleanupCategory.RESIDUAL_APK,
                                isDeletable = true
                            )
                        )
                    }
                    ext in junkExtensions -> {
                        foundItems.add(
                            CleanupItem(
                                id = "tmp:${file.absolutePath}",
                                name = file.name,
                                pathOrUri = file.absolutePath,
                                sizeBytes = file.length(),
                                category = CleanupCategory.TEMP_JUNK,
                                isDeletable = true
                            )
                        )
                    }
                    ext in imageExtensions -> {
                        val hash = sha256File(file)
                        if (hash != null) {
                            photoCandidates.add(
                                PhotoHashCandidate(
                                    id = "photo_file:${file.absolutePath}",
                                    name = file.name,
                                    pathOrUri = file.absolutePath,
                                    sizeBytes = file.length(),
                                    sha256 = hash,
                                    isContentUri = false,
                                    isDeletable = true
                                )
                            )
                        }
                    }
                }
            }
        }

        // 3. Inspect user-picked photos from zero-permission Android Photo Picker
        pickedPhotoUris.forEachIndexed { idx, uri ->
            val meta = queryUriMeta(uri)
            val hash = sha256Uri(uri)
            if (hash != null && meta.sizeBytes > 0L) {
                photoCandidates.add(
                    PhotoHashCandidate(
                        id = "photo_uri:$idx:$uri",
                        name = meta.name,
                        pathOrUri = uri.toString(),
                        sizeBytes = meta.sizeBytes,
                        sha256 = hash,
                        isContentUri = true,
                        isDeletable = false // Photo Picker URIs are read-only; flagged for safe review
                    )
                )
            }
        }

        // 4. Inspect optional user-selected SAF folder (OpenDocumentTree) for APKs, temp files & duplicate photos
        if (safFolderUri != null) {
            inspectSafTree(safFolderUri, foundItems, photoCandidates)
        }

        // 5. Identify exact duplicate photos by SHA-256 content hash
        val duplicateGroups = findDuplicateGroups(photoCandidates)
        duplicateGroups.forEach { group ->
            group.duplicates.forEach { dup ->
                foundItems.add(
                    CleanupItem(
                        id = "dup:${dup.id}",
                        name = dup.name,
                        pathOrUri = dup.pathOrUri,
                        sizeBytes = dup.sizeBytes,
                        category = CleanupCategory.DUPLICATE_PHOTOS,
                        isDeletable = dup.isDeletable,
                        isContentUri = dup.isContentUri,
                        duplicateOfName = group.original.name
                    )
                )
            }
        }

        val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val totalBytes = stat?.totalBytes ?: 0L
        val availBytes = stat?.availableBytes ?: 0L

        SmartCleanupReport(
            items = foundItems.sortedByDescending { it.sizeBytes },
            duplicateGroups = duplicateGroups,
            totalDeviceBytes = totalBytes,
            availableDeviceBytes = availBytes,
            scannedAt = System.currentTimeMillis(),
            photosCheckedCount = photoCandidates.size
        )
    }

    suspend fun cleanSelectedItems(itemsToClean: List<CleanupItem>): CleanupExecutionResult =
        withContext(Dispatchers.IO) {
            var deleted = 0
            var freed = 0L
            var readOnlyReviewed = 0

            itemsToClean.forEach { item ->
                if (!item.isDeletable) {
                    readOnlyReviewed++
                    return@forEach
                }
                val success = if (item.isContentUri) {
                    runCatching {
                        DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(item.pathOrUri))
                    }.getOrDefault(false)
                } else {
                    runCatching { File(item.pathOrUri).delete() }.getOrDefault(false)
                }
                if (success) {
                    deleted++
                    freed += item.sizeBytes
                }
            }

            if (deleted > 0) {
                dao.insertSecurityAlert(
                    SecurityAlertEntity(
                        title = "Smart Cleanup Completed",
                        message = "Removed $deleted junk/cache item(s) and freed ${formatBytes(freed)}.",
                        severity = "INFO",
                        module = "Smart Cleanup"
                    )
                )
            }

            CleanupExecutionResult(
                deletedCount = deleted,
                bytesFreed = freed,
                readOnlyClearedCount = readOnlyReviewed
            )
        }

    private fun walkFiles(root: File, depth: Int = 0): List<File> {
        if (depth > 5 || !root.exists()) return emptyList()
        if (root.isDirectory && root.name in protectedDirNames) return emptyList()
        val children = root.listFiles() ?: return emptyList()
        val out = mutableListOf<File>()
        for (child in children) {
            if (child.isDirectory) {
                if (child.name !in protectedDirNames) {
                    out.addAll(walkFiles(child, depth + 1))
                }
            } else {
                out.add(child)
            }
        }
        return out
    }

    private fun inspectSafTree(
        treeUri: Uri,
        outItems: MutableList<CleanupItem>,
        outPhotos: MutableList<PhotoHashCandidate>
    ) {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)

                var count = 0
                while (cursor.moveToNext() && count < 120) {
                    count++
                    val childId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else "file"
                    val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR || size <= 0L) continue

                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
                    when {
                        ext == "apk" -> outItems.add(
                            CleanupItem(
                                id = "saf_apk:$docUri",
                                name = name,
                                pathOrUri = docUri.toString(),
                                sizeBytes = size,
                                category = CleanupCategory.RESIDUAL_APK,
                                isDeletable = true,
                                isContentUri = true
                            )
                        )
                        ext in junkExtensions -> outItems.add(
                            CleanupItem(
                                id = "saf_tmp:$docUri",
                                name = name,
                                pathOrUri = docUri.toString(),
                                sizeBytes = size,
                                category = CleanupCategory.TEMP_JUNK,
                                isDeletable = true,
                                isContentUri = true
                            )
                        )
                        mime.startsWith("image/") || ext in imageExtensions -> {
                            val hash = sha256Uri(docUri)
                            if (hash != null) {
                                outPhotos.add(
                                    PhotoHashCandidate(
                                        id = "saf_photo:$docUri",
                                        name = name,
                                        pathOrUri = docUri.toString(),
                                        sizeBytes = size,
                                        sha256 = hash,
                                        isContentUri = true,
                                        isDeletable = true
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private data class UriMeta(val name: String, val sizeBytes: Long)

    private fun queryUriMeta(uri: Uri): UriMeta {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "photo.jpg"
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nIdx >= 0 && !c.isNull(nIdx)) name = c.getString(nIdx)
                    if (sIdx >= 0 && !c.isNull(sIdx)) size = c.getLong(sIdx)
                }
            }
        }
        return UriMeta(name, size)
    }

    private fun sha256File(file: File): String? = runCatching {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16384)
            var read = input.read(buf)
            while (read > 0) {
                md.update(buf, 0, read)
                read = input.read(buf)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    private fun sha256Uri(uri: Uri): String? = runCatching {
        val md = MessageDigest.getInstance("SHA-256")
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buf = ByteArray(16384)
            var read = input.read(buf)
            while (read > 0) {
                md.update(buf, 0, read)
                read = input.read(buf)
            }
        } ?: return null
        md.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    companion object {
        /**
         * Groups exact duplicate photos by SHA-256 content hash, preserving the first photo as original
         * and marking all additional identical copies as reclaimable duplicates.
         */
        fun findDuplicateGroups(candidates: List<PhotoHashCandidate>): List<DuplicatePhotoGroup> {
            return candidates
                .filter { it.sha256.isNotBlank() && it.sizeBytes > 0L }
                .groupBy { it.sha256 }
                .values
                .filter { it.size > 1 }
                .map { group ->
                    DuplicatePhotoGroup(
                        sha256 = group.first().sha256,
                        original = group.first(),
                        duplicates = group.drop(1)
                    )
                }
                .sortedByDescending { it.reclaimableBytes }
        }

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val kb = 1024.0
            val mb = kb * 1024.0
            val gb = mb * 1024.0
            return when {
                bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
                bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
                bytes >= kb -> String.format(Locale.US, "%.1f KB", bytes / kb)
                else -> "$bytes B"
            }
        }
    }
}
