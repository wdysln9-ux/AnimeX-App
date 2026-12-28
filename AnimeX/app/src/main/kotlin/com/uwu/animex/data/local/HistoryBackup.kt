package com.uwu.animex.data.local

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.uwu.animex.core.AppScope
import com.uwu.animex.data.local.db.AnimeDao
import com.uwu.animex.data.local.db.HistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Keeps a JSON copy of the existing local latest-per-anime history.
 * It never creates a second history list or changes AnimeIn account data.
 */
object HistoryBackup {
    private const val PREFS = "history_backup"
    private const val TREE_URI = "tree_uri"
    private const val FILE_NAME = "animex_watch_history.json"
    private const val FORMAT = "animex-watch-history"
    private const val VERSION = 1
    private val mutex = Mutex()

    @Volatile private var appContext: Context? = null
    @Volatile private var dao: AnimeDao? = null
    @Volatile private var treeUri: Uri? = null

    fun init(context: Context, animeDao: AnimeDao) {
        appContext = context.applicationContext
        dao = animeDao
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(TREE_URI, null)?.let(Uri::parse)
        treeUri = saved
        if (saved != null) {
            AppScope.io.launch {
                runCatching { restoreAndBackup() }
            }
        }
    }

    fun setFolder(context: Context, uri: Uri) {
        val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
            android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        context.contentResolver.takePersistableUriPermission(uri, flags)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(TREE_URI, uri.toString()).apply()
        appContext = context.applicationContext
        treeUri = uri
        AppScope.io.launch { runCatching { restoreAndBackup() } }
    }

    fun folderSelected(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(TREE_URI)

    fun backup() {
        if (treeUri == null || dao == null) return
        AppScope.io.launch { runCatching { writeBackup() } }
    }

    private suspend fun restoreAndBackup() = mutex.withLock {
        val activeDao = dao ?: return@withLock
        val currentUri = treeUri ?: return@withLock
        withContext(Dispatchers.IO) {
            val fileUri = findOrCreateFile(currentUri) ?: return@withContext
            val raw = runCatching {
                appContext!!.contentResolver.openInputStream(fileUri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!raw.isNullOrBlank()) {
                val root = JSONObject(raw)
                require(root.optString("format") == FORMAT && root.optInt("version") == VERSION)
                val array = root.optJSONArray("history") ?: JSONArray()
                val existing = activeDao.getAllHistory().associateBy { it.movieId }.toMutableMap()
                val restored = ArrayList<HistoryEntity>()
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val entity = decode(obj) ?: continue
                    val old = existing[entity.movieId]
                    if (old == null || entity.watchedAt > old.watchedAt) {
                        restored += entity
                    }
                }
                if (restored.isNotEmpty()) activeDao.upsertHistoryAll(restored)
            }
            writeBackupLocked(currentUri, activeDao)
        }
    }

    private suspend fun writeBackup() = mutex.withLock {
        val activeDao = dao ?: return@withLock
        val currentUri = treeUri ?: return@withLock
        withContext(Dispatchers.IO) { writeBackupLocked(currentUri, activeDao) }
    }

    private suspend fun writeBackupLocked(uri: Uri, activeDao: AnimeDao) {
        val entries = JSONArray()
        activeDao.getAllHistory().forEach { entries.put(encode(it)) }
        val json = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("updatedAt", System.currentTimeMillis())
            .put("history", entries)
            .toString(2)
        val fileUri = findOrCreateFile(uri) ?: error("Tidak bisa membuat file backup di folder tersebut.")
        val ctx = appContext ?: error("Konteks aplikasi tidak tersedia.")
        ctx.contentResolver.openOutputStream(fileUri, "wt")?.bufferedWriter()?.use { it.write(json) }
            ?: error("Tidak bisa menulis file backup.")
    }

    private fun findOrCreateFile(tree: Uri): Uri? {
        val ctx = appContext ?: return null
        val resolver = ctx.contentResolver
        val parentId = DocumentsContract.getTreeDocumentId(tree)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        resolver.query(
            children,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null,
        )?.use { cursor ->
            val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                if (nameCol >= 0 && cursor.getString(nameCol) == FILE_NAME && idCol >= 0) {
                    return DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(idCol))
                }
            }
        }
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, parentId)
        return DocumentsContract.createDocument(resolver, parent, "application/json", FILE_NAME)
    }

    private fun encode(e: HistoryEntity) = JSONObject()
        .put("movieId", e.movieId).put("title", e.title).put("imagePoster", e.imagePoster)
        .put("imageCover", e.imageCover).put("type", e.type).put("year", e.year)
        .put("status", e.status).put("genre", e.genre).put("studio", e.studio)
        .put("views", e.views).put("favorites", e.favorites).put("airedStart", e.airedStart)
        .put("airedEnd", e.airedEnd).put("day", e.day).put("time", e.time)
        .put("episodeIndex", e.episodeIndex).put("episodeId", e.episodeId)
        .put("watchedAt", e.watchedAt)

    private fun decode(o: JSONObject): HistoryEntity? {
        val id = o.optString("movieId").takeIf { it.isNotBlank() } ?: return null
        return HistoryEntity(
            movieId = id,
            title = o.optNullable("title"),
            imagePoster = o.optNullable("imagePoster"),
            imageCover = o.optNullable("imageCover"),
            type = o.optNullable("type"),
            year = o.optNullable("year"),
            status = o.optNullable("status"),
            genre = o.optNullable("genre"),
            studio = o.optNullable("studio"),
            views = o.optNullable("views"),
            favorites = o.optNullable("favorites"),
            airedStart = o.optNullable("airedStart"),
            airedEnd = o.optNullable("airedEnd"),
            day = o.optNullable("day"),
            time = o.optNullable("time"),
            episodeIndex = o.optNullable("episodeIndex"),
            episodeId = o.optNullable("episodeId"),
            watchedAt = o.optLong("watchedAt", 0L),
        )
    }

    private fun JSONObject.optNullable(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it != "null" }
}
