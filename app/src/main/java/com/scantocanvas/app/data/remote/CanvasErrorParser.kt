package com.scantocanvas.app.data.remote

import com.google.gson.JsonParser

object CanvasErrorParser {
    fun message(body: String?, code: Int): String {
        val fallback = fallback(code)
        if (body.isNullOrBlank()) return fallback
        return try {
            val element = JsonParser.parseString(body)
            if (!element.isJsonObject) return fallback
            val obj = element.asJsonObject
            val errors = obj.get("errors")?.takeIf { it.isJsonArray }?.asJsonArray
            if (errors != null && errors.size() > 0) {
                val text = errors.mapNotNull { item ->
                    item.takeIf { it.isJsonObject }
                        ?.asJsonObject
                        ?.get("message")
                        ?.takeIf { it.isJsonPrimitive }
                        ?.asString
                }.filter { it.isNotBlank() }.joinToString(" ")
                if (text.isNotBlank()) return text
            }
            val direct = obj.get("message")?.takeIf { it.isJsonPrimitive }?.asString
            if (!direct.isNullOrBlank()) direct else fallback
        } catch (_: Exception) {
            fallback
        }
    }

    fun fallback(code: Int): String = when (code) {
        401 -> "Canvas rejected the access token. Update it in Settings."
        403 -> "Canvas refused this request. You may not be allowed to submit this assignment."
        404 -> "Canvas could not find that course or assignment."
        else -> "Canvas returned an error ($code)."
    }
}
