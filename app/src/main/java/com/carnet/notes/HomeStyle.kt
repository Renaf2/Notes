package com.carnet.notes

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.paint
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class ColorOption(val name: String, val color: Color)

val ChalkColors = listOf(
    ColorOption("Blanc", Color(0xFFF5F5F0)),
    ColorOption("Jaune", Color(0xFFF2E27A)),
    ColorOption("Rose", Color(0xFFF3A6C0)),
    ColorOption("Bleu", Color(0xFF9CD3F0)),
    ColorOption("Vert", Color(0xFFA8E6A1)),
    ColorOption("Orange", Color(0xFFF5B97A)),
)

val MarkerColors = listOf(
    ColorOption("Noir", Color(0xFF1C1C1C)),
    ColorOption("Bleu", Color(0xFF1F5FBF)),
    ColorOption("Rouge", Color(0xFFD62F2F)),
    ColorOption("Vert", Color(0xFF1E8E4E)),
    ColorOption("Violet", Color(0xFF7B3FB0)),
    ColorOption("Orange", Color(0xFFE07B12)),
)

/** Encres pour le parchemin et le papyrus. */
val InkColors = listOf(
    ColorOption("Noir de Chine", Color(0xFF1A1A1A)),
    ColorOption("Indigo", Color(0xFF1F3A5F)),
    ColorOption("Cinabre", Color(0xFFA3281F)),
    ColorOption("Sépia", Color(0xFF4A2F1A)),
)

/** Couleurs de lueur pour la tablette. */
val GlowColors = listOf(
    ColorOption("Cyan", Color(0xFF6FE3FF)),
    ColorOption("Ambre", Color(0xFFFFB347)),
    ColorOption("Vert", Color(0xFF7CFFB2)),
    ColorOption("Blanc bleuté", Color(0xFFE6F6FF)),
)

private val PostitColors = listOf(
    Color(0xFFFFF2A8),
    Color(0xFFFFC9DE),
    Color(0xFFBFE6FF),
    Color(0xFFC8F2C2),
    Color(0xFFFFD9A8),
    Color(0xFFE3D1FF),
)

// Parchemin japonais
private val WashiPaper = Color(0xFFF4EBD6)
private val ScrollRod = Color(0xFF4A3426)
private val HankoRed = Color(0xFFB3261E)

// Papyrus
private val PapyrusPaper = Color(0xFFE9D4A2)
private val PapyrusBrown = Color(0xFF6B4E2A)
private val PapyrusLapis = Color(0xFF2F6F8F)
private val PapyrusOchre = Color(0xFFB5542F)

// Tablette
private val TabletDark = Color(0xFF0D171C)

private val SelectionTeal = Color(0xFF2A6F61)

/** Couleurs et polices de l'écran d'accueil selon le style choisi. */
class HomePalette(
    val outer: Color,
    val bg: Color,
    val frame: Color?,
    val field: Color,
    val title: Color,
    val sub: Color,
    val accent: Color,
    val onAccent: Color,
    val titleFont: FontFamily,
    val titleWeight: FontWeight,
    val titleSize: TextUnit,
    val bgRes: Int? = null,
    val bgBitmap: ImageBitmap? = null,
    val bgBrush: Brush? = null,
    val custom: CustomTheme? = null,
    val pageDraw: (DrawScope.() -> Unit)? = null,
    val bgDim: Float = 0f,
)

val HomePalette.hasImage: Boolean get() = bgRes != null || bgBitmap != null

/** Image de fond : celle choisie par l'utilisateur si elle existe, sinon celle de l'application. */
@Composable
fun HomePalette.backgroundPainter(): Painter? {
    val bmp = bgBitmap
    if (bmp != null) return remember(bmp) { BitmapPainter(bmp) }
    val res = bgRes ?: return null
    return painterResource(res)
}

