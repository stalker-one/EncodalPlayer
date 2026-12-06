package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.width
import android.os.Environment
import android.os.StatFs
import com.example.util.formatFileSize
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Help
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class MeItem(val label: String, val icon: ImageVector, val isNew: Boolean = false) {
  FILE_TRANSFER("File Transfer", Icons.Outlined.SyncAlt),
  PRIVATE_FOLDER("Private Folder", Icons.Outlined.Lock),
  VIDEO_PLAYLISTS("Video Playlists", Icons.AutoMirrored.Outlined.PlaylistAdd),
  MEDIA_MANAGER("Media Manager", Icons.Outlined.FolderCopy),
  LOCAL_NETWORK("Local Network", Icons.Outlined.Lan, isNew = true),
  MUSIC_PLAYER("Music Player", Icons.Outlined.MusicNote),
  CLOUD_DRIVE("Cloud Drive", Icons.Outlined.CloudQueue),
  RECYCLE_BIN("Recycle Bin", Icons.Outlined.Delete),
  STATUS_SAVER("Status Saver", Icons.Outlined.FileDownload),
  POPUP_PLAY("Custom Pop-up Play", Icons.Outlined.PictureInPictureAlt),
}

private fun MeItem.tint(): Color =
  when (this) {
    MeItem.FILE_TRANSFER -> Color(0xFF16A34A)
    MeItem.PRIVATE_FOLDER -> Color(0xFF7C3AED)
    MeItem.VIDEO_PLAYLISTS -> Color(0xFFEA580C)
    MeItem.MEDIA_MANAGER -> Color(0xFF0284C7)
    MeItem.LOCAL_NETWORK -> Color(0xFF0D9488)
    MeItem.MUSIC_PLAYER -> Color(0xFFDB2777)
    MeItem.CLOUD_DRIVE -> Color(0xFF2563EB)
    MeItem.RECYCLE_BIN -> Color(0xFFDC2626)
    MeItem.STATUS_SAVER -> Color(0xFF22C55E)
    MeItem.POPUP_PLAY -> Color(0xFF9333EA)
  }

@Composable
fun MeScreen(
  onItem: (MeItem) -> Unit,
  onAppTheme: () -> Unit,
  onSettings: () -> Unit,
  onLegal: () -> Unit,
  onHelp: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val gridItems =
    listOf(
      MeItem.FILE_TRANSFER, MeItem.PRIVATE_FOLDER, MeItem.VIDEO_PLAYLISTS,
      MeItem.MEDIA_MANAGER, MeItem.LOCAL_NETWORK, MeItem.MUSIC_PLAYER,
      MeItem.CLOUD_DRIVE, MeItem.RECYCLE_BIN,
    )
  val accent = MaterialTheme.colorScheme.primary

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(accent.copy(alpha = 0.22f), MaterialTheme.colorScheme.background),
            endY = 900f,
          )
        )
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Text(
        text = "Me",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 12.dp),
      )
      ProfileCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp))
      Spacer(Modifier.height(12.dp))
      Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Card {
          Column(modifier = Modifier.padding(vertical = 10.dp)) {
            gridItems.chunked(3).forEach { row ->
              Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                row.forEach { item ->
                  GridCell(item, Modifier.weight(1f)) { onItem(item) }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
              }
            }
          }
        }

        Card {
          ListRow(
            label = "Status Saver",
            leading = {
              Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF22C55E)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(MeItem.STATUS_SAVER.icon, null, tint = Color.White)
              }
            },
            testTag = "me_status_saver",
          ) {
            onItem(MeItem.STATUS_SAVER)
          }
        }

        Card {
          ListRow("App Theme", { Icon(Icons.Outlined.Checkroom, null, modifier = Modifier.size(30.dp)) }, "me_app_theme", onAppTheme)
          ListRow("Settings", { Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(30.dp)) }, "me_settings", onSettings)
          ListRow(
            "Custom Pop-up Play",
            { Icon(MeItem.POPUP_PLAY.icon, null, modifier = Modifier.size(30.dp)) },
            "me_popup",
          ) {
            onItem(MeItem.POPUP_PLAY)
          }
        }

        Card {
          ListRow("Legal", { Icon(Icons.Outlined.Gavel, null, modifier = Modifier.size(30.dp)) }, "me_legal", onLegal)
          ListRow("Help", { Icon(Icons.Outlined.Help, null, modifier = Modifier.size(30.dp)) }, "me_help", onHelp)
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(22.dp),
    modifier =
      Modifier.fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
  ) {
    Column { content() }
  }
}

@Composable
private fun ProfileCard(modifier: Modifier = Modifier) {
  val (total, free) =
    remember {
      runCatching {
          val st = StatFs(Environment.getExternalStorageDirectory().path)
          st.totalBytes to st.availableBytes
        }
        .getOrDefault(0L to 0L)
    }
  Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(22.dp), modifier = modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
          modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primary),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Default.PlayArrow, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
          Text("Encodal Player Hub", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "Your library, tools and settings in one place",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (total > 0) {
        LinearProgressIndicator(
          progress = { ((total - free).toFloat() / total.toFloat()).coerceIn(0f, 1f) },
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
        )
        Text(
          "${formatFileSize(free)} free of ${formatFileSize(total)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun GridCell(item: MeItem, modifier: Modifier, onClick: () -> Unit) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
    modifier = modifier.clickable(onClick = onClick).padding(vertical = 8.dp).testTag("me_${item.name.lowercase()}"),
  ) {
    Box {
      Box(
        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(item.tint().copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(item.icon, contentDescription = null, tint = item.tint(), modifier = Modifier.size(28.dp))
      }
      if (item.isNew) {
        Text(
          text = "NEW",
          color = Color.White,
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
          modifier =
            Modifier.align(Alignment.TopEnd)
              .padding(start = 38.dp)
              .background(Color(0xFFEF4565), RoundedCornerShape(4.dp))
              .padding(horizontal = 4.dp, vertical = 1.dp),
        )
      }
    }
    Text(item.label, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, maxLines = 1)
  }
}

@Composable
private fun ListRow(
  label: String,
  leading: @Composable () -> Unit,
  testTag: String,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 16.dp).testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    leading()
    Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}
