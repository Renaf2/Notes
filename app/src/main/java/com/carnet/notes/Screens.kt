package com.carnet.notes

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.paint
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@Composable
fun CarnetApp(vm: NotesViewModel) {
    val ctx = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val snackbar = remember { SnackbarHostState() }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showThemeEditor by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(vm.message) {
        vm.message?.let {
            snackbar.showSnackbar(it)
            vm.message = null
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        vm.importUris(uris)
    }
    val exportAllLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.exportAll(uri)
    }
    val exportOneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val id = vm.openId
        if (uri != null && id != null) vm.exportOne(id, uri)
    }

    val note = vm.current
    BackHandler(enabled = note != null) { vm.close() }
    BackHandler(enabled = note == null && showSettings && showThemeEditor) { showThemeEditor = false }
    BackHandler(enabled = note == null && showSettings && !showThemeEditor) { showSettings = false }
    BackHandler(enabled = note == null && !showSettings && vm.selected.isNotEmpty()) { vm.clearSelection() }

    val pal = rememberHomePalette(vm.settings)
    val outer = when {
        note != null -> scheme.surface
        showSettings -> scheme.background
        else -> pal.outer
    }
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val c = WindowCompat.getInsetsController(window, view)
        val light = outer.luminance() > 0.5f
        c.isAppearanceLightStatusBars = light
        c.isAppearanceLightNavigationBars = light
    }

    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * vm.settings.textScale)
    ) {
        Box(Modifier.fillMaxSize().background(outer)) {
            when {
                note != null -> EditorScreen(
                    vm = vm,
                    note = note,
                    snackbar = snackbar,
                    onExport = {
                        exportOneLauncher.launch(NoteStore.slug(note.title.ifBlank { previewOf(note.body) }) + ".md")
                    },
                    onShare = { Share.shareNotes(ctx, listOf(note)) },
                )
                showSettings && showThemeEditor -> ThemeEditorScreen(vm, onBack = { showThemeEditor = false })
                showSettings -> SettingsScreen(
                    vm = vm,
                    onBack = { showSettings = false },
                    onEditTheme = { showThemeEditor = true },
                    onImport = { importLauncher.launch(arrayOf("*/*")) },
                    onExportAll = { exportAllLauncher.launch(null) },
                    onShareAll = { Share.shareNotes(ctx, vm.notes) },
                )
                else -> ListScreen(
                    vm = vm,
                    pal = pal,
                    snackbar = snackbar,
                    onSettings = { showSettings = true },
                    onImport = { importLauncher.launch(arrayOf("*/*")) },
                    onExportAll = { exportAllLauncher.launch(null) },
                    onShare = { list -> Share.shareNotes(ctx, list) },
                )
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Accueil                                                            */
/* ------------------------------------------------------------------ */

private sealed interface FolderDialog {
    data object New : FolderDialog
    data class Rename(val folder: Folder) : FolderDialog
}

@Composable
private fun ListScreen(
    vm: NotesViewModel,
    pal: HomePalette,
    snackbar: SnackbarHostState,
    onSettings: () -> Unit,
    onImport: () -> Unit,
    onExportAll: () -> Unit,
    onShare: (List<Note>) -> Unit,
) {
    val s = vm.settings
    val scheme = MaterialTheme.colorScheme
    // Recalculé seulement quand la liste, la recherche, le dossier ou le tri changent
    val shown = remember(vm.notes, vm.folders, vm.query, vm.folderFilter, s.sort, s.nestedFolders) { vm.visibleNotes() }
    val pinned = remember(shown) { shown.filter { it.pinned } }
    val others = remember(shown) { shown.filter { !it.pinned } }
    val grid = s.layout == LayoutMode.GRID
    val selecting = vm.selected.isNotEmpty()

    var menu by remember { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }
    // Ouvre le clavier dès que la loupe est touchée
    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            withFrameNanos { }  // attend que le champ soit affiché
            runCatching { searchFocus.requestFocus() }
        }
    }
    var folderDialog by remember { mutableStateOf<FolderDialog?>(null) }
    var confirmFolderDelete by remember { mutableStateOf(false) }
    var confirmDeleteSelection by remember { mutableStateOf(false) }

    // Parchemin et papyrus : l'image couvre toute la page, y compris sous la barre d'état.
    val bgPainter = pal.backgroundPainter()

    Scaffold(
        modifier = when {
            bgPainter != null -> Modifier
                .paint(bgPainter, sizeToIntrinsics = false, contentScale = ContentScale.Crop)
                .background(Color.Black.copy(alpha = pal.bgDim))
            pal.bgBrush != null -> Modifier.background(pal.bgBrush)
            pal.pageDraw != null -> Modifier.background(pal.bg).drawBehind(pal.pageDraw)
            else -> Modifier
        },
        containerColor = if (bgPainter != null || pal.bgBrush != null || pal.pageDraw != null) Color.Transparent else pal.outer,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (!selecting) {
                ExtendedFloatingActionButton(
                    onClick = { vm.create() },
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Nouvelle note", fontWeight = FontWeight.SemiBold) },
                )
            }
        },
    ) { padding ->
        BoardSurface(pal, Modifier.fillMaxSize().padding(padding)) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (grid) 2 else 1),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    if (selecting) {
                        SelectionBar(
                            vm = vm,
                            pal = pal,
                            onShare = { onShare(vm.notes.filter { it.id in vm.selected }) },
                            onDelete = { confirmDeleteSelection = true },
                        )
                    } else {
                        Column(Modifier.padding(horizontal = 4.dp).padding(top = 12.dp)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Notes",
                                        fontFamily = pal.titleFont,
                                        fontWeight = if (pal.titleWeight == FontWeight.Normal) pal.titleWeight else FontWeight.Black,
                                        fontSize = pal.titleSize,
                                        color = pal.title,
                                    )
                                    val n = vm.notes.size
                                    Text(if (n > 1) "$n notes" else "$n note", color = pal.sub, fontSize = 13.sp)
                                }
                                IconButton(onClick = { searchOpen = true }) {
                                    Icon(Icons.Default.Search, contentDescription = "Rechercher", tint = pal.sub)
                                }
                                IconButton(onClick = onSettings) {
                                    Icon(Icons.Default.Settings, contentDescription = "Paramètres", tint = pal.sub)
                                }
                                Box {
                                    IconButton(onClick = { menu = true }) {
                                        Icon(Icons.Default.MoreVert, contentDescription = "Plus d'actions", tint = pal.sub)
                                    }
                                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                        DropdownMenuItem(text = { Text("Tout partager") }, onClick = { menu = false; onShare(vm.notes) })
                                        DropdownMenuItem(text = { Text("Tout exporter en .md") }, onClick = { menu = false; onExportAll() })
                                        DropdownMenuItem(text = { Text("Importer des fichiers") }, onClick = { menu = false; onImport() })
                                    }
                                }
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (searchOpen || vm.query.isNotBlank()) OutlinedTextField(
                            value = vm.query,
                            onValueChange = { vm.query = it },
                            modifier = Modifier.fillMaxWidth().focusRequester(searchFocus),
                            singleLine = true,
                            placeholder = { Text("Rechercher une note") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { vm.query = ""; searchOpen = false }) {
                                    Icon(Icons.Default.Close, contentDescription = "Fermer la recherche")
                                }
                            },
                            shape = RoundedCornerShape(50),
                            colors = TextFieldDefaults.colors(
                                focusedTextColor = pal.title,
                                unfocusedTextColor = pal.title,
                                focusedContainerColor = pal.field,
                                unfocusedContainerColor = pal.field,
                                focusedIndicatorColor = pal.accent,
                                unfocusedIndicatorColor = pal.sub.copy(alpha = 0.5f),
                                focusedPlaceholderColor = pal.sub,
                                unfocusedPlaceholderColor = pal.sub,
                                focusedLeadingIconColor = pal.sub,
                                unfocusedLeadingIconColor = pal.sub,
                                focusedTrailingIconColor = pal.sub,
                                unfocusedTrailingIconColor = pal.sub,
                                cursorColor = pal.accent,
                            ),
                        )
                        FolderBar(
                            vm = vm,
                            pal = pal,
                            onNew = { folderDialog = FolderDialog.New },
                            onRename = { f -> folderDialog = FolderDialog.Rename(f) },
                            onDelete = { confirmFolderDelete = true },
                        )
                    }
                }

                if (shown.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                if (vm.query.isBlank()) "Rien ici pour l'instant" else "Aucun résultat",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = pal.title,
                            )
                            Text(
                                if (vm.query.isBlank()) "Touchez « Nouvelle note » pour commencer." else "Essayez un autre mot.",
                                color = pal.sub,
                            )
                        }
                    }
                }

                val both = pinned.isNotEmpty() && others.isNotEmpty()
                if (both) item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel("Épinglées", pal) }
                items(pinned, key = { it.id }) { n ->
                    NoteCard(n, s.style, pal, grid, n.id in vm.selected,
                        onClick = { if (selecting) vm.toggleSelect(n.id) else vm.open(n.id) },
                        onLong = { vm.toggleSelect(n.id) })
                }
                if (both) item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel("Notes", pal) }
                items(others, key = { it.id }) { n ->
                    NoteCard(n, s.style, pal, grid, n.id in vm.selected,
                        onClick = { if (selecting) vm.toggleSelect(n.id) else vm.open(n.id) },
                        onLong = { vm.toggleSelect(n.id) })
                }
            }
        }
    }

    when (val d = folderDialog) {
        FolderDialog.New -> TextInputDialog(
            title = "Nouveau dossier", initial = "", confirm = "Créer",
            onConfirm = { vm.addFolder(it); folderDialog = null },
            onDismiss = { folderDialog = null },
        )
        is FolderDialog.Rename -> TextInputDialog(
            title = "Renommer le dossier", initial = d.folder.name, confirm = "Renommer",
            onConfirm = { vm.renameFolder(d.folder.id, it); folderDialog = null },
            onDismiss = { folderDialog = null },
        )
        null -> {}
    }

    if (confirmFolderDelete) {
        val f = vm.folders.firstOrNull { it.id == vm.folderFilter }
        if (f != null) {
            AlertDialog(
                onDismissRequest = { confirmFolderDelete = false },
                title = { Text("Supprimer le dossier « ${f.name} » ?") },
                text = {
                    Text(
                        if (s.nestedFolders) "Les notes et sous-dossiers qu'il contient sont conservés et remontent d'un niveau."
                        else "Les notes qu'il contient sont conservées, sans dossier."
                    )
                },
                confirmButton = {
                    TextButton(onClick = { confirmFolderDelete = false; vm.deleteFolder(f.id) }) {
                        Text("Supprimer", color = scheme.error)
                    }
                },
                dismissButton = { TextButton(onClick = { confirmFolderDelete = false }) { Text("Annuler") } },
            )
        } else {
            confirmFolderDelete = false
        }
    }

    if (confirmDeleteSelection) {
        val count = vm.selected.size
        AlertDialog(
            onDismissRequest = { confirmDeleteSelection = false },
            title = { Text(if (count > 1) "Supprimer $count notes ?" else "Supprimer cette note ?") },
            text = { Text("Elles seront effacées de ce téléphone. Cette action est définitive.") },
            confirmButton = {
                TextButton(onClick = { confirmDeleteSelection = false; vm.deleteMany(vm.selected) }) {
                    Text("Supprimer", color = scheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteSelection = false }) { Text("Annuler") } },
        )
    }
}

