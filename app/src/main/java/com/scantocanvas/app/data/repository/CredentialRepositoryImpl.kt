package com.scantocanvas.app.data.repository

import com.scantocanvas.app.data.local.SecureCredentialStore
import com.scantocanvas.app.data.remote.CanvasApiFactory
import com.scantocanvas.app.domain.AccountSummary
import com.scantocanvas.app.domain.CanvasToken
import com.scantocanvas.app.domain.CanvasUrl
import com.scantocanvas.app.domain.StoredCredentials
import com.scantocanvas.app.domain.UserInputException
import com.scantocanvas.app.domain.repository.CanvasRepository
import com.scantocanvas.app.domain.repository.CredentialRepository
import java.net.URI

class CredentialRepositoryImpl(
    private val store: SecureCredentialStore,
    private val canvasRepository: CanvasRepository,
    private val factory: CanvasApiFactory,
) : CredentialRepository {
    override fun hasCredentials(): Boolean = current() != null

    override fun current(): StoredCredentials? = try {
        store.read()
    } catch (_: Exception) {
        null
    }

    override fun summary(): AccountSummary? {
        val stored = current() ?: return null
        val host = runCatching { URI(stored.baseUrl).host }.getOrNull() ?: stored.baseUrl
        val tail = stored.token.takeLast(4)
        return AccountSummary(
            host = host,
            displayName = stored.displayName,
            tokenHint = "Saved, ends with $tail",
        )
    }

    override suspend fun verifyAndSave(url: String, token: String, keepExistingTokenIfBlank: Boolean) {
        val normalized = CanvasUrl.normalize(url)
        val existing = current()
        val normalizedToken = CanvasToken.normalize(token, allowBlank = keepExistingTokenIfBlank)
        val effective = when {
            normalizedToken.isNotEmpty() -> normalizedToken
            existing != null -> existing.token
            else -> throw UserInputException("Enter your Canvas access token.")
        }
        val name = canvasRepository.verify(normalized, effective)
        store.write(normalized, effective, name)
        factory.invalidate()
    }

    override fun clear() {
        store.clear()
        factory.invalidate()
    }
}
