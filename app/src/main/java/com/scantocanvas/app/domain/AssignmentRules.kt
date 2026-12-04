package com.scantocanvas.app.domain

object AssignmentRules {
    fun acceptsFileUpload(submissionTypes: List<String>?, published: Boolean?): Boolean {
        if (published == false) return false
        return submissionTypes.orEmpty().any { it.equals("online_upload", ignoreCase = true) }
    }
}
