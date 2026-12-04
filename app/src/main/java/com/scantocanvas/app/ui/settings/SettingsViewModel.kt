package com.scantocanvas.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scantocanvas.app.container
import com.scantocanvas.app.domain.ThemeMode
import com.scantocanvas.app.ui.Banner
import com.scantocanvas.app.ui.toBanner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val url: String = "",
    val token: String = "",
    val displayName: String? = null,
    val tokenHint: String? = null,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val saving: Boolean = false,
    val banner: Banner? = null,
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val container = application.container()
    private val state = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = state.asStateFlow()

    init {
        reload()
        viewModelScope.launch {
            container.preferences.themeMode.collect { mode ->
                state.update { it.copy(theme = mode) }
            }
        }
    }

    fun onUrl(value: String) = state.update { it.copy(url = value, banner = null) }

    fun onToken(value: String) = state.update { it.copy(token = value, banner = null) }

    fun setTheme(mode: ThemeMode) {
        container.preferences.setTheme(mode)
    }

    fun save(onSaved: () -> Unit) {
        val snapshot = state.value
        viewModelScope.launch {
            state.update { it.copy(saving = true, banner = null) }
            try {
                container.credentialRepository.verifyAndSave(
                    url = snapshot.url,
                    token = snapshot.token,
                    keepExistingTokenIfBlank = true,
                )
                reload()
                state.update { it.copy(saving = false, token = "") }
                onSaved()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                state.update { it.copy(saving = false, banner = error.toBanner()) }
            }
        }
    }

    fun clear() {
        container.credentialRepository.clear()
    }

    private fun reload() {
        val summary = container.credentialRepository.summary()
        val stored = container.credentialRepository.current()
        state.update {
            it.copy(
                url = stored?.baseUrl.orEmpty(),
                displayName = summary?.displayName,
                tokenHint = summary?.tokenHint,
            )
        }
    }
}
