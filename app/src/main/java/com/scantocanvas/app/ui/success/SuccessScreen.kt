package com.scantocanvas.app.ui.success

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scantocanvas.app.R
import com.scantocanvas.app.ui.activityViewModel
import com.scantocanvas.app.ui.components.PrimaryButton
import com.scantocanvas.app.ui.formatSubmitted
import com.scantocanvas.app.ui.submit.SubmitViewModel

@Composable
fun SuccessScreen(
    onScanAnother: () -> Unit,
    onHome: () -> Unit,
    viewModel: SubmitViewModel = activityViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val result = state.result
    Scaffold { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(72.dp).padding(bottom = 8.dp),
            )
            Text(stringResource(R.string.success_title), style = MaterialTheme.typography.headlineMedium)
            Text(
                if (result == null) stringResource(R.string.success_unknown) else stringResource(R.string.success_body),
            )
            if (result != null) {
                Text(result.courseName, style = MaterialTheme.typography.titleMedium)
                Text(result.assignmentName)
                Text(result.fileName)
                formatSubmitted(result.submittedAt)?.let { Text(it) }
            }
            PrimaryButton(text = stringResource(R.string.scan_another), onClick = onScanAnother)
            OutlinedButton(onClick = onHome) { Text(stringResource(R.string.back_home)) }
        }
    }
}
