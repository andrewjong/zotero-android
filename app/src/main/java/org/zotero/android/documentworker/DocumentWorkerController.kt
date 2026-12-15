package org.zotero.android.documentworker

import android.content.Context
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import dagger.hilt.android.scopes.ViewModelScoped
import kotlinx.coroutines.withContext
import org.zotero.android.architecture.coroutines.Dispatchers
import org.zotero.android.documentworker.web.DocumentWorkerWebCallChainExecutor
import org.zotero.android.files.FileStore
import org.zotero.android.helpers.FileHelper
import timber.log.Timber
import java.io.File
import java.io.IOException
import javax.inject.Inject

// A pack is cached for each PDF that's opened while figure tap is on, past this size the least
// recently used packs are deleted
private const val SDT_CACHE_MAX_SIZE_BYTES = 100L * 1024 * 1024

@ViewModelScoped
class DocumentWorkerController @Inject constructor(
    private val context: Context,
    private val dispatchers: Dispatchers,
    private val gson: Gson,
    private val fileStore: FileStore,
) {
    data class SDTPack(
        val bytes: ByteArray,
        val packVersion: Int,
        val schemaMajorVersion: Int,
    )

    private data class DocumentWorkerMetadata(
        @SerializedName("SDT_SCHEMA_VERSION") val schemaVersion: String,
        @SerializedName("SDT_PACK_VERSION") val packVersion: Int,
    )

    private var executor: DocumentWorkerWebCallChainExecutor? = null

    private fun ensureExecutor(): DocumentWorkerWebCallChainExecutor {
        var current = executor
        if (current == null) {
            current = DocumentWorkerWebCallChainExecutor(
                context = context,
                dispatchers = dispatchers,
                gson = gson,
                fileStore = fileStore,
            )
            current.start()
            executor = current
        }
        return current
    }

    private fun destroyExecutor() {
        executor?.destroy()
        executor = null
    }

    private fun readMetadata(): DocumentWorkerMetadata {
        val file = File(fileStore.documentWorkerDirectory(), "metadata.json")
        return gson.fromJson(file.readText(), DocumentWorkerMetadata::class.java)
    }

    private fun cacheFile(sourceHash: String): File {
        return File(fileStore.sdtCacheDirectory(), "$sourceHash.sdt")
    }

    private fun rendererLossFile(sourceHash: String): File {
        return File(fileStore.sdtCacheDirectory(), "$sourceHash.renderer-gone")
    }

    // Written under another name and renamed, a write that's cut short would otherwise leave a file
    // that's read as the pack from then on. The pack that was generated is still returned when it
    // can't be cached
    private fun writeCache(cache: File, bytes: ByteArray) {
        val temp = File(cache.parentFile, "${cache.name}.tmp")
        try {
            temp.writeBytes(bytes)
            if (!temp.renameTo(cache)) {
                throw IOException("Unable to rename ${temp.name}")
            }
            trimCache(keep = cache)
        } catch (e: IOException) {
            Timber.w(e, "DocumentWorkerController: failed to cache SDT pack")
            temp.delete()
        }
    }

    private fun trimCache(keep: File) {
        val packs = fileStore.sdtCacheDirectory().listFiles { file -> file.extension == "sdt" }
            ?: return
        var size = packs.sumOf { it.length() }
        for (pack in packs.sortedBy { it.lastModified() }) {
            if (size <= SDT_CACHE_MAX_SIZE_BYTES) {
                break
            }
            if (pack == keep) {
                continue
            }
            size -= pack.length()
            pack.delete()
        }
    }

    suspend fun isSDTPackCached(file: File): Boolean = withContext(dispatchers.io) {
        val sourceHash = FileHelper.cachedMD5(file) ?: return@withContext false
        cacheFile(sourceHash).exists()
    }

    // The worker shares its render process with the reader, a generation that lost it took the
    // reader's page down as well
    suspend fun didSDTGenerationLoseRenderProcess(file: File): Boolean = withContext(dispatchers.io) {
        val sourceHash = FileHelper.cachedMD5(file) ?: return@withContext false
        rendererLossFile(sourceHash).exists()
    }

    suspend fun getOrGenerateSDTPack(
        file: File,
        contentType: String = "application/pdf",
        password: String? = null,
        onProgress: (Int) -> Unit = {},
    ): SDTPack = withContext(dispatchers.io) {
        val metadata = readMetadata()
        val schemaMajorVersion = metadata.schemaVersion.substringBefore('.').toIntOrNull() ?: 0
        val sourceHash = FileHelper.cachedMD5(file)
            ?: throw IllegalStateException("Unable to hash file for SDT generation: ${file.absolutePath}")
        val cache = cacheFile(sourceHash)
        val bytes = if (cache.exists()) {
            // Keeps the pack among the recently used ones
            cache.setLastModified(System.currentTimeMillis())
            cache.readBytes()
        } else {
            val rendererLoss = rendererLossFile(sourceHash)
            val generated = try {
                ensureExecutor().generateSDT(
                    file = file,
                    contentType = contentType,
                    sourceHash = sourceHash,
                    password = password,
                    onProgress = onProgress,
                )
            } catch (e: DocumentWorkerWebCallChainExecutor.RenderProcessGoneException) {
                // Kept across opens of the document, see didSDTGenerationLoseRenderProcess
                runCatching { rendererLoss.createNewFile() }
                throw e
            } finally {
                // The worker's WebView is only kept for the generation. This also stops a generation
                // whose caller was cancelled, and drops a worker that lost its render process
                destroyExecutor()
            }
            rendererLoss.delete()
            writeCache(cache, generated)
            generated
        }
        SDTPack(
            bytes = bytes,
            packVersion = metadata.packVersion,
            schemaMajorVersion = schemaMajorVersion,
        )
    }
}