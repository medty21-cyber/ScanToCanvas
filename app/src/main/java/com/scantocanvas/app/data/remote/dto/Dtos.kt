package com.scantocanvas.app.data.remote.dto

import com.google.gson.annotations.SerializedName

data class UserDto(
    val id: Long?,
    val name: String?,
    @SerializedName("short_name") val shortName: String?,
)

data class CourseDto(
    val id: Long?,
    val name: String?,
    @SerializedName("course_code") val courseCode: String?,
)

data class AssignmentDto(
    val id: Long?,
    val name: String?,
    @SerializedName("due_at") val dueAt: String?,
    @SerializedName("points_possible") val pointsPossible: Double?,
    @SerializedName("submission_types") val submissionTypes: List<String>?,
    val published: Boolean?,
    @SerializedName("locked_for_user") val lockedForUser: Boolean?,
    @SerializedName("lock_explanation") val lockExplanation: String?,
)

data class SubmissionDto(
    val id: Long?,
    @SerializedName("submitted_at") val submittedAt: String?,
    @SerializedName("workflow_state") val workflowState: String?,
)
