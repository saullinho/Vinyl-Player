package com.example.model

import android.net.Uri
import androidx.annotation.StringRes
import com.example.R

enum class TurntableTheme(
  val id: String,
  @StringRes val titleRes: Int,
  @StringRes val descriptionRes: Int,
) {
  MODERN_BLACK(
    id = "modern_black",
    titleRes = R.string.theme_modern_black,
    descriptionRes = R.string.theme_modern_black_desc,
  ),
  CLASSIC_WOOD(
    id = "classic_wood",
    titleRes = R.string.theme_classic_wood,
    descriptionRes = R.string.theme_classic_wood_desc,
  ),
  RETRO_70S(
    id = "retro_70s",
    titleRes = R.string.theme_retro_70s,
    descriptionRes = R.string.theme_retro_70s_desc,
  ),
  MINIMAL_WHITE(
    id = "minimal_white",
    titleRes = R.string.theme_minimal_white,
    descriptionRes = R.string.theme_minimal_white_desc,
  ),
  EINK_PANEL(
    id = "eink_panel",
    titleRes = R.string.theme_eink_panel,
    descriptionRes = R.string.theme_eink_panel_desc,
  ),
  EINK_DARK(
    id = "eink_dark",
    titleRes = R.string.theme_eink_dark,
    descriptionRes = R.string.theme_eink_dark_desc,
  );

  companion object {
    fun fromId(id: String?): TurntableTheme = entries.find { it.id == id } ?: MODERN_BLACK
  }
}

enum class RepeatModeOption {
  OFF,
  ALL,
  ONE;

  fun next(): RepeatModeOption =
    when (this) {
      OFF -> ALL
      ALL -> ONE
      ONE -> OFF
    }
}

data class AudioTrackItem(
  val id: Long,
  val uri: Uri,
  val title: String,
  val artist: String,
  val album: String,
  val albumId: Long,
  val durationMs: Long,
  val folderPath: String,
  val folderName: String,
  val albumArtUri: Uri,
)

data class AudioFolderOption(
  val path: String,
  val name: String,
  val trackCount: Int,
)

enum class PlayerMode(val id: String) {
  LOCAL_PLAYER("local_player"),
  EXTERNAL_COMPANION("external_companion");

  companion object {
    fun fromId(id: String?): PlayerMode = entries.find { it.id == id } ?: LOCAL_PLAYER
  }
}

enum class VinylLabelStyle(val id: String) {
  ALBUM_ART("album_art"),
  CLASSIC_PAPER("classic_paper");

  companion object {
    fun fromId(id: String?): VinylLabelStyle = entries.find { it.id == id } ?: ALBUM_ART
  }
}

enum class DiscTransitionStyle(val id: String) {
  PAGE_TURN("page_turn"),
  SLIDE("slide");

  companion object {
    fun fromId(id: String?): DiscTransitionStyle = entries.find { it.id == id } ?: PAGE_TURN
  }
}

enum class StageVisibilityMode(
  val id: String,
  @StringRes val labelRes: Int,
) {
  BOTH("both", R.string.visibility_mode_both),
  CLOCK_ONLY("clock_only", R.string.visibility_mode_clock_only),
  DISC_ONLY("disc_only", R.string.visibility_mode_disc_only);

  fun next(): StageVisibilityMode =
    when (this) {
      BOTH -> CLOCK_ONLY
      CLOCK_ONLY -> DISC_ONLY
      DISC_ONLY -> BOTH
    }

  companion object {
    fun fromId(id: String?): StageVisibilityMode = entries.find { it.id == id } ?: BOTH
  }
}

enum class VinylDiscStyle(
  val id: String,
  @StringRes val titleRes: Int,
  @StringRes val descriptionRes: Int,
) {
  CLASSIC_BLACK(
    id = "classic_black",
    titleRes = R.string.disc_style_classic_black,
    descriptionRes = R.string.disc_style_classic_black_desc,
  ),
  BLACK_LIGHT_LABEL(
    id = "black_light_label",
    titleRes = R.string.disc_style_black_light_label,
    descriptionRes = R.string.disc_style_black_light_label_desc,
  ),
  TRANSLUCENT_RED(
    id = "translucent_red",
    titleRes = R.string.disc_style_translucent_red,
    descriptionRes = R.string.disc_style_translucent_red_desc,
  ),
  TRANSLUCENT_BLUE(
    id = "translucent_blue",
    titleRes = R.string.disc_style_translucent_blue,
    descriptionRes = R.string.disc_style_translucent_blue_desc,
  ),
  PICTURE_DISC(
    id = "picture_disc",
    titleRes = R.string.disc_style_picture_disc,
    descriptionRes = R.string.disc_style_picture_disc_desc,
  ),
  IVORY_WHITE(
    id = "ivory_white",
    titleRes = R.string.disc_style_ivory_white,
    descriptionRes = R.string.disc_style_ivory_white_desc,
  ),
  GOLD_METALLIC(
    id = "gold_metallic",
    titleRes = R.string.disc_style_gold_metallic,
    descriptionRes = R.string.disc_style_gold_metallic_desc,
  );

  companion object {
    fun fromId(id: String?): VinylDiscStyle = entries.find { it.id == id } ?: CLASSIC_BLACK
  }
}

