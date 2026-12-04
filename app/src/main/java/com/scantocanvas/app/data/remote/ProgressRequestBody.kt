package com.scantocanvas.app.data.remote

import java.io.File
import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source

class ProgressRequestBody(
    private val file: File,
    private val mediaType: MediaType,
    private val onProgress: (sent: Long, total: Long) -> Unit,
) : RequestBody() {
    override fun contentType(): MediaType = mediaType

    override fun contentLength(): Long = file.length()

    override fun writeTo(sink: BufferedSink) {
        val total = contentLength()
        file.source().use { source ->
            var sent = 0L
            while (true) {
                val read = source.read(sink.buffer, 64L * 1024L)
                if (read == -1L) break
                sent += read
                sink.flush()
                onProgress(sent, total)
            }
        }
    }
}
