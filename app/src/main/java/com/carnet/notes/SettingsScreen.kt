package com.carnet.notes

import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import kotlin.math.roundToInt

private val SettingsTabs = listOf("Général", "Apparence", "Fonctions", "Données", "À propos")

@Composable
fun SettingsScreen(
    vm: NotesViewModel,
    onBack: () -> Unit,
    onImport: () -> Unit,
    onExportAll: () -> Unit,
    onShareAll: () -> Unit,
    onEditTheme: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize().background(scheme.background).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = scheme.onBackground)
            }
            Text("Paramètres", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = scheme.onBackground)
        }
        ScrollableTabRow(
            selectedTabIndex = tab,
            edgePadding = 8.dp,
            containerColor = scheme.background,
            contentColor = scheme.primary,
        ) {
            SettingsTabs.forEachIndexed { i, label ->
                Tab(
                    selected = tab == i,
                    onClick = { tab = i },
                    text = { Text(label, maxLines = 1, fontWeight = FontWeight.SemiBold) },
                )
            }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            when (tab) {
                0 -> GeneralTab(vm)
                1 -> AppearanceTab(vm, onEditTheme)
                2 -> FeaturesTab(vm)
                3 -> DataTab(vm, onImport, onExportAll, onShareAll)
                else -> AboutContent()
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Onglet Général                                                     */
/* ------------------------------------------------------------------ */

@Composable
private fun GeneralTab(vm: NotesViewModel) {
    val s = vm.settings
    val scheme = MaterialTheme.colorScheme
    var scale by remember { mutableStateOf(s.textScale) }

    Section("Thème de l'application") {
        Choices(
            listOf("Automatique" to ThemeMode.SYSTEM, "Clair" to ThemeMode.LIGHT, "Sombre" to ThemeMode.DARK),
            s.themeMode,
        ) { v -> vm.updateSettings { it.copy(themeMode = v) } }
        Hint("Automatique suit le réglage clair ou sombre de votre téléphone.")
    }

    Section("Taille du texte : ${(scale * 100).roundToInt()} %") {
        Slider(
            value = scale,
            onValueChange = { scale = it },
            onValueChangeFinished = { vm.updateSettings { it.copy(textScale = scale) } },
            valueRange = 0.8f..1.6f,
            steps = 7,
        )
        Text("Exemple : les notes s'affichent avec cette taille.", color = scheme.onSurfaceVariant, fontSize = 16.sp)
    }

    Section("Tri des notes") {
        Choices(
            listOf(
                "Dernière modification" to SortMode.MODIFIED,
                "Date de création" to SortMode.CREATED,
                "Titre A → Z" to SortMode.TITLE,
            ),
            s.sort,
        ) { v -> vm.updateSettings { it.copy(sort = v) } }
        Hint("Les notes épinglées restent toujours en haut.")
    }

    Section("Disposition") {
        Choices(
            listOf("Liste" to LayoutMode.LIST, "Grille" to LayoutMode.GRID),
            s.layout,
        ) { v -> vm.updateSettings { it.copy(layout = v) } }
    }
}

/* ------------------------------------------------------------------ */
/* Onglet Apparence                                                   */
/* ------------------------------------------------------------------ */

private val StyleOptions: List<Triple<NoteStyle, String, String>> = listOf(
    Triple(NoteStyle.CLASSIC, "Classique", "Cartes sobres, titres en serif"),
    Triple(NoteStyle.POSTIT, "Post-it", "Notes colorées légèrement inclinées"),
    Triple(NoteStyle.BOARD, "Tableau", "Craie sur tableau noir ou vert"),
    Triple(NoteStyle.WHITEBOARD, "Ardoise blanche", "Feutre sur tableau blanc"),
    Triple(NoteStyle.PARCHMENT, "Parchemin japonais", "Rouleaux, encre de Chine"),
    Triple(NoteStyle.PAPYRUS, "Papyrus égyptien", "Rouleaux déchirés, capitales à l'encre"),
    Triple(NoteStyle.TABLET, "Tablette tactile", "Écran sombre, texte néon"),
    Triple(NoteStyle.KRAFT, "Papier kraft", "Étiquettes cartonnées au marqueur"),
    Triple(NoteStyle.LINED, "Cahier à lignes", "Page quadrillée, écriture à la plume"),
    Triple(NoteStyle.CUSTOM, "Personnalisé", "Votre thème, avec vos couleurs et vos images"),
)

@Composable
private fun AppearanceTab(vm: NotesViewModel, onEditTheme: () -> Unit) {
    val s = vm.settings
    val pickBg = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.setCustomImage(uri, CustomImages.Slot.TABLET_BG)
    }
    val pickCard = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.setCustomImage(uri, CustomImages.Slot.TABLET_CARD)
    }

    Section("Aperçu") { StylePreview(s) }

    Section("Style des notes à l'accueil") {
        StyleOptions.forEach { (style, name, desc) ->
            StyleOption(name, desc, s.style == style) { vm.updateSettings { it.copy(style = style) } }
        }
    }

    when (s.style) {
        NoteStyle.BOARD -> Section("Réglages du tableau") {
            Label("Couleur du tableau")
            Choices(listOf("Noir" to false, "Vert" to true), s.boardGreen) { v -> vm.updateSettings { it.copy(boardGreen = v) } }
            Label("Couleur de la craie")
            ColorDots(ChalkColors, s.chalkIndex) { i -> vm.updateSettings { it.copy(chalkIndex = i) } }
        }
        NoteStyle.WHITEBOARD -> Section("Réglages de l'ardoise") {
            Label("Couleur du feutre")
            ColorDots(MarkerColors, s.markerIndex) { i -> vm.updateSettings { it.copy(markerIndex = i) } }
        }
        NoteStyle.PARCHMENT, NoteStyle.PAPYRUS, NoteStyle.KRAFT, NoteStyle.LINED -> Section("Réglages de l'écriture") {
            Label(if (s.style == NoteStyle.PARCHMENT) "Couleur de l'encre de Chine" else "Couleur de l'encre")
            ColorDots(InkColors, s.inkIndex) { i -> vm.updateSettings { it.copy(inkIndex = i) } }
        }
        NoteStyle.TABLET -> Section("Réglages de la tablette") {
            Label("Couleur de la lueur")
            ColorDots(GlowColors, s.glowIndex) { i -> vm.updateSettings { it.copy(glowIndex = i) } }
            Label("Image de fond (" + (if (CustomImages.bg != null) "personnalisée" else "par défaut") + ")")
            ImagePickRow(CustomImages.bg != null, { pickBg.launch("image/*") }, { vm.clearCustomImage(CustomImages.Slot.TABLET_BG) })
            Label("Image des cartes (" + (if (CustomImages.card != null) "personnalisée" else "par défaut") + ")")
            ImagePickRow(CustomImages.card != null, { pickCard.launch("image/*") }, { vm.clearCustomImage(CustomImages.Slot.TABLET_CARD) })
        }
        NoteStyle.CUSTOM -> Section("Votre thème") {
            Hint("Choisissez vos couleurs, vos polices et vos propres images pour le fond et les cartes.")
            OutlinedButton(onClick = onEditTheme, modifier = Modifier.fillMaxWidth()) { Text("Personnaliser mon thème") }
        }
        else -> {}
    }
}

