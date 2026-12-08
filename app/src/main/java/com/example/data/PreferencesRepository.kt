package com.example.data

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ClockCorner
import com.example.model.ClockSize
import com.example.model.DiscTransitionStyle
import com.example.model.LedClockDefaults
import com.example.model.PlayerMode
import com.example.model.RepeatModeOption
import com.example.model.StageVisibilityMode
import com.example.model.TurntableTheme
import com.example.model.UserPreferences
import com.example.model.VinylDiscStyle
import com.example.model.VinylLabelStyle
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private const val CURRENT_PREFS_SCHEMA_VERSION = 4
private val SCHEMA_VERSION_KEY = intPreferencesKey("prefs_schema_version")

internal data class MigratedClockPlacement(
  val xFraction: Float,
  val yFraction: Float,
  val scale: Float,
)

internal fun mapLegacyClockToPlacement(
  legacyCornerId: String?,
  legacySizeId: String?,
): MigratedClockPlacement {
  val (x, y) =
    when (ClockCorner.fromId(legacyCornerId)) {
      ClockCorner.TOP_LEFT -> 0.04f to 0.03f
      ClockCorner.TOP_RIGHT -> 0.96f to 0.03f
      ClockCorner.BOTTOM_LEFT -> 0.04f to 0.97f
      ClockCorner.BOTTOM_RIGHT -> 0.96f to 0.97f
    }
  val scale =
    when (ClockSize.fromId(legacySizeId)) {
      ClockSize.SMALL -> 0.75f
      ClockSize.MEDIUM -> 1.0f
      ClockSize.LARGE -> 1.4f
    }
  return MigratedClockPlacement(xFraction = x, yFraction = y, scale = scale)
}

private class VinylPrefsSchemaMigration : DataMigration<Preferences> {
  override suspend fun shouldMigrate(currentData: Preferences): Boolean {
    val currentVersion = (currentData.asMap()[SCHEMA_VERSION_KEY] as? Int) ?: 0
    return currentVersion < CURRENT_PREFS_SCHEMA_VERSION
  }

  override suspend fun migrate(currentData: Preferences): Preferences {
    val mutable = currentData.toMutablePreferences()
    val rawMap = currentData.asMap()

    // Ensure new visual preferences have clean, valid defaults without discarding user favorites/theme
    val transitionKey = stringPreferencesKey("disc_transition_style")
    val existingTransition = rawMap[transitionKey] as? String
    if (existingTransition == null || DiscTransitionStyle.entries.none { it.id == existingTransition }) {
      mutable[transitionKey] = DiscTransitionStyle.PAGE_TURN.id
    }

    val clockEnabledKey = booleanPreferencesKey("clock_enabled")
    if (rawMap[clockEnabledKey] !is Boolean) {
      mutable[clockEnabledKey] = false
    }

    val fullscreenKey = booleanPreferencesKey("is_fullscreen")
    if (rawMap[fullscreenKey] !is Boolean) {
      mutable[fullscreenKey] = false
    }

    val clockColorKey = longPreferencesKey("clock_color_argb")
    val existingColor = rawMap[clockColorKey]
    if (existingColor is Int) {
      mutable[clockColorKey] = existingColor.toLong()
    } else if (existingColor !is Long) {
      mutable[clockColorKey] = LedClockDefaults.DEFAULT_YELLOW_ARGB
    }

    // Migrate legacy corner + discrete size -> relative X/Y and continuous scale (portrait + landscape)
    val legacyPlacement =
      mapLegacyClockToPlacement(
        legacyCornerId = rawMap[stringPreferencesKey("clock_corner")] as? String,
        legacySizeId = rawMap[stringPreferencesKey("clock_size")] as? String,
      )

    val portraitXKey = floatPreferencesKey("clock_portrait_x")
    val portraitYKey = floatPreferencesKey("clock_portrait_y")
    val portraitScaleKey = floatPreferencesKey("clock_portrait_scale")
    val landscapeXKey = floatPreferencesKey("clock_landscape_x")
    val landscapeYKey = floatPreferencesKey("clock_landscape_y")
    val landscapeScaleKey = floatPreferencesKey("clock_landscape_scale")

    if (rawMap[portraitXKey] !is Float) mutable[portraitXKey] = legacyPlacement.xFraction
    if (rawMap[portraitYKey] !is Float) mutable[portraitYKey] = legacyPlacement.yFraction
    if (rawMap[portraitScaleKey] !is Float) mutable[portraitScaleKey] = legacyPlacement.scale

    if (rawMap[landscapeXKey] !is Float) mutable[landscapeXKey] = legacyPlacement.xFraction
    if (rawMap[landscapeYKey] !is Float) mutable[landscapeYKey] = legacyPlacement.yFraction
    if (rawMap[landscapeScaleKey] !is Float) mutable[landscapeScaleKey] = legacyPlacement.scale

    val discStyleKey = stringPreferencesKey("disc_style")
    val existingDiscStyle = rawMap[discStyleKey] as? String
    if (existingDiscStyle == null || VinylDiscStyle.entries.none { it.id == existingDiscStyle }) {
      mutable[discStyleKey] = VinylDiscStyle.CLASSIC_BLACK.id
    }

    val stageVisibilityKey = stringPreferencesKey("stage_visibility_mode")
    val existingVisibility = rawMap[stageVisibilityKey] as? String
    if (existingVisibility == null || StageVisibilityMode.entries.none { it.id == existingVisibility }) {
      mutable[stageVisibilityKey] = StageVisibilityMode.BOTH.id
    }

    mutable[SCHEMA_VERSION_KEY] = CURRENT_PREFS_SCHEMA_VERSION
    return mutable.toPreferences()
  }

