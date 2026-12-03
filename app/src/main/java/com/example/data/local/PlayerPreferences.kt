package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.playerDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "encodal_player_prefs")

enum class AspectMode(val label: String) {
  FIT("Fit"),
  FILL("Crop / Fill"),
  STRETCH("Stretch"),
  RATIO_16_9("16:9"),
  RATIO_4_3("4:3"),
}

enum class DecoderMode(val label: String) {
  HW("HW Decoder"),
  HW_PLUS("HW+ (Recommended)"),
  SW("SW Decoder"),
}

data class PlayerSettings(
  val doubleTapSeekSeconds: Int = 10,
  val defaultPlaybackSpeed: Float = 1.0f,
  val defaultAspectMode: AspectMode = AspectMode.FIT,
  val resumePlayback: Boolean = true,
  val brightnessGestureEnabled: Boolean = true,
  val volumeGestureEnabled: Boolean = true,
  val seekGestureEnabled: Boolean = true,
  val backgroundPlayEnabled: Boolean = false,
  val autoPlayNext: Boolean = true,
  val subtitleFontSizeSp: Float = 18f,
  val useDarkTheme: Boolean = true,
  val linkedFolderUris: Set<String> = emptySet(),
  val githubRepo: String = "stalker-one/EncodalPlayer",
  val onboardingShown: Boolean = false,
  val decoderMode: DecoderMode = DecoderMode.HW_PLUS,
) {
  companion object {
    val Default =
      PlayerSettings(
        doubleTapSeekSeconds = 10,
        defaultPlaybackSpeed = 1.0f,
        defaultAspectMode = AspectMode.FIT,
        resumePlayback = true,
        brightnessGestureEnabled = true,
        volumeGestureEnabled = true,
        seekGestureEnabled = true,
        backgroundPlayEnabled = false,
        autoPlayNext = true,
        subtitleFontSizeSp = 18f,
        useDarkTheme = true,
        linkedFolderUris = emptySet(),
        githubRepo = "stalker-one/EncodalPlayer",
        onboardingShown = false,
        decoderMode = DecoderMode.HW_PLUS,
      )
  }
}

class PlayerPreferences(private val context: Context) {

  private object Keys {
    val DOUBLE_TAP_SEEK = intPreferencesKey("double_tap_seek_seconds")
    val DEFAULT_SPEED = floatPreferencesKey("default_playback_speed")
    val DEFAULT_ASPECT = stringPreferencesKey("default_aspect_mode")
    val RESUME_PLAYBACK = booleanPreferencesKey("resume_playback")
    val BRIGHTNESS_GESTURE = booleanPreferencesKey("brightness_gesture")
    val VOLUME_GESTURE = booleanPreferencesKey("volume_gesture")
    val SEEK_GESTURE = booleanPreferencesKey("seek_gesture")
    val BACKGROUND_PLAY = booleanPreferencesKey("background_play")
    val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
    val SUBTITLE_FONT_SIZE = floatPreferencesKey("subtitle_font_size")
    val USE_DARK_THEME = booleanPreferencesKey("use_dark_theme")
    val LINKED_FOLDERS = stringSetPreferencesKey("linked_folder_uris")
    val GITHUB_REPO = stringPreferencesKey("github_repo")
    val ONBOARDING_SHOWN = booleanPreferencesKey("onboarding_shown")
    val DECODER_MODE = stringPreferencesKey("decoder_mode")
  }