@Composable
fun rememberHomePalette(s: AppSettings): HomePalette {
    val scheme = MaterialTheme.colorScheme
    return when (s.style) {
        NoteStyle.CLASSIC, NoteStyle.POSTIT -> HomePalette(
            outer = scheme.background, bg = scheme.background, frame = null, field = scheme.surface,
            title = scheme.onBackground, sub = scheme.onSurfaceVariant,
            accent = scheme.primary, onAccent = scheme.onPrimary,
            titleFont = if (s.style == NoteStyle.CLASSIC) FontFamily.SansSerif else FontFamily.Serif,
            titleWeight = FontWeight.Bold, titleSize = 32.sp,
        )
        NoteStyle.BOARD -> {
            val board = if (s.boardGreen) Color(0xFF2E4A3B) else Color(0xFF23282B)
            val chalk = ChalkColors[s.chalkIndex.coerceIn(0, ChalkColors.lastIndex)].color
            val wood = Color(0xFF7A5A3A)
            HomePalette(
                outer = wood, bg = board, frame = wood, field = Color.Transparent,
                title = chalk, sub = chalk.copy(alpha = 0.7f),
                accent = chalk, onAccent = board,
                titleFont = FontFamily.Cursive, titleWeight = FontWeight.Normal, titleSize = 40.sp,
            )
        }
        NoteStyle.WHITEBOARD -> {
            val marker = MarkerColors[s.markerIndex.coerceIn(0, MarkerColors.lastIndex)].color
            val alu = Color(0xFFB8C0C4)
            HomePalette(
                outer = alu, bg = Color(0xFFF7F9F8), frame = alu, field = Color.Transparent,
                title = marker, sub = marker.copy(alpha = 0.7f),
                accent = marker, onAccent = Color(0xFFF7F9F8),
                titleFont = FontFamily.Cursive, titleWeight = FontWeight.Bold, titleSize = 40.sp,
            )
        }
        NoteStyle.PARCHMENT -> {
            val ink = InkColors[s.inkIndex.coerceIn(0, InkColors.lastIndex)].color
            val bg = Color(0xFFD9C9A8)
            HomePalette(
                outer = bg, bg = bg, frame = null, field = Color.Transparent,
                title = ink, sub = ink.copy(alpha = 0.72f),
                accent = ink, onAccent = WashiPaper,
                titleFont = FontFamily.Serif, titleWeight = FontWeight.Bold, titleSize = 34.sp,
                bgRes = R.drawable.bg_washi,
            )
        }
        NoteStyle.PAPYRUS -> {
            val ink = InkColors[s.inkIndex.coerceIn(0, InkColors.lastIndex)].color
            val bg = Color(0xFFCDB07A)
            HomePalette(
                outer = bg, bg = bg, frame = null, field = Color.Transparent,
                title = ink, sub = ink.copy(alpha = 0.72f),
                accent = ink, onAccent = PapyrusPaper,
                titleFont = FontFamily.Serif, titleWeight = FontWeight.Bold, titleSize = 32.sp,
                bgRes = R.drawable.bg_papyrus,
            )
        }
        NoteStyle.TABLET -> {
            val glow = GlowColors[s.glowIndex.coerceIn(0, GlowColors.lastIndex)].color
            HomePalette(
                outer = TabletDark, bg = TabletDark, frame = null, field = Color.Transparent,
                title = glow, sub = glow.copy(alpha = 0.65f),
                accent = glow, onAccent = TabletDark,
                titleFont = FontFamily.Monospace, titleWeight = FontWeight.Bold, titleSize = 32.sp,
                bgRes = R.drawable.bg_tablet,
                bgBitmap = CustomImages.bg,
            )
        }
        NoteStyle.KRAFT -> {
            val ink = InkColors[s.inkIndex.coerceIn(0, InkColors.lastIndex)].color
            val bg = Color(0xFFC9A273)
            HomePalette(
                outer = bg, bg = bg, frame = null, field = Color.Transparent,
                title = ink, sub = ink.copy(alpha = 0.75f),
                accent = ink, onAccent = Color(0xFFF3E7CF),
                titleFont = FontFamily.Cursive, titleWeight = FontWeight.Bold, titleSize = 40.sp,
                pageDraw = KraftPageDraw,
            )
        }
        NoteStyle.LINED -> {
            val ink = InkColors[s.inkIndex.coerceIn(0, InkColors.lastIndex)].color
            val paper = Color(0xFFFBFAF3)
            HomePalette(
                outer = paper, bg = paper, frame = null, field = Color.Transparent,
                title = ink, sub = ink.copy(alpha = 0.72f),
                accent = Color(0xFFD6453D), onAccent = paper,
                titleFont = FontFamily.Cursive, titleWeight = FontWeight.Bold, titleSize = 40.sp,
                pageDraw = LinedPageDraw,
            )
        }
        NoteStyle.CUSTOM -> {
            val c = s.custom
            val text = Color(c.textColor)
            val bg = Color(c.bgColor1)
            HomePalette(
                outer = bg, bg = bg, frame = null, field = Color.Transparent,
                title = text, sub = text.copy(alpha = 0.72f),
                accent = text, onAccent = if (bg.luminance() > 0.5f) Color.White else Color.Black,
                titleFont = c.font.family(), titleWeight = if (c.bold) FontWeight.Bold else FontWeight.Normal,
                titleSize = 32.sp,
                bgBitmap = if (c.bgMode == BgMode.IMAGE) CustomImages.themeBg else null,
                bgDim = if (c.bgMode == BgMode.IMAGE) c.bgDim else 0f,
                bgBrush = if (c.bgMode == BgMode.GRADIENT) Brush.verticalGradient(listOf(bg, Color(c.bgColor2))) else null,
                custom = c,
            )
        }
    }
}