enum class ClockCorner(val id: String) {
  TOP_LEFT("top_left"),
  TOP_RIGHT("top_right"),
  BOTTOM_LEFT("bottom_left"),
  BOTTOM_RIGHT("bottom_right");

  companion object {
    fun fromId(id: String?): ClockCorner = entries.find { it.id == id } ?: TOP_LEFT
  }
}

enum class ClockSize(val id: String) {
  SMALL("small"),
  MEDIUM("medium"),
  LARGE("large");

  companion object {
    fun fromId(id: String?): ClockSize = entries.find { it.id == id } ?: MEDIUM
  }
}

object LedClockDefaults {
  const val DEFAULT_YELLOW_ARGB: Long = 0xFFF4E842L
  const val DEFAULT_EINK_INK_ARGB: Long = 0xFF1A1A1AL
  const val DEFAULT_EINK_DARK_INK_ARGB: Long = 0xFFE6E5DFL
  const val DEFAULT_X_FRACTION: Float = 0.04f
  const val DEFAULT_Y_FRACTION: Float = 0.03f
  const val DEFAULT_SCALE: Float = 1.0f
  const val MIN_SCALE: Float = 0.3f
  const val MAX_SCALE: Float = 8.0f
}

data class UserPreferences(
  val playerMode: PlayerMode = PlayerMode.LOCAL_PLAYER,
  val turntableTheme: TurntableTheme = TurntableTheme.MODERN_BLACK,
  val discStyle: VinylDiscStyle = VinylDiscStyle.CLASSIC_BLACK,
  val labelStyle: VinylLabelStyle = VinylLabelStyle.ALBUM_ART,
  val customLabelImagePath: String? = null,
  val discTransitionStyle: DiscTransitionStyle = DiscTransitionStyle.PAGE_TURN,
  val stageVisibilityMode: StageVisibilityMode = StageVisibilityMode.BOTH,
  val crackleEnabled: Boolean = true,
  val crackleIntensity: Float = 0.45f,
  val volume: Float = 0.85f,
  val shuffleEnabled: Boolean = false,
  val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
  val favoriteTrackKeys: Set<String> = emptySet(),
  val isFullscreen: Boolean = false,
  val clockEnabled: Boolean = false,
  val clockShowSeconds: Boolean = false,
  val clockShowDate: Boolean = true,
  val clockBlinkColon: Boolean = true,
  val clockUse24Hour: Boolean = true,
  val clockPortraitX: Float = LedClockDefaults.DEFAULT_X_FRACTION,
  val clockPortraitY: Float = LedClockDefaults.DEFAULT_Y_FRACTION,
  val clockPortraitScale: Float = LedClockDefaults.DEFAULT_SCALE,
  val clockLandscapeX: Float = LedClockDefaults.DEFAULT_X_FRACTION,
  val clockLandscapeY: Float = LedClockDefaults.DEFAULT_Y_FRACTION,
  val clockLandscapeScale: Float = LedClockDefaults.DEFAULT_SCALE,
  val clockColorArgb: Long = LedClockDefaults.DEFAULT_YELLOW_ARGB,
  val clockColorCustomized: Boolean = false,
) {
  fun clockX(isLandscape: Boolean): Float = if (isLandscape) clockLandscapeX else clockPortraitX

  fun clockY(isLandscape: Boolean): Float = if (isLandscape) clockLandscapeY else clockPortraitY

  fun clockScale(isLandscape: Boolean): Float =
    if (isLandscape) clockLandscapeScale else clockPortraitScale

  fun effectiveClockColorArgb(): Long =
    if (!clockColorCustomized) {
      when (turntableTheme) {
        TurntableTheme.EINK_PANEL -> LedClockDefaults.DEFAULT_EINK_INK_ARGB
        TurntableTheme.EINK_DARK -> LedClockDefaults.DEFAULT_EINK_DARK_INK_ARGB
        else -> clockColorArgb
      }
    } else {
      clockColorArgb
    }
}
