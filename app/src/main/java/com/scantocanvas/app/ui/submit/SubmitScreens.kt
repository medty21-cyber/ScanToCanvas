package com.scantocanvas.app.ui.submit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scantocanvas.app.R
import com.scantocanvas.app.domain.UploadStage
import com.scantocanvas.app.ui.activityViewModel
import com.scantocanvas.app.ui.components.ErrorBanner
import com.scantocanvas.app.ui.components.FlowSteps
import com.scantocanvas.app.ui.components.PrimaryButton
import com.scantocanvas.app.ui.components.ScanTopBar
import com.scantocanvas.app.ui.formatBytes
import com.scantocanvas.app.ui.formatDue
import com.scantocanvas.app.ui.formatPoints
import com.scantocanvas.app.ui.preview.DocumentViewModel

private val stepLabels = listOf("Course", "Assignment", "Confirm")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseScreen(
    onBack: () -> Unit,
    onCourseSelected: () -> Unit,
    onSettings: () -> Unit,
    viewModel: SubmitViewModel = activityViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadCourses() }
    ListScaffold(
        title = stringResource(R.string.courses_title),
        step = 0,
        loading = state.loading,
        onBack = onBack,
        onRefresh = { viewModel.loadCourses(force = true) },
        banner = state.banner,
        onRetry = { viewModel.loadCourses(force = true) },
        onSettings = onSettings,
        empty = state.courses.isEmpty() && !state.loading,
        emptyText = stringResource(R.string.no_courses),
    ) {
        items(state.courses, key = { it.id }) { course ->
            ListItem(
                headlineContent = { Text(course.name) },
                supportingContent = {
                    course.courseCode?.let { Text(it) }
                },
                modifier = Modifier.clickable {
                    viewModel.selectCourse(course)
                    onCourseSelected()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignmentScreen(
    onBack: () -> Unit,
    onAssignmentSelected: () -> Unit,
    onSettings: () -> Unit,
    viewModel: SubmitViewModel = activityViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.selectedCourse?.id) { viewModel.loadAssignments() }
    ListScaffold(
        title = stringResource(R.string.assignments_title),
        step = 1,
        loading = state.loading,
        onBack = onBack,
        onRefresh = { viewModel.loadAssignments(force = true) },
        banner = state.banner,
        onRetry = { viewModel.loadAssignments(force = true) },
        onSettings = onSettings,
        empty = state.assignments.isEmpty() && !state.loading,
        emptyText = stringResource(R.string.no_assignments),
    ) {
        items(state.assignments, key = { it.id }) { assignment ->
            val details = listOfNotNull(formatDue(assignment.dueAt), formatPoints(assignment.pointsPossible))
                .joinToString(" · ")
            ListItem(
                headlineContent = { Text(assignment.name) },
                supportingContent = {
                    Column {
                        if (details.isNotBlank()) Text(details)
                        if (assignment.locked) {
                            Text(assignment.lockExplanation ?: stringResource(R.string.locked))
                        }
                    }
                },
                trailingContent = {
                    if (assignment.locked) {
                        Icon(Icons.Filled.Lock, contentDescription = stringResource(R.string.locked))
                    }
                },
                modifier = Modifier.clickable(enabled = !assignment.locked) {
                    viewModel.selectAssignment(assignment)
                    onAssignmentSelected()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmScreen(
    onBack: () -> Unit,
    onSubmitted: () -> Unit,
    onSettings: () -> Unit,
    submitViewModel: SubmitViewModel = activityViewModel(),
    documentViewModel: DocumentViewModel = activityViewModel(),
) {
    val state by submitViewModel.uiState.collectAsStateWithLifecycle()
    val form by documentViewModel.formState.collectAsStateWithLifecycle()
    val pages by documentViewModel.pages.collectAsStateWithLifecycle()
    val pdf = form.pdfFile
    BackHandler(enabled = state.submitting) { }
    Scaffold(topBar = { ScanTopBar(stringResource(R.string.confirm_title), onBack = if (state.submitting) null else onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FlowSteps(current = 2, labels = stepLabels)
            state.banner?.let {
                ErrorBanner(banner = it, onRetry = {
                    if (pdf != null) submitViewModel.submit(pdf, form.pdfName, onSubmitted)
                }, onOpenSettings = onSettings)
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.course_label), style = MaterialTheme.typography.labelLarge)
                    Text(state.selectedCourse?.name ?: "")
                    Text(stringResource(R.string.assignment_label), style = MaterialTheme.typography.labelLarge)
                    Text(state.selectedAssignment?.name ?: "")
                    Text(stringResource(R.string.file_label), style = MaterialTheme.typography.labelLarge)
                    Text(form.pdfName.ifBlank { "Scan" } + ".pdf")
                    Text("${pages.size} pages" + (pdf?.let { " · ${formatBytes(it.length())}" } ?: ""))
                    if (pdf == null) {
                        Text("Create the PDF again before submitting.")
                    }
                }
            }
            if (state.submitting) {
                Text(state.stage.label())
                val percent = (state.stage as? UploadStage.Uploading)?.percent
                if (percent != null) {
                    LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
            PrimaryButton(
                text = stringResource(R.string.submit),
                onClick = { if (pdf != null) submitViewModel.submit(pdf, form.pdfName, onSubmitted) },
                enabled = pdf != null && state.selectedAssignment != null && !state.submitting,
                loading = state.submitting,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListScaffold(
    title: String,
    step: Int,
    loading: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    banner: com.scantocanvas.app.ui.Banner?,
    onRetry: () -> Unit,
    onSettings: () -> Unit,
    empty: Boolean,
    emptyText: String,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Scaffold(
        topBar = {
            ScanTopBar(title, onBack = onBack) {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.cd_refresh))
                }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    FlowSteps(current = step, labels = stepLabels)
                }
            }
            if (banner != null) {
                item {
                    ErrorBanner(
                        banner = banner,
                        onRetry = onRetry,
                        onOpenSettings = onSettings,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }
            if (loading) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) { CircularProgressIndicator() }
                }
            } else if (empty) {
                item {
                    Text(emptyText, modifier = Modifier.padding(20.dp))
                }
            }
            content()
        }
    }
}

private fun UploadStage?.label(): String = when (this) {
    UploadStage.Preparing -> "Preparing the PDF"
    UploadStage.RequestingSlot -> "Asking Canvas for an upload"
    is UploadStage.Uploading -> "Uploading PDF… $percent%"
    UploadStage.Submitting -> "Submitting the assignment"
    null -> "Working"
}
