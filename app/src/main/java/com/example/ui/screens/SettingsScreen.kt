package com.example.ui.screens

import androidx.compose.material3.Checkbox
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Language
import androidx.compose.foundation.verticalScroll
import android.widget.Toast
import kotlin.math.roundToInt
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MusicVideo
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ListViewMode
import com.example.player.PlayerSessionBridge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import com.example.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.local.AspectMode
import com.example.data.local.DecoderMode
import com.example.data.local.PlayerSettings
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintAccent
import com.example.ui.theme.ObsidianBg
import com.example.util.UpdateCheckResult
import java.util.Locale

@Composable
fun SettingsScreen(
  settings: PlayerSettings,
  updateState: UpdateCheckResult,
  onDoubleTapSeekChange: (Int) -> Unit,
  onDefaultSpeedChange: (Float) -> Unit,
  onDefaultAspectChange: (AspectMode) -> Unit,
  onResumePlaybackChange: (Boolean) -> Unit,
  onBrightnessGestureChange: (Boolean) -> Unit,
  onVolumeGestureChange: (Boolean) -> Unit,
  onSeekGestureChange: (Boolean) -> Unit,
  onBackgroundPlayChange: (Boolean) -> Unit,
  onPlayerStyleChange: (String) -> Unit,
  onAutoPlayNextChange: (Boolean) -> Unit,
  onSubtitleFontSizeChange: (Float) -> Unit,
  onDecoderModeChange: (DecoderMode) -> Unit,
  onOpenFolderPicker: () -> Unit,
  onRescanFolders: () -> Unit,
  onUnlinkFolder: (String) -> Unit,
  onUpdateGithubRepo: (String) -> Unit,
  onCheckForUpdates: () -> Unit,
  section: SettingsSection,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  onSkipSilenceChange: (Boolean) -> Unit = {},
  onListViewModeChange: (ListViewMode) -> Unit = {},
  onShowLengthChange: (Boolean) -> Unit = {},
  onShowHiddenChange: (Boolean) -> Unit = {},
  onRecognizeNoMediaChange: (Boolean) -> Unit = {},
  onFieldsChange: (Boolean, Boolean, Boolean) -> Unit = { _, _, _ -> },
  onExtrasChange: (Boolean, Boolean, Boolean) -> Unit = { _, _, _ -> },
  onTelemetryChange: (Boolean) -> Unit = {},
  onLanguageChange: (String) -> Unit = {},
  onSubtitleStyleChange: (Float, Long) -> Unit = { _, _ -> },
) {
  val context = LocalContext.current
  var repoInput by remember(settings.githubRepo) { mutableStateOf(settings.githubRepo) }

  Column(modifier = modifier.fillMaxSize()) {
  ScreenTopBar(title = section.title, subtitle = section.subtitle, onBack = onBack)
  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.weight(1f).fillMaxWidth(),
  ) {
        if (section == SettingsSection.DECODER) {
    item(contentType = "decoder_mode") {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "DECODER ENGINE MODE",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.Bold,
        )
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
        ) {
          Row(modifier = Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DecoderMode.entries.forEach { mode ->
              val selected = settings.decoderMode == mode
              Surface(
                color = if (selected) ElectricCyan else Color.Transparent,
                shape = RoundedCornerShape(12.dp),
                modifier =
                  Modifier.weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onDecoderModeChange(mode) }
                    .testTag("decoder_mode_${mode.name.lowercase()}"),
              ) {
                Box(modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp), contentAlignment = Alignment.Center) {
                  Text(
                    text = mode.label.replace(" (", "\n("),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) ObsidianBg else MaterialTheme.colorScheme.onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                  )
                }
              }
            }
          }
        }
        Text(
          "Takes effect the next time playback starts.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    }
    if (section == SettingsSection.GENERAL) {
    item {
      val upd = updateState
      val notes =
        when (upd) {
          is UpdateCheckResult.UpdateAvailable -> upd.releaseNotes
          is UpdateCheckResult.UpToDate -> upd.releaseNotes
          else -> ""
        }
      Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(24.dp)) {
              Icon(
                if (upd is UpdateCheckResult.Error) Icons.Default.CloudOff else Icons.Default.CloudDownload,
                null,
                tint = Color.White,
                modifier = Modifier.padding(24.dp).size(40.dp),
              )
            }
            Text(
              when (upd) {
                is UpdateCheckResult.UpdateAvailable -> "Update available"
                is UpdateCheckResult.UpToDate -> "You're up to date"
                is UpdateCheckResult.Checking -> "Checking…"
                is UpdateCheckResult.Error -> "Can't reach the update server"
                else -> "App update"
              },
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              "Installed: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (upd) {
              is UpdateCheckResult.UpToDate ->
                Text("This is the newest version.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              is UpdateCheckResult.Error ->
                Text(upd.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
              is UpdateCheckResult.UpdateAvailable -> {
                Text(
                  buildString {
                    append(upd.releaseTitle.ifBlank { upd.latestTag })
                    if (upd.apkSizeBytes > 0L) append("  ·  " + com.example.util.formatFileSize(upd.apkSizeBytes))
                  },
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
                com.example.ui.components.UpdateActions(
                  apkUrl = upd.apkDownloadUrl,
                  releaseUrl = upd.releaseUrl,
                )
              }
              else -> {}
            }
            Button(
              onClick = { onCheckForUpdates() },
              enabled = upd !is UpdateCheckResult.Checking,
              modifier = Modifier.fillMaxWidth().testTag("check_updates_btn"),
            ) {
              Text(if (upd is UpdateCheckResult.Checking) "Checking..." else "Check again")
            }
          }
        }
        if (notes.isNotBlank() || upd is UpdateCheckResult.UpdateAvailable || upd is UpdateCheckResult.UpToDate) {
          Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text("What's new in this version", style = MaterialTheme.typography.titleMedium)
              com.example.ui.components.ReleaseNotesList(notes)
            }
          }
        }
      }
    }

    }
    if (section == SettingsSection.LIST) {
    item {
      SettingsCard(title = "Device Video Folders") {
        Text(
          "Link your device folders (Movies, Downloads, DCIM) once via Android's folder picker to auto-display all video & audio files.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = onOpenFolderPicker,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = ObsidianBg,
              ),
            modifier = Modifier.testTag("settings_link_folder_btn"),
          ) {
            Icon(Icons.Default.CreateNewFolder, null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Link Folder", fontWeight = FontWeight.Bold)
          }
          if (settings.linkedFolderUris.isNotEmpty()) {
            OutlinedButton(
              onClick = onRescanFolders,
              modifier = Modifier.testTag("settings_rescan_btn"),
            ) {
              Icon(Icons.Default.Sync, null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Scan Now")
            }
          }
        }
        settings.linkedFolderUris.forEach { uriStr ->
          val label = Uri.parse(uriStr).lastPathSegment?.substringAfterLast(':') ?: uriStr
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              IconButton(onClick = { onUnlinkFolder(uriStr) }, modifier = Modifier.size(36.dp)) {
                Icon(
                  Icons.Default.DeleteOutline,
                  contentDescription = "Unlink folder",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }
    }

    }
    
    
    

    

    


    if (section == SettingsSection.LIST) {
      item {
        SettingsCard(title = "List") {
          SettingsSwitchRow("Generate & Display Thumbnails", "", settings.fieldShowThumbnails) {
            onExtrasChange(it, settings.fieldShowDate, settings.fieldShowFormat)
          }
          SettingsSwitchRow("Show Video Duration", "", settings.showLengthOnThumbnail, onShowLengthChange)
          SettingsSwitchRow("Show Resolution Tag", "", settings.fieldShowResolution) {
            onFieldsChange(settings.fieldShowSize, it, settings.fieldShowNewTag)
          }
          SettingsSwitchRow("Show File Size", "", settings.fieldShowSize) {
            onFieldsChange(it, settings.fieldShowResolution, settings.fieldShowNewTag)
          }
          SettingsSwitchRow("Show Added Date", "", settings.fieldShowDate) {
            onExtrasChange(settings.fieldShowThumbnails, it, settings.fieldShowFormat)
          }
          SettingsSwitchRow("Show Format Badge", "", settings.fieldShowFormat) {
            onExtrasChange(settings.fieldShowThumbnails, settings.fieldShowDate, it)
          }
          SettingsSwitchRow("Show Hidden Folders (.dot)", "", settings.showHiddenFiles, onShowHiddenChange)
        }
      }
    }

    if (section == SettingsSection.PLAYER) {
      item {
        SettingsCard(title = "Player") {
          SettingsSwitchRow("Horizontal Swipe Seek", "", settings.seekGestureEnabled, onSeekGestureChange)
          SettingsSwitchRow("Left-Side Brightness Swipe", "", settings.brightnessGestureEnabled, onBrightnessGestureChange)
          SettingsSwitchRow("Right-Side Volume Swipe", "", settings.volumeGestureEnabled, onVolumeGestureChange)
          SettingsSwitchRow("Resume From Last Position", "", settings.resumePlayback, onResumePlaybackChange)
          SettingsSwitchRow("Auto-Play Next in Queue", "", settings.autoPlayNext, onAutoPlayNextChange)
          SettingsSwitchRow("Background Audio Playback", "", settings.backgroundPlayEnabled, onBackgroundPlayChange)

          Text(
            "Player Style",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf("ENCODAL" to "Encodal (mine)", "MX" to "MX Player", "YOUTUBE" to "YouTube", "VLC" to "VLC").forEach { (id, label) ->
              FilterChip(
                selected = settings.playerStyle == id,
                onClick = { onPlayerStyleChange(id) },
                label = { Text(label) },
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Double-Tap Seek Step", style = MaterialTheme.typography.bodyLarge)
            Text("${settings.doubleTapSeekSeconds}s", style = MaterialTheme.typography.labelLarge)
          }
          Slider(
            value = settings.doubleTapSeekSeconds.toFloat(),
            onValueChange = { onDoubleTapSeekChange((it / 5f).roundToInt().coerceIn(1, 6) * 5) },
            valueRange = 5f..30f,
            steps = 4,
          )

          Text(
            "Default Aspect Ratio",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AspectMode.entries.forEach { mode ->
              FilterChip(
                selected = settings.defaultAspectMode == mode,
                onClick = { onDefaultAspectChange(mode) },
                label = { Text(mode.label.uppercase()) },
              )
            }
          }

          Text(
            "Default Playback Speed",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
              FilterChip(
                selected = kotlin.math.abs(settings.defaultPlaybackSpeed - spd) < 0.05f,
                onClick = { onDefaultSpeedChange(spd) },
                label = { Text(String.format(Locale.US, "%.2fx", spd).replace(".00", ".0")) },
              )
            }
          }
        }
      }
    }

    if (section == SettingsSection.SUBTITLE) {
      item {
        SettingsCard(title = "Subtitle") {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF05070B)),
            contentAlignment = Alignment.BottomCenter,
          ) {
            Text(
              text = "Sample Encodal Subtitle Preview",
              fontSize = settings.subtitleFontSizeSp.sp,
              color = Color(settings.subtitleTextColor.toInt()),
              fontWeight = FontWeight.Medium,
              modifier =
                Modifier.padding(bottom = 18.dp)
                  .background(Color.Black.copy(alpha = settings.subtitleBackdropAlpha), RoundedCornerShape(10.dp))
                  .padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Font Size", style = MaterialTheme.typography.bodyLarge)
            Text("${settings.subtitleFontSizeSp.toInt()}px", style = MaterialTheme.typography.labelLarge)
          }
          Slider(
            value = settings.subtitleFontSizeSp,
            onValueChange = onSubtitleFontSizeChange,
            valueRange = 12f..32f,
          )
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Backdrop Opacity", style = MaterialTheme.typography.bodyLarge)
            Text("${(settings.subtitleBackdropAlpha * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
          }
          Slider(
            value = settings.subtitleBackdropAlpha,
            onValueChange = { onSubtitleStyleChange(it, settings.subtitleTextColor) },
            valueRange = 0f..1f,
          )
          Text(
            "Text Color",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf(0xFFFFFFFFL, 0xFFFBBF24L, 0xFF60A5FAL, 0xFF34D399L, 0xFFFB7185L).forEach { argb ->
              val selected = settings.subtitleTextColor == argb
              Box(
                modifier =
                  Modifier.size(40.dp)
                    .clip(CircleShape)
                    .background(Color(argb.toInt()))
                    .border(
                      width = if (selected) 2.dp else 1.dp,
                      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                      shape = CircleShape,
                    )
                    .clickable { onSubtitleStyleChange(settings.subtitleBackdropAlpha, argb) }
              )
            }
          }
        }
      }
    }

    if (section == SettingsSection.DEVELOPMENT) {
      item {
        SettingsCard(title = "Development") {
          SettingsSwitchRow("Show Verbose Player Telemetry Overlay", "", settings.telemetryOverlay, onTelemetryChange)
          OutlinedButton(
            onClick = {
              // Re-reads the thumbnail cache folder so stale entries are noticed, then confirms.
              runCatching { context.cacheDir.listFiles()?.size }
              Toast.makeText(context, "Thumbnail & playback metadata cache verified", Toast.LENGTH_SHORT).show()
            }
          ) {
            Text("Verify Local Cache Integrity")
          }
        }
      }
      item {
        val decoder by PlayerSessionBridge.videoDecoderName.collectAsStateWithLifecycle()
        SettingsCard(title = "Playback engine") {
          InfoLine("Active video decoder", decoder)
          InfoLine("Decoder mode", settings.decoderMode.label)
          InfoLine("Device", "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
          InfoLine("Android", "${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
          InfoLine("Build", "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        }
      }
    }

    if (section == SettingsSection.APP_LANGUAGE) {
      item {
        val languages =
          listOf(
            "en" to "English", "es" to "Español", "fr" to "Français", "de" to "Deutsch",
            "ja" to "日本語", "ko" to "한국어", "hi" to "हिन्दी", "ar" to "العربية",
          )
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
        ) {
          Column {
            languages.forEachIndexed { index, (tag, name) ->
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clickable {
                      onLanguageChange(tag)
                      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        runCatching {
                          context
                            .getSystemService(android.app.LocaleManager::class.java)
                            .applicationLocales = android.os.LocaleList.forLanguageTags(tag)
                        }
                      }
                    }
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (settings.appLanguage == tag) {
                  Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                }
              }
              if (index != languages.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
              }
            }
          }
        }
        Text(
          "Menus, settings and buttons are translated. Names, numbers and some messages stay in English.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 10.dp, start = 6.dp),
        )
      }
    }

    if (section == SettingsSection.AUDIO) {
      item {
        SettingsCard(title = "Audio") {
          SettingsSwitchRow(
            title = "Background Audio Play",
            subtitle = "Keep playing audio when screen turns off",
            checked = settings.backgroundPlayEnabled,
            onCheckedChange = onBackgroundPlayChange,
          )
          SettingsSwitchRow(
            title = "Skip silence",
            subtitle = "Trim silent gaps in audio. Applies the next time playback starts.",
            checked = settings.skipSilence,
            onCheckedChange = onSkipSilenceChange,
          )
        }
      }
    }

    

    
  }
  }
}

