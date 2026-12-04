package com.scantocanvas.app.ui.preview

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scantocanvas.app.R
import com.scantocanvas.app.data.BitmapDecoder
import com.scantocanvas.app.domain.ScannedPage
import com.scantocanvas.app.ui.Banner
import com.scantocanvas.app.ui.activityViewModel
import com.scantocanvas.app.ui.components.BusyOverlay
import com.scantocanvas.app.ui.components.ErrorBanner
import com.scantocanvas.app.ui.components.PrimaryButton
import com.scantocanvas.app.ui.components.ScanTopBar
import com.scantocanvas.app.ui.openAppSettings
import com.scantocanvas.app.ui.scan.rememberDocumentScanner
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreen(
    onBack: () -> Unit,
    onSubmit: () -> Unit,
    viewModel: DocumentViewModel = activityViewModel(),
) {
    val pages by viewModel.pages.collectAsStateWithLifecycle()
    val form by viewModel.formState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmDiscard by remember { mutableStateOf(false) }
    val launchScan = rememberDocumentScanner(
        onPages = { uris -> viewModel.import(uris) },
        onFailure = { failure ->
            viewModel.report(Banner(failure.message, openAppSettings = failure.openAppSettings))
        },
        onPreparing = viewModel::setPreparing,
    )
    val busy = form.preparingScan || form.importing || form.creating
    val busyMessage = when {
        form.preparingScan -> stringResource(R.string.opening_scanner)
        form.importing -> stringResource(R.string.saving_pages)
        else -> stringResource(R.string.creating_pdf)
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = { ScanTopBar(title = stringResource(R.string.review_title), onBack = onBack) },
        ) { padding ->
            if (pages.isEmpty()) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(stringResource(R.string.empty_pages_title), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.empty_pages_body))
                    PrimaryButton(text = stringResource(R.string.scan_document), onClick = launchScan)
                }
            } else {
                LazyColumn(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text(stringResource(R.string.review_hint))
                        TextButton(onClick = { confirmDiscard = true }) {
                            Text(stringResource(R.string.discard_pages))
                        }
                        form.banner?.let { banner ->
                            ErrorBanner(
                                banner = banner,
                                modifier = Modifier.padding(top = 12.dp),
                                onOpenAppSettings = { context.openAppSettings() },
                            )
                        }
                    }
                    itemsIndexed(pages, key = { _, page -> page.id }) { index, page ->
                        PageCard(
                            page = page,
                            index = index,
                            count = pages.size,
                            onUp = { viewModel.move(page.id, -1) },
                            onDown = { viewModel.move(page.id, 1) },
                            onRemove = { viewModel.remove(page.id) },
                        )
                    }
                    item {
                        OutlinedButton(onClick = launchScan, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.add_pages))
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = form.pdfName,
                            onValueChange = viewModel::onPdfName,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.pdf_name_label)) },
                            supportingText = { Text(stringResource(R.string.pdf_name_help)) },
                            singleLine = true,
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.save_copy), modifier = Modifier.weight(1f))
                            Switch(checked = form.saveLocalCopy, onCheckedChange = viewModel::onSaveLocalCopy)
                        }
                        PrimaryButton(
                            text = stringResource(R.string.create_pdf),
                            onClick = viewModel::createPdf,
                            enabled = form.pdfName.isNotBlank(),
                            loading = form.creating,
                        )
                    }
                    if (form.pdfFile != null) {
                        item {
                            Card(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(stringResource(R.string.pdf_ready), style = MaterialTheme.typography.titleMedium)
                                    form.localCopyMessage?.let { Text(it) }
                                    PrimaryButton(
                                        text = stringResource(R.string.submit_to_canvas),
                                        onClick = onSubmit,
                                    )
                                    OutlinedButton(
                                        onClick = { sharePdf(context, form.pdfFile!!) },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) { Text(stringResource(R.string.share_pdf)) }
                                    if (form.localCopyMessage == null) {
                                        TextButton(onClick = viewModel::saveCopy) {
                                            Text(stringResource(R.string.save_a_copy))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (busy) BusyOverlay(busyMessage)
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.discard_title)) },
            text = { Text(stringResource(R.string.discard_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscard = false
                    viewModel.discard()
                }) { Text(stringResource(R.string.discard_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun PageCard(
    page: ScannedPage,
    index: Int,
    count: Int,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onRemove: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PageImage(page.file, stringResource(R.string.page_description, index + 1))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.page_position, index + 1, count),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onUp, enabled = index > 0) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.move_up))
                }
                IconButton(onClick = onDown, enabled = index < count - 1) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.move_down))
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.remove_page))
                }
            }
        }
    }
}

@Composable
private fun PageImage(file: File, description: String) {
    val bitmap by produceState(initialValue = null as androidx.compose.ui.graphics.ImageBitmap?, file) {
        value = withContext(Dispatchers.IO) {
            try {
                BitmapDecoder.decode(file, 720).asImageBitmap()
            } catch (_: Throwable) {
                null
            }
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = description,
            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
            contentScale = ContentScale.Fit,
        )
    } else {
        Box(Modifier.fillMaxWidth().heightIn(min = 120.dp), contentAlignment = Alignment.Center) {
            Text(description)
        }
    }
}

private fun sharePdf(context: android.content.Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_sheet_title)))
}
