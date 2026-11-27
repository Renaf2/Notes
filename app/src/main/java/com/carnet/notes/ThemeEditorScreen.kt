package com.carnet.notes

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val SwatchPalette: List<Int> = listOf(
    0xFFFFFFFF, 0xFFF2F2F2, 0xFFD0D0D0, 0xFF8A8A8A, 0xFF4A4A4A, 0xFF1F1F1F, 0xFF000000,
    0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF7CB342, 0xFF43A047, 0xFF00897B, 0xFF00ACC1,
    0xFF1E88E5, 0xFF3949AB, 0xFF8E24AA, 0xFFD81B60, 0xFF6D4C41, 0xFFFFCDD2, 0xFFFFE0B2,
    0xFFFFF9C4, 0xFFC8E6C9, 0xFFB3E5FC, 0xFFD1C4E9, 0xFF263238, 0xFF0D47A1, 0xFF1B5E20,
).map { it.toInt() }

@Composable
fun ThemeEditorScreen(vm: NotesViewModel, onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val t = vm.settings.custom
    val previewPal = rememberHomePalette(vm.settings.copy(style = NoteStyle.CUSTOM))
    val now = System.currentTimeMillis()
    val sampleA = Note("theme-a", "Courses", "Pain, lait, œufs", true, now, now)
    val sampleB = Note("theme-b", "Idées week-end", "Randonnée samedi matin", false, now, now, null, now + 3_600_000L)

    val pickBg = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.setCustomImage(uri, CustomImages.Slot.THEME_BG)
    }
    val pickCard = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.setCustomImage(uri, CustomImages.Slot.THEME_CARD)
    }

    Column(Modifier.fillMaxSize().background(scheme.background).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = scheme.onBackground)
            }
            Text("Thème personnalisé", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = scheme.onBackground)
        }
        HorizontalDivider(color = scheme.outline)

        // Aperçu en direct
        Box(Modifier.fillMaxWidth().heightIn(max = 230.dp).padding(12.dp)) {
            BoardSurface(previewPal, Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)), showImage = true) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoteCard(sampleA, NoteStyle.CUSTOM, previewPal, grid = false, selected = false)
                    NoteCard(sampleB, NoteStyle.CUSTOM, previewPal, grid = false, selected = false)
                }
            }
        }
        HorizontalDivider(color = scheme.outline)

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Section("Fond de la page") {
                Choices(
                    listOf("Couleur" to BgMode.COLOR, "Dégradé" to BgMode.GRADIENT, "Image" to BgMode.IMAGE),
                    t.bgMode,
                ) { v -> vm.updateCustom { it.copy(bgMode = v) } }
                when (t.bgMode) {
                    BgMode.COLOR -> ColorRow("Couleur du fond", t.bgColor1) { c -> vm.updateCustom { it.copy(bgColor1 = c) } }
                    BgMode.GRADIENT -> {
                        ColorRow("Couleur du haut", t.bgColor1) { c -> vm.updateCustom { it.copy(bgColor1 = c) } }
                        ColorRow("Couleur du bas", t.bgColor2) { c -> vm.updateCustom { it.copy(bgColor2 = c) } }
                    }
                    BgMode.IMAGE -> {
                        Label("Image (" + (if (CustomImages.themeBg != null) "choisie" else "aucune, couleur unie en attendant") + ")")
                        ImagePickRow(
                            CustomImages.themeBg != null,
                            { pickBg.launch("image/*") },
                            { vm.clearCustomImage(CustomImages.Slot.THEME_BG) },
                        )
                        SliderRow("Assombrir l'image", t.bgDim, 0f..0.8f, "${(t.bgDim * 100).roundToInt()} %") { v ->
                            vm.updateCustom { it.copy(bgDim = v) }
                        }
                        ColorRow("Couleur de secours", t.bgColor1) { c -> vm.updateCustom { it.copy(bgColor1 = c) } }
                    }
                }
            }

            Section("Cartes") {
                Choices(
                    listOf("Couleur" to CardMode.COLOR, "Image" to CardMode.IMAGE),
                    t.cardMode,
                ) { v -> vm.updateCustom { it.copy(cardMode = v) } }
                if (t.cardMode == CardMode.COLOR) {
                    ColorRow("Couleur des cartes", t.cardColor) { c -> vm.updateCustom { it.copy(cardColor = c) } }
                    SliderRow("Opacité", t.cardAlpha, 0f..1f, "${(t.cardAlpha * 100).roundToInt()} %") { v ->
                        vm.updateCustom { it.copy(cardAlpha = v) }
                    }
                } else {
                    Label("Image (" + (if (CustomImages.themeCard != null) "choisie" else "aucune, couleur unie en attendant") + ")")
                    ImagePickRow(
                        CustomImages.themeCard != null,
                        { pickCard.launch("image/*") },
                        { vm.clearCustomImage(CustomImages.Slot.THEME_CARD) },
                    )
                    SliderRow("Voile sombre (lisibilité du texte)", t.cardDim, 0f..0.85f, "${(t.cardDim * 100).roundToInt()} %") { v ->
                        vm.updateCustom { it.copy(cardDim = v) }
                    }
                }
                SliderRow("Arrondi des coins", t.cornerDp, 0f..32f, "${t.cornerDp.roundToInt()}") { v ->
                    vm.updateCustom { it.copy(cornerDp = v) }
                }
                SliderRow("Épaisseur du contour", t.borderDp, 0f..6f, "${(t.borderDp * 10).roundToInt() / 10f}") { v ->
                    vm.updateCustom { it.copy(borderDp = v) }
                }
                if (t.borderDp > 0.05f) {
                    ColorRow("Couleur du contour", t.borderColor) { c -> vm.updateCustom { it.copy(borderColor = c) } }
                }
                SwitchRow("Ombre sous les cartes", t.shadow) { v -> vm.updateCustom { it.copy(shadow = v) } }
                SwitchRow("Cartes légèrement penchées", t.tilt) { v -> vm.updateCustom { it.copy(tilt = v) } }
            }

            Section("Texte") {
                ColorRow("Couleur du texte", t.textColor) { c -> vm.updateCustom { it.copy(textColor = c) } }
                Label("Police")
                Choices(
                    listOf(
                        "Serif" to FontChoice.SERIF,
                        "Sans-serif" to FontChoice.SANS,
                        "Manuscrite" to FontChoice.CURSIVE,
                        "Machine" to FontChoice.MONO,
                    ),
                    t.font,
                ) { v -> vm.updateCustom { it.copy(font = v) } }
                SwitchRow("Titres en gras", t.bold) { v -> vm.updateCustom { it.copy(bold = v) } }
                SwitchRow("Titres en majuscules", t.upper) { v -> vm.updateCustom { it.copy(upper = v) } }
                SliderRow("Espacement des lettres", t.spacing, 0f..4f, "${(t.spacing * 10).roundToInt() / 10f}") { v ->
                    vm.updateCustom { it.copy(spacing = v) }
                }
                SwitchRow("Lueur néon autour du texte", t.glow) { v -> vm.updateCustom { it.copy(glow = v) } }
            }

            Section("Réinitialiser") {
                Hint("Remet les couleurs, les cartes et le texte à leur valeur d'origine. Vos images restent en place.")
                OutlinedButton(onClick = { vm.updateCustom { CustomTheme() } }, modifier = Modifier.fillMaxWidth()) {
                    Text("Réinitialiser le thème")
                }
            }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onChange: (Float) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(label, modifier = Modifier.weight(1f), fontSize = 14.sp, color = scheme.onBackground)
            Text(valueText, fontSize = 13.sp, color = scheme.onSurfaceVariant)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