fun FontChoice.family(): FontFamily = when (this) {
    FontChoice.SERIF -> FontFamily.Serif
    FontChoice.SANS -> FontFamily.SansSerif
    FontChoice.CURSIVE -> FontFamily.Cursive
    FontChoice.MONO -> FontFamily.Monospace
}

/**
 * Fond de l'accueil : simple, encadré (tableau en bois, ardoise en aluminium) ou image (parchemin, papyrus).
 * Pour un fond image, l'écran d'accueil dessine l'image sous toute la page ; showImage la dessine ici (aperçu).
 */
@Composable
fun BoardSurface(
    pal: HomePalette,
    modifier: Modifier = Modifier,
    showImage: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val painter = pal.backgroundPainter()
    val m = when {
        pal.frame != null -> modifier
            .background(pal.frame, RoundedCornerShape(12.dp))
            .padding(8.dp)
            .background(pal.bg, RoundedCornerShape(6.dp))
        pal.bgBrush != null -> if (showImage) modifier.background(pal.bgBrush) else modifier
        pal.pageDraw != null -> if (showImage) modifier.background(pal.bg).drawBehind(pal.pageDraw) else modifier
        pal.hasImage && !showImage -> modifier
        else -> modifier.background(pal.bg)
    }
    Box(m) {
        if (showImage && painter != null) {
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
            if (pal.bgDim > 0f) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = pal.bgDim)))
        }
        content()
    }
}

private val dayFmt = DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH)
private val yearFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH)
private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.FRENCH)
private val reminderFmt = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.FRENCH)

fun formatDate(ts: Long): String {
    val dt = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault())
    val today = LocalDate.now()
    return when {
        dt.toLocalDate() == today -> dt.format(timeFmt)
        dt.toLocalDate() == today.minusDays(1) -> "Hier"
        dt.year == today.year -> dt.format(dayFmt)
        else -> dt.format(yearFmt)
    }
}

fun formatReminder(ts: Long): String =
    Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).format(reminderFmt)

fun previewOf(body: String): String {
    val re = Regex("^\\s*(#{1,6}\\s+|[-*+]\\s+(\\[[ xX]]\\s+)?|\\d+\\.\\s+|>\\s?)")
    for (line in body.lineSequence()) {
        val t = line.replace(re, "").replace(Regex("[*_`~]"), "").trim()
        if (t.isNotEmpty()) return t
    }
    return "Note vide"
}

