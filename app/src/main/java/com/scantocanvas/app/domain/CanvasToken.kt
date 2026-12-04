package com.scantocanvas.app.domain

object CanvasToken {
    fun normalize(raw: String, allowBlank: Boolean = false): String {
        var token = raw.trim()
        if (token.startsWith("Bearer ", ignoreCase = true)) {
            token = token.substring(7).trim()
        }
        if (token.isEmpty()) {
            if (allowBlank) return ""
            throw UserInputException("Enter your Canvas access token.")
        }
        if (token.any { it.isWhitespace() }) {
            throw UserInputException("The token cannot contain spaces. Paste the token by itself.")
        }
        if (token.length < 10) {
            throw UserInputException("That token looks too short. Generate one in Canvas and paste the whole value.")
        }
        return token
    }
}
