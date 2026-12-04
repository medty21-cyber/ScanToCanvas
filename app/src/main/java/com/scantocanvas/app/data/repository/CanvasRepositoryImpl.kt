package com.scantocanvas.app.data.repository

import android.net.Uri
import com.google.gson.JsonParser
import com.scantocanvas.app.data.local.SecureCredentialStore
import com.scantocanvas.app.data.remote.CanvasApiFactory
import com.scantocanvas.app.data.remote.CanvasErrorParser
import com.scantocanvas.app.data.remote.ProgressRequestBody
import com.scantocanvas.app.data.remote.UploadFields
import com.scantocanvas.app.domain.Assignment
import com.scantocanvas.app.domain.AssignmentRules
import com.scantocanvas.app.domain.AuthException
import com.scantocanvas.app.domain.Course
import com.scantocanvas.app.domain.FileNames
import com.scantocanvas.app.domain.NetworkException
import com.scantocanvas.app.domain.OperationException
import com.scantocanvas.app.domain.StoredCredentials
import com.scantocanvas.app.domain.SubmissionResult
import com.scantocanvas.app.domain.UploadStage
import com.scantocanvas.app.domain.UserFacingException
import com.scantocanvas.app.domain.repository.CanvasRepository
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.Response
import retrofit2.Response as RetrofitResponse