@Composable
internal fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ColorRow(label: String, color: Int, onChange: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, modifier = Modifier.weight(1f), fontSize = 14.sp, color = scheme.onBackground)
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(Color(color)).border(1.dp, scheme.outline, CircleShape),
            )
            Text(if (open) "  ▲" else "  ▼", fontSize = 12.sp, color = scheme.onSurfaceVariant)
        }
        if (open) ColorPanel(color, onChange)
    }
}

@Composable
private fun ColorPanel(color: Int, onChange: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(color, it) }
    // Quand la couleur est grise ou noire, la teinte n'est plus déductible de la couleur : on la mémorise.
    var savedHue by remember { mutableFloatStateOf(hsv[0]) }
    if (hsv[1] > 0.02f && hsv[2] > 0.02f) savedHue = hsv[0]
    hsv[0] = savedHue
    val alpha = android.graphics.Color.alpha(color)
    fun fromHsv(h: Float, s: Float, v: Float, a: Int): Int =
        android.graphics.Color.HSVToColor(a, floatArrayOf(h, s, v))

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SwatchPalette.chunked(7).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                line.forEach { c ->
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(1.dp, scheme.outline, CircleShape)
                            .clickable { onChange((c and 0x00FFFFFF) or (alpha shl 24)) },
                    )
                }
            }
        }
        SliderRow("Teinte", hsv[0], 0f..360f, "${hsv[0].roundToInt()}°") { v -> savedHue = v; onChange(fromHsv(v, hsv[1], hsv[2], alpha)) }
        SliderRow("Saturation", hsv[1], 0f..1f, "${(hsv[1] * 100).roundToInt()} %") { v -> onChange(fromHsv(hsv[0], v, hsv[2], alpha)) }
        SliderRow("Luminosité", hsv[2], 0f..1f, "${(hsv[2] * 100).roundToInt()} %") { v -> onChange(fromHsv(hsv[0], hsv[1], v, alpha)) }
        SliderRow("Opacité de la couleur", alpha / 255f, 0f..1f, "${(alpha / 255f * 100).roundToInt()} %") { v ->
            onChange(fromHsv(hsv[0], hsv[1], hsv[2], (v * 255).roundToInt()))
        }
    }
}
