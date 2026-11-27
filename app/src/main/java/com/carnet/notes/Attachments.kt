package com.carnet.notes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Images insérées dans les notes. Chaque image est copiée dans files/attachments/ et la note la référence
 * en Markdown standard : ![légende](attachments/<fichier>).
 */
object Attachments {
    private const val MAX_SIDE = 1600
    private val refRe = Regex("!\\[[^\\]]*]\\(attachments/([^)\\s]+)\\)")

    fun dir(ctx: Context): File = File(ctx.filesDir, "attachments").apply { mkdirs() }

    fun file(ctx: Context, name: String): File? =
        if (name.contains('/') || name.contains("..") || name.isBlank()) null else File(dir(ctx), name)

    fun referenced(body: String): List<String> = refRe.findAll(body).map { it.groupValues[1] }.toList()

    fun mimeOf(name: String): String = if (name.endsWith(".png", ignoreCase = true)) "image/png" else "image/jpeg"

    fun decode(ctx: Context, name: String): ImageBitmap? {
        val f = file(ctx, name)?.takeIf { it.exists() } ?: return null
        return runCatching { BitmapFactory.decodeFile(f.path)?.asImageBitmap() }.getOrNull()
    }

    /** À appeler hors du thread principal. Retourne le nom du fichier créé, ou null si l'image est illisible. */
    fun import(ctx: Context, uri: Uri, noteId: String): String? = runCatching {
        val resolver = ctx.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return@runCatching null
        val png = bitmap.hasAlpha()
        val name = "$noteId-${System.currentTimeMillis()}." + if (png) "png" else "jpg"
        val target = File(dir(ctx), name)
        FileOutputStream(target).use {
            bitmap.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 90, it)
        }
        name
    }.getOrNull()

    fun deleteForNote(ctx: Context, noteId: String) {
        dir(ctx).listFiles { f -> f.name.startsWith("$noteId-") }?.forEach { it.delete() }
    }
}
