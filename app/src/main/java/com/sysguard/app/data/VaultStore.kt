package com.sysguard.app.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

enum class VaultCategory(val label: String) {
    ALL("All"),
    IMAGE("Images"),
    VIDEO("Videos"),
    FILE("Files")
}

data class VaultItem(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val category: VaultCategory,
    val sizeBytes: Long,
    val savedWithPath: Boolean,
    val originalFolder: String, // e.g. "DCIM/Camera" or "" when unchecked
    val hiddenAtMs: Long
) {
    private val ext: String
        get() = displayName.substringAfterLast('.', "").lowercase(Locale.US)

    val isAudio: Boolean
        get() = mimeType.startsWith("audio/") ||
            ext in setOf("mp3", "m4a", "wav", "ogg", "aac", "opus", "flac", "amr", "3gp", "wma")

    val isPdf: Boolean
        get() = mimeType.equals("application/pdf", ignoreCase = true) || ext == "pdf"

    val isTextLike: Boolean
        get() = mimeType.startsWith("text/") ||
            mimeType.contains("json") ||
            mimeType.contains("xml") ||
            ext in setOf(
                "txt", "md", "json", "csv", "log", "xml", "yaml", "yml",
                "ini", "cfg", "conf", "html", "htm", "css", "js", "ts",
                "kt", "java", "py", "sh", "sql", "env"
            )
}

object VaultStore {
    private const val PREFS = "sysguard_vault_prefs"
    private const val KEY_INDEX = "vault_index_json"
    private const val KEY_AES = "vault_aes_key_b64"
    private const val VAULT_DIR_NAME = ".sysguard_vault"
    private const val DOT_EXPORT_FOLDER = ".zerocache"

