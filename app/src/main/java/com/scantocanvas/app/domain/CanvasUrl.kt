package com.scantocanvas.app.domain

import java.net.URI

object CanvasUrl {
    fun normalize(input: String): String {
        var raw = input.trim()
        if (raw.isEmpty()) {
            throw UserInputException("Enter your Canvas site URL.")
        }
        if (!raw.contains("://")) {
            raw = "https://$raw"
        }
        if (raw.startsWith("http://")) {
            throw UserInputException("Use an https:// Canvas URL.")
        }
        if (!raw.startsWith("https://")) {
            throw UserInputException("Enter a valid Canvas URL.")
        }
        val uri = try {
            URI(raw)
        } catch (_: Exception) {
            throw UserInputException("That Canvas URL does not look valid.")
        }
        if (!uri.userInfo.isNullOrBlank()) {
            throw UserInputException("Enter the Canvas site URL without a username or password.")
        }
        val host = uri.host ?: throw UserInputException("That Canvas URL does not look valid.")
        if (host != "localhost" && !host.contains('.')) {
            throw UserInputException("That Canvas URL does not look valid.")
        }
        val port = if (uri.port == -1) "" else ":${uri.port}"
        return "https://$host$port/"
    }
}