  val settingsFlow: Flow<PlayerSettings> =
    context.playerDataStore.data.map { prefs ->
      val aspectName = prefs[Keys.DEFAULT_ASPECT] ?: AspectMode.FIT.name
      val aspectMode =
        AspectMode.entries.firstOrNull { it.name == aspectName } ?: AspectMode.FIT
      PlayerSettings(
        doubleTapSeekSeconds = prefs[Keys.DOUBLE_TAP_SEEK] ?: 10,
        defaultPlaybackSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
        defaultAspectMode = aspectMode,
        resumePlayback = prefs[Keys.RESUME_PLAYBACK] ?: true,
        brightnessGestureEnabled = prefs[Keys.BRIGHTNESS_GESTURE] ?: true,
        volumeGestureEnabled = prefs[Keys.VOLUME_GESTURE] ?: true,
        seekGestureEnabled = prefs[Keys.SEEK_GESTURE] ?: true,
        backgroundPlayEnabled = prefs[Keys.BACKGROUND_PLAY] ?: false,
        autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
        subtitleFontSizeSp = prefs[Keys.SUBTITLE_FONT_SIZE] ?: 18f,
        useDarkTheme = prefs[Keys.USE_DARK_THEME] ?: true,
        linkedFolderUris = prefs[Keys.LINKED_FOLDERS] ?: emptySet(),
        githubRepo = prefs[Keys.GITHUB_REPO] ?: "stalker-one/EncodalPlayer",
        onboardingShown = prefs[Keys.ONBOARDING_SHOWN] ?: false,
        decoderMode =
          DecoderMode.entries.firstOrNull { it.name == prefs[Keys.DECODER_MODE] }
            ?: DecoderMode.HW_PLUS,
      )
    }

  suspend fun updateDoubleTapSeek(seconds: Int) {
    context.playerDataStore.edit { it[Keys.DOUBLE_TAP_SEEK] = seconds }
  }

  suspend fun updateDefaultSpeed(speed: Float) {
    context.playerDataStore.edit { it[Keys.DEFAULT_SPEED] = speed }
  }

  suspend fun updateDefaultAspect(mode: AspectMode) {
    context.playerDataStore.edit { it[Keys.DEFAULT_ASPECT] = mode.name }
  }

  suspend fun setResumePlayback(enabled: Boolean) {
    context.playerDataStore.edit { it[Keys.RESUME_PLAYBACK] = enabled }
  }

  suspend fun setBrightnessGesture(enabled: Boolean) {
    context.playerDataStore.edit { it[Keys.BRIGHTNESS_GESTURE] = enabled }
  }

  suspend fun setVolumeGesture(enabled: Boolean) {
    context.playerDataStore.edit { it[Keys.VOLUME_GESTURE] = enabled }
  }

  suspend fun setSeekGesture(enabled: Boolean) {
    context.playerDataStore.edit { it[Keys.SEEK_GESTURE] = enabled }
  }

  suspend fun setBackgroundPlay(enabled: Boolean) {
    context.playerDataStore.edit { it[Keys.BACKGROUND_PLAY] = enabled }
  }

  suspend fun setAutoPlayNext(enabled: Boolean) {
    context.playerDataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
  }

  suspend fun setSubtitleFontSize(sizeSp: Float) {
    context.playerDataStore.edit { it[Keys.SUBTITLE_FONT_SIZE] = sizeSp }
  }

  suspend fun setUseDarkTheme(dark: Boolean) {
    context.playerDataStore.edit { it[Keys.USE_DARK_THEME] = dark }
  }

  suspend fun addLinkedFolderUri(uri: String) {
    context.playerDataStore.edit { prefs ->
      val current = prefs[Keys.LINKED_FOLDERS] ?: emptySet()
      prefs[Keys.LINKED_FOLDERS] = current + uri
    }
  }

  suspend fun removeLinkedFolderUri(uri: String) {
    context.playerDataStore.edit { prefs ->
      val current = prefs[Keys.LINKED_FOLDERS] ?: emptySet()
      prefs[Keys.LINKED_FOLDERS] = current - uri
    }
  }

  suspend fun setGithubRepo(repo: String) {
    context.playerDataStore.edit { it[Keys.GITHUB_REPO] = repo.trim() }
  }

  suspend fun setOnboardingShown(shown: Boolean) {
    context.playerDataStore.edit { it[Keys.ONBOARDING_SHOWN] = shown }
  }

  suspend fun setDecoderMode(mode: DecoderMode) {
    context.playerDataStore.edit { it[Keys.DECODER_MODE] = mode.name }
  }
}
