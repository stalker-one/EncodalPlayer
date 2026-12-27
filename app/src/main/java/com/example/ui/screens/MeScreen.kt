package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.HorizontalDivider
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

/** Lets other screens (the Home header) open the same pages the Me tab opens. */
object MeNav {
  @Volatile var open: (MeItem) -> Unit = {}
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

private fun MeItem.subtitle(): String =
  when (this) {
    MeItem.FILE_TRANSFER -> "Send & receive over Wi-Fi"
    MeItem.PRIVATE_FOLDER -> "Lock videos away"
    MeItem.VIDEO_PLAYLISTS -> "Your saved lists"
    MeItem.MEDIA_MANAGER -> "Move, rename, clean up"
    MeItem.LOCAL_NETWORK -> "Play from LAN / SMB"
    MeItem.MUSIC_PLAYER -> "Songs & albums"
    MeItem.CLOUD_DRIVE -> "Stream from the cloud"
    MeItem.RECYCLE_BIN -> "Restore deleted files"
    MeItem.STATUS_SAVER -> "Save statuses"
    MeItem.POPUP_PLAY -> "Floating player"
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
  val (total, free) =
    remember {
      runCatching {
          val st = StatFs(Environment.getExternalStorageDirectory().path)
          st.totalBytes to st.availableBytes
        }
        .getOrDefault(0L to 0L)
    }
  val usedFraction = if (total > 0) ((total - free).toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
  val content = com.example.ui.components.heroContentColor()

  Column(
    modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    // Profile card: logo + name on the left, storage ring on the right.
    Surface(
      shape = RoundedCornerShape(30.dp),
      color = Color.Transparent,
      modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(com.example.ui.components.heroBrush()),
    ) {
      Row(
        modifier = Modifier.padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        com.example.ui.components.BrandLogo(size = 68.dp)
        Column(modifier = Modifier.weight(1f)) {
          Text("Encodal Player", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = content)
          Text(
            if (total > 0) "${formatFileSize(free)} free of ${formatFileSize(total)}" else "Video • Music • Transfer",
            style = MaterialTheme.typography.bodySmall,
            color = content.copy(alpha = 0.85f),
          )
        }
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
          CircularProgressIndicator(
            progress = { 1f },
            modifier = Modifier.fillMaxSize(),
            color = content.copy(alpha = 0.25f),
            strokeWidth = 7.dp,
          )
          CircularProgressIndicator(
            progress = { usedFraction.coerceAtLeast(0.02f) },
            modifier = Modifier.fillMaxSize(),
            color = content,
            strokeWidth = 7.dp,
          )
          Text("${(usedFraction * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = content)
        }
      }
    }

    // Quick actions
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      listOf(MeItem.FILE_TRANSFER, MeItem.PRIVATE_FOLDER, MeItem.VIDEO_PLAYLISTS).forEach { item ->
        val tint = item.tint()
        Surface(
          color = tint.copy(alpha = 0.14f),
          shape = RoundedCornerShape(50),
          modifier = Modifier.weight(1f).clip(RoundedCornerShape(50)).clickable { onItem(item) }.testTag("me_quick_${item.name.lowercase()}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
          ) {
            Icon(item.icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Text(item.label.substringBefore(' '), style = MaterialTheme.typography.labelLarge, color = tint, fontWeight = FontWeight.Bold, maxLines = 1)
          }
        }
      }
    }

    MeGroup("Library", listOf(MeItem.VIDEO_PLAYLISTS, MeItem.MUSIC_PLAYER, MeItem.MEDIA_MANAGER, MeItem.RECYCLE_BIN), onItem)
    MeGroup("Share & connect", listOf(MeItem.FILE_TRANSFER, MeItem.LOCAL_NETWORK, MeItem.CLOUD_DRIVE), onItem)
    MeGroup("Tools", listOf(MeItem.PRIVATE_FOLDER, MeItem.STATUS_SAVER, MeItem.POPUP_PLAY), onItem)

    SectionLabel("App")
    Card {
      ListRow("App Theme", Icons.Outlined.Palette, Color(0xFF5B6CE0), "me_app_theme", onAppTheme)
      RowDivider()
      ListRow("Settings", Icons.Outlined.Settings, Color(0xFF0EA5E9), "me_settings", onSettings)
      RowDivider()
      ListRow("Legal & Licenses", Icons.Outlined.Gavel, Color(0xFF10B981), "me_legal", onLegal, trailing = Icons.Outlined.Description)
      RowDivider()
      ListRow("Help & Feedback", Icons.Outlined.Help, Color(0xFFA855F7), "me_help", onHelp)
    }
    Spacer(Modifier.height(4.dp))
  }
}

@Composable
private fun MeGroup(title: String, items: List<MeItem>, onItem: (MeItem) -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    SectionLabel(title)
    Card {
      items.forEachIndexed { index, item ->
        if (index > 0) RowDivider()
        val tint = item.tint()
        Row(
          modifier = Modifier.fillMaxWidth().clickable { onItem(item) }.padding(horizontal = 14.dp, vertical = 12.dp).testTag("me_${item.name.lowercase()}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(tint, tint.copy(alpha = 0.65f)))),
            contentAlignment = Alignment.Center,
          ) {
            Icon(item.icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
          }
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(item.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              if (item.isNew) {
                Text(
                  "NEW",
                  color = Color.White,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.background(Color(0xFF5B6CE0), RoundedCornerShape(5.dp)).padding(horizontal = 5.dp, vertical = 1.dp),
                )
              }
            }
            Text(item.subtitle(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }
  }
}

@Composable
private fun SectionLabel(text: String) {
  Text(
    text.uppercase(),
    style = MaterialTheme.typography.labelMedium,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(start = 4.dp),
  )
}

@Composable
private fun RowDivider() {
  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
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
private fun StorageCard() {
  val (total, free) =
    remember {
      runCatching {
          val st = StatFs(Environment.getExternalStorageDirectory().path)
          st.totalBytes to st.availableBytes
        }
        .getOrDefault(0L to 0L)
    }
  val content = com.example.ui.components.heroContentColor()
  Surface(
    color = content.copy(alpha = 0.16f),
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Storage, null, tint = content, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text("Device storage", style = MaterialTheme.typography.bodyLarge, color = content, modifier = Modifier.weight(1f))
        if (total > 0) {
          Text(
            "${formatFileSize(total - free)} / ${formatFileSize(total)}",
            style = MaterialTheme.typography.labelLarge,
            color = content.copy(alpha = 0.9f),
          )
        }
      }
      LinearProgressIndicator(
        progress = { if (total > 0) ((total - free).toFloat() / total.toFloat()).coerceIn(0.02f, 1f) else 0.02f },
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
        color = content,
        trackColor = content.copy(alpha = 0.25f),
      )
    }
  }
}

@Composable
private fun ToolCard(item: MeItem, modifier: Modifier, onClick: () -> Unit) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(22.dp),
    modifier =
      modifier
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
        .clip(RoundedCornerShape(22.dp))
        .clickable(onClick = onClick)
        .testTag("me_${item.name.lowercase()}"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.padding(14.dp).heightIn(min = 52.dp),
    ) {
      Box {
        Box(
          modifier =
            Modifier.size(46.dp)
              .clip(RoundedCornerShape(15.dp))
              .background(Brush.linearGradient(listOf(item.tint().copy(alpha = 0.30f), item.tint().copy(alpha = 0.12f)))),
          contentAlignment = Alignment.Center,
        ) {
          Icon(item.icon, contentDescription = null, tint = item.tint(), modifier = Modifier.size(25.dp))
        }
        if (item.isNew) {
          Text(
            text = "NEW",
            color = Color.White,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            modifier =
              Modifier.align(Alignment.TopEnd)
                .background(Color(0xFF5B6CE0), RoundedCornerShape(4.dp))
                .padding(horizontal = 3.dp, vertical = 1.dp),
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(item.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(
          item.subtitle(),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
        )
      }
    }
  }
}

@Composable
private fun ListRow(
  label: String,
  icon: ImageVector,
  tint: Color,
  testTag: String,
  onClick: () -> Unit,
  trailing: ImageVector? = null,
) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 16.dp).testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Icon(icon, null, tint = tint, modifier = Modifier.size(26.dp))
    Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
    Icon(trailing ?: Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}
