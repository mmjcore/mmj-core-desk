package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DeskFileType(val displayName: String, val extension: String) {
    DOC("Doc", ".mmjdoc"),
    SHEET("Sheet", ".mmjsheet"),
    SLIDE("Slides", ".mmjslide"),
}

@Entity(tableName = "desk_folders")
data class DeskFolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorKey: String = "indigo",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "desk_files")
data class DeskFileEntity(
    @PrimaryKey val id: String,
    val title: String,
    val type: String, // DeskFileType.name
    val contentJson: String,
    val folderId: String? = null,
    val isStarred: Boolean = false,
    val isTrashed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val fileType: DeskFileType
        get() = runCatching { DeskFileType.valueOf(type) }.getOrDefault(DeskFileType.DOC)
}