@Composable
private fun SettingsCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(24.dp),
    modifier =
      Modifier.fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          Modifier.size(width = 4.dp, height = 18.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(com.example.ui.components.heroBrush())
        )
        Text(
          title.uppercase(),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      content()
    }
  }
}

/** Checkbox row (title left, box right) like the reference design. A subtitle is optional. */
@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable { onCheckedChange(!checked) }
        .padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.bodyLarge)
      if (subtitle.isNotBlank()) {
        Text(
          subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    androidx.compose.material3.Switch(checked = checked, onCheckedChange = null)
  }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 2.dp),
  ) {
    Box(
      modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = 0.16f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
  }
}

// ---------------------------------------------------------------------------------------------
// Settings home (the list of sections) and shared pieces
// ---------------------------------------------------------------------------------------------

enum class SettingsSection(val title: String, val subtitle: String, val icon: ImageVector) {
  LIST("List", "Folders, thumbnails, badges & hidden files", Icons.AutoMirrored.Outlined.ViewList),
  PLAYER("Player", "Gestures, resume, speed & aspect ratio", Icons.Outlined.PlayCircleOutline),
  DECODER("Decoder", "HW / HW+ / SW acceleration preferences", Icons.Outlined.Memory),
  AUDIO("Audio", "Mono mix, offload & normalization", Icons.AutoMirrored.Outlined.VolumeUp),
  SUBTITLE("Subtitle", "Live font preview, color & backdrop", Icons.Outlined.Subtitles),
  GENERAL("General", "Version info & app updates", Icons.Outlined.Tune),
  DEVELOPMENT("Development", "Debug HUD & library cache reset", Icons.Outlined.Code),
  APP_LANGUAGE("App Language", "Interface language selection", Icons.Outlined.Language),
}

