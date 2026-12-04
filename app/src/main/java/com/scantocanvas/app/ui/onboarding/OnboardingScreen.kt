package com.scantocanvas.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scantocanvas.app.ui.components.CredentialsFields
import com.scantocanvas.app.ui.components.ErrorBanner
import com.scantocanvas.app.ui.components.PrimaryButton
import com.scantocanvas.app.ui.components.TokenHelp
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()

    Scaffold { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("ScanToCanvas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                userScrollEnabled = !state.saving,
            ) { page ->
                when (page) {
                    0 -> WelcomePage()
                    1 -> TokenHelp(Modifier.verticalScroll(rememberScrollState()))
                    else -> CredentialPage(state, viewModel)
                }
            }
            state.banner?.let { ErrorBanner(it) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (pagerState.currentPage > 0) {
                    TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } }) {
                        Text("Back")
                    }
                } else {
                    TextButton(onClick = {}, enabled = false) { Text("") }
                }
                if (pagerState.currentPage < 2) {
                    PrimaryButton(
                        text = "Next",
                        onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    PrimaryButton(
                        text = "Save and continue",
                        onClick = { viewModel.save(onFinished) },
                        modifier = Modifier.weight(1f),
                        enabled = state.url.isNotBlank() && state.token.isNotBlank(),
                        loading = state.saving,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomePage() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Scan a paper. Submit it to Canvas.", style = MaterialTheme.typography.headlineMedium)
        Text("Photograph one or more pages, turn them into a single PDF, and upload that PDF to a Canvas assignment.")
        Text("Your Canvas token is saved on this phone, so you only enter it once.")
        Text(
            "The token is sent only to the Canvas site you enter. It is not written into the PDF.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CredentialPage(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    Column(
        Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Connect Canvas", style = MaterialTheme.typography.headlineSmall)
        Text("The app checks the token with Canvas, then stores the URL and token in encrypted storage on this phone.")
        CredentialsFields(
            url = state.url,
            token = state.token,
            onUrl = viewModel::onUrl,
            onToken = viewModel::onToken,
            tokenPlaceholder = "Paste the token",
        )
    }
}
