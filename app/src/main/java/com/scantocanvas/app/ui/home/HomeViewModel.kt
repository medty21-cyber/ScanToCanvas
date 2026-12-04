package com.scantocanvas.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.scantocanvas.app.container
import com.scantocanvas.app.domain.AccountSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val credentialRepository = application.container().credentialRepository
    private val summaryState = MutableStateFlow(credentialRepository.summary())
    val summary: StateFlow<AccountSummary?> = summaryState.asStateFlow()

    fun refresh() {
        summaryState.value = credentialRepository.summary()
    }
}
