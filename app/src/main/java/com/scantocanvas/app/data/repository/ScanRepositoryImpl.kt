package com.scantocanvas.app.data.repository

import android.content.Context
import android.net.Uri
import com.scantocanvas.app.domain.ImportResult
import com.scantocanvas.app.domain.OperationException
import com.scantocanvas.app.domain.ScanLimits
import com.scantocanvas.app.domain.ScannedPage
import com.scantocanvas.app.domain.UserFacingException
import com.scantocanvas.app.domain.repository.ScanRepository
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ScanRepositoryImpl(context: Context) : ScanRepository {
    private val appContext = context.applicationContext
    private val directory = File(appContext.filesDir, "scans").apply { mkdirs() }
    private val orderFile = File(directory, "order.txt")
    private val lock = Any()
    private val pagesState = MutableStateFlow(load())

    override val pages: StateFlow<List<ScannedPage>> = pagesState.asStateFlow()

    override fun import(uris: List<Uri>): ImportResult = synchronized(lock) {
        if (uris.isEmpty()) throw OperationException("No pages were scanned.")
        val current = pagesState.value.toMutableList()
        var added = 0
        var truncated = false
        for (uri in uris) {
            if (current.size >= ScanLimits.MAX_PAGES) {
                truncated = true
                break
            }
            current += copyPage(uri)
            added++
        }
        persist(current)
        ImportResult(added = added, truncated = truncated)
    }

    override fun remove(id: String) = synchronized(lock) {
        val current = pagesState.value
        val target = current.find { it.id == id } ?: return
        target.file.delete()
        persist(current.filterNot { it.id == id })
    }

    override fun move(id: String, direction: Int) = synchronized(lock) {
        val current = pagesState.value.toMutableList()
        val index = current.indexOfFirst { it.id == id }
        val target = index + direction
        if (index < 0 || target !in current.indices) return
        val item = current.removeAt(index)
        current.add(target, item)
        persist(current)
    }

    override fun clear() = synchronized(lock) {
        pagesState.value.forEach { it.file.delete() }
        directory.listFiles()?.forEach { file ->
            if (file.isFile) file.delete()
        }
        pagesState.value = emptyList()
    }

    private fun load(): List<ScannedPage> {
        if (!orderFile.exists()) return emptyList()
        val pages = orderFile.readLines()
            .map { it.trim() }
            .filter { it.endsWith(".jpg") && !it.contains("..") && !it.contains('/') && !it.contains('\\') }
            .map { name -> ScannedPage(id = name.removeSuffix(".jpg"), file = File(directory, name)) }
            .filter { it.file.exists() && it.file.length() > 0L }
        val keep = pages.map { it.file.name }.toSet()
        directory.listFiles()?.forEach { file ->
            if (file.name.endsWith(".jpg") && file.name !in keep) file.delete()
        }
        orderFile.writeText(pages.joinToString("\n") { it.file.name })
        return pages
    }

    private fun persist(pages: List<ScannedPage>) {
        orderFile.writeText(pages.joinToString("\n") { it.file.name })
        pagesState.value = pages
    }

    private fun copyPage(uri: Uri): ScannedPage {
        val id = UUID.randomUUID().toString()
        val dest = File(directory, "$id.jpg")
        try {
            val input = appContext.contentResolver.openInputStream(uri)
                ?: throw OperationException("Could not read a scanned page. Try scanning it again.")
            input.use { stream -> dest.outputStream().use { out -> stream.copyTo(out) } }
        } catch (error: UserFacingException) {
            dest.delete()
            throw error
        } catch (_: Exception) {
            dest.delete()
            throw OperationException("Could not read a scanned page. Try scanning it again.")
        }
        if (!dest.exists() || dest.length() == 0L) {
            dest.delete()
            throw OperationException("A scanned page came back empty. Try that page again.")
        }
        return ScannedPage(id, dest)
    }
}
