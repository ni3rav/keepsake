package app.keepsake.camera.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.keepsake.camera.pipeline.CustomPreset
import app.keepsake.camera.pipeline.DateStampColor
import app.keepsake.camera.pipeline.DateStampConfig
import app.keepsake.camera.pipeline.DateStampPosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.keepsakeDataStore: DataStore<Preferences> by preferencesDataStore(name = "keepsake_prefs")

data class AppSettings(
    val globalDateStamp: DateStampConfig = DateStampConfig(),
    val saveQuality: Int = 92,
    val shutterSound: Boolean = true,
    val welcomeShown: Boolean = false,
    val lastUpdateCheckMs: Long = 0L,
)

/** Pure JSON codec for custom presets so save/load/rename/delete logic is unit-testable on JVM. */
object PresetCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodePresets(presets: List<CustomPreset>): String = json.encodeToString(presets)

    fun decodePresets(raw: String?): List<CustomPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<CustomPreset>>(raw) }.getOrDefault(emptyList())
    }

    fun upsert(presets: List<CustomPreset>, preset: CustomPreset): List<CustomPreset> {
        val index = presets.indexOfFirst { it.id == preset.id }
        return if (index >= 0) {
            presets.toMutableList().apply { set(index, preset) }
        } else {
            presets + preset
        }
    }

    fun rename(presets: List<CustomPreset>, id: String, newName: String): List<CustomPreset> {
        val clean = newName.trim()
        if (clean.isEmpty()) return presets
        return presets.map { if (it.id == id) it.copy(name = clean) else it }
    }

    fun delete(presets: List<CustomPreset>, id: String): List<CustomPreset> =
        presets.filterNot { it.id == id }
}

class KeepsakeStore(private val context: Context) {

    val customPresetsFlow: Flow<List<CustomPreset>> = context.keepsakeDataStore.data.map { prefs ->
        PresetCodec.decodePresets(prefs[KEY_CUSTOM_PRESETS])
    }

    val settingsFlow: Flow<AppSettings> = context.keepsakeDataStore.data.map { prefs ->
        val colorName = prefs[KEY_DATE_COLOR]
        val posName = prefs[KEY_DATE_POSITION]
        AppSettings(
            globalDateStamp = DateStampConfig(
                enabled = prefs[KEY_DATE_ENABLED] ?: false,
                customDateText = prefs[KEY_DATE_CUSTOM].takeUnless { it.isNullOrBlank() },
                color = DateStampColor.entries.firstOrNull { it.name == colorName } ?: DateStampColor.AMBER,
                position = DateStampPosition.entries.firstOrNull { it.name == posName }
                    ?: DateStampPosition.BOTTOM_RIGHT,
            ),
            saveQuality = (prefs[KEY_SAVE_QUALITY] ?: 92).coerceIn(65, 100),
            shutterSound = prefs[KEY_SHUTTER_SOUND] ?: true,
            welcomeShown = prefs[KEY_WELCOME_SHOWN] ?: false,
            lastUpdateCheckMs = prefs[KEY_LAST_UPDATE_CHECK] ?: 0L,
        )
    }

    suspend fun savePreset(preset: CustomPreset) {
        context.keepsakeDataStore.edit { prefs ->
            val current = PresetCodec.decodePresets(prefs[KEY_CUSTOM_PRESETS])
            prefs[KEY_CUSTOM_PRESETS] = PresetCodec.encodePresets(PresetCodec.upsert(current, preset))
        }
    }

    suspend fun renamePreset(id: String, newName: String) {
        context.keepsakeDataStore.edit { prefs ->
            val current = PresetCodec.decodePresets(prefs[KEY_CUSTOM_PRESETS])
            prefs[KEY_CUSTOM_PRESETS] = PresetCodec.encodePresets(PresetCodec.rename(current, id, newName))
        }
    }

    suspend fun deletePreset(id: String) {
        context.keepsakeDataStore.edit { prefs ->
            val current = PresetCodec.decodePresets(prefs[KEY_CUSTOM_PRESETS])
            prefs[KEY_CUSTOM_PRESETS] = PresetCodec.encodePresets(PresetCodec.delete(current, id))
        }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.keepsakeDataStore.edit { prefs ->
            val colorName = prefs[KEY_DATE_COLOR]
            val posName = prefs[KEY_DATE_POSITION]
            val current = AppSettings(
                globalDateStamp = DateStampConfig(
                    enabled = prefs[KEY_DATE_ENABLED] ?: false,
                    customDateText = prefs[KEY_DATE_CUSTOM].takeUnless { it.isNullOrBlank() },
                    color = DateStampColor.entries.firstOrNull { it.name == colorName } ?: DateStampColor.AMBER,
                    position = DateStampPosition.entries.firstOrNull { it.name == posName }
                        ?: DateStampPosition.BOTTOM_RIGHT,
                ),
                saveQuality = (prefs[KEY_SAVE_QUALITY] ?: 92).coerceIn(65, 100),
                shutterSound = prefs[KEY_SHUTTER_SOUND] ?: true,
                welcomeShown = prefs[KEY_WELCOME_SHOWN] ?: false,
                lastUpdateCheckMs = prefs[KEY_LAST_UPDATE_CHECK] ?: 0L,
            )
            val next = transform(current)
            prefs[KEY_DATE_ENABLED] = next.globalDateStamp.enabled
            prefs[KEY_DATE_CUSTOM] = next.globalDateStamp.customDateText.orEmpty()
            prefs[KEY_DATE_COLOR] = next.globalDateStamp.color.name
            prefs[KEY_DATE_POSITION] = next.globalDateStamp.position.name
            prefs[KEY_SAVE_QUALITY] = next.saveQuality.coerceIn(65, 100)
            prefs[KEY_SHUTTER_SOUND] = next.shutterSound
            prefs[KEY_WELCOME_SHOWN] = next.welcomeShown
            prefs[KEY_LAST_UPDATE_CHECK] = next.lastUpdateCheckMs
        }
    }

    companion object {
        private val KEY_CUSTOM_PRESETS = stringPreferencesKey("custom_presets_json")
        private val KEY_DATE_ENABLED = booleanPreferencesKey("date_enabled")
        private val KEY_DATE_CUSTOM = stringPreferencesKey("date_custom")
        private val KEY_DATE_COLOR = stringPreferencesKey("date_color")
        private val KEY_DATE_POSITION = stringPreferencesKey("date_position")
        private val KEY_SAVE_QUALITY = intPreferencesKey("save_quality")
        private val KEY_SHUTTER_SOUND = booleanPreferencesKey("shutter_sound")
        private val KEY_WELCOME_SHOWN = booleanPreferencesKey("welcome_shown")
        private val KEY_LAST_UPDATE_CHECK = longPreferencesKey("last_update_check_ms")
    }
}