@Composable
private fun CardBody(
    note: Note,
    ink: Color,
    sub: Color,
    accent: Color,
    titleFont: FontFamily,
    titleWeight: FontWeight,
    bodyFont: FontFamily,
    titleSize: TextUnit,
    bodySize: TextUnit,
    bodyLines: Int,
    modifier: Modifier,
    upper: Boolean = false,
    spacing: TextUnit = TextUnit.Unspecified,
    glow: Color? = null,
) {
    val textStyle = if (glow != null) {
        TextStyle(shadow = Shadow(color = glow.copy(alpha = 0.95f), offset = Offset.Zero, blurRadius = 20f))
    } else {
        TextStyle.Default
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (note.pinned) {
                Icon(Icons.Default.Star, contentDescription = "Épinglée", tint = accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            val untitled = note.title.isBlank()
            Text(
                if (untitled) "Sans titre" else if (upper) note.title.uppercase() else note.title,
                fontFamily = titleFont,
                fontWeight = if (untitled) FontWeight.Normal else titleWeight,
                fontStyle = if (untitled) FontStyle.Italic else FontStyle.Normal,
                fontSize = titleSize,
                letterSpacing = spacing,
                color = if (untitled) sub else ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = textStyle,
            )
        }
        Text(
            previewOf(note.body),
            fontFamily = bodyFont,
            fontSize = bodySize,
            color = sub,
            maxLines = bodyLines,
            overflow = TextOverflow.Ellipsis,
            style = textStyle,
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
            Text(formatDate(note.updated), fontSize = 12.sp, color = sub)
            if (note.reminderAt > 0) {
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Default.Notifications, contentDescription = "Rappel", tint = accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text(formatReminder(note.reminderAt), fontSize = 12.sp, color = accent)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(
    note: Note,
    style: NoteStyle,
    pal: HomePalette,
    grid: Boolean,
    selected: Boolean,
    onClick: () -> Unit = {},
    onLong: () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    when (style) {
        NoteStyle.CLASSIC -> CardBody(
            note = note,
            ink = scheme.onSurface, sub = scheme.onSurfaceVariant, accent = scheme.primary,
            titleFont = FontFamily.Serif, titleWeight = FontWeight.Bold, bodyFont = FontFamily.Default,
            titleSize = 17.sp, bodySize = 14.sp, bodyLines = if (grid) 3 else 1,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (grid) 110.dp else 0.dp)
                .background(if (selected) scheme.primaryContainer else scheme.surface, RoundedCornerShape(14.dp))
                .combinedClickable(onClick = onClick, onLongClick = onLong)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        )

        NoteStyle.POSTIT -> {
            val h = abs(note.id.hashCode())
            val color = PostitColors[h % PostitColors.size]
            val rotation = ((h % 5) - 2) * 0.9f
            val shape = RoundedCornerShape(2.dp)
            val ink = Color(0xFF2B2B2B)
            CardBody(
                note = note,
                ink = ink, sub = Color(0xFF4A4A4A), accent = Color(0xFF9A3B2A),
                titleFont = FontFamily.Cursive, titleWeight = FontWeight.Bold, bodyFont = FontFamily.Cursive,
                titleSize = 24.sp, bodySize = 18.sp, bodyLines = if (grid) 4 else 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
                    .rotate(rotation)
                    .shadow(4.dp, shape)
                    .background(color, shape)
                    .then(if (selected) Modifier.border(3.dp, SelectionTeal, shape) else Modifier)
                    .combinedClickable(onClick = onClick, onLongClick = onLong)
                    .heightIn(min = if (grid) 140.dp else 90.dp)
                    .padding(14.dp),
            )
        }

        NoteStyle.BOARD, NoteStyle.WHITEBOARD -> {
            val ink = pal.title
            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            CardBody(
                note = note,
                ink = ink, sub = pal.sub, accent = pal.accent,
                titleFont = FontFamily.Cursive,
                titleWeight = if (style == NoteStyle.WHITEBOARD) FontWeight.Bold else FontWeight.Normal,
                bodyFont = FontFamily.Cursive,
                titleSize = 26.sp, bodySize = 19.sp, bodyLines = if (grid) 3 else 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (grid) 110.dp else 0.dp)
                    .background(if (selected) ink.copy(alpha = 0.18f) else Color.Transparent, RoundedCornerShape(8.dp))
                    .drawBehind {
                        drawRoundRect(
                            color = ink.copy(alpha = 0.45f),
                            cornerRadius = CornerRadius(8.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx(), pathEffect = dash),
                        )
                    }
                    .combinedClickable(onClick = onClick, onLongClick = onLong)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }

        // Parchemin japonais (kakejiku) : papier crème entre deux baguettes de bois, gland rouge, sceau, encre de Chine.
        NoteStyle.PARCHMENT -> {
            val ink = pal.title
            val paper = Brush.verticalGradient(listOf(Color(0xFFF8EAD6), Color(0xFFEFD6B6)))
            val shape = RoundedCornerShape(3.dp)
            CardBody(
                note = note,
                ink = ink, sub = ink.copy(alpha = 0.75f), accent = HankoRed,
                titleFont = FontFamily.Serif, titleWeight = FontWeight.Bold, bodyFont = FontFamily.Serif,
                titleSize = 24.sp, bodySize = 16.sp, bodyLines = if (grid) 3 else 1,
                spacing = 1.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (grid) 130.dp else 0.dp)
                    .shadow(3.dp, shape)
                    .background(paper, shape)
                    .then(if (selected) Modifier.border(3.dp, SelectionTeal, shape) else Modifier)
                    .drawBehind {
                        val rod = 9.dp.toPx()
                        val cap = 7.dp.toPx()
                        val gold = Color(0xFFD9A441)
                        // reflets sur les côtés du papier
                        drawRect(
                            Brush.horizontalGradient(listOf(Color(0x1F000000), Color.Transparent, Color.Transparent, Color(0x1F000000))),
                            topLeft = Offset(0f, rod),
                            size = Size(size.width, size.height - 2 * rod),
                        )
                        // filets dorés
                        drawLine(gold, Offset(18.dp.toPx(), rod), Offset(18.dp.toPx(), size.height - rod), 1.5.dp.toPx())
                        drawLine(gold, Offset(size.width - 18.dp.toPx(), rod), Offset(size.width - 18.dp.toPx(), size.height - rod), 1.5.dp.toPx())
                        // baguettes haute et basse
                        val topRod = Brush.verticalGradient(listOf(Color(0xFFDDA86C), Color(0xFF8A5A32), Color(0xFFB98048)), startY = 0f, endY = rod)
                        val botRod = Brush.verticalGradient(listOf(Color(0xFFDDA86C), Color(0xFF8A5A32), Color(0xFFB98048)), startY = size.height - rod, endY = size.height)
                        drawRoundRect(topRod, Offset(0f, 0f), Size(size.width, rod), CornerRadius(rod / 2))
                        drawRoundRect(botRod, Offset(0f, size.height - rod), Size(size.width, rod), CornerRadius(rod / 2))
                        // embouts
                        val capColor = Color(0xFF4A2E1B)
                        for (y in listOf(0f, size.height - rod)) {
                            drawRoundRect(capColor, Offset(0f, y - 1.dp.toPx()), Size(cap, rod + 2.dp.toPx()), CornerRadius(2.dp.toPx()))
                            drawRoundRect(capColor, Offset(size.width - cap, y - 1.dp.toPx()), Size(cap, rod + 2.dp.toPx()), CornerRadius(2.dp.toPx()))
                        }
                        // gland rouge suspendu à la baguette du haut
                        val tx = size.width - 26.dp.toPx()
                        drawCircle(gold, 3.5.dp.toPx(), Offset(tx, rod + 3.dp.toPx()))
                        drawRoundRect(Color(0xFFD1432B), Offset(tx - 4.dp.toPx(), rod + 5.dp.toPx()), Size(8.dp.toPx(), 24.dp.toPx()), CornerRadius(3.dp.toPx()))
                        drawRect(gold, Offset(tx - 4.dp.toPx(), rod + 12.dp.toPx()), Size(8.dp.toPx(), 2.dp.toPx()))
                        // sceau rouge
                        val s = 18.dp.toPx()
                        drawRoundRect(
                            HankoRed,
                            Offset(size.width - s - 36.dp.toPx(), size.height - rod - s - 10.dp.toPx()),
                            Size(s, s),
                            CornerRadius(3.dp.toPx()),
                        )
                    }
                    .combinedClickable(onClick = onClick, onLongClick = onLong)
                    .padding(start = 28.dp, end = 40.dp, top = 24.dp, bottom = 24.dp),
            )
        }

        // Papyrus égyptien : rouleau aux deux extrémités, feuille aux bords irréguliers, fibres, œil peint, capitales espacées.
        NoteStyle.PAPYRUS -> {
            val ink = pal.title
            val seed = abs(note.id.hashCode())
            CardBody(
                note = note,
                ink = ink, sub = ink.copy(alpha = 0.78f), accent = PapyrusOchre,
                titleFont = FontFamily.Serif, titleWeight = FontWeight.Bold, bodyFont = FontFamily.Serif,
                titleSize = 19.sp, bodySize = 15.sp, bodyLines = if (grid) 3 else 1,
                upper = true, spacing = 2.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (grid) 130.dp else 0.dp)
                    .then(if (selected) Modifier.border(3.dp, SelectionTeal, RoundedCornerShape(6.dp)) else Modifier)
                    .drawBehind {
                        val roll = 14.dp.toPx()
                        val inset = roll - 2.dp.toPx()
                        val edge = 2.dp.toPx()
                        fun jitter(i: Int, salt: Int): Float =
                            (((seed * 31 + i * 17 + salt * 131) and 0xFF) / 255f - 0.5f) * 3.2.dp.toPx()

                        // feuille aux bords déchirés
                        val sheet = Path()
                        val step = 9.dp.toPx()
                        sheet.moveTo(inset, edge + jitter(0, 1))
                        var x = inset
                        var i = 1
                        while (x < size.width - inset) {
                            x = min(x + step, size.width - inset)
                            sheet.lineTo(x, edge + jitter(i, 1))
                            i++
                        }
                        sheet.lineTo(size.width - inset, size.height - edge + jitter(i, 2))
                        while (x > inset) {
                            x = max(x - step, inset)
                            sheet.lineTo(x, size.height - edge + jitter(i, 2))
                            i++
                        }
                        sheet.close()
                        drawPath(sheet, Brush.verticalGradient(listOf(Color(0xFFEBD6A6), Color(0xFFDDBF84))))

                        // fibres horizontales puis verticales
                        clipPath(sheet) {
                            val hs = 6.dp.toPx()
                            var y = hs
                            while (y < size.height) {
                                drawLine(PapyrusBrown.copy(alpha = 0.10f), Offset(inset, y), Offset(size.width - inset, y), 1f)
                                y += hs
                            }
                            val vs = 38.dp.toPx()
                            var vx = inset + vs
                            while (vx < size.width - inset) {
                                drawLine(PapyrusBrown.copy(alpha = 0.06f), Offset(vx, 0f), Offset(vx, size.height), 1f)
                                vx += vs
                            }
                        }

                        // filet ocre en haut
                        drawLine(
                            PapyrusOchre.copy(alpha = 0.8f),
                            Offset(inset + 8.dp.toPx(), 9.dp.toPx()),
                            Offset(size.width - inset - 8.dp.toPx(), 9.dp.toPx()),
                            1.5.dp.toPx(),
                        )

                        // œil peint en bas à droite
                        val ew = 26.dp.toPx()
                        val eh = 12.dp.toPx()
                        val ex = size.width - inset - 14.dp.toPx() - ew
                        val ey = size.height - 30.dp.toPx()
                        val eyeInk = ink.copy(alpha = 0.85f)
                        val eye = Path()
                        eye.moveTo(ex, ey + eh / 2)
                        eye.quadraticBezierTo(ex + ew / 2, ey - eh * 0.4f, ex + ew, ey + eh / 2)
                        eye.quadraticBezierTo(ex + ew / 2, ey + eh * 1.4f, ex, ey + eh / 2)
                        eye.close()
                        drawPath(eye, eyeInk, style = Stroke(1.6.dp.toPx()))
                        drawCircle(PapyrusLapis, eh * 0.28f, Offset(ex + ew / 2, ey + eh / 2))
                        drawLine(eyeInk, Offset(ex, ey - 1.dp.toPx()), Offset(ex + ew, ey - 1.dp.toPx()), 1.6.dp.toPx())
                        drawLine(eyeInk, Offset(ex + ew * 0.35f, ey + eh), Offset(ex + ew * 0.35f, ey + eh + 6.dp.toPx()), 1.6.dp.toPx())

                        // rouleaux aux deux extrémités
                        drawRoundRect(
                            Brush.horizontalGradient(listOf(Color(0xFF8A5A24), Color(0xFFE2B66A), Color(0xFF9C6B33)), startX = 0f, endX = roll),
                            Offset(0f, 0f), Size(roll, size.height), CornerRadius(roll / 2),
                        )
                        drawRoundRect(
                            Brush.horizontalGradient(listOf(Color(0xFF8A5A24), Color(0xFFE2B66A), Color(0xFF9C6B33)), startX = size.width - roll, endX = size.width),
                            Offset(size.width - roll, 0f), Size(roll, size.height), CornerRadius(roll / 2),
                        )
                        val knob = Color(0xFF5B3A1C)
                        for (cx in listOf(roll / 2, size.width - roll / 2)) {
                            for (cy in listOf(4.dp.toPx(), size.height - 4.dp.toPx())) {
                                drawCircle(knob, 7.dp.toPx(), Offset(cx, cy))
                                drawCircle(Color(0xFFD9A441), 3.dp.toPx(), Offset(cx, cy))
                            }
                        }
                    }
                    .combinedClickable(onClick = onClick, onLongClick = onLong)
                    .padding(start = 30.dp, end = 30.dp, top = 20.dp, bottom = 20.dp),
            )
        }

        NoteStyle.CUSTOM -> CustomCard(note, pal, grid, selected, onClick, onLong)

        // Papier kraft : étiquette cartonnée, couture pointillée, œillet renforcé, écriture au marqueur.
        NoteStyle.KRAFT -> {
            val ink = pal.title
            val shape = RoundedCornerShape(10.dp)
            CardBody(
                note = note,
                ink = ink, sub = ink.copy(alpha = 0.78f), accent = Color(0xFF8A2F1C),
                titleFont = FontFamily.Cursive, titleWeight = FontWeight.Bold, bodyFont = FontFamily.Cursive,
                titleSize = 26.sp, bodySize = 18.sp, bodyLines = if (grid) 3 else 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (grid) 110.dp else 0.dp)
                    .shadow(3.dp, shape)
                    .background(Brush.verticalGradient(listOf(Color(0xFFE6CDA2), Color(0xFFD7B282))), shape)
                    .then(if (selected) Modifier.border(3.dp, SelectionTeal, shape) else Modifier)
                    .drawBehind {
                        val inset = 6.dp.toPx()
                        drawRoundRect(
                            ink.copy(alpha = 0.45f),
                            Offset(inset, inset),
                            Size(size.width - 2 * inset, size.height - 2 * inset),
                            CornerRadius(6.dp.toPx()),
                            style = Stroke(1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))),
                        )
                        val hole = Offset(size.width - 24.dp.toPx(), 20.dp.toPx())
                        drawCircle(Color(0xFFF3E7CF), 9.dp.toPx(), hole)
                        drawCircle(Color(0xFFB89466), 9.dp.toPx(), hole, style = Stroke(1.dp.toPx()))
                        drawCircle(Color(0xFFC9A273), 4.5.dp.toPx(), hole)
                    }
                    .combinedClickable(onClick = onClick, onLongClick = onLong)
                    .padding(start = 18.dp, end = 46.dp, top = 14.dp, bottom = 14.dp),
            )
        }

        // Cahier à lignes : les notes s'écrivent directement sur la page quadrillée, soulignées à la plume.
        NoteStyle.LINED -> {
            val ink = pal.title
            CardBody(
                note = note,
                ink = ink, sub = ink.copy(alpha = 0.72f), accent = Color(0xFFD6453D),
                titleFont = FontFamily.Cursive, titleWeight = FontWeight.Bold, bodyFont = FontFamily.Cursive,
                titleSize = 25.sp, bodySize = 18.sp, bodyLines = if (grid) 3 else 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (grid) 100.dp else 0.dp)
                    .background(if (selected) ink.copy(alpha = 0.12f) else Color.Transparent, RoundedCornerShape(6.dp))
                    .drawBehind {
                        val y = size.height - 1.dp.toPx()
                        drawLine(ink.copy(alpha = 0.35f), Offset(0f, y), Offset(size.width, y), 1.2.dp.toPx())
                    }
                    .combinedClickable(onClick = onClick, onLongClick = onLong)
                    .padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            )
        }

        // Tablette tactile : cadre noir, écran de verre sombre, contour et texte néon.
        NoteStyle.TABLET -> {
            val glow = pal.title
            val bezel = RoundedCornerShape(18.dp)
            val screen = RoundedCornerShape(12.dp)
            val cardBmp = CustomImages.card
            CardBody(
                note = note,
                ink = glow, sub = glow.copy(alpha = 0.72f), accent = glow,
                titleFont = FontFamily.Monospace, titleWeight = FontWeight.Bold, bodyFont = FontFamily.Monospace,
                titleSize = 18.sp, bodySize = 14.sp, bodyLines = if (grid) 3 else 1,
                upper = true, spacing = 1.5.sp, glow = glow,
                modifier = (if (cardBmp != null) Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (grid) 120.dp else 0.dp)
                    .clip(bezel)
                    .paint(BitmapPainter(cardBmp), sizeToIntrinsics = false, contentScale = ContentScale.Crop)
                    .background(Color(0x73000000))
                    .border(if (selected) 2.5.dp else 1.dp, glow.copy(alpha = if (selected) 1f else 0.7f), bezel)
                    .padding(6.dp)
                else Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (grid) 120.dp else 0.dp)
                    .shadow(6.dp, bezel, ambientColor = glow, spotColor = glow)
                    .background(Color(0xFF0A0F12), bezel)
                    .border(1.dp, Color(0xFF3A4850), bezel)
                    .padding(6.dp)
                    .background(Brush.verticalGradient(listOf(Color(0xFF0E2530), Color(0xFF07131A))), screen)
                    .background(if (selected) glow.copy(alpha = 0.16f) else Color.Transparent, screen)
                    .drawBehind {
                        val r = CornerRadius(12.dp.toPx())
                        // halo néon : trois traits de plus en plus fins
                        drawRoundRect(glow.copy(alpha = 0.07f), cornerRadius = r, style = Stroke(8.dp.toPx()))
                        drawRoundRect(glow.copy(alpha = 0.14f), cornerRadius = r, style = Stroke(4.dp.toPx()))
                        drawRoundRect(glow.copy(alpha = if (selected) 1f else 0.75f), cornerRadius = r, style = Stroke(1.2.dp.toPx()))
                        // reflet de verre en haut à gauche
                        val glare = Path()
                        glare.moveTo(0f, 0f)
                        glare.lineTo(size.width * 0.55f, 0f)
                        glare.lineTo(0f, size.height * 0.7f)
                        glare.close()
                        drawPath(glare, Color.White.copy(alpha = 0.04f))
                        // capteur photo sur le cadre et barre d'accueil en bas de l'écran
                        drawCircle(Color(0xFF2B3A44), 2.dp.toPx(), Offset(size.width / 2, -3.dp.toPx()))
                        drawRoundRect(
                            glow.copy(alpha = 0.35f),
                            Offset(size.width / 2 - 18.dp.toPx(), size.height - 7.dp.toPx()),
                            Size(36.dp.toPx(), 2.5.dp.toPx()),
                            CornerRadius(1.5.dp.toPx()),
                        )
                    })
                    .combinedClickable(onClick = onClick, onLongClick = onLong)
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
            )
        }
    }
}