  override suspend fun cleanUp() = Unit
}

private val Context.vinylDataStore: DataStore<Preferences> by
  preferencesDataStore(
    name = "vinyl_player_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    produceMigrations = { listOf(VinylPrefsSchemaMigration()) },
  )

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val PLAYER_MODE = stringPreferencesKey("player_mode")
    val TURNTABLE_THEME = stringPreferencesKey("turntable_theme")
    val DISC_STYLE = stringPreferencesKey("disc_style")
    val LABEL_STYLE = stringPreferencesKey("label_style")
    val CUSTOM_LABEL_IMAGE_PATH = stringPreferencesKey("custom_label_image_path")
    val DISC_TRANSITION_STYLE = stringPreferencesKey("disc_transition_style")
    val STAGE_VISIBILITY_MODE = stringPreferencesKey("stage_visibility_mode")
    val CRACKLE_ENABLED = booleanPreferencesKey("crackle_enabled")
    val CRACKLE_INTENSITY = floatPreferencesKey("crackle_intensity")
    val PLAYER_VOLUME = floatPreferencesKey("player_volume")
    val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
    val REPEAT_MODE = stringPreferencesKey("repeat_mode")
    val FAVORITE_TRACK_KEYS = stringSetPreferencesKey("favorite_track_keys")

    val IS_FULLSCREEN = booleanPreferencesKey("is_fullscreen")
    val CLOCK_ENABLED = booleanPreferencesKey("clock_enabled")
    val CLOCK_SHOW_SECONDS = booleanPreferencesKey("clock_show_seconds")
    val CLOCK_SHOW_DATE = booleanPreferencesKey("clock_show_date")
    val CLOCK_BLINK_COLON = booleanPreferencesKey("clock_blink_colon")
    val CLOCK_USE_24H = booleanPreferencesKey("clock_use_24h")
    val CLOCK_PORTRAIT_X = floatPreferencesKey("clock_portrait_x")
    val CLOCK_PORTRAIT_Y = floatPreferencesKey("clock_portrait_y")
    val CLOCK_PORTRAIT_SCALE = floatPreferencesKey("clock_portrait_scale")
    val CLOCK_LANDSCAPE_X = floatPreferencesKey("clock_landscape_x")
    val CLOCK_LANDSCAPE_Y = floatPreferencesKey("clock_landscape_y")
    val CLOCK_LANDSCAPE_SCALE = floatPreferencesKey("clock_landscape_scale")
    val CLOCK_COLOR_ARGB = longPreferencesKey("clock_color_argb")
    val CLOCK_COLOR_CUSTOMIZED = booleanPreferencesKey("clock_color_customized")
  }

  private fun Preferences.safeString(key: Preferences.Key<String>): String? =
    runCatching { this[key] }.getOrNull()

  private fun Preferences.safeBoolean(key: Preferences.Key<Boolean>, default: Boolean): Boolean =
    runCatching { this[key] }.getOrNull() ?: default

  private fun Preferences.safeFloat(key: Preferences.Key<Float>, default: Float): Float =
    runCatching { this[key] }.getOrNull() ?: default

  private fun Preferences.safeLong(key: Preferences.Key<Long>, default: Long): Long =
    runCatching {
      val raw = asMap()[key]
      when (raw) {
        is Long -> raw
        is Int -> raw.toLong()
        else -> default
      }
    }.getOrDefault(default)

  private fun Preferences.safeStringSet(key: Preferences.Key<Set<String>>): Set<String> =
    runCatching { this[key] }.getOrNull() ?: emptySet()

  val preferencesFlow: Flow<UserPreferences> =
    context.vinylDataStore.data
      .catch { exception ->
        if (exception is IOException) {
          emit(emptyPreferences())
        } else {
          throw exception
        }
      }
      .map { prefs ->
        UserPreferences(
          playerMode = PlayerMode.fromId(prefs.safeString(Keys.PLAYER_MODE)),
          turntableTheme = TurntableTheme.fromId(prefs.safeString(Keys.TURNTABLE_THEME)),
          discStyle = VinylDiscStyle.fromId(prefs.safeString(Keys.DISC_STYLE)),
          labelStyle = VinylLabelStyle.fromId(prefs.safeString(Keys.LABEL_STYLE)),
          customLabelImagePath =
            prefs.safeString(Keys.CUSTOM_LABEL_IMAGE_PATH)?.takeIf { it.isNotBlank() },
          discTransitionStyle =
            DiscTransitionStyle.fromId(prefs.safeString(Keys.DISC_TRANSITION_STYLE)),
          stageVisibilityMode =
            StageVisibilityMode.fromId(prefs.safeString(Keys.STAGE_VISIBILITY_MODE)),
          crackleEnabled = prefs.safeBoolean(Keys.CRACKLE_ENABLED, true),
          crackleIntensity = prefs.safeFloat(Keys.CRACKLE_INTENSITY, 0.45f).coerceIn(0f, 1f),
          volume = prefs.safeFloat(Keys.PLAYER_VOLUME, 0.85f).coerceIn(0f, 1f),
          shuffleEnabled = prefs.safeBoolean(Keys.SHUFFLE_ENABLED, false),
          repeatMode =
            prefs.safeString(Keys.REPEAT_MODE)?.let { name ->
              RepeatModeOption.entries.find { it.name == name }
            } ?: RepeatModeOption.OFF,
          favoriteTrackKeys = prefs.safeStringSet(Keys.FAVORITE_TRACK_KEYS),
          isFullscreen = prefs.safeBoolean(Keys.IS_FULLSCREEN, false),
          clockEnabled = prefs.safeBoolean(Keys.CLOCK_ENABLED, false),
          clockShowSeconds = prefs.safeBoolean(Keys.CLOCK_SHOW_SECONDS, false),
          clockShowDate = prefs.safeBoolean(Keys.CLOCK_SHOW_DATE, true),
          clockBlinkColon = prefs.safeBoolean(Keys.CLOCK_BLINK_COLON, true),
          clockUse24Hour = prefs.safeBoolean(Keys.CLOCK_USE_24H, true),
          clockPortraitX =
            prefs.safeFloat(Keys.CLOCK_PORTRAIT_X, LedClockDefaults.DEFAULT_X_FRACTION).coerceIn(0f, 1f),
          clockPortraitY =
            prefs.safeFloat(Keys.CLOCK_PORTRAIT_Y, LedClockDefaults.DEFAULT_Y_FRACTION).coerceIn(0f, 1f),
          clockPortraitScale =
            prefs
              .safeFloat(Keys.CLOCK_PORTRAIT_SCALE, LedClockDefaults.DEFAULT_SCALE)
              .coerceIn(LedClockDefaults.MIN_SCALE, LedClockDefaults.MAX_SCALE),
          clockLandscapeX =
            prefs.safeFloat(Keys.CLOCK_LANDSCAPE_X, LedClockDefaults.DEFAULT_X_FRACTION).coerceIn(0f, 1f),
          clockLandscapeY =
            prefs.safeFloat(Keys.CLOCK_LANDSCAPE_Y, LedClockDefaults.DEFAULT_Y_FRACTION).coerceIn(0f, 1f),
          clockLandscapeScale =
            prefs
              .safeFloat(Keys.CLOCK_LANDSCAPE_SCALE, LedClockDefaults.DEFAULT_SCALE)
              .coerceIn(LedClockDefaults.MIN_SCALE, LedClockDefaults.MAX_SCALE),
          clockColorArgb =
            prefs.safeLong(Keys.CLOCK_COLOR_ARGB, LedClockDefaults.DEFAULT_YELLOW_ARGB),
          clockColorCustomized = prefs.safeBoolean(Keys.CLOCK_COLOR_CUSTOMIZED, false),
        )
      }

  suspend fun setPlayerMode(mode: PlayerMode) {
    context.vinylDataStore.edit { it[Keys.PLAYER_MODE] = mode.id }
  }

  suspend fun setTurntableTheme(theme: TurntableTheme) {
    context.vinylDataStore.edit { it[Keys.TURNTABLE_THEME] = theme.id }
  }

  suspend fun setDiscStyle(style: VinylDiscStyle) {
    context.vinylDataStore.edit { it[Keys.DISC_STYLE] = style.id }
  }

  suspend fun setLabelStyle(style: VinylLabelStyle) {
    context.vinylDataStore.edit { it[Keys.LABEL_STYLE] = style.id }
  }

  suspend fun setCustomLabelImagePath(path: String?) {
    context.vinylDataStore.edit { prefs ->
      if (path.isNullOrBlank()) {
        prefs.remove(Keys.CUSTOM_LABEL_IMAGE_PATH)
      } else {
        prefs[Keys.CUSTOM_LABEL_IMAGE_PATH] = path
      }
    }
  }

  suspend fun setDiscTransitionStyle(style: DiscTransitionStyle) {
    context.vinylDataStore.edit { it[Keys.DISC_TRANSITION_STYLE] = style.id }
  }

  suspend fun setStageVisibility(mode: StageVisibilityMode, clockEnabled: Boolean? = null) {
    context.vinylDataStore.edit { prefs ->
      prefs[Keys.STAGE_VISIBILITY_MODE] = mode.id
      if (clockEnabled != null) {
        prefs[Keys.CLOCK_ENABLED] = clockEnabled
      }
    }
  }

  suspend fun setCrackleEnabled(enabled: Boolean) {
    context.vinylDataStore.edit { it[Keys.CRACKLE_ENABLED] = enabled }
  }

  suspend fun setCrackleIntensity(intensity: Float) {
    context.vinylDataStore.edit { it[Keys.CRACKLE_INTENSITY] = intensity.coerceIn(0f, 1f) }
  }

  suspend fun setVolume(volume: Float) {
    context.vinylDataStore.edit { it[Keys.PLAYER_VOLUME] = volume.coerceIn(0f, 1f) }
  }

  suspend fun setShuffleEnabled(enabled: Boolean) {
    context.vinylDataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
  }

  suspend fun setRepeatMode(mode: RepeatModeOption) {
    context.vinylDataStore.edit { it[Keys.REPEAT_MODE] = mode.name }
  }

  suspend fun toggleFavoriteKey(trackKey: String) {
    context.vinylDataStore.edit { prefs ->
      val current = prefs[Keys.FAVORITE_TRACK_KEYS]?.toMutableSet() ?: mutableSetOf()
      if (!current.add(trackKey)) {
        current.remove(trackKey)
      }
      prefs[Keys.FAVORITE_TRACK_KEYS] = current
    }
  }

  suspend fun setFullscreen(fullscreen: Boolean) {
    context.vinylDataStore.edit { it[Keys.IS_FULLSCREEN] = fullscreen }
  }

  suspend fun setClockEnabled(enabled: Boolean) {
    context.vinylDataStore.edit { it[Keys.CLOCK_ENABLED] = enabled }
  }

  suspend fun setClockShowSeconds(show: Boolean) {
    context.vinylDataStore.edit { it[Keys.CLOCK_SHOW_SECONDS] = show }
  }

  suspend fun setClockShowDate(show: Boolean) {
    context.vinylDataStore.edit { it[Keys.CLOCK_SHOW_DATE] = show }
  }

  suspend fun setClockBlinkColon(blink: Boolean) {
    context.vinylDataStore.edit { it[Keys.CLOCK_BLINK_COLON] = blink }
  }

  suspend fun setClockUse24Hour(use24Hour: Boolean) {
    context.vinylDataStore.edit { it[Keys.CLOCK_USE_24H] = use24Hour }
  }

  suspend fun setClockPlacement(
    isLandscape: Boolean,
    xFraction: Float,
    yFraction: Float,
    scale: Float,
  ) {
    val clampedX = xFraction.coerceIn(0f, 1f)
    val clampedY = yFraction.coerceIn(0f, 1f)
    val clampedScale = scale.coerceIn(LedClockDefaults.MIN_SCALE, LedClockDefaults.MAX_SCALE)
    context.vinylDataStore.edit { prefs ->
      if (isLandscape) {
        prefs[Keys.CLOCK_LANDSCAPE_X] = clampedX
        prefs[Keys.CLOCK_LANDSCAPE_Y] = clampedY
        prefs[Keys.CLOCK_LANDSCAPE_SCALE] = clampedScale
      } else {
        prefs[Keys.CLOCK_PORTRAIT_X] = clampedX
        prefs[Keys.CLOCK_PORTRAIT_Y] = clampedY
        prefs[Keys.CLOCK_PORTRAIT_SCALE] = clampedScale
      }
    }
  }

  suspend fun setClockScale(isLandscape: Boolean, scale: Float) {
    val clampedScale = scale.coerceIn(LedClockDefaults.MIN_SCALE, LedClockDefaults.MAX_SCALE)
    context.vinylDataStore.edit { prefs ->
      if (isLandscape) {
        prefs[Keys.CLOCK_LANDSCAPE_SCALE] = clampedScale
      } else {
        prefs[Keys.CLOCK_PORTRAIT_SCALE] = clampedScale
      }
    }
  }

  suspend fun centerClock(isLandscape: Boolean) {
    context.vinylDataStore.edit { prefs ->
      if (isLandscape) {
        prefs[Keys.CLOCK_LANDSCAPE_X] = 0.5f
        prefs[Keys.CLOCK_LANDSCAPE_Y] = 0.5f
      } else {
        prefs[Keys.CLOCK_PORTRAIT_X] = 0.5f
        prefs[Keys.CLOCK_PORTRAIT_Y] = 0.5f
      }
    }
  }

  suspend fun resetClockPlacement(isLandscape: Boolean) {
    setClockPlacement(
      isLandscape = isLandscape,
      xFraction = LedClockDefaults.DEFAULT_X_FRACTION,
      yFraction = LedClockDefaults.DEFAULT_Y_FRACTION,
      scale = LedClockDefaults.DEFAULT_SCALE,
    )
  }

  suspend fun setClockColorArgb(colorArgb: Long) {
    context.vinylDataStore.edit {
      it[Keys.CLOCK_COLOR_ARGB] = colorArgb
      it[Keys.CLOCK_COLOR_CUSTOMIZED] = true
    }
  }
}
