package com.scantocanvas.app.di

import android.content.Context
import com.scantocanvas.app.data.local.SecureCredentialStore
import com.scantocanvas.app.data.local.UserPreferences
import com.scantocanvas.app.data.remote.CanvasApiFactory
import com.scantocanvas.app.data.repository.CanvasRepositoryImpl
import com.scantocanvas.app.data.repository.CredentialRepositoryImpl
import com.scantocanvas.app.data.repository.PdfRepositoryImpl
import com.scantocanvas.app.data.repository.ScanRepositoryImpl
import com.scantocanvas.app.domain.repository.CanvasRepository
import com.scantocanvas.app.domain.repository.CredentialRepository
import com.scantocanvas.app.domain.repository.PdfRepository
import com.scantocanvas.app.domain.repository.ScanRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val store = SecureCredentialStore(appContext)
    private val factory = CanvasApiFactory()

    val preferences = UserPreferences(appContext)
    val scanRepository: ScanRepository = ScanRepositoryImpl(appContext)
    val pdfRepository: PdfRepository = PdfRepositoryImpl(appContext)
    val canvasRepository: CanvasRepository = CanvasRepositoryImpl(store, factory)
    val credentialRepository: CredentialRepository = CredentialRepositoryImpl(store, canvasRepository, factory)
}
