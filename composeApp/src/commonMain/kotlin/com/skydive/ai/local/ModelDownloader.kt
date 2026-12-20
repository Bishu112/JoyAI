package com.skydive.ai.local

import com.skydive.ai.data.ApiException
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.readAvailable
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.buffer

class ModelDownloader(private val client: HttpClient) {

    /** Streams a file to disk (via a .part temp file) with progress callbacks. */
    suspend fun download(
        url: String,
        dest: Path,
        onProgress: (done: Long, total: Long) -> Unit,
    ) {
        client.prepareGet(url).execute { response ->
            val status = response.status.value
            if (status !in 200..299) throw ApiException(status, "Download failed (HTTP $status)")

            val total = response.headers[HttpHeaders.ContentLength]?.toLongOrNull() ?: -1L
            val parent = dest.parent ?: ".".toPath()
            val part = parent.resolve(dest.name + ".part")
            FileSystem.SYSTEM.createDirectories(parent)
            FileSystem.SYSTEM.delete(part, mustExist = false)

            val channel = response.bodyAsChannel()
            FileSystem.SYSTEM.sink(part).buffer().use { sink ->
                val buf = ByteArray(128 * 1024)
                var done = 0L
                while (!channel.isClosedForRead) {
                    val read = channel.readAvailable(buf, 0, buf.size)
                    if (read == -1) break
                    sink.write(buf, 0, read)
                    done += read
                    onProgress(done, total)
                }
                sink.flush()
            }

            FileSystem.SYSTEM.delete(dest, mustExist = false)
            FileSystem.SYSTEM.atomicMove(part, dest)
        }
    }
}
