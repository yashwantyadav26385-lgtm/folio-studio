package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val format: String,
    val fileName: String,
    val pageCount: Int = 1,
    val fileSizeBytes: Long = 0L,
    val previewText: String = "",
    val isStarred: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val docFormat: DocumentFormat
        get() = DocumentFormat.fromNameOrDefault(format)
}
