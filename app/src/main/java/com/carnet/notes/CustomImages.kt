package com.carnet.notes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Images choisies par l'utilisateur, copiées dans le stockage privé de l'application (files/custom/).
 * Quatre emplacements : fond et cartes de la tablette tactile, fond et cartes du thème personnalisé.
 */
object CustomImages {
    enum class Slot(val fileName: String) {
        TABLET_BG("bg.png"),
        TABLET_CARD("card.png"),
        THEME_BG("theme_bg.png"),
        THEME_CARD("theme_card.png"),
    }

    var bg by mutableStateOf<ImageBitmap?>(null)
    var card by mutableStateOf<ImageBitmap?>(null)
    var themeBg by mutableStateOf<ImageBitmap?>(null)
    var themeCard by mutableStateOf<ImageBitmap?>(null)

    private const val MAX_SIDE = 1600

    private fun set(slot: Slot, image: ImageBitmap?) {
        when (slot) {
            Slot.TABLET_BG -> bg = image
            Slot.TABLET_CARD -> card = image
            Slot.THEME_BG -> themeBg = image
            Slot.THEME_CARD -> themeCard = image
        }
    }

    private fun file(ctx: Context, slot: Slot): File {
        val dir = File(ctx.filesDir, "custom").apply { mkdirs() }
        return File(dir, slot.fileName)
    }

    private fun decodeFile(f: File): ImageBitmap? =
        if (f.exists()) runCatching { BitmapFactory.decodeFile(f.path)?.asImageBitmap() }.getOrNull() else null

    /** Force la création des états sur le thread principal, avant la première composition. */
    fun touch() {
        bg; card; themeBg; themeCard
    }

    /** Décode les images sur un thread d'arrière-plan, puis publie les états sur le thread principal. */
    suspend fun load(ctx: Context) {
        val decoded = withContext(Dispatchers.IO) { Slot.values().map { it to decodeFile(file(ctx, it)) } }
        decoded.forEach { (slot, image) -> set(slot, image) }
    }

    /** Copie l'image choisie, réduite si elle est très grande. Retourne false si elle est illisible. */
    suspend fun import(ctx: Context, uri: Uri, slot: Slot): Boolean {
        val bitmap = withContext(Dispatchers.IO) { decodeAndSave(ctx, uri, slot) } ?: return false
        set(slot, bitmap.asImageBitmap())
        return true
    }

    private fun decodeAndSave(ctx: Context, uri: Uri, slot: Slot): Bitmap? =
        runCatching {
            val resolver = ctx.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap: Bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return@runCatching null
            FileOutputStream(file(ctx, slot)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap
        }.getOrNull()

    fun clear(ctx: Context, slot: Slot) {
        file(ctx, slot).delete()
        set(slot, null)
    }
}
