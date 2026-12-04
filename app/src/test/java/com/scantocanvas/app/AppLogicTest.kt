package com.scantocanvas.app

import com.google.gson.JsonParser
import com.scantocanvas.app.data.remote.CanvasErrorParser
import com.scantocanvas.app.data.remote.UploadFields
import com.scantocanvas.app.domain.AssignmentRules
import com.scantocanvas.app.domain.CanvasToken
import com.scantocanvas.app.domain.CanvasUrl
import com.scantocanvas.app.domain.FileNames
import com.scantocanvas.app.domain.UserInputException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLogicTest {
    @Test
    fun addsHttpsAndDropsThePath() {
        assertEquals(
            "https://school.instructure.com/",
            CanvasUrl.normalize("school.instructure.com/courses/12"),
        )
    }

    @Test
    fun keepsACustomPort() {
        assertEquals("https://canvas.example.edu:8443/", CanvasUrl.normalize("https://canvas.example.edu:8443/login"))
    }

    @Test
    fun rejectsHttp() {
        assertThrows(UserInputException::class.java) {
            CanvasUrl.normalize("http://school.instructure.com")
        }
    }

    @Test
    fun stripsABearerPrefix() {
        assertEquals("1234567890abcdef", CanvasToken.normalize("Bearer 1234567890abcdef"))
    }

    @Test
    fun rejectsAShortToken() {
        assertThrows(UserInputException::class.java) { CanvasToken.normalize("short") }
    }

    @Test
    fun cleansAPdfName() {
        assertEquals("Essay 1.pdf", FileNames.pdfFileName("  Essay 1.pdf  "))
        assertEquals("Lab report.pdf", FileNames.pdfFileName("Lab/report"))
    }

    @Test
    fun acceptsOnlyPublishedFileUploads() {
        assertTrue(AssignmentRules.acceptsFileUpload(listOf("online_upload"), true))
        assertFalse(AssignmentRules.acceptsFileUpload(listOf("online_text_entry"), true))
        assertFalse(AssignmentRules.acceptsFileUpload(listOf("online_upload"), false))
    }

    @Test
    fun keepsUploadNumbersExact() {
        val element = JsonParser.parseString("10")
        assertEquals("10", UploadFields.value(element))
    }

    @Test
    fun readsCanvasErrorMessages() {
        val body = """{"errors":[{"message":"No valid file ids given"}]}"""
        assertEquals("No valid file ids given", CanvasErrorParser.message(body, 400))
        assertTrue(CanvasErrorParser.message(null, 401).contains("token"))
    }
}
