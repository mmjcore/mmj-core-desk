package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DeskDao {
    @Query("SELECT * FROM desk_files ORDER BY updatedAt DESC")
    fun observeAllFiles(): Flow<List<DeskFileEntity>>

    @Query("SELECT * FROM desk_files")
    suspend fun getAllFilesSnapshot(): List<DeskFileEntity>

    @Query("SELECT * FROM desk_files WHERE id = :id LIMIT 1")
    suspend fun getFileById(id: String): DeskFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFile(file: DeskFileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFiles(files: List<DeskFileEntity>)

    @Query("UPDATE desk_files SET isStarred = :starred, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setStarred(id: String, starred: Boolean, updatedAt: Long)

    @Query("UPDATE desk_files SET isTrashed = :trashed, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setTrashed(id: String, trashed: Boolean, updatedAt: Long)

    @Query("UPDATE desk_files SET folderId = :folderId, updatedAt = :updatedAt WHERE id = :id")
    suspend fun moveToFolder(id: String, folderId: String?, updatedAt: Long)

    @Query("UPDATE desk_files SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renameFile(id: String, title: String, updatedAt: Long)

    @Query("DELETE FROM desk_files WHERE id = :id")
    suspend fun deleteFilePermanently(id: String)

    @Query("DELETE FROM desk_files WHERE isTrashed = 1")
    suspend fun emptyTrash()

    @Query("SELECT * FROM desk_folders ORDER BY name ASC")
    fun observeAllFolders(): Flow<List<DeskFolderEntity>>

    @Query("SELECT * FROM desk_folders")
    suspend fun getAllFoldersSnapshot(): List<DeskFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: DeskFolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolders(folders: List<DeskFolderEntity>)

    @Query("UPDATE desk_files SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolderFromFiles(folderId: String)

    @Query("DELETE FROM desk_folders WHERE id = :folderId")
    suspend fun deleteFolderById(folderId: String)
}
