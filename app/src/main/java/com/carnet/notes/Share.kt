package com.carnet.notes

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

object Share {
    /** Une seule note : partagée comme texte. Plusieurs : partagées comme fichiers .md. */
    fun shareNotes(ctx: Context, notes: List<Note>) {
        if (notes.isEmpty()) return
        val intent = if (notes.size == 1) {
            val n = notes[0]
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, n.title)
                putExtra(Intent.EXTRA_TEXT, NoteStore.toMarkdownFile(n))
            }
        } else {
            val dir = File(ctx.cacheDir, "shared")
            dir.deleteRecursively()
            dir.mkdirs()
            val used = mutableSetOf<String>()
            val uris = ArrayList<Uri>()
            notes.forEach { n ->
                val base = NoteStore.slug(n.title.ifBlank { n.body.lineSequence().firstOrNull { it.isNotBlank() } ?: "note" })
                var name = base
                var k = 2
                while (!used.add(name)) { name = "$base-$k"; k++ }
                val f = File(dir, "$name.md")
                f.writeText(NoteStore.toMarkdownFile(n))
                uris.add(FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f))
            }
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "text/plain"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        ctx.startActivity(Intent.createChooser(intent, "Partager"))
    }
}