/* ------------------------------------------------------------------ */
/* Onglet Fonctions                                                   */
/* ------------------------------------------------------------------ */

@Composable
private fun FeaturesTab(vm: NotesViewModel) {
    val s = vm.settings
    Hint("Tout est désactivé par défaut. Activez seulement ce dont vous avez besoin.")

    Section("Dossiers imbriqués") {
        SwitchRow("Activer les sous-dossiers", s.nestedFolders) { v -> vm.updateSettings { it.copy(nestedFolders = v) } }
        Hint("Permet de créer des sous-dossiers. Un dossier affiche alors aussi les notes de ses sous-dossiers, et la recherche en tient compte.")
    }

    Section("Images dans les notes") {
        SwitchRow("Activer l'ajout d'images", s.imagesEnabled) { v -> vm.updateSettings { it.copy(imagesEnabled = v) } }
        Hint("Ajoute un bouton « Image » dans l'éditeur. Les images sont copiées dans l'application et affichées dans l'aperçu.")
    }

    Section("Widget d'écran d'accueil") {
        Hint("Facultatif : appuyez longuement sur l'écran d'accueil de votre téléphone, choisissez « Widgets » puis « Notes ». Il liste vos notes récentes et propose un bouton + pour en créer une.")
    }
}

/* ------------------------------------------------------------------ */
/* Onglet Données                                                     */
/* ------------------------------------------------------------------ */