class CanvasRepositoryImpl(
    private val store: SecureCredentialStore,
    private val factory: CanvasApiFactory,
) : CanvasRepository {

    override suspend fun verify(baseUrl: String, token: String): String = io {
        val response = factory.api(baseUrl, token).currentUser()
        if (response.code() == 401) {
            throw AuthException("Canvas rejected that token. Check the token and the site URL.")
        }
        if (!response.isSuccessful) {
            throw OperationException(CanvasErrorParser.message(response.errorBody()?.string(), response.code()))
        }
        val user = response.body() ?: throw OperationException("Canvas did not return your profile.")
        user.name?.takeIf { it.isNotBlank() }
            ?: user.shortName?.takeIf { it.isNotBlank() }
            ?: "Canvas user"
    }

    override suspend fun loadCourses(): List<Course> = io {
        val stored = credentials()
        val api = factory.api(stored.baseUrl, stored.token)
        val courses = pages { page ->
            api.courses(
                enrollmentState = "active",
                state = "available",
                perPage = PAGE_SIZE,
                page = page,
            )
        }
        courses.mapNotNull { dto ->
            val id = dto.id ?: return@mapNotNull null
            val name = dto.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Course(id = id, name = name, courseCode = dto.courseCode?.takeIf { it.isNotBlank() })
        }.sortedBy { it.name.lowercase() }
    }

    override suspend fun loadAssignments(courseId: Long): List<Assignment> = io {
        val stored = credentials()
        val api = factory.api(stored.baseUrl, stored.token)
        val assignments = pages { page ->
            api.assignments(
                courseId = courseId,
                perPage = PAGE_SIZE,
                page = page,
                orderBy = "due_at",
            )
        }
        assignments.mapNotNull { dto ->
            if (!AssignmentRules.acceptsFileUpload(dto.submissionTypes, dto.published)) return@mapNotNull null
            val id = dto.id ?: return@mapNotNull null
            val name = dto.name?.takeIf { it.isNotBlank() } ?: "Assignment"
            Assignment(
                id = id,
                name = name,
                dueAt = dto.dueAt,
                pointsPossible = dto.pointsPossible,
                locked = dto.lockedForUser == true,
                lockExplanation = stripHtml(dto.lockExplanation),
            )
        }.sortedWith(
            compareBy<Assignment> { it.locked }
                .thenBy { it.dueAt == null }
                .thenBy { it.dueAt ?: "" },
        )
    }

    override suspend fun submit(
        course: Course,
        assignment: Assignment,
        pdf: File,
        displayName: String,
        onStage: (UploadStage) -> Unit,
    ): SubmissionResult = io {
        val stored = credentials()
        if (!pdf.exists() || pdf.length() == 0L) {
            throw OperationException("The PDF is missing. Create it again, then submit.")
        }
        onStage(UploadStage.Preparing)
        val fileName = FileNames.pdfFileName(displayName)
        onStage(UploadStage.RequestingSlot)
        val api = factory.api(stored.baseUrl, stored.token)
        val preflight = api.requestUpload(
            courseId = course.id,
            assignmentId = assignment.id,
            name = fileName,
            size = pdf.length(),
            contentType = "application/pdf",
            onDuplicate = "rename",
        )
        if (preflight.code() == 401) {
            throw AuthException("Canvas rejected the access token. Update it in Settings.")
        }
        if (!preflight.isSuccessful) {
            throw OperationException(CanvasErrorParser.message(preflight.errorBody()?.string(), preflight.code()))
        }
        val payload = preflight.body() ?: throw OperationException("Canvas did not accept the upload request.")
        val uploadUrl = payload.get("upload_url")?.takeIf { it.isJsonPrimitive }?.asString
            ?: throw OperationException("Canvas did not return an upload URL.")
        val params = payload.get("upload_params")?.takeIf { it.isJsonObject }?.asJsonObject
            ?: throw OperationException("Canvas did not return upload parameters.")

        val fileId = uploadFile(uploadUrl, params, pdf, fileName, stored, onStage)
        onStage(UploadStage.Submitting)
        val submission = api.submitAssignment(
            courseId = course.id,
            assignmentId = assignment.id,
            submissionType = "online_upload",
            fileId = fileId,
        )
        if (submission.code() == 401) {
            throw AuthException("Canvas rejected the access token. Update it in Settings.")
        }
        if (!submission.isSuccessful) {
            throw OperationException(
                CanvasErrorParser.message(submission.errorBody()?.string(), submission.code()) +
                    " If Canvas already shows the file, you may not need to retry.",
            )
        }
        val body = submission.body()
        SubmissionResult(
            submissionId = body?.id,
            submittedAt = body?.submittedAt,
            courseName = course.name,
            assignmentName = assignment.name,
            fileName = fileName,
        )
    }

    private fun credentials(): StoredCredentials {
        return store.read() ?: throw AuthException("Add your Canvas account in Settings.")
    }

    private suspend fun <T> pages(load: suspend (Int) -> RetrofitResponse<List<T>>): List<T> {
        val all = mutableListOf<T>()
        var page = 1
        while (page <= MAX_PAGES) {
            val response = load(page)
            if (response.code() == 401) {
                throw AuthException("Canvas rejected the access token. Update it in Settings.")
            }
            if (!response.isSuccessful) {
                throw OperationException(CanvasErrorParser.message(response.errorBody()?.string(), response.code()))
            }
            val batch = response.body().orEmpty()
            all += batch
            if (batch.size < PAGE_SIZE) break
            page++
        }
        return all
    }

    /**
     * Canvas file upload is three steps: ask for an upload slot, POST the bytes to the
     * returned URL with every upload_params field unchanged and the file last, then follow
     * the redirect back to Canvas to get a file id. The file POST must not include the token.
     */
    private fun uploadFile(
        uploadUrl: String,
        params: com.google.gson.JsonObject,
        pdf: File,
        fileName: String,
        stored: StoredCredentials,
        onStage: (UploadStage) -> Unit,
    ): Long {
        val multipart = MultipartBody.Builder().setType(MultipartBody.FORM)
        for ((key, value) in params.entrySet()) {
            multipart.addFormDataPart(key, UploadFields.value(value))
        }
        var lastPercent = -1
        multipart.addFormDataPart(
            "file",
            fileName,
            ProgressRequestBody(pdf, "application/pdf".toMediaType()) { sent, total ->
                val percent = if (total <= 0L) 0 else ((sent * 100) / total).toInt().coerceIn(0, 100)
                if (percent == 100 || percent - lastPercent >= 2) {
                    lastPercent = percent
                    onStage(UploadStage.Uploading(percent))
                }
            },
        )
        val request = Request.Builder().url(uploadUrl).post(multipart.build()).build()
        factory.plainClient().newCall(request).execute().use { response ->
            return followForFileId(response, stored)
        }
    }

    private fun followForFileId(first: Response, stored: StoredCredentials): Long {
        var current = first
        var hops = 0
        try {
            while (hops < 6) {
                val code = current.code
                if (code in 300..399) {
                    current = nextHop(current, stored)
                    hops++
                    continue
                }
                val text = current.body?.string().orEmpty()
                if (code !in 200..299) {
                    throw OperationException(CanvasErrorParser.message(text, code))
                }
                parseFileId(text)?.let { return it }
                val location = current.header("Location")
                if (!location.isNullOrBlank() && hops < 5) {
                    current = nextHop(current, stored)
                    hops++
                    continue
                }
                idFromUrl(current.request.url.toString())?.let { return it }
                throw OperationException("Canvas did not return a file id for the upload.")
            }
            throw OperationException("Canvas upload did not finish.")
        } finally {
            current.close()
        }
    }

    private fun nextHop(current: Response, stored: StoredCredentials): Response {
        val location = current.header("Location")
            ?: throw OperationException("Canvas did not return the uploaded file.")
        val nextUrl = current.request.url.resolve(location).toString()
        current.close()
        return factory.plainClient().newCall(canvasGet(nextUrl, stored)).execute()
    }

    private fun canvasGet(url: String, stored: StoredCredentials): Request {
        val builder = Request.Builder().url(url).get().header("Accept", "application/json")
        val canvasHost = runCatching { URI(stored.baseUrl).host }.getOrNull()
        val host = runCatching { URI(url).host }.getOrNull()
        if (host != null && canvasHost != null && host.equals(canvasHost, ignoreCase = true)) {
            builder.header("Authorization", "Bearer ${stored.token}")
        }
        return builder.build()
    }

    private fun parseFileId(body: String): Long? {
        if (body.isBlank() || !body.trimStart().startsWith("{") && !body.trimStart().startsWith("[")) {
            return null
        }
        return try {
            findId(JsonParser.parseString(body))
        } catch (_: Exception) {
            null
        }
    }

    private fun findId(element: com.google.gson.JsonElement): Long? {
        if (!element.isJsonObject) return null
        val obj = element.asJsonObject
        val id = obj.get("id")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asLong
        if (id != null && (obj.has("filename") || obj.has("size") || obj.has("content-type") || obj.has("upload_status"))) {
            return id
        }
        if (id != null && obj.size() <= 6) return id
        for ((_, value) in obj.entrySet()) {
            if (value.isJsonObject) {
                findId(value)?.let { return it }
            }
        }
        return id
    }

    private fun idFromUrl(url: String): Long? {
        return Regex("""/files/(\d+)""").find(url)?.groupValues?.getOrNull(1)?.toLongOrNull()
    }

    private fun stripHtml(value: String?): String? {
        return value?.replace(Regex("<[^>]*>"), " ")
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.ifBlank { null }
    }

    private suspend fun <T> io(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (error: UserFacingException) {
            throw error
        } catch (_: UnknownHostException) {
            throw NetworkException("No internet connection. Check your network and try again.")
        } catch (_: SocketTimeoutException) {
            throw NetworkException("The connection to Canvas timed out. Try again.")
        } catch (_: SSLException) {
            throw NetworkException("Could not open a secure connection to Canvas. Check the URL.")
        } catch (_: IOException) {
            throw NetworkException("Could not reach Canvas. Check the URL and your connection.")
        }
    }

    private companion object {
        const val PAGE_SIZE = 50
        const val MAX_PAGES = 10
    }
}
