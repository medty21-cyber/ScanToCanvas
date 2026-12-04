package com.scantocanvas.app.ui.submit

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scantocanvas.app.container
import com.scantocanvas.app.domain.Assignment
import com.scantocanvas.app.domain.Course
import com.scantocanvas.app.domain.SubmissionResult
import com.scantocanvas.app.domain.UploadStage
import com.scantocanvas.app.ui.Banner
import com.scantocanvas.app.ui.toBanner
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SubmitUiState(
    val courses: List<Course> = emptyList(),
    val assignments: List<Assignment> = emptyList(),
    val selectedCourse: Course? = null,
    val selectedAssignment: Assignment? = null,
    val loading: Boolean = false,
    val submitting: Boolean = false,
    val stage: UploadStage? = null,
    val banner: Banner? = null,
    val result: SubmissionResult? = null,
)

class SubmitViewModel(application: Application) : AndroidViewModel(application) {
    private val canvasRepository = application.container().canvasRepository
    private val state = MutableStateFlow(SubmitUiState())
    val uiState: StateFlow<SubmitUiState> = state.asStateFlow()
    private var job: Job? = null

    fun loadCourses(force: Boolean = false) {
        val current = state.value
        if (!force && current.courses.isNotEmpty() && current.banner == null) return
        job?.cancel()
        job = viewModelScope.launch {
            state.update { it.copy(loading = true, banner = null) }
            try {
                val courses = canvasRepository.loadCourses()
                state.update { it.copy(loading = false, courses = courses) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                state.update { it.copy(loading = false, banner = error.toBanner()) }
            }
        }
    }

    fun selectCourse(course: Course) {
        state.update {
            val same = it.selectedCourse?.id == course.id
            it.copy(
                selectedCourse = course,
                assignments = if (same) it.assignments else emptyList(),
                selectedAssignment = if (same) it.selectedAssignment else null,
                banner = null,
            )
        }
    }

    fun loadAssignments(force: Boolean = false) {
        val course = state.value.selectedCourse ?: return
        val current = state.value
        if (!force && current.assignments.isNotEmpty() && current.banner == null) return
        job?.cancel()
        job = viewModelScope.launch {
            state.update { it.copy(loading = true, banner = null) }
            try {
                val assignments = canvasRepository.loadAssignments(course.id)
                state.update { it.copy(loading = false, assignments = assignments) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                state.update { it.copy(loading = false, banner = error.toBanner()) }
            }
        }
    }

    fun selectAssignment(assignment: Assignment) {
        if (assignment.locked) return
        state.update { it.copy(selectedAssignment = assignment, banner = null) }
    }

    fun submit(pdf: File, displayName: String, onSuccess: () -> Unit) {
        val course = state.value.selectedCourse ?: return
        val assignment = state.value.selectedAssignment ?: return
        if (state.value.submitting) return
        job?.cancel()
        job = viewModelScope.launch {
            state.update { it.copy(submitting = true, banner = null, stage = UploadStage.Preparing) }
            try {
                val result = canvasRepository.submit(course, assignment, pdf, displayName) { stage ->
                    state.update { it.copy(stage = stage) }
                }
                state.update { it.copy(submitting = false, stage = null, result = result) }
                onSuccess()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                state.update { it.copy(submitting = false, stage = null, banner = error.toBanner()) }
            }
        }
    }

    fun clearBanner() {
        state.update { it.copy(banner = null) }
    }
}
