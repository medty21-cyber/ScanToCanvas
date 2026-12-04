package com.scantocanvas.app.data.remote

import com.google.gson.JsonElement
import java.math.BigDecimal

object UploadFields {
    fun value(element: JsonElement): String = when {
        element.isJsonNull -> ""
        element.isJsonPrimitive -> {
            val primitive = element.asJsonPrimitive
            when {
                primitive.isNumber -> BigDecimal(primitive.asString).stripTrailingZeros().toPlainString()
                else -> primitive.asString
            }
        }
        else -> element.toString()
    }
}