@Composable
private fun DataTab(vm: NotesViewModel, onImport: () -> Unit, onExportAll: () -> Unit, onShareAll: () -> Unit) {
    val s = vm.settings
    val scheme = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val pickBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.setBackupFolder(uri)
    }

    Section("Sauvegarde automatique") {
        SwitchRow("Activer la sauvegarde automatique", s.autoBackup) { v -> vm.updateSettings { it.copy(autoBackup = v) } }
        Hint("Copie vos notes en fichiers .md dans un dossier de votre choix (téléphone, carte SD ou dossier d'une application de cloud), quelques secondes après chaque modification.")
        if (s.autoBackup) {
            val folderName = remember(s.backupUri) {
                if (s.backupUri.isBlank()) null
                else runCatching { DocumentFile.fromTreeUri(ctx, Uri.parse(s.backupUri))?.name }.getOrNull()
            }
            Text(
                if (s.backupUri.isBlank()) "Aucun dossier choisi : la sauvegarde est en attente."
                else "Dossier : " + (folderName ?: "choisi") +
                    if (s.lastBackup > 0) "\nDernière sauvegarde : " + formatReminder(s.lastBackup) else "",
                color = scheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            )
            OutlinedButton(onClick = { pickBackup.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (s.backupUri.isBlank()) "Choisir le dossier" else "Changer de dossier")
            }
            if (s.backupUri.isNotBlank()) {
                OutlinedButton(onClick = { vm.backupNow() }, modifier = Modifier.fillMaxWidth()) { Text("Sauvegarder maintenant") }
            }
        }
    }

    Section("Mes notes") {
        OutlinedButton(onClick = onShareAll, modifier = Modifier.fillMaxWidth()) { Text("Tout partager") }
        OutlinedButton(onClick = onExportAll, modifier = Modifier.fillMaxWidth()) { Text("Tout exporter en .md") }
        OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth()) { Text("Importer des fichiers") }
        Hint("Le partage et l'export ne contiennent pas les images des notes.")
    }

    if (Build.VERSION.SDK_INT >= 31) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        if (!am.canScheduleExactAlarms()) {
            Section("Rappels") {
                Hint("Pour que les rappels sonnent à la minute près, autorisez les alarmes précises. Sans cela, ils peuvent être retardés de quelques minutes.")
                OutlinedButton(onClick = {
                    ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
                }) { Text("Autoriser les alarmes précises") }
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Éléments communs                                                   */
/* ------------------------------------------------------------------ */

@Composable
internal fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            title,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onBackground,
        )
        content()
    }
}

@Composable
internal fun Label(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
internal fun Hint(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
}

@Composable
internal fun <T> Choices(options: List<Pair<String, T>>, selected: T, onSelect: (T) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (label, value) ->
            val on = value == selected
            val shape = RoundedCornerShape(20.dp)
            Box(
                Modifier
                    .clip(shape)
                    .background(if (on) scheme.primary else scheme.surface)
                    .border(1.dp, if (on) scheme.primary else scheme.outline, shape)
                    .clickable { onSelect(value) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    label,
                    color = if (on) scheme.onPrimary else scheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun StyleOption(name: String, description: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) scheme.primaryContainer else scheme.surface)
            .border(1.dp, if (selected) scheme.primary else scheme.outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(Modifier.padding(start = 12.dp)) {
            Text(name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = scheme.onSurface)
            Text(description, fontSize = 12.sp, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ColorDots(options: List<ColorOption>, selected: Int, onSelect: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        options.forEachIndexed { i, o ->
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(o.color)
                    .border(if (i == selected) 3.dp else 1.dp, if (i == selected) scheme.primary else scheme.outline, CircleShape)
                    .clickable { onSelect(i) },
            )
        }
    }
}

@Composable
private fun StylePreview(s: AppSettings) {
    val pal = rememberHomePalette(s)
    val now = remember { System.currentTimeMillis() }
    val a = remember { Note("apercu-a", "Courses", "Pain, lait, œufs", true, now, now) }
    val b = remember { Note("apercu-b", "Idées week-end", "Randonnée samedi matin", false, now, now, null, now + 3_600_000L) }
    BoardSurface(pal, Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)), showImage = true) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NoteCard(a, s.style, pal, grid = false, selected = false)
            NoteCard(b, s.style, pal, grid = false, selected = false)
        }
    }
}

@Composable
internal fun ImagePickRow(hasCustom: Boolean, onPick: () -> Unit, onReset: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onPick) { Text("Choisir une image") }
        if (hasCustom) TextButton(onClick = onReset) { Text("Rétablir") }
    }
}