@Composable
private fun SectionLabel(text: String, pal: HomePalette) {
    Text(
        text.uppercase(),
        modifier = Modifier.padding(start = 6.dp, top = 10.dp, bottom = 2.dp),
        color = pal.sub,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp,
    )
}

@Composable
private fun SelectionBar(vm: NotesViewModel, pal: HomePalette, onShare: () -> Unit, onDelete: () -> Unit) {
    var moveMenu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { vm.clearSelection() }) {
            Icon(Icons.Default.Close, contentDescription = "Annuler la sélection", tint = pal.title)
        }
        val n = vm.selected.size
        Text(
            if (n > 1) "$n sélectionnées" else "$n sélectionnée",
            modifier = Modifier.weight(1f),
            color = pal.title,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
        )
        Box {
            TextButton(onClick = { moveMenu = true }) { Text("Dossier", color = pal.title) }
            DropdownMenu(expanded = moveMenu, onDismissRequest = { moveMenu = false }) {
                DropdownMenuItem(
                    text = { Text("Aucun dossier") },
                    onClick = { moveMenu = false; vm.moveNotes(vm.selected, null) },
                )
                vm.folders.forEach { f ->
                    DropdownMenuItem(
                        text = { Text(vm.folderPath(f.id)) },
                        onClick = { moveMenu = false; vm.moveNotes(vm.selected, f.id) },
                    )
                }
            }
        }
        IconButton(onClick = onShare) {
            Icon(Icons.Default.Share, contentDescription = "Partager", tint = pal.title)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Supprimer", tint = pal.title)
        }
    }
}

