package com.scantocanvas.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scantocanvas.app.R
import com.scantocanvas.app.domain.ThemeMode
import com.scantocanvas.app.ui.components.CredentialsFields
import com.scantocanvas.app.ui.components.ErrorBanner
import com.scantocanvas.app.ui.components.PrimaryButton
import com.scantocanvas.app.ui.components.ScanTopBar
import com.scantocanvas.app.ui.components.TokenHelp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onCleared: () -> Unit,
    onSaved: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    Scaffold(topBar = { ScanTopBar(stringResource(R.string.settings_title), onBack = onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.account), style = MaterialTheme.typography.titleMedium)
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.displayName?.let { Text(stringResource(R.string.signed_in_as, it)) }
                    state.tokenHint?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            state.banner?.let { ErrorBanner(it) }
            CredentialsFields(
                url = state.url,
                token = state.token,
                onUrl = viewModel::onUrl,
                onToken = viewModel::onToken,
                tokenPlaceholder = stringResource(R.string.token_placeholder_saved),
            )
            PrimaryButton(
                text = stringResource(R.string.save_changes),
                onClick = { viewModel.save(onSaved) },
                enabled = state.url.isNotBlank(),
                loading = state.saving,
            )
            TextButton(onClick = { showHelp = !showHelp }) {
                Text(stringResource(R.string.how_token_works))
            }
            if (showHelp) TokenHelp()
            Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip(ThemeMode.SYSTEM, state.theme, stringResource(R.string.theme_system), viewModel::setTheme)
                ThemeChip(ThemeMode.LIGHT, state.theme, stringResource(R.string.theme_light), viewModel::setTheme)
                ThemeChip(ThemeMode.DARK, state.theme, stringResource(R.string.theme_dark), viewModel::setTheme)
            }
            TextButton(onClick = { confirmClear = true }) {
                Text(stringResource(R.string.remove_account), color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.remove_account_title)) },
            text = { Text(stringResource(R.string.remove_account_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    viewModel.clear()
                    onCleared()
                }) { Text(stringResource(R.string.remove)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun ThemeChip(
    mode: ThemeMode,
    selected: ThemeMode,
    label: String,
    onSelect: (ThemeMode) -> Unit,
) {
    FilterChip(selected = mode == selected, onClick = { onSelect(mode) }, label = { Text(label) })
}
