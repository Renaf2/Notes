package com.carnet.notes

import android.content.Context
import android.content.SharedPreferences

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class SortMode { MODIFIED, CREATED, TITLE }
enum class LayoutMode { LIST, GRID }
enum class NoteStyle { CLASSIC, POSTIT, BOARD, WHITEBOARD, PARCHMENT, PAPYRUS, TABLET, CUSTOM, KRAFT, LINED }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val textScale: Float = 1f,
    val sort: SortMode = SortMode.MODIFIED,
    val layout: LayoutMode = LayoutMode.LIST,
    val style: NoteStyle = NoteStyle.CLASSIC,
    val boardGreen: Boolean = false,
    val chalkIndex: Int = 0,
    val markerIndex: Int = 1,
    val inkIndex: Int = 0,
    val glowIndex: Int = 0,
    val custom: CustomTheme = CustomTheme(),
    // fonctions optionnelles, désactivées par défaut
    val nestedFolders: Boolean = false,
    val imagesEnabled: Boolean = false,
    val autoBackup: Boolean = false,
    val backupUri: String = "",
    val lastBackup: Long = 0L,
)

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private inline fun <reified T : Enum<T>> enumOf(key: String, default: T): T =
        runCatching { enumValueOf<T>(prefs.getString(key, default.name) ?: default.name) }.getOrDefault(default)

    fun load(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            themeMode = enumOf("theme", d.themeMode),
            textScale = prefs.getFloat("textScale", d.textScale).coerceIn(0.8f, 1.6f),
            sort = enumOf("sort", d.sort),
            layout = enumOf("layout", d.layout),
            style = enumOf("style", d.style),
            boardGreen = prefs.getBoolean("boardGreen", d.boardGreen),
            chalkIndex = prefs.getInt("chalk", d.chalkIndex),
            markerIndex = prefs.getInt("marker", d.markerIndex),
            inkIndex = prefs.getInt("ink", d.inkIndex),
            glowIndex = prefs.getInt("glow", d.glowIndex),
            custom = prefs.getString("custom", null)?.let { CustomTheme.fromJson(it) } ?: CustomTheme(),
            nestedFolders = prefs.getBoolean("nested", d.nestedFolders),
            imagesEnabled = prefs.getBoolean("images", d.imagesEnabled),
            autoBackup = prefs.getBoolean("backup", d.autoBackup),
            backupUri = prefs.getString("backupUri", d.backupUri) ?: d.backupUri,
            lastBackup = prefs.getLong("lastBackup", d.lastBackup),
        )
    }

    fun save(s: AppSettings) {
        prefs.edit()
            .putString("theme", s.themeMode.name)
            .putFloat("textScale", s.textScale)
            .putString("sort", s.sort.name)
            .putString("layout", s.layout.name)
            .putString("style", s.style.name)
            .putBoolean("boardGreen", s.boardGreen)
            .putInt("chalk", s.chalkIndex)
            .putInt("marker", s.markerIndex)
            .putInt("ink", s.inkIndex)
            .putInt("glow", s.glowIndex)
            .putString("custom", s.custom.toJson())
            .putBoolean("nested", s.nestedFolders)
            .putBoolean("images", s.imagesEnabled)
            .putBoolean("backup", s.autoBackup)
            .putString("backupUri", s.backupUri)
            .putLong("lastBackup", s.lastBackup)
            .apply()
    }
}