@Composable
private fun FolderBar(
    vm: NotesViewModel,
    pal: HomePalette,
    onNew: () -> Unit,
    onRename: (Folder) -> Unit,
    onDelete: () -> Unit,
) {
    val filter = vm.folderFilter
    val nested = vm.settings.nestedFolders
    val activeFolder = vm.folders.firstOrNull { it.id == filter }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (nested && activeFolder != null) {
            // Dans un dossier : retour au niveau du dessus, chemin courant, sous-dossiers
            val parentId = vm.parentFolderId(activeFolder.id)
            item {
                FolderChip("↑ " + (parentId?.let { vm.folderName(it) } ?: "Toutes"), false, pal) { vm.folderFilter = parentId }
            }
            item { FolderChip(vm.folderPath(activeFolder.id), true, pal) { } }
            items(vm.childFolders(activeFolder.id), key = { it.id }) { f ->
                FolderChip(f.name, false, pal) { vm.folderFilter = f.id }
            }
            item { FolderChip("+ Sous-dossier", false, pal, onClick = onNew) }
        } else {
            item { FolderChip("Toutes", filter == null, pal) { vm.folderFilter = null } }
            item { FolderChip("Sans dossier", filter == NotesViewModel.NO_FOLDER, pal) { vm.folderFilter = NotesViewModel.NO_FOLDER } }
            items(vm.childFolders(null), key = { it.id }) { f ->
                FolderChip(f.name, filter == f.id, pal) { vm.folderFilter = f.id }
            }
            item { FolderChip("+ Dossier", false, pal, onClick = onNew) }
        }
        if (activeFolder != null) {
            item { FolderChip("Renommer", false, pal, plain = true) { onRename(activeFolder) } }
            item { FolderChip("Supprimer", false, pal, plain = true, onClick = onDelete) }
        }
    }
}

