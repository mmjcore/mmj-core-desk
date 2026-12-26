package com.example.data

import com.example.engine.RichDocument
import com.example.engine.SlideDeck
import com.example.engine.SpreadsheetData
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class DeskRepository(
    private val dao: DeskDao,
    private val preferences: DeskPreferences,
) {
    val allFiles: Flow<List<DeskFileEntity>> = dao.observeAllFiles()
    val allFolders: Flow<List<DeskFolderEntity>> = dao.observeAllFolders()

    suspend fun seedIfNeeded() {
        if (preferences.isSampleSeeded()) return
        dao.upsertFolders(SampleData.starterFolders())
        dao.upsertFiles(SampleData.starterFiles())
        preferences.markSampleSeeded()
    }

    suspend fun getFileById(id: String): DeskFileEntity? = dao.getFileById(id)

    suspend fun createNewFile(
        type: DeskFileType,
        title: String,
        folderId: String? = null,
    ): DeskFileEntity {
        val now = System.currentTimeMillis()
        val contentJson = when (type) {
            DeskFileType.DOC -> RichDocument().toJson()
            DeskFileType.SHEET -> SpreadsheetData().toJson()
            DeskFileType.SLIDE -> SlideDeck().toJson()
        }
        val entity = DeskFileEntity(
            id = UUID.randomUUID().toString(),
            title = title.ifBlank { "Untitled ${type.displayName}" },
            type = type.name,
            contentJson = contentJson,
            folderId = folderId,
            createdAt = now,
            updatedAt = now,
        )
        dao.upsertFile(entity)
        return entity
    }

    suspend fun saveFileContent(id: String, title: String, contentJson: String) {
        val existing = dao.getFileById(id) ?: return
        dao.upsertFile(
            existing.copy(
                title = title.ifBlank { existing.title },
                contentJson = contentJson,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun renameFile(id: String, title: String) {
        dao.renameFile(id, title.trim().ifBlank { "Untitled" }, System.currentTimeMillis())
    }

    suspend fun setStarred(id: String, starred: Boolean) {
        dao.setStarred(id, starred, System.currentTimeMillis())
    }

    suspend fun moveToTrash(id: String) {
        dao.setTrashed(id, true, System.currentTimeMillis())
    }

    suspend fun restoreFromTrash(id: String) {
        dao.setTrashed(id, false, System.currentTimeMillis())
    }

    suspend fun deletePermanently(id: String) {
        dao.deleteFilePermanently(id)
    }

    suspend fun emptyTrash() {
        dao.emptyTrash()
    }

    suspend fun moveToFolder(id: String, folderId: String?) {
        dao.moveToFolder(id, folderId, System.currentTimeMillis())
    }

    suspend fun createFolder(name: String, colorKey: String): DeskFolderEntity {
        val folder = DeskFolderEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "New Folder" },
            colorKey = colorKey,
        )
        dao.upsertFolder(folder)
        return folder
    }

    suspend fun deleteFolder(folderId: String) {
        dao.clearFolderFromFiles(folderId)
        dao.deleteFolderById(folderId)
    }

    suspend fun exportWorkspaceJson(): String {
        val folders = dao.getAllFoldersSnapshot()
        val files = dao.getAllFilesSnapshot()
        val foldersArr = JSONArray()
        folders.forEach { f ->
            foldersArr.put(
                JSONObject()
                    .put("id", f.id)
                    .put("name", f.name)
                    .put("colorKey", f.colorKey)
                    .put("createdAt", f.createdAt)
            )
        }
        val filesArr = JSONArray()
        files.forEach { f ->
            filesArr.put(
                JSONObject()
                    .put("id", f.id)
                    .put("title", f.title)
                    .put("type", f.type)
                    .put("contentJson", f.contentJson)
                    .put("folderId", f.folderId)
                    .put("isStarred", f.isStarred)
                    .put("isTrashed", f.isTrashed)
                    .put("createdAt", f.createdAt)
                    .put("updatedAt", f.updatedAt)
            )
        }
        return JSONObject()
            .put("app", "MMJ Core Desk 27")
            .put("backupVersion", 1)
            .put("exportedAt", System.currentTimeMillis())
            .put("folders", foldersArr)
            .put("files", filesArr)
            .toString(2)
    }

    suspend fun restoreWorkspaceJson(rawJson: String): Result<Pair<Int, Int>> = runCatching {
        val root = JSONObject(rawJson)
        val foldersArr = root.optJSONArray("folders") ?: JSONArray()
        val filesArr = root.optJSONArray("files") ?: JSONArray()
        val folders = mutableListOf<DeskFolderEntity>()
        for (i in 0 until foldersArr.length()) {
            val f = foldersArr.getJSONObject(i)
            folders.add(
                DeskFolderEntity(
                    id = f.getString("id"),
                    name = f.optString("name", "Folder"),
                    colorKey = f.optString("colorKey", "indigo"),
                    createdAt = f.optLong("createdAt", System.currentTimeMillis()),
                )
            )
        }
        val files = mutableListOf<DeskFileEntity>()
        for (i in 0 until filesArr.length()) {
            val f = filesArr.getJSONObject(i)
            files.add(
                DeskFileEntity(
                    id = f.getString("id"),
                    title = f.optString("title", "Untitled"),
                    type = f.optString("type", DeskFileType.DOC.name),
                    contentJson = f.optString("contentJson", "{}"),
                    folderId = if (f.has("folderId") && !f.isNull("folderId")) f.optString("folderId") else null,
                    isStarred = f.optBoolean("isStarred", false),
                    isTrashed = f.optBoolean("isTrashed", false),
                    createdAt = f.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = f.optLong("updatedAt", System.currentTimeMillis()),
                )
            )
        }
        if (folders.isNotEmpty()) dao.upsertFolders(folders)
        if (files.isNotEmpty()) dao.upsertFiles(files)
        folders.size to files.size
    }
}
