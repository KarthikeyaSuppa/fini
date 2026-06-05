package com.fini.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.fini.domain.model.PasswordEntry

@Entity(tableName = "passwords")
data class PasswordEntity(
    @PrimaryKey val id: String,
    val title: String,
    val username: String,
    val email: String,
    val password: String,
    val url: String,
    val notes: String,
    val imagePaths: String,
    val createdAt: Long,
    val updatedAt: Long,
) {
    fun toDomain() = PasswordEntry(
        id = id,
        title = title,
        username = username,
        email = email,
        password = password,
        url = url,
        notes = notes,
        imagePaths = imagePaths,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    companion object {
        fun fromDomain(e: PasswordEntry) = PasswordEntity(
            id = e.id,
            title = e.title,
            username = e.username,
            email = e.email,
            password = e.password,
            url = e.url,
            notes = e.notes,
            imagePaths = e.imagePaths,
            createdAt = e.createdAt,
            updatedAt = e.updatedAt,
        )
    }
}
