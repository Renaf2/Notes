package com.carnet.notes

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class NotesViewModel(app: Application) : AndroidViewModel(app) {
    private val appContext: Application = app
    private val store = NoteStore(app)
    private val settingsStore = SettingsStore(app)
    private val dirty = mutableSetOf<String>()
    private var saveJob: Job? = null

    var notes by mutableStateOf<List<Note>>(emptyList())
        private set
    var folders by mutableStateOf<List<Folder>>(emptyList())
        private set
    var settings by mutableStateOf(settingsStore.load())
        private set
    var openId by mutableStateOf<String?>(null)
        private set
    var selected by mutableStateOf<Set<String>>(emptySet())
        private set

    /** null = toutes les notes, NO_FOLDER = notes sans dossier, sinon l'identifiant d'un dossier. */
    var folderFilter by mutableStateOf<String?>(null)
    var query by mutableStateOf("")
    var message by mutableStateOf<String?>(null)

    companion object {
        const val NO_FOLDER = "__none__"
    }

    init {
        CustomImages.touch()
        viewModelScope.launch { CustomImages.load(appContext) }
        notes = store.loadAll()
        folders = store.loadFolders()
        if (notes.isEmpty()) {
            val now = System.currentTimeMillis()
            val welcome = Note(
                id = newId(),
                title = "Bienvenue dans Notes",
                body = "Vos notes sont enregistrées sur ce téléphone, sans connexion.\n\n" +
                    "## Pour commencer\n" +
                    "- [x] Ouvrir cette note\n" +
                    "- [ ] Créer une note avec le bouton « Nouvelle note »\n" +
                    "- [ ] Créer un dossier avec la puce « + Dossier »\n" +
                    "- [ ] Ajouter un rappel avec la cloche\n" +
                    "- [ ] Changer l'apparence de l'accueil dans les paramètres (engrenage)\n\n" +
                    "## Bon à savoir\n" +
                    "Les notes s'enregistrent automatiquement. En mode « Aperçu », vous pouvez cocher les cases.\n\n" +
                    "Appuyez longuement sur une note pour en sélectionner plusieurs, les partager ou les déplacer dans un dossier.",
                pinned = true,
                created = now,
                updated = now,
            )
            notes = listOf(welcome)
            store.save(welcome)
        }
    }

    private fun newId() = UUID.randomUUID().toString().replace("-", "").take(12)

    val current: Note? get() = notes.firstOrNull { it.id == openId }

    fun folderName(id: String?): String? = folders.firstOrNull { it.id == id }?.name

    /** Parent d'un dossier, ou null s'il est à la racine (ou si son parent n'existe plus). */
    private fun parentOf(f: Folder): String? = f.parentId?.takeIf { p -> folders.any { it.id == p } }

    /** Dossiers directement sous `parent` (null = racine). Sans l'option « dossiers imbriqués », tous sont à la racine. */
    fun childFolders(parent: String?): List<Folder> =
        if (!settings.nestedFolders) (if (parent == null) folders else emptyList())
        else folders.filter { parentOf(it) == parent }

    fun parentFolderId(id: String): String? = folders.firstOrNull { it.id == id }?.let { parentOf(it) }

    /** Le dossier et tous ses sous-dossiers. */
    fun descendantIds(id: String): Set<String> {
        val out = mutableSetOf(id)
        var added = true
        while (added) {
            added = false
            folders.forEach { f ->
                val p = parentOf(f)
                if (p != null && p in out && out.add(f.id)) added = true
            }
        }
        return out
    }

    /** « Courses › Marché » avec les dossiers imbriqués, simplement le nom sinon. */
    fun folderPath(id: String): String {
        if (!settings.nestedFolders) return folderName(id) ?: ""
        val parts = mutableListOf<String>()
        var cur: Folder? = folders.firstOrNull { it.id == id }
        var guard = 0
        while (cur != null && guard++ < 20) {
            parts.add(0, cur.name)
            cur = parentOf(cur)?.let { p -> folders.firstOrNull { it.id == p } }
        }
        return parts.joinToString(" › ")
    }

    // ----- Liste filtrée et triée -----

    fun visibleNotes(): List<Note> {
        val q = query.trim().lowercase()
        val filter = folderFilter
        val cmp: Comparator<Note> = when (settings.sort) {
            SortMode.MODIFIED -> compareByDescending<Note> { it.updated }
            SortMode.CREATED -> compareByDescending<Note> { it.created }
            SortMode.TITLE -> compareBy<Note> { it.title.trim().lowercase().ifEmpty { "￿" } }
        }
        // Avec les dossiers imbriqués, un dossier affiche aussi les notes de ses sous-dossiers (et la recherche aussi).
        val inFolder: Set<String> =
            if (filter == null || filter == NO_FOLDER) emptySet()
            else if (settings.nestedFolders) descendantIds(filter)
            else setOf(filter)
        return notes
            .filter { n ->
                when (filter) {
                    null -> true
                    NO_FOLDER -> n.folderId == null || folders.none { it.id == n.folderId }
                    else -> n.folderId in inFolder
                }
            }
            .filter { q.isEmpty() || (it.title + "\n" + it.body).lowercase().contains(q) }
            .sortedWith(compareByDescending<Note> { it.pinned }.then(cmp))
    }

    // ----- Réglages -----

    fun updateSettings(change: (AppSettings) -> AppSettings) {
        settings = change(settings)
        settingsStore.save(settings)
    }

    // ----- Navigation -----

    fun open(id: String) {
        dropIfEmpty()
        selected = emptySet()
        openId = id
    }

    fun openFromNotification(id: String) {
        if (notes.any { it.id == id }) open(id)
    }

    fun close() {
        dropIfEmpty()
        flush()
        openId = null
    }

    fun create() {
        dropIfEmpty()
        val now = System.currentTimeMillis()
        val folder = folderFilter?.takeIf { f -> folders.any { it.id == f } }
        val note = Note(newId(), "", "", false, now, now, folder, 0L)
        notes = notes + note
        openId = note.id
        markDirty(note.id)
    }

    private fun dropIfEmpty() {
        val n = current ?: return
        if (n.title.isBlank() && n.body.isBlank()) {
            notes = notes.filter { it.id != n.id }
            dirty.remove(n.id)
            val id = n.id
            Reminders.cancel(appContext, id)
            viewModelScope.launch(Dispatchers.IO) { store.delete(id) }
        }
    }

    // ----- Sélection multiple -----

    fun toggleSelect(id: String) {
        selected = if (id in selected) selected - id else selected + id
    }

    fun clearSelection() {
        selected = emptySet()
    }

    // ----- Modification des notes -----

    fun update(id: String, title: String? = null, body: String? = null) {
        notes = notes.map {
            if (it.id != id) it
            else it.copy(
                title = title ?: it.title,
                body = body ?: it.body,
                updated = System.currentTimeMillis(),
            )
        }
        markDirty(id)
    }

    fun togglePin(id: String) {
        notes = notes.map { if (it.id == id) it.copy(pinned = !it.pinned, updated = System.currentTimeMillis()) else it }
        markDirty(id)
        flush()
    }

    fun delete(id: String) = deleteMany(listOf(id))

    fun deleteMany(ids: Collection<String>) {
        val set = ids.toSet()
        notes = notes.filter { it.id !in set }
        dirty.removeAll(set)
        selected = selected - set
        if (openId in set) openId = null
        set.forEach { Reminders.cancel(appContext, it) }
        viewModelScope.launch(Dispatchers.IO) {
            set.forEach { store.delete(it); Attachments.deleteForNote(appContext, it) }
            NotesWidget.refresh(appContext)
        }
        message = if (set.size > 1) "${set.size} notes supprimées" else "Note supprimée"
    }

    fun setReminder(id: String, at: Long) {
        notes = notes.map { if (it.id == id) it.copy(reminderAt = at, updated = System.currentTimeMillis()) else it }
        markDirty(id)
        flush()
        if (at > 0) {
            Reminders.schedule(appContext, id, at)
            message = "Rappel enregistré"
        } else {
            Reminders.cancel(appContext, id)
            message = "Rappel supprimé"
        }
    }

    // ----- Dossiers -----

    fun addFolder(name: String) {
        val n = name.trim()
        if (n.isEmpty()) return
        val parent = if (settings.nestedFolders) folderFilter?.takeIf { p -> folders.any { it.id == p } } else null
        val f = Folder(newId(), n, parent)
        folders = folders + f
        store.saveFolders(folders)
        folderFilter = f.id
    }

    fun renameFolder(id: String, name: String) {
        val n = name.trim()
        if (n.isEmpty()) return
        folders = folders.map { if (it.id == id) it.copy(name = n) else it }
        store.saveFolders(folders)
    }

    /** Les notes et sous-dossiers d'un dossier supprimé remontent d'un niveau. */
    fun deleteFolder(id: String) {
        val parent = parentFolderId(id)
        val affected = notes.filter { it.folderId == id }.map { it.id }
        notes = notes.map { if (it.folderId == id) it.copy(folderId = parent) else it }
        affected.forEach { markDirty(it) }
        folders = folders.filter { it.id != id }.map { if (it.parentId == id) it.copy(parentId = parent) else it }
        store.saveFolders(folders)
        if (folderFilter == id) folderFilter = parent
        flush()
    }

    fun moveNotes(ids: Collection<String>, folderId: String?) {
        val set = ids.toSet()
        notes = notes.map { if (it.id in set) it.copy(folderId = folderId, updated = System.currentTimeMillis()) else it }
        set.forEach { markDirty(it) }
        flush()
        selected = emptySet()
        message = if (folderId == null) "Retiré du dossier" else "Déplacé dans « ${folderName(folderId)} »"
    }

    // ----- Enregistrement -----

    private fun markDirty(id: String) {
        dirty.add(id)
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(400)
            flush()
        }
    }

    /** Écrit immédiatement toutes les notes modifiées. */
    fun flush() {
        saveJob?.cancel()
        val ids = dirty.toList()
        dirty.clear()
        ids.forEach { id ->
            val n = notes.firstOrNull { it.id == id } ?: return@forEach
            if (n.title.isBlank() && n.body.isBlank()) return@forEach
            runCatching { store.save(n) }.onFailure { message = "Enregistrement impossible" }
        }
        if (ids.isNotEmpty()) {
            NotesWidget.refresh(appContext)
            scheduleBackup()
        }
    }

    override fun onCleared() {
        flush()
        super.onCleared()
    }

    // ----- Images personnalisées (tablette tactile) -----

    fun updateCustom(change: (CustomTheme) -> CustomTheme) {
        updateSettings { it.copy(custom = change(it.custom)) }
    }

    fun setCustomImage(uri: Uri, slot: CustomImages.Slot) {
        viewModelScope.launch {
            val ok = CustomImages.import(appContext, uri, slot)
            message = if (ok) "Image enregistrée" else "Image illisible"
        }
    }

    fun clearCustomImage(slot: CustomImages.Slot) {
        CustomImages.clear(appContext, slot)
        message = "Image d'origine rétablie"
    }

    // ----- Images dans les notes -----

    /** Copie l'image dans l'application puis appelle onDone avec le nom du fichier. */
    fun addAttachment(noteId: String, uri: Uri, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) { Attachments.import(appContext, uri, noteId) }
            if (name == null) message = "Image illisible" else onDone(name)
        }
    }

    // ----- Sauvegarde automatique -----

    private var backupJob: Job? = null
    private var backupErrorShown = false

    private fun scheduleBackup() {
        if (!settings.autoBackup || settings.backupUri.isBlank()) return
        backupJob?.cancel()
        backupJob = viewModelScope.launch {
            delay(3000)
            runBackup(silent = true)
        }
    }

    /** Sauvegarde immédiate dans le dossier choisi. */
    fun backupNow() {
        backupJob?.cancel()
        backupJob = viewModelScope.launch { runBackup(silent = false) }
    }

    fun setBackupFolder(uri: Uri) {
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        updateSettings { it.copy(backupUri = uri.toString(), autoBackup = true) }
        backupNow()
    }

    private suspend fun runBackup(silent: Boolean) {
        val uri = settings.backupUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) } ?: return
        val snapshot = notes.filter { it.title.isNotBlank() || it.body.isNotBlank() }
        val ok = withContext(Dispatchers.IO) {
            runCatching { Backup.write(appContext, uri, snapshot) }.getOrDefault(false)
        }
        if (ok) {
            backupErrorShown = false
            updateSettings { it.copy(lastBackup = System.currentTimeMillis()) }
            if (!silent) message = "Sauvegarde terminée"
        } else if (!silent || !backupErrorShown) {
            backupErrorShown = true
            message = "Sauvegarde impossible : choisissez de nouveau le dossier"
        }
    }

    // ----- Import / export -----

    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val resolver = appContext.contentResolver
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) {
                val result = mutableListOf<Note>()
                uris.forEach { uri ->
                    runCatching {
                        val text = resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: return@runCatching
                        val name = resolver.query(uri, null, null, null, null)?.use { c ->
                            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (c.moveToFirst() && i >= 0) c.getString(i) else null
                        } ?: "Note importée"
                        var title = name.replace(Regex("\\.(md|markdown|txt)$", RegexOption.IGNORE_CASE), "")
                        var body = text.replace("\r\n", "\n")
                        Regex("^#\\s+(.+)\\n+").find(body)?.let {
                            title = it.groupValues[1].trim()
                            body = body.substring(it.range.last + 1)
                        }
                        val now = System.currentTimeMillis()
                        val note = Note(newId(), title, body.trimEnd('\n'), false, now, now)
                        store.save(note)
                        result.add(note)
                    }
                }
                result
            }
            notes = notes + imported
            message = when (imported.size) {
                0 -> "Rien à importer"
                1 -> "1 note importée"
                else -> "${imported.size} notes importées"
            }
        }
    }

    fun exportAll(tree: Uri) {
        val snapshot = notes.filter { it.title.isNotBlank() || it.body.isNotBlank() }
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) {
                val root = DocumentFile.fromTreeUri(appContext, tree) ?: return@withContext 0
                val used = mutableSetOf<String>()
                var written = 0
                snapshot.forEach { n ->
                    runCatching {
                        val base = NoteStore.slug(n.title.ifBlank { n.body.lineSequence().firstOrNull { it.isNotBlank() } ?: "note" })
                        var name = base
                        var k = 2
                        while (!used.add(name) || root.findFile("$name.md") != null) {
                            name = "$base-$k"
                            k++
                        }
                        val file = root.createFile("application/octet-stream", "$name.md") ?: return@runCatching
                        appContext.contentResolver.openOutputStream(file.uri)?.use {
                            it.write(NoteStore.toMarkdownFile(n).toByteArray())
                        }
                        written++
                    }
                }
                written
            }
            message = if (count == 0) "Export impossible" else "$count notes exportées en .md"
        }
    }

    fun exportOne(id: String, target: Uri) {
        val note = notes.firstOrNull { it.id == id } ?: return
        val resolver = appContext.contentResolver
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    resolver.openOutputStream(target)?.use { it.write(NoteStore.toMarkdownFile(note).toByteArray()) }
                }.isSuccess
            }
            message = if (ok) "Note exportée en .md" else "Export impossible"
        }
    }
}