    private val _items = MutableStateFlow<List<VaultItem>>(emptyList())
    val items: StateFlow<List<VaultItem>> = _items.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val dir = vaultDir(context)
            File(dir, ".nomedia").apply { if (!exists()) createNewFile() }

            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_INDEX, "[]") ?: "[]"
            val list = mutableListOf<VaultItem>()
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val catName = o.optString("category", VaultCategory.FILE.name)
                    list.add(
                        VaultItem(
                            id = o.getString("id"),
                            displayName = o.getString("name"),
                            mimeType = o.optString("mime", "application/octet-stream"),
                            category = VaultCategory.entries.find { it.name == catName } ?: VaultCategory.FILE,
                            sizeBytes = o.optLong("size", 0L),
                            savedWithPath = o.optBoolean("withPath", true),
                            originalFolder = o.optString("folder", ""),
                            hiddenAtMs = o.optLong("ts", System.currentTimeMillis())
                        )
                    )
                }
            } catch (_: Throwable) {
            }
            _items.value = list
            loaded = true
        }
    }

    private fun vaultDir(context: Context): File {
        val dir = File(context.applicationContext.filesDir, VAULT_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun getOrCreateKey(context: Context): SecretKeySpec {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_AES, null)
        val bytes = if (existing != null) {
            Base64.decode(existing, Base64.NO_WRAP)
        } else {
            ByteArray(32).also { SecureRandom().nextBytes(it) }.also {
                prefs.edit().putString(KEY_AES, Base64.encodeToString(it, Base64.NO_WRAP)).apply()
            }
        }
        return SecretKeySpec(bytes, "AES")
    }

    private fun encryptBytes(context: Context, plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey(context), GCMParameterSpec(128, iv))
        val enc = cipher.doFinal(plain)
        return iv + enc
    }

    private fun decryptBytes(context: Context, payload: ByteArray): ByteArray {
        val iv = payload.copyOfRange(0, 12)
        val enc = payload.copyOfRange(12, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(context), GCMParameterSpec(128, iv))
        return cipher.doFinal(enc)
    }

    suspend fun hideFromUris(
        context: Context,
        uris: List<Uri>,
        saveOriginalPath: Boolean
    ): Pair<Int, String> = withContext(Dispatchers.IO) {
        ensureLoaded(context)
        val resolver = context.contentResolver
        var added = 0
        val newItems = _items.value.toMutableList()

        uris.forEach { uri ->
            try {
                val (displayName, size) = queryNameAndSize(context, uri)
                val mime = resolver.getType(uri) ?: "application/octet-stream"
                val category = when {
                    mime.startsWith("image/") -> VaultCategory.IMAGE
                    mime.startsWith("video/") -> VaultCategory.VIDEO
                    else -> VaultCategory.FILE
                }
                val folder = if (saveOriginalPath) resolveFolderFromUri(uri, category) else ""

                val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@forEach
                val encrypted = encryptBytes(context, rawBytes)
                val id = UUID.randomUUID().toString().replace("-", "").take(12)
                val outFile = File(vaultDir(context), "$id.sgv")
                outFile.writeBytes(encrypted)

                // Best-effort delete original if allowed (SAF document)
                try {
                    if (uri.authority?.contains("documents") == true) {
                        android.provider.DocumentsContract.deleteDocument(resolver, uri)
                    }
                } catch (_: Throwable) {
                }

                newItems.add(
                    0,
                    VaultItem(
                        id = id,
                        displayName = displayName,
                        mimeType = mime,
                        category = category,
                        sizeBytes = if (size > 0) size else rawBytes.size.toLong(),
                        savedWithPath = saveOriginalPath,
                        originalFolder = folder,
                        hiddenAtMs = System.currentTimeMillis()
                    )
                )
                added++
            } catch (_: Throwable) {
            }
        }
        saveIndex(context, newItems)
        added to if (saveOriginalPath) "original path saved" else "app-only folder (.$DOT_EXPORT_FOLDER)"
    }

    /**
     * Unhides an item:
     * - If savedWithPath is true AND originalFolder is saved -> restores to original folder via MediaStore.
     * - Otherwise -> writes strictly into the app's own hidden dot folder (Android/data/<pkg>/files/.zerocache).
     */
    suspend fun unhideItem(context: Context, item: VaultItem): Result<String> = withContext(Dispatchers.IO) {
        ensureLoaded(context)
        try {
            val encFile = File(vaultDir(context), "${item.id}.sgv")
            if (!encFile.exists()) return@withContext Result.failure(Exception("Vault file missing"))
            val plain = decryptBytes(context, encFile.readBytes())

            val expectedHash = sha256(plain)
            val location = if (item.savedWithPath && item.originalFolder.isNotBlank()) {
                val relativePath = item.originalFolder.trim('/')
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val collection = when (item.category) {
                        VaultCategory.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                        VaultCategory.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                        else -> MediaStore.Files.getContentUri("external")
                    }
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, item.displayName)
                        put(MediaStore.MediaColumns.MIME_TYPE, item.mimeType)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                    }
                    val uri = context.contentResolver.insert(collection, values)
                        ?: throw Exception("Cannot restore to $relativePath")
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(plain)
                        it.flush()
                    } ?: throw Exception("Cannot write to $relativePath")

                    val verified = context.contentResolver.openInputStream(uri)?.use { stream ->
                        sha256(stream).contentEquals(expectedHash)
                    } ?: false
                    if (!verified) {
                        throw Exception("SHA-256 mismatch — file kept safely in vault")
                    }
                    "$relativePath/${item.displayName}"
                } else {
                    val dir = File(Environment.getExternalStorageDirectory(), relativePath)
                    dir.mkdirs()
                    val out = File(dir, item.displayName)
                    out.writeBytes(plain)
                    val verified = out.exists() && out.inputStream().use { sha256(it).contentEquals(expectedHash) }
                    if (!verified) {
                        throw Exception("SHA-256 mismatch — file kept safely in vault")
                    }
                    out.absolutePath
                }
            } else {
                // Keep strictly inside the app's own dot folder when Restore Original Path is OFF
                val base = context.getExternalFilesDir(null) ?: context.filesDir
                val dir = File(base, DOT_EXPORT_FOLDER).apply { mkdirs() }
                File(dir, ".nomedia").apply { if (!exists()) createNewFile() }
                val out = File(dir, item.displayName)
                out.writeBytes(plain)
                val verified = out.exists() && out.inputStream().use { sha256(it).contentEquals(expectedHash) }
                if (!verified) {
                    throw Exception("SHA-256 mismatch — file kept safely in vault")
                }
                "App/.zerocache/${item.displayName}"
            }

            // Remove encrypted copy from vault ONLY after verified SHA-256 content match
            deleteItem(context, item)
            Result.success(location)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    // Backwards-compatible alias
    suspend fun exportItem(context: Context, item: VaultItem): Result<String> = unhideItem(context, item)

    /**
     * Decrypts one or more vault items, packs them into a real standard ZIP archive,
     * and saves it either to the user-selected SAF folder ([targetTreeUri]) or inside
     * `App/.zerocache/<baseName>.<customExt>` by default.
     * Rename the output extension back to `.zip` anytime to extract every file intact.
     */
    suspend fun exportItemsAsCustomArchive(
        context: Context,
        items: List<VaultItem>,
        baseName: String,
        customExt: String,
        targetTreeUri: Uri? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext Result.failure(Exception("No items selected"))
        try {
            ensureLoaded(context)
            val safeBase = baseName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "cache_backup" }
            val safeExt = customExt.trim().trimStart('.').replace(Regex("[^a-zA-Z0-9]"), "").ifBlank { "zip" }
            val outName = "$safeBase.$safeExt"

            val outputPair: Pair<java.io.OutputStream, String> = if (targetTreeUri != null) {
                val treeDocId = DocumentsContract.getTreeDocumentId(targetTreeUri)
                val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(targetTreeUri, treeDocId)
                val createdUri = DocumentsContract.createDocument(
                    context.contentResolver,
                    parentDocUri,
                    "application/octet-stream",
                    outName
                ) ?: throw Exception("Cannot create file in selected folder")
                val os = context.contentResolver.openOutputStream(createdUri)
                    ?: throw Exception("Cannot open selected folder for writing")
                val folderLabel = (treeDocId.substringAfter(':', treeDocId)).trim('/')
                val displayPath = if (folderLabel.isNotBlank()) "$folderLabel/$outName" else outName
                os to displayPath
            } else {
                val baseDir = context.getExternalFilesDir(null) ?: context.filesDir
                val dir = File(baseDir, DOT_EXPORT_FOLDER).apply { mkdirs() }
                File(dir, ".nomedia").apply { if (!exists()) createNewFile() }
                val outFile = File(dir, outName)
                outFile.outputStream() to "App/.zerocache/$outName"
            }

            val usedNames = mutableSetOf<String>()
            ZipOutputStream(outputPair.first.buffered()).use { zos ->
                items.forEach { item ->
                    val encFile = File(vaultDir(context), "${item.id}.sgv")
                    if (!encFile.exists()) return@forEach
                    val plain = decryptBytes(context, encFile.readBytes())
                    var entryName = item.displayName.replace("/", "_")
                    if (!usedNames.add(entryName)) {
                        val dot = entryName.lastIndexOf('.')
                        entryName = if (dot > 0) {
                            "${entryName.substring(0, dot)}_${item.id.take(4)}${entryName.substring(dot)}"
                        } else {
                            "${entryName}_${item.id.take(4)}"
                        }
                        usedNames.add(entryName)
                    }
                    zos.putNextEntry(ZipEntry(entryName))
                    zos.write(plain)
                    zos.closeEntry()
                }
            }
            Result.success(outputPair.second)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun deleteItem(context: Context, item: VaultItem) {
        ensureLoaded(context)
        try {
            File(vaultDir(context), "${item.id}.sgv").delete()
        } catch (_: Throwable) {
        }
        saveIndex(context, _items.value.filterNot { it.id == item.id })
    }

    private fun sha256(bytes: ByteArray): ByteArray {
        return MessageDigest.getInstance("SHA-256").digest(bytes)
    }

    private fun sha256(stream: InputStream): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        var read: Int
        while (stream.read(buffer).also { read = it } != -1) {
            md.update(buffer, 0, read)
        }
        return md.digest()
    }

    /**
     * Decrypts text/code/json/csv/log files purely in RAM — never touches external/temp storage.
     */
    suspend fun readTextContent(context: Context, item: VaultItem): String? = withContext(Dispatchers.IO) {
        try {
            val encFile = File(vaultDir(context), "${item.id}.sgv")
            if (!encFile.exists()) return@withContext null
            val plain = decryptBytes(context, encFile.readBytes())
            val maxBytes = 512 * 1024 // cap display at 512 KB for smooth scrolling
            if (plain.size > maxBytes) {
                String(plain, 0, maxBytes, Charsets.UTF_8) + "\n\n… (truncated preview, ${plain.size / 1024} KB total)"
            } else {
                String(plain, Charsets.UTF_8)
            }
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun loadFullBitmap(context: Context, item: VaultItem): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val encFile = File(vaultDir(context), "${item.id}.sgv")
            if (!encFile.exists()) return@withContext null
            val plain = decryptBytes(context, encFile.readBytes())
            BitmapFactory.decodeByteArray(plain, 0, plain.size)
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun loadThumbnail(context: Context, item: VaultItem, targetPx: Int = 260): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                when (item.category) {
                    VaultCategory.IMAGE -> {
                        val encFile = File(vaultDir(context), "${item.id}.sgv")
                        if (!encFile.exists()) return@withContext null
                        val plain = decryptBytes(context, encFile.readBytes())
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(plain, 0, plain.size, bounds)
                        var sample = 1
                        while (bounds.outWidth / sample > targetPx && bounds.outHeight / sample > targetPx) {
                            sample *= 2
                        }
                        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                        BitmapFactory.decodeByteArray(plain, 0, plain.size, opts)
                    }
                    VaultCategory.VIDEO -> {
                        val temp = decryptToTempFile(context, item) ?: return@withContext null
                        val mmr = MediaMetadataRetriever()
                        try {
                            mmr.setDataSource(temp.absolutePath)
                            mmr.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        } catch (_: Throwable) {
                            null
                        } finally {
                            try { mmr.release() } catch (_: Throwable) {}
                            temp.delete()
                        }
                    }
                    else -> null
                }
            } catch (_: Throwable) {
                null
            }
        }

    suspend fun decryptToTempFile(context: Context, item: VaultItem): File? = withContext(Dispatchers.IO) {
        try {
            val encFile = File(vaultDir(context), "${item.id}.sgv")
            if (!encFile.exists()) return@withContext null
            val plain = decryptBytes(context, encFile.readBytes())
            val tempDir = File(context.cacheDir, "vault_temp").apply { mkdirs() }
            val safeName = item.displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val out = File(tempDir, "${item.id}_$safeName")
            out.writeBytes(plain)
            out
        } catch (_: Throwable) {
            null
        }
    }

    fun cleanupTempFiles(context: Context) {
        try {
            File(context.cacheDir, "vault_temp").deleteRecursively()
        } catch (_: Throwable) {
        }
    }

    private fun saveIndex(context: Context, list: List<VaultItem>) {
        _items.value = list
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("name", item.displayName)
                put("mime", item.mimeType)
                put("category", item.category.name)
                put("size", item.sizeBytes)
                put("withPath", item.savedWithPath)
                put("folder", item.originalFolder)
                put("ts", item.hiddenAtMs)
            })
        }
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_INDEX, arr.toString())
            .apply()
    }

    private fun queryNameAndSize(context: Context, uri: Uri): Pair<String, Long> {
        var name = "hidden_${System.currentTimeMillis()}"
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
            }
        }
        return name to size
    }

    private fun resolveFolderFromUri(uri: Uri, category: VaultCategory): String {
        val last = uri.lastPathSegment ?: ""
        if (last.contains("primary:")) {
            val path = last.substringAfter("primary:")
            if (path.contains("/")) return path.substringBeforeLast("/")
        }
        return when (category) {
            VaultCategory.IMAGE -> "${Environment.DIRECTORY_PICTURES}/Restored"
            VaultCategory.VIDEO -> "${Environment.DIRECTORY_MOVIES}/Restored"
            VaultCategory.FILE -> "${Environment.DIRECTORY_DOWNLOADS}/Restored"
            VaultCategory.ALL -> "${Environment.DIRECTORY_DOWNLOADS}/Restored"
        }
    }
}
