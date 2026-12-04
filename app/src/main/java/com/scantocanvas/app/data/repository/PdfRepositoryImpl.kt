package com.scantocanvas.app.data.repository

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.scantocanvas.app.data.BitmapDecoder
import com.scantocanvas.app.domain.FileNames
import com.scantocanvas.app.domain.OperationException
import com.scantocanvas.app.domain.ScannedPage
import com.scantocanvas.app.domain.UserFacingException
import com.scantocanvas.app.domain.repository.PdfRepository
import java.io.File
import java.io.FileOutputStream

class PdfRepositoryImpl(context: Context) : PdfRepository {
    private val appContext = context.applicationContext
    private val directory = File(appContext.filesDir, "pdfs").apply { mkdirs() }
    private val workingFile = File(directory, "submission.pdf")

    override fun create(pages: List<ScannedPage>, displayName: String): File {
        if (pages.isEmpty()) throw OperationException("Scan at least one page first.")
        FileNames.pdfBaseName(displayName)
        val temp = File(directory, "submission.tmp.pdf")
        if (temp.exists()) temp.delete()
        val document = PdfDocument()
        try {
            pages.forEachIndexed { index, page ->
                val bitmap = BitmapDecoder.decode(page.file, MAX_EDGE)
                try {
                    val info = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, index + 1).create()
                    val pdfPage = document.startPage(info)
                    pdfPage.canvas.drawColor(Color.WHITE)
                    pdfPage.canvas.drawBitmap(bitmap, 0f, 0f, null)
                    document.finishPage(pdfPage)
                } finally {
                    bitmap.recycle()
                }
            }
            FileOutputStream(temp).use { document.writeTo(it) }
        } catch (error: UserFacingException) {
            temp.delete()
            throw error
        } catch (_: OutOfMemoryError) {
            temp.delete()
            throw OperationException("These pages are too large to combine. Remove a page and try again.")
        } catch (_: Exception) {
            temp.delete()
            throw OperationException("Could not create the PDF.")
        } finally {
            document.close()
        }
        if (workingFile.exists()) workingFile.delete()
        if (!temp.renameTo(workingFile)) {
            temp.copyTo(workingFile, overwrite = true)
            temp.delete()
        }
        return workingFile
    }

    override fun saveCopy(source: File, displayName: String): String {
        if (!source.exists()) throw OperationException("Create the PDF before saving a copy.")
        val name = FileNames.pdfFileName(displayName)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveToDownloads(source, name)
        } else {
            saveToAppDocuments(source, name)
        }
    }

    override fun discard() {
        directory.listFiles()?.forEach { file ->
            if (file.isFile) file.delete()
        }
    }

    private fun saveToDownloads(source: File, name: String): String {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = appContext.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw OperationException("Could not save a copy to Downloads.")
        try {
            appContext.contentResolver.openOutputStream(uri)?.use { out ->
                source.inputStream().use { it.copyTo(out) }
            } ?: throw OperationException("Could not save a copy to Downloads.")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            appContext.contentResolver.update(uri, values, null, null)
        } catch (error: UserFacingException) {
            appContext.contentResolver.delete(uri, null, null)
            throw error
        } catch (_: Exception) {
            appContext.contentResolver.delete(uri, null, null)
            throw OperationException("Could not save a copy to Downloads.")
        }
        return "Saved to Downloads as $name"
    }

    private fun saveToAppDocuments(source: File, name: String): String {
        val dir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: appContext.filesDir
        dir.mkdirs()
        val dest = File(dir, name)
        source.copyTo(dest, overwrite = true)
        return "Saved in this app's Documents folder. Use Share to send it to another app."
    }

    private companion object {
        const val MAX_EDGE = 1700
    }
}
