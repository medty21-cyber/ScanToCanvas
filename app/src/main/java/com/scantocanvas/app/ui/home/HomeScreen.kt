package com.scantocanvas.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scantocanvas.app.R
import com.scantocanvas.app.ui.Banner
import com.scantocanvas.app.ui.activityViewModel
import com.scantocanvas.app.ui.components.BusyOverlay
import com.scantocanvas.app.ui.components.ErrorBanner
import com.scantocanvas.app.ui.components.PrimaryButton
import com.scantocanvas.app.ui.openAppSettings
import com.scantocanvas.app.ui.preview.DocumentViewModel
import com.scantocanvas.app.ui.scan.rememberDocumentScanner
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onReview: () -> Unit,
    onSettings: () -> Unit,
    homeViewModel: HomeViewModel = viewModel(),
    documentViewModel: DocumentViewModel = activityViewModel(),
) {
    val summary by homeViewModel.summary.collectAsStateWithLifecycle()
    val pages by documentViewModel.pages.collectAsStateWithLifecycle()
    val form by documentViewModel.formState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmDiscard by remember { mutableStateOf(false) }
    val launchScan = rememberDocumentScanner(
        onPages = { uris -> documentViewModel.import(uris) { onReview() } },
        onFailure = { failure ->
            documentViewModel.report(Banner(failure.message, openAppSettings = failure.openAppSettings))
        },
        onPreparing = documentViewModel::setPreparing,
    )
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) homeViewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BoxScaffold(
        busy = form.preparingScan || form.importing,
        busyMessage = if (form.preparingScan) {
            stringResource(R.string.opening_scanner)
        } else {
            stringResource(R.string.saving_pages)
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.cd_settings))
                    }
                },
            )
            Text(
                text = summary?.displayName?.let { stringResource(R.string.home_greeting, it) }
                    ?: stringResource(R.string.home_ready),
                style = MaterialTheme.typography.headlineSmall,
            )
            summary?.host?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            form.banner?.let { banner ->
                ErrorBanner(
                    banner = banner,
                    onOpenAppSettings = { context.openAppSettings() },
                )
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.scan_title), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.scan_body))
                    PrimaryButton(text = stringResource(R.string.scan_document), onClick = launchScan)
                }
            }
            if (pages.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(pluralStringResource(R.plurals.pages_ready, pages.size, pages.size))
                        PrimaryButton(text = stringResource(R.string.review_pages), onClick = onReview)
                        TextButton(onClick = { confirmDiscard = true }) {
                            Text(stringResource(R.string.discard_pages))
                        }
                    }
                }
            }
            Text(stringResource(R.string.how_it_works), style = MaterialTheme.typography.titleMedium)
            Text("1. ${stringResource(R.string.how_scan)}")
            Text("2. ${stringResource(R.string.how_pdf)}")
            Text("3. ${stringResource(R.string.how_submit)}")
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.discard_title)) },
            text = { Text(stringResource(R.string.discard_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscard = false
                    documentViewModel.discard()
                }) { Text(stringResource(R.string.discard_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun BoxScaffold(
    busy: Boolean,
    busyMessage: String,
    content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit,
) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        Scaffold(content = content)
        if (busy) BusyOverlay(busyMessage)
    }
}
