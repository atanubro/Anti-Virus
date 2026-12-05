package com.example.security.ransomware

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.QuarantineItemEntity
import com.example.data.local.SecurityAlertEntity
import com.example.data.local.SecurityDao
import com.example.data.local.ThreatFindingEntity
import com.example.data.local.VaultItemEntity
import com.example.security.crypto.KeystoreCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class RansomwareAuditSummary(
    val suspiciousExtensionsFound: List<String>,
    val protectedBackupsCount: Int,
    val statusText: String,
    val isElevatedRisk: Boolean
)

/**
 * Manages AES-256-GCM Encrypted Quarantine, Secure File Vault, and Ransomware Backup & Watch.
 * Never deletes personal files automatically without explicit user authorization.
 */
class RansomwareAndVaultManager(
    private val context: Context,
    private val dao: SecurityDao,
    private val crypto: KeystoreCryptoManager
) {
    private val quarantineDir: File
        get() = File(context.filesDir, "quarantine").apply { mkdirs() }

    private val vaultDir: File
        get() = File(context.filesDir, "vault").apply { mkdirs() }

    /**
     * Encrypts an accessible threat file into app-private quarantine storage and removes the original
     * only when the file resides in app-writable storage (and strictly upon explicit user action).
     */
    suspend fun quarantineFinding(finding: ThreatFindingEntity): Result<QuarantineItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val path = finding.targetPath
            val encName = "q_${UUID.randomUUID()}.sgq"
            val destFile = File(quarantineDir, encName)

            val (originalName, sha, sizeBytes) = if (path.startsWith("content://")) {
                val uri = Uri.parse(path)
                val name = queryDisplayName(uri) ?: finding.name
                val (h, sz) = context.contentResolver.openInputStream(uri)?.use { stream ->
                    crypto.encryptStreamToFile(stream, destFile)
                } ?: error("Cannot access selected file URI for quarantine.")
                Triple(name, h, sz)
            } else {
                val srcFile = File(path)
                if (!srcFile.exists() || !srcFile.canRead()) {
                    error("File is protected by Android scoped storage or is an installed APK — use Uninstall for apps.")
                }
                val (h, sz) = srcFile.inputStream().use { stream ->
                    crypto.encryptStreamToFile(stream, destFile)
                }
                // Only delete original if it is inside app-private writable storage
                if (srcFile.canonicalPath.startsWith(context.filesDir.canonicalPath)) {
                    srcFile.delete()
                }
                Triple(srcFile.name, h, sz)
            }

            val entity = QuarantineItemEntity(
                originalName = originalName,
                originalPath = path,
                encryptedFileName = encName,
                sha256 = sha,
                threatName = finding.name,
                threatCategory = finding.category,
                fileSizeBytes = sizeBytes
            )
            val id = dao.insertQuarantineItem(entity)
            dao.markThreatQuarantined(finding.id)
            dao.insertSecurityAlert(
                SecurityAlertEntity(
                    title = "Threat Quarantined",
                    message = "$originalName encrypted and isolated in Quarantine Vault.",
                    severity = "INFO",
                    module = "Quarantine"
                )
            )
            entity.copy(id = id)
        }
    }

    suspend fun restoreQuarantinedItem(item: QuarantineItemEntity, exportUri: Uri? = null): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val encFile = File(quarantineDir, item.encryptedFileName)
            if (!encFile.exists()) error("Encrypted quarantine payload not found.")

            val destinationDesc = if (exportUri != null) {
                context.contentResolver.openOutputStream(exportUri)?.use { out ->
                    crypto.decryptFileToStream(encFile, out)
                } ?: error("Unable to open destination file for restore.")
                "Restored to selected location"
            } else {
                val targetFile = if (item.originalPath.startsWith(context.filesDir.absolutePath)) {
                    File(item.originalPath)
                } else {
                    File(File(context.filesDir, "restored").apply { mkdirs() }, item.originalName)
                }
                targetFile.parentFile?.mkdirs()
                targetFile.outputStream().use { out ->
                    crypto.decryptFileToStream(encFile, out)
                }
                "Restored to ${targetFile.absolutePath}"
            }

            encFile.delete()
            dao.deleteQuarantineItemById(item.id)
            destinationDesc
        }
    }

    suspend fun permanentlyDeleteQuarantinedItem(item: QuarantineItemEntity) = withContext(Dispatchers.IO) {
        val encFile = File(quarantineDir, item.encryptedFileName)
        if (encFile.exists()) {
            // Overwrite with zeros before unlinking
            runCatching { encFile.writeBytes(ByteArray(encFile.length().toInt().coerceAtMost(4096))) }
            encFile.delete()
        }
        dao.deleteQuarantineItemById(item.id)
    }

    suspend fun addFileToSecureVault(uri: Uri, isRansomwareBackup: Boolean = false): Result<VaultItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val name = queryDisplayName(uri) ?: "Protected_File_${System.currentTimeMillis()}"
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val encName = "v_${UUID.randomUUID()}.sgv"
            val destFile = File(vaultDir, encName)
            val (sha, size) = context.contentResolver.openInputStream(uri)?.use { stream ->
                crypto.encryptStreamToFile(stream, destFile)
            } ?: error("Cannot read selected document.")

            val item = VaultItemEntity(
                originalName = name,
                encryptedFileName = encName,
                sha256 = sha,
                fileSizeBytes = size,
                mimeType = mime,
                isRansomwareBackup = isRansomwareBackup
            )
            val id = dao.insertVaultItem(item)
            item.copy(id = id)
        }
    }

    suspend fun exportVaultFile(item: VaultItemEntity, destUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val encFile = File(vaultDir, item.encryptedFileName)
            if (!encFile.exists()) error("Encrypted vault file missing.")
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                crypto.decryptFileToStream(encFile, out)
            } ?: error("Unable to open export output stream.")
        }
    }

    suspend fun deleteVaultItem(item: VaultItemEntity) = withContext(Dispatchers.IO) {
        val encFile = File(vaultDir, item.encryptedFileName)
        if (encFile.exists()) encFile.delete()
        dao.deleteVaultItem(item.id)
    }

    suspend fun inspectAccessibleRansomwareIndicators(): RansomwareAuditSummary = withContext(Dispatchers.IO) {
        val suspectExt = setOf("locked", "encrypted", "enc", "crypt", "wncry", "ryuk", "lockbit")
        val flagged = mutableListOf<String>()
        val dirs = listOfNotNull(File(context.filesDir, "scan_lab"), context.getExternalFilesDir(null))
        dirs.forEach { root ->
            if (root.exists()) {
                root.walkTopDown().maxDepth(3).forEach { f ->
                    if (f.isFile && f.extension.lowercase() in suspectExt) {
                        flagged.add(f.name)
                    }
                }
            }
        }
        val backups = vaultDir.listFiles()?.size ?: 0
        RansomwareAuditSummary(
            suspiciousExtensionsFound = flagged,
            protectedBackupsCount = backups,
            statusText = if (flagged.isEmpty()) {
                "No suspicious ransomware-encrypted extensions observed in monitored directories."
            } else {
                "${flagged.size} file(s) with ransomware-associated extension detected."
            },
            isElevatedRisk = flagged.isNotEmpty()
        )
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }
}
