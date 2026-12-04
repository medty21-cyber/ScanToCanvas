package com.scantocanvas.app.domain

import java.io.File

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

object ScanLimits {
    const val MAX_PAGES = 25
}

data class StoredCredentials(
    val baseUrl: String,
    val token: String,
    val displayName: String?,
)

data class AccountSummary(
    val host: String,
    val displayName: String?,
    val tokenHint: String,
)

data class Course(
    val id: Long,
    val name: String,
    val courseCode: String?,
)

data class Assignment(
    val id: Long,
    val name: String,
    val dueAt: String?,
    val pointsPossible: Double?,
    val locked: Boolean,
    val lockExplanation: String?,
)

data class ScannedPage(
    val id: String,
    val file: File,
)

data class ImportResult(
    val added: Int,
    val truncated: Boolean,
)

data class SubmissionResult(
    val submissionId: Long?,
    val submittedAt: String?,
    val courseName: String,
    val assignmentName: String,
    val fileName: String,
)

sealed interface UploadStage {
    data object Preparing : UploadStage
    data object RequestingSlot : UploadStage
    data class Uploading(val percent: Int) : UploadStage
    data object Submitting : UploadStage
}
