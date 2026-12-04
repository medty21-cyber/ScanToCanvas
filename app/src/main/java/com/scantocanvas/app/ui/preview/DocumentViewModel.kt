package com.scantocanvas.app.ui.preview

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scantocanvas.app.container
import com.scantocanvas.app.domain.FileNames
import com.scantocanvas.app.domain.ScanLimits
import com.scantocanvas.app.ui.Banner
import com.scantocanvas.app.ui.toBanner
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DocumentFormState(
    val pdfName: String = FileNames.defaultScanName(),
    val saveLocalCopy: Boolean = false,
    val preparingScan: Boolean = false,
    val importing: Boolean = false,
    val creating: Boolean = false,
    val pdfFile: File? = null,
    val localCopyMessage: String? = null,
    val banner: Banner? = null,
)

class DocumentViewModel(application: Application) : AndroidViewModel(application) {
    private val scanRepository = application.container().scanRepository
    private val pdfRepository = application.container().pdfRepository

    val pages = scanRepository.pages
    private val form = MutableStateFlow(DocumentFormState())
    val formState: StateFlow<DocumentFormState> = form.asStateFlow()

    fun onPdfName(value: String) {
        form.update { it.copy(pdfName = value, pdfFile = null, localCopyMessage = null, banner = null) }
    }

    fun onSaveLocalCopy(value: Boolean) {
        form.update { it.copy(saveLocalCopy = value) }
    }

    fun setPreparing(preparing: Boolean) {
        form.update { it.copy(preparingScan = preparing) }
    }

    fun report(banner: Banner) {
        form.update { it.copy(banner = banner, preparingScan = false) }
    }

    fun clearBanner() {
        form.update { it.copy(banner = null) }
    }

    fun import(uris: List<Uri>, onAdded: () -> Unit = {}) {
        viewModelScope.launch {
            form.update { it.copy(importing = true, banner = null, preparingScan = false) }
            try {
                val result = withContext(Dispatchers.IO) { scanRepository.import(uris) }
                val banner = when {
                    result.added == 0 && result.truncated ->
                        Banner("This document already has ${ScanLimits.MAX_PAGES} pages.")
                    result.truncated ->
                        Banner("Added ${result.added} pages. A document can include up to ${ScanLimits.MAX_PAGES}.")
                    else -> null
                }
                form.update {
                    it.copy(importing = false, banner = banner, pdfFile = null, localCopyMessage = null)
                }
                if (result.added > 0) onAdded()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                form.update { it.copy(importing = false, banner = error.toBanner()) }
            }
        }
    }

    fun remove(id: String) {
        viewModelScope.launch(Dispatchers.IO) { scanRepository.remove(id) }
        invalidatePdf()
    }

    fun move(id: String, direction: Int) {
        viewModelScope.launch(Dispatchers.IO) { scanRepository.move(id, direction) }
        invalidatePdf()
    }

    fun createPdf() {
        val snapshot = pages.value
        val name = form.value.pdfName
        val saveCopy = form.value.saveLocalCopy
        viewModelScope.launch {
            form.update { it.copy(creating = true, banner = null) }
            try {
                val file = withContext(Dispatchers.IO) { pdfRepository.create(snapshot, name) }
                val localMessage = if (saveCopy) {
                    withContext(Dispatchers.IO) { pdfRepository.saveCopy(file, name) }
                } else {
                    null
                }
                form.update { it.copy(creating = false, pdfFile = file, localCopyMessage = localMessage) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                form.update { it.copy(creating = false, banner = error.toBanner()) }
            }
        }
    }

    fun saveCopy() {
        val file = form.value.pdfFile ?: return
        val name = form.value.pdfName
        viewModelScope.launch {
            try {
                val message = withContext(Dispatchers.IO) { pdfRepository.saveCopy(file, name) }
                form.update { it.copy(localCopyMessage = message, banner = null) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                form.update { it.copy(banner = error.toBanner()) }
            }
        }
    }

    fun discard() {
        viewModelScope.launch(Dispatchers.IO) {
            pdfRepository.discard()
            scanRepository.clear()
        }
        form.value = DocumentFormState(pdfName = FileNames.defaultScanName())
    }

    private fun invalidatePdf() {
        form.update { it.copy(pdfFile = null, localCopyMessage = null) }
    }
}
