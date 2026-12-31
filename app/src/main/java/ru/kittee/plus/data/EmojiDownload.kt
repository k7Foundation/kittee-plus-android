/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.data

import android.content.Context
import java.io.File
import java.io.InputStream
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.kittee.plus.data.LabPrefs.EmojiMode

internal data class EmojiDownload(
    val file: File? = null,
    val progress: Int = 0,
    val failed: Boolean = false
)

private const val FONT_BASE = "https://media.githubusercontent.com/media/googlefonts/noto-emoji/1ffdd21391dd1f25c081fa93a9dea0c7c029442b/3D/fonts/"
private val downloadLock = Mutex()

internal enum class EmojiAsset(val nameOnDisk: String, val bytes: Long, val sha256: String) {
    WATCH("Noto-3D-watch.ttf", 35_598_452L, "d5934469c144a951d26be9ae7173a702a6231418e18bfb395fbda3683891838c"),
    PHONE("Noto-3D-192.ttf", 228_959_280L, "278e14dfc2c7f528f42a7e7d34eb1e302250d6b400e0fceb07a4ad2da72b617a");

    suspend fun copyVerified(input: InputStream, target: File, progress: suspend (Int) -> Unit) {
        val digest = MessageDigest.getInstance("SHA-256")
        var written = 0L
        var percent = 0
        target.outputStream().buffered().use { output ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = input.read(buffer)
                if (count == -1) break
                written += count
                check(written <= bytes)
                digest.update(buffer, 0, count)
                output.write(buffer, 0, count)
                val next = (written * 100 / bytes).toInt().coerceAtMost(99)
                if (next > percent) {
                    percent = next
                    progress(percent)
                }
            }
        }
        check(written == bytes && digest.digest().joinToString("") { "%02x".format(it) } == sha256) {
            "Invalid emoji font"
        }
    }
}

internal fun emojiDownload(context: Context, mode: EmojiMode): Flow<EmojiDownload> = flow {
    val asset = when (mode) {
        EmojiMode.COLOR -> return@flow
        EmojiMode.WATCH -> EmojiAsset.WATCH
        EmojiMode.PHONE -> EmojiAsset.PHONE
    }
    try {
        downloadLock.withLock {
            val dir = File(context.noBackupFilesDir, "emoji")
            check(dir.isDirectory || dir.mkdirs())
            val target = File(dir, "${asset.sha256}.ttf")
            // Only a verified file is moved into place. Never expose a partial download.
            val temp = File(dir, "downloading.part")
            temp.delete()
            if (target.length() != asset.bytes) {
                check(dir.usableSpace > asset.bytes + 24L * 1024 * 1024)
                val connection = URL(FONT_BASE + asset.nameOnDisk).openConnection() as HttpsURLConnection
                try {
                    connection.connectTimeout = 15_000
                    connection.readTimeout = 30_000
                    check(connection.responseCode == 200)
                    connection.inputStream.use { input ->
                        asset.copyVerified(input, temp) { percent -> emit(EmojiDownload(progress = percent)) }
                    }
                    currentCoroutineContext().ensureActive()
                    check(temp.renameTo(target))
                } finally {
                    connection.disconnect()
                    temp.delete()
                }
            }
            emit(EmojiDownload(file = target, progress = 100))
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        emit(EmojiDownload(failed = true))
    }
}.flowOn(Dispatchers.IO)