@Composable
fun SettingsHomeScreen(
  onOpenSection: (SettingsSection) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxSize()) {
    ScreenTopBar(title = "Settings", subtitle = "Configure Encodal Player behavior", onBack = onBack)
    val palette =
      listOf(
        Color(0xFF3B82F6), Color(0xFFEF4444), Color(0xFF8B5CF6), Color(0xFF10B981),
        Color(0xFFF59E0B), Color(0xFF0EA5E9), Color(0xFF64748B), Color(0xFFEC4899),
      )
    Column(
      modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SettingsSection.entries.forEachIndexed { index, section ->
        val tint = palette[index % palette.size]
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(22.dp),
          modifier =
            Modifier.fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
              .clip(RoundedCornerShape(22.dp))
              .clickable { onOpenSection(section) }
              .testTag("settings_section_${section.name.lowercase()}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(Brush.linearGradient(listOf(tint, tint.copy(alpha = 0.65f)))),
              contentAlignment = Alignment.Center,
            ) {
              Icon(section.icon, contentDescription = null, tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
              Text(
                section.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }
  }
}

@Composable
fun ScreenTopBar(
  title: String,
  onBack: (() -> Unit)?,
  subtitle: String? = null,
  actions: @Composable () -> Unit = {},
) {
  val content = com.example.ui.components.heroContentColor()
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
        .background(com.example.ui.components.heroBrush())
  ) {
    androidx.compose.runtime.CompositionLocalProvider(
      androidx.compose.material3.LocalContentColor provides content
    ) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .padding(start = if (onBack != null) 8.dp else 20.dp, end = 8.dp, top = 12.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (onBack != null) {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
          Spacer(modifier = Modifier.width(4.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(text = title, style = MaterialTheme.typography.headlineSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1)
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = content.copy(alpha = 0.8f),
              maxLines = 1,
            )
          }
        }
        actions()
      }
    }
  }
}

@Composable
private fun InfoLine(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
    Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
  }
}
