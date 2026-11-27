package com.carnet.notes

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.Normalizer

data class Note(
    val id: String,
    val title: String,
    val body: String,
    val pinned: Boolean,
    val created: Long,
    val updated: Long,
    val folderId: String? = null,
    val reminderAt: Long = 0L,
)

data class Folder(val id: String, val name: String, val parentId: String? = null)

/**
 * Chaque note est un fichier Markdown du dossier privé de l'application :
 *   /data/data/com.carnet.notes/files/notes/<id>.md
 * Un petit en-tête (titre, épinglage, dossier, rappel) précède le texte.
 * Les dossiers sont listés dans files/folders.json.
 */
class NoteStore(context: Context) {
    private val dir = File(context.filesDir, "notes").apply { mkdirs() }
    private val foldersFile = File(context.filesDir, "folders.json")

    fun loadAll(): List<Note> =
        (dir.listFiles { f -> f.isFile && f.extension == "md" } ?: emptyArray())
            .mapNotNull { f ->
                runCatching { parse(f.nameWithoutExtension, f.readText(), f.lastModified()) }.getOrNull()
            }

    fun load(id: String): Note? {
        val f = File(dir, "$id.md")
        if (!f.exists()) return null
        return runCatching { parse(id, f.readText(), f.lastModified()) }.getOrNull()
    }

    fun save(note: Note) {
        val target = File(dir, note.id + ".md")
        val tmp = File(dir, note.id + ".tmp")
        tmp.writeText(serialize(note))
        if (!tmp.renameTo(target)) {
            target.writeText(serialize(note))
            tmp.delete()
        }
        target.setLastModified(note.updated)
    }

    fun delete(id: String) {
        File(dir, "$id.md").delete()
    }

    fun loadFolders(): List<Folder> = runCatching {
        if (!foldersFile.exists()) return emptyList()
        val arr = JSONArray(foldersFile.readText())
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Folder(o.getString("id"), o.getString("name"), o.optString("parent", "").ifEmpty { null })
        }
    }.getOrDefault(emptyList())

    fun saveFolders(folders: List<Folder>) {
        val arr = JSONArray()
        folders.forEach {
            val o = JSONObject().put("id", it.id).put("name", it.name)
            if (it.parentId != null) o.put("parent", it.parentId)
            arr.put(o)
        }
        foldersFile.writeText(arr.toString())
    }

    companion object {
        fun serialize(note: Note): String = buildString {
            append("---\n")
            append("title: ").append(note.title.replace('\n', ' ')).append('\n')
            append("pinned: ").append(note.pinned).append('\n')
            append("created: ").append(note.created).append('\n')
            if (note.folderId != null) append("folder: ").append(note.folderId).append('\n')
            if (note.reminderAt > 0) append("reminder: ").append(note.reminderAt).append('\n')
            append("---\n")
            append(note.body)
        }

        fun parse(id: String, raw: String, lastModified: Long): Note {
            val text = raw.replace("\r\n", "\n")
            var title = ""
            var pinned = false
            var created = lastModified
            var folder: String? = null
            var reminder = 0L
            var body = text
            if (text.startsWith("---\n")) {
                val end = text.indexOf("\n---", 4)
                if (end != -1) {
                    text.substring(4, end).lines().forEach { line ->
                        when {
                            line.startsWith("title:") -> title = line.removePrefix("title:").trim()
                            line.startsWith("pinned:") -> pinned = line.removePrefix("pinned:").trim() == "true"
                            line.startsWith("created:") -> created = line.removePrefix("created:").trim().toLongOrNull() ?: lastModified
                            line.startsWith("folder:") -> folder = line.removePrefix("folder:").trim().ifEmpty { null }
                            line.startsWith("reminder:") -> reminder = line.removePrefix("reminder:").trim().toLongOrNull() ?: 0L
                        }
                    }
                    body = text.substring(end + 4).removePrefix("\n")
                }
            }
            return Note(id, title, body, pinned, created, lastModified, folder, reminder)
        }

        /** Contenu d'un fichier .md exporté ou partagé : un titre de niveau 1 puis le texte. */
        fun toMarkdownFile(note: Note): String =
            (if (note.title.isNotBlank()) "# ${note.title}\n\n" else "") + note.body + "\n"

        fun slug(s: String): String {
            val n = Normalizer.normalize(s, Normalizer.Form.NFD)
                .replace(Regex("\\p{M}+"), "")
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
            return n.ifEmpty { "note" }.take(60)
        }
    }
}
