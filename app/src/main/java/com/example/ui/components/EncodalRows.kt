package com.example.ui.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MediaEntryEntity
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintAccent
import com.example.util.formatFileSize

/** Display model for one folder row/tile on the Folders screen. */
data class FolderRowUi(
  val key: String,
  val name: String,
  val subtitle: String,
  val countLabel: String,
  val sizeLabel: String,
  val tint: Color,
  val onClick: () -> Unit,
)

fun folderTintFor(name: String): Color =
  when {
    name.contains("camera", ignoreCase = true) || name.contains("dcim", ignoreCase = true) ->
      Color(0xFF3B82F6)
    name.contains("movie", ignoreCase = true) || name.contains("video", ignoreCase = true) ->
      Color(0xFFFBBF24)
    name.contains("download", ignoreCase = true) -> Color(0xFF34D399)
    name.contains("whatsapp", ignoreCase = true) -> Color(0xFF22C55E)
    name.contains("screen", ignoreCase = true) -> Color(0xFFA78BFA)
    name.contains("anime", ignoreCase = true) -> Color(0xFFFB7185)
    else -> ElectricCyan
  }

@Composable
private fun FolderIconBox(tint: Color, boxSize: Int, modifier: Modifier = Modifier) {
  Box(
    modifier =
      modifier.size(boxSize.dp).clip(RoundedCornerShape(13.dp)).background(tint.copy(alpha = 0.16f)),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.Default.Folder,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size((boxSize * 0.56f).dp),
    )
  }
}

/** Wide folder row used by the list layout of the Folders screen. */
@Composable
fun FolderListRow(item: FolderRowUi, modifier: Modifier = Modifier) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(16.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = item.onClick)
        .testTag("folder_card_${item.name}"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      FolderIconBox(tint = item.tint, boxSize = 46)
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = item.name,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = item.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = item.countLabel,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        if (item.sizeLabel.isNotEmpty()) {
          Text(
            text = item.sizeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

/** Compact two-column folder tile used by the grid layout of the Folders screen. */
@Composable
fun FolderGridTile(item: FolderRowUi, modifier: Modifier = Modifier) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(18.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = item.onClick)
        .testTag("folder_card_${item.name}"),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      FolderIconBox(tint = item.tint, boxSize = 42)
      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = item.name,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = listOf(item.countLabel, item.sizeLabel).filter { it.isNotEmpty() }.joinToString(" • "),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

private const val NEW_WINDOW_MS = 3L * 24L * 60L * 60L * 1000L

/** Video/audio/image row for the folder contents screen: thumbnail, tags, size, and ⋮ menu. */
@Composable
fun VideoListRow(
  entry: MediaEntryEntity,
  onPlay: () -> Unit,
  onMore: () -> Unit,
  modifier: Modifier = Modifier,
  showSize: Boolean = true,
  showResolution: Boolean = true,
  showNewTag: Boolean = true,
  showLength: Boolean = true,
  showThumbnail: Boolean = true,
  showDate: Boolean = false,
  showFormat: Boolean = true,
  selectionMode: Boolean = false,
  selected: Boolean = false,
  onLongPress: (() -> Unit)? = null,
) {
  val isNew = remember(entry.addedAt) { System.currentTimeMillis() - entry.addedAt < NEW_WINDOW_MS }
  val sizeText = remember(entry.fileSizeBytes) { formatFileSize(entry.fileSizeBytes) }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(16.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
        .clip(RoundedCornerShape(16.dp))
        .combinedClickable(onClick = onPlay, onLongClick = onLongPress)
        .testTag("media_item_card_${entry.id}"),
  ) {
    Row(
      modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (selectionMode) {
        Icon(
          imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
          contentDescription = if (selected) "Selected" else "Not selected",
          tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(end = 10.dp).size(24.dp),
        )
      }
      Box(modifier = Modifier.width(112.dp).aspectRatio(16f / 9f)) {
        if (showThumbnail) {
          MediaThumbnailBox(
            entry = entry,
            showFormatBadge = false,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Box(
            modifier =
              Modifier.fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
          )
        }
        if (showLength && entry.durationMs > 0L) {
          Text(
            text = com.example.util.formatDuration(entry.durationMs),
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier =
              Modifier.align(Alignment.BottomEnd)
                .padding(4.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                .padding(horizontal = 4.dp, vertical = 1.dp),
          )
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = entry.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (showResolution) {
            entry.resolutionLabel?.let { Tag(text = it, color = CobaltBlue, textColor = ElectricCyan) }
          }
          if (showFormat) {
            val format = entry.mimeType.substringAfter('/', "").uppercase().take(6)
            if (format.isNotBlank()) Tag(text = format, color = MaterialTheme.colorScheme.outline, textColor = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          if (isNew && showNewTag) Tag(text = "NEW", color = MintAccent, textColor = MintAccent)
          if (showSize && sizeText.isNotEmpty()) {
            Text(
              text = sizeText,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }
          if (showDate && entry.addedAt > 0L) {
            Text(
              text = remember(entry.addedAt) { java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT).format(java.util.Date(entry.addedAt)) },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }
        }
      }
      if (!selectionMode) {
        IconButton(onClick = onMore, modifier = Modifier.testTag("more_btn_${entry.id}")) {
          Icon(
            imageVector = Icons.Default.MoreVert,
            contentDescription = "Media options",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        Spacer(modifier = Modifier.width(12.dp))
      }
    }
  }
}

@Composable
private fun Tag(text: String, color: Color, textColor: Color) {
  Surface(color = color.copy(alpha = 0.2f), shape = RoundedCornerShape(5.dp)) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = textColor,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

/** Floating "Resume Last" pill shown over the Folders screen. */
@Composable
fun ResumeLastPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
  Surface(
    color = ElectricCyan,
    shape = RoundedCornerShape(50),
    modifier =
      modifier
        .shadow(12.dp, RoundedCornerShape(50), ambientColor = ElectricCyan, spotColor = ElectricCyan)
        .clip(RoundedCornerShape(50))
        .clickable(onClick = onClick)
        .testTag("resume_last_card"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
      Text("Resume Last", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
  }
}

data class SheetAction(
  val label: String,
  val icon: ImageVector,
  val destructive: Boolean = false,
  val onClick: () -> Unit,
)

/** Bottom sheet with a title, close button and a list of actions (matches the reference design). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaActionsSheet(
  title: String,
  actions: List<SheetAction>,
  onDismiss: () -> Unit,
  subtitle: String? = null,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(bottom = 12.dp)
          .verticalScroll(androidx.compose.foundation.rememberScrollState())
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = "Close")
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      actions.forEach { action ->
        val tint =
          if (action.destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clickable {
                onDismiss()
                action.onClick()
              }
              .padding(horizontal = 20.dp, vertical = 15.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Icon(action.icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
          Text(
            text = action.label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (action.destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
          )
        }
        HorizontalDivider(
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
          modifier = Modifier.padding(horizontal = 20.dp),
        )
      }
      Spacer(modifier = Modifier.height(4.dp))
    }
  }
}
