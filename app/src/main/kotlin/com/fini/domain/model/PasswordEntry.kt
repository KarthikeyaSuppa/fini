package com.fini.domain.model

data class PasswordEntry(
    val id: String,
    val title: String,
    val username: String,
    val email: String,
    val password: String,
    val url: String,
    val notes: String,
    /** Comma-separated absolute paths to image files in app-private storage */
    val imagePaths: String,
    val createdAt: Long,
    val updatedAt: Long,
) {
    fun imagePathList(): List<String> =
        imagePaths.split(",").map { it.trim() }.filter { it.isNotBlank() }
}