@Composable
private fun FolderChip(label: String, selected: Boolean, pal: HomePalette, plain: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier
            .clip(shape)
            .background(if (selected) pal.accent else Color.Transparent)
            .then(if (plain) Modifier else Modifier.border(1.dp, if (selected) pal.accent else pal.sub.copy(alpha = 0.6f), shape))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            label,
            color = if (selected) pal.onAccent else if (plain) pal.sub else pal.title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun TextInputDialog(
    title: String,
    initial: String,
    confirm: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var v by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = v,
                onValueChange = { v = it },
                singleLine = true,
                placeholder = { Text("Nom du dossier") },
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(v) }, enabled = v.isNotBlank()) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

/* ------------------------------------------------------------------ */
/* Éditeur                                                            */
/* ------------------------------------------------------------------ */

private fun wrapSelection(v: TextFieldValue, before: String, after: String, placeholder: String): TextFieldValue {
    val s = v.selection.min
    val e = v.selection.max
    val chosen = if (s == e) placeholder else v.text.substring(s, e)
    val text = v.text.substring(0, s) + before + chosen + after + v.text.substring(e)
    return TextFieldValue(text, TextRange(s + before.length, s + before.length + chosen.length))
}

private fun prefixLines(v: TextFieldValue, prefix: String): TextFieldValue {
    val s = v.selection.min
    val e = v.selection.max
    val a = if (s == 0) 0 else v.text.lastIndexOf('\n', s - 1) + 1
    var b = v.text.indexOf('\n', e)
    if (b == -1) b = v.text.length
    val block = v.text.substring(a, b).split("\n").joinToString("\n") { prefix + it }
    val text = v.text.substring(0, a) + block + v.text.substring(b)
    return TextFieldValue(text, TextRange(a + block.length))
}

