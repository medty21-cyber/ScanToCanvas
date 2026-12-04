package com.scantocanvas.app.ui.onboarding

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scantocanvas.app.container
import com.scantocanvas.app.ui.Banner
import com.scantocanvas.app.ui.toBanner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val url: String = "",
    val token: String = "",
    val saving: Boolean = false,
    val banner: Banner? = null,
)

class OnboardingViewModel(application: Application) : AndroidViewModel(application) {
    private val credentialRepository = application.container().credentialRepository
    private val state = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = state.asStateFlow()

    fun onUrl(value: String) = state.update { it.copy(url = value, banner = null) }

    fun onToken(value: String) = state.update { it.copy(token = value, banner = null) }

    fun save(onSaved: () -> Unit) {
        val snapshot = state.value
        viewModelScope.launch {
            state.update { it.copy(saving = true, banner = null) }
            try {
                credentialRepository.verifyAndSave(snapshot.url, snapshot.token)
                state.update { it.copy(saving = false, token = "") }
                onSaved()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                state.update { it.copy(saving = false, banner = error.toBanner()) }
            }
        }
    }
}
