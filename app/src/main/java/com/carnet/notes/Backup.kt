package com.carnet.notes

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

/**
 * Sauvegarde automatique : copie les notes en .md dans un dossier choisi par l'utilisateur (stockage de
 * l'appareil, carte SD, ou un dossier synchronisé par une application de cloud).
 * Chaque note garde un nom stable « titre-<id>.md » ; une note renommée remplace son ancien fichier.
 * Les notes supprimées dans l'application ne sont pas supprimées de la sauvegarde.
 */
object Backup {
    fun write(ctx: Context, tree: Uri, notes: List<Note>): Boolean {
        val root = DocumentFile.fromTreeUri(ctx, tree)?.takeIf { it.canWrite() } ?: return false
        val resolver = ctx.contentResolver
        val existing = root.listFiles().associateBy { it.name ?: "" }.toMutableMap()

        notes.forEach { n ->
            runCatching {
                val title = n.title.ifBlank { n.body.lineSequence().firstOrNull { it.isNotBlank() } ?: "note" }
                val short = n.id.take(6)
                val name = NoteStore.slug(title) + "-" + short + ".md"
                existing.filterKeys { it.endsWith("-$short.md") && it != name }.forEach { (k, doc) ->
                    doc.delete()
                    existing.remove(k)
                }
                val content = NoteStore.toMarkdownFile(n).toByteArray()
                val current = existing[name]
                if (current != null && current.length() == content.size.toLong() && current.lastModified() >= n.updated) {
                    return@runCatching
                }
                val doc = current ?: root.createFile("application/octet-stream", name)?.also { existing[name] = it }
                    ?: return@runCatching
                resolver.openOutputStream(doc.uri, "wt")?.use { it.write(content) }
            }
        }

        val images = notes.flatMap { Attachments.referenced(it.body) }.toSet()
        if (images.isNotEmpty()) {
            val dir = root.findFile("attachments")?.takeIf { it.isDirectory } ?: root.createDirectory("attachments")
            if (dir != null) {
                val have = dir.listFiles().mapNotNull { it.name }.toSet()
                images.filter { it !in have }.forEach { img ->
                    runCatching {
                        val src = Attachments.file(ctx, img)?.takeIf { it.exists() } ?: return@runCatching
                        val doc = dir.createFile(Attachments.mimeOf(img), img) ?: return@runCatching
                        resolver.openOutputStream(doc.uri)?.use { out -> src.inputStream().use { it.copyTo(out) } }
                    }
                }
            }
        }
        return true
    }
}