@Composable
private fun EditorScreen(
    vm: NotesViewModel,
    note: Note,
    snackbar: SnackbarHostState,
    onExport: () -> Unit,
    onShare: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val id = note.id
    var title by remember(id) { mutableStateOf(note.title) }
    var body by remember(id) { mutableStateOf(TextFieldValue(note.body)) }
    var preview by rememberSaveable(id) { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showReminder by remember { mutableStateOf(false) }
    var shareMenu by remember { mutableStateOf(false) }
    var folderMenu by remember { mutableStateOf(false) }
    val bodyFocus = remember { FocusRequester() }
    val titleFocus = remember { FocusRequester() }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            vm.addAttachment(id, uri) { name ->
                val start = body.selection.min
                val insert = "\n![image](attachments/$name)\n"
                val text = body.text.substring(0, start) + insert + body.text.substring(body.selection.max)
                body = TextFieldValue(text, TextRange(start + insert.length))
                vm.update(id, body = body.text)
            }
        }
    }
    fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(id) {
        if (note.title.isBlank() && note.body.isBlank()) titleFocus.requestFocus()
    }

    Scaffold(
        containerColor = scheme.surface,
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier.systemBarsPadding().imePadding(),
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // Barre du haut
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { vm.close() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour à la liste")
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { vm.togglePin(id) }) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = if (note.pinned) "Désépingler" else "Épingler",
                        tint = if (note.pinned) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                }
                IconButton(onClick = { askNotificationPermission(); showReminder = true }) {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = "Rappel",
                        tint = if (note.reminderAt > 0) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                }
                Box {
                    IconButton(onClick = { shareMenu = true }) {
                        Icon(Icons.Default.Share, contentDescription = "Partager ou exporter", tint = scheme.onSurfaceVariant)
                    }
                    DropdownMenu(expanded = shareMenu, onDismissRequest = { shareMenu = false }) {
                        DropdownMenuItem(text = { Text("Partager la note") }, onClick = { shareMenu = false; vm.flush(); onShare() })
                        DropdownMenuItem(text = { Text("Enregistrer en .md") }, onClick = { shareMenu = false; onExport() })
                    }
                }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Supprimer la note", tint = scheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(color = scheme.outline)

            // Mode, dossier, rappel
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.background(scheme.surfaceVariant, RoundedCornerShape(10.dp)).padding(3.dp),
                ) {
                    ModeChip("Écrire", !preview) { preview = false }
                    ModeChip("Aperçu", preview) { preview = true }
                }
                Box {
                    InfoChip("Dossier : " + (note.folderId?.let { vm.folderPath(it) }?.ifBlank { null } ?: "aucun") + " ▾") { folderMenu = true }
                    DropdownMenu(expanded = folderMenu, onDismissRequest = { folderMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Aucun dossier") },
                            onClick = { folderMenu = false; vm.moveNotes(listOf(id), null) },
                        )
                        vm.folders.forEach { f ->
                            DropdownMenuItem(
                                text = { Text(vm.folderPath(f.id)) },
                                onClick = { folderMenu = false; vm.moveNotes(listOf(id), f.id) },
                            )
                        }
                    }
                }
                InfoChip(
                    if (note.reminderAt > 0) {
                        "Rappel : " + formatReminder(note.reminderAt) + if (note.reminderAt < System.currentTimeMillis()) " (passé)" else ""
                    } else "Ajouter un rappel"
                ) { askNotificationPermission(); showReminder = true }
            }

            // Titre
            BasicTextField(
                value = title,
                onValueChange = { title = it; vm.update(id, title = it) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 4.dp).focusRequester(titleFocus),
                textStyle = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    color = scheme.onSurface,
                ),
                cursorBrush = SolidColor(scheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { bodyFocus.requestFocus() }),
                decorationBox = { inner ->
                    Box {
                        if (title.isEmpty()) {
                            Text(
                                "Titre",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp,
                                color = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        inner()
                    }
                },
            )

            // Corps
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (preview) {
                    if (body.text.isBlank()) {
                        Text("Cette note est vide.", Modifier.padding(20.dp), color = scheme.onSurfaceVariant)
                    } else {
                        MarkdownView(
                            body = body.text,
                            onToggleTask = { line, done ->
                                val lines = body.text.split("\n").toMutableList()
                                if (line in lines.indices) {
                                    lines[line] = lines[line].replaceFirst(Regex("\\[[ xX]]"), if (done) "[x]" else "[ ]")
                                    val text = lines.joinToString("\n")
                                    body = TextFieldValue(text, body.selection)
                                    vm.update(id, body = text)
                                }
                            },
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 8.dp)
                                .padding(bottom = 32.dp),
                        )
                    }
                } else {
                    BasicTextField(
                        value = body,
                        onValueChange = { body = it; vm.update(id, body = it.text) },
                        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp).focusRequester(bodyFocus),
                        textStyle = TextStyle(fontSize = 17.sp, lineHeight = 27.sp, color = scheme.onSurface),
                        cursorBrush = SolidColor(scheme.primary),
                        decorationBox = { inner ->
                            Box {
                                if (body.text.isEmpty()) {
                                    Text(
                                        "Écrivez ici. Le Markdown est pris en charge.",
                                        fontSize = 17.sp,
                                        color = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }
            }

            // Barre de mise en forme
            if (!preview) {
                HorizontalDivider(color = scheme.outline)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceVariant)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp),
                ) {
                    fun apply(f: (TextFieldValue) -> TextFieldValue) {
                        body = f(body)
                        vm.update(id, body = body.text)
                    }
                    ToolButton("H") { apply { prefixLines(it, "## ") } }
                    ToolButton("Gras", bold = true) { apply { wrapSelection(it, "**", "**", "texte") } }
                    ToolButton("Italique", italic = true) { apply { wrapSelection(it, "*", "*", "texte") } }
                    ToolButton("• Liste") { apply { prefixLines(it, "- ") } }
                    ToolButton("☐ Tâche") { apply { prefixLines(it, "- [ ] ") } }
                    ToolButton("❝") { apply { prefixLines(it, "> ") } }
                    ToolButton("</>") { apply { wrapSelection(it, "`", "`", "code") } }
                    ToolButton("Lien") { apply { wrapSelection(it, "[", "](https://)", "texte du lien") } }
                    if (vm.settings.imagesEnabled) ToolButton("Image") { pickImage.launch("image/*") }
                }
            }

            // Pied
            val words = body.text.trim().let { if (it.isEmpty()) 0 else it.split(Regex("\\s+")).size }
            Text(
                if (words > 1) "$words mots" else "$words mot",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                color = scheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Supprimer cette note ?") },
            text = { Text("Elle sera effacée de ce téléphone. Cette action est définitive.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.delete(id) }) {
                    Text("Supprimer", color = scheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Annuler") } },
        )
    }

    if (showReminder) {
        ReminderDialog(
            initial = note.reminderAt,
            onSet = { showReminder = false; vm.setReminder(id, it) },
            onClear = { showReminder = false; vm.setReminder(id, 0L) },
            onDismiss = { showReminder = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderDialog(
    initial: Long,
    onSet: (Long) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val start: LocalDateTime = if (initial > System.currentTimeMillis()) {
        Instant.ofEpochMilli(initial).atZone(zone).toLocalDateTime()
    } else {
        LocalDateTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0)
    }
    var date by remember { mutableStateOf(start.toLocalDate()) }
    var time by remember { mutableStateOf(start.toLocalTime()) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }

    val chosen = LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()
    val inFuture = chosen > System.currentTimeMillis()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rappel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { pickDate = true }) {
                    Text("Date : " + date.format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", java.util.Locale.FRENCH)))
                }
                TextButton(onClick = { pickTime = true }) {
                    Text("Heure : " + time.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")))
                }
                if (!inFuture) {
                    Text("Choisissez un moment dans le futur.", color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSet(chosen) }, enabled = inFuture) { Text("Enregistrer") } },
        dismissButton = {
            Row {
                if (initial > 0) TextButton(onClick = onClear) { Text("Supprimer") }
                TextButton(onClick = onDismiss) { Text("Annuler") }
            }
        },
    )

    if (pickDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    pickDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("Annuler") } },
        ) {
            DatePicker(state = state)
        }
    }

    if (pickTime) {
        val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickTime = false },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = { time = LocalTime.of(state.hour, state.minute); pickTime = false }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickTime = false }) { Text("Annuler") } },
        )
    }
}

@Composable
private fun InfoChip(label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, scheme.outline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(label, fontSize = 13.sp, color = scheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .background(if (selected) scheme.primary else Color.Transparent, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            label,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ToolButton(label: String, bold: Boolean = false, italic: Boolean = false, onClick: () -> Unit) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 12.dp)) {
        Text(
            label,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontStyle = if (italic) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
