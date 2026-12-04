package com.scantocanvas.app.data.remote

import com.google.gson.JsonObject
import com.scantocanvas.app.data.remote.dto.AssignmentDto
import com.scantocanvas.app.data.remote.dto.CourseDto
import com.scantocanvas.app.data.remote.dto.SubmissionDto
import com.scantocanvas.app.data.remote.dto.UserDto
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface CanvasApi {
    @GET("api/v1/users/self")
    suspend fun currentUser(): Response<UserDto>

    @GET("api/v1/courses")
    suspend fun courses(
        @Query("enrollment_state") enrollmentState: String,
        @Query("state[]") state: String,
        @Query("per_page") perPage: Int,
        @Query("page") page: Int,
    ): Response<List<CourseDto>>

    @GET("api/v1/courses/{courseId}/assignments")
    suspend fun assignments(
        @Path("courseId") courseId: Long,
        @Query("per_page") perPage: Int,
        @Query("page") page: Int,
        @Query("order_by") orderBy: String,
    ): Response<List<AssignmentDto>>

    @FormUrlEncoded
    @POST("api/v1/courses/{courseId}/assignments/{assignmentId}/submissions/self/files")
    suspend fun requestUpload(
        @Path("courseId") courseId: Long,
        @Path("assignmentId") assignmentId: Long,
        @Field("name") name: String,
        @Field("size") size: Long,
        @Field("content_type") contentType: String,
        @Field("on_duplicate") onDuplicate: String,
    ): Response<JsonObject>

    @FormUrlEncoded
    @POST("api/v1/courses/{courseId}/assignments/{assignmentId}/submissions")
    suspend fun submitAssignment(
        @Path("courseId") courseId: Long,
        @Path("assignmentId") assignmentId: Long,
        @Field("submission[submission_type]") submissionType: String,
        @Field("submission[file_ids][]") fileId: Long,
    ): Response<SubmissionDto>
}
