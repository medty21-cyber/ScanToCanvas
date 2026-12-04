package com.scantocanvas.app.domain.repository

import com.scantocanvas.app.domain.AccountSummary
import com.scantocanvas.app.domain.Assignment
import com.scantocanvas.app.domain.Course
import com.scantocanvas.app.domain.ImportResult
import com.scantocanvas.app.domain.ScannedPage
import com.scantocanvas.app.domain.StoredCredentials
import com.scantocanvas.app.domain.SubmissionResult
import com.scantocanvas.app.domain.UploadStage
import android.net.Uri
import java.io.File
import kotlinx.coroutines.flow.StateFlow

interface CredentialRepository {
    fun hasCredentials(): Boolean
    fun current(): StoredCredentials?
    fun summary(): AccountSummary?
    suspend fun verifyAndSave(url: String, token: String, keepExistingTokenIfBlank: Boolean = false)
    fun clear()
}

interface CanvasRepository {
    suspend fun verify(baseUrl: String, token: String): String
    suspend fun loadCourses(): List<Course>
    suspend fun loadAssignments(courseId: Long): List<Assignment>
    suspend fun submit(
        course: Course,
        assignment: Assignment,
        pdf: File,
        displayName: String,
        onStage: (UploadStage) -> Unit,
    ): SubmissionResult
}

interface ScanRepository {
    val pages: StateFlow<List<ScannedPage>>
    fun import(uris: List<Uri>): ImportResult
    fun remove(id: String)
    fun move(id: String, direction: Int)
    fun clear()
}

interface PdfRepository {
    fun create(pages: List<ScannedPage>, displayName: String): File
    fun saveCopy(source: File, displayName: String): String
    fun discard()
}