/** Carte du style « Personnalisé » : tout vient de CustomTheme. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CustomCard(
    note: Note,
    pal: HomePalette,
    grid: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLong: () -> Unit,
) {
    val c = pal.custom ?: CustomTheme()
    val shape = RoundedCornerShape(c.cornerDp.dp)
    val text = Color(c.textColor)
    val img = if (c.cardMode == CardMode.IMAGE) CustomImages.themeCard else null
    val h = abs(note.id.hashCode())
    val rotation = if (c.tilt) ((h % 5) - 2) * 0.9f else 0f
    val borderColor = if (selected) SelectionTeal else Color(c.borderColor)
    val borderWidth = if (selected) max(c.borderDp, 3f) else c.borderDp

    var m: Modifier = Modifier.fillMaxWidth().padding(if (c.tilt || c.shadow) 4.dp else 0.dp).rotate(rotation)
    if (c.shadow) m = m.shadow(4.dp, shape)
    m = if (img != null) {
        m.clip(shape)
            .paint(BitmapPainter(img), sizeToIntrinsics = false, contentScale = ContentScale.Crop)
            .background(Color.Black.copy(alpha = c.cardDim))
    } else {
        m.background(Color(c.cardColor).copy(alpha = Color(c.cardColor).alpha * c.cardAlpha), shape)
    }
    if (borderWidth > 0.05f) m = m.border(borderWidth.dp, borderColor, shape)
    else if (selected) m = m.border(3.dp, SelectionTeal, shape)

    CardBody(
        note = note,
        ink = text, sub = text.copy(alpha = 0.72f), accent = text,
        titleFont = c.font.family(),
        titleWeight = if (c.bold) FontWeight.Bold else FontWeight.Normal,
        bodyFont = c.font.family(),
        titleSize = 20.sp, bodySize = 15.sp, bodyLines = if (grid) 3 else 1,
        upper = c.upper, spacing = c.spacing.sp,
        glow = if (c.glow) text else null,
        modifier = m
            .combinedClickable(onClick = onClick, onLongClick = onLong)
            .heightIn(min = if (grid) 120.dp else 0.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    )
}

/** Fond « papier kraft » : fibres claires et sombres semées au hasard (graine fixe, donc toujours identique). */
private val KraftPageDraw: DrawScope.() -> Unit = {
    var seed = 12345
    fun next(): Float {
        seed = seed * 1103515245 + 12345
        return ((seed ushr 16) and 0x7FFF) / 32767f
    }
    repeat(500) {
        val x = next() * size.width
        val y = next() * size.height
        val len = (6 + next() * 22).dp.toPx()
        val dark = next() > 0.5f
        drawLine(
            if (dark) Color(0x16000000) else Color(0x18FFFFFF),
            Offset(x, y),
            Offset(x + len, y + (next() - 0.5f) * len * 0.25f),
            1f,
        )
    }
}

/** Fond « cahier à lignes » : lignes bleues et double marge rouge. */
private val LinedPageDraw: DrawScope.() -> Unit = {
    val gap = 32.dp.toPx()
    var y = gap
    while (y < size.height) {
        drawLine(Color(0xFF9CC3EE).copy(alpha = 0.7f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        y += gap
    }
    val red = Color(0xFFE0605A).copy(alpha = 0.65f)
    drawLine(red, Offset(16.dp.toPx(), 0f), Offset(16.dp.toPx(), size.height), 1.dp.toPx())
    drawLine(red, Offset(19.dp.toPx(), 0f), Offset(19.dp.toPx(), size.height), 1.dp.toPx())
}
