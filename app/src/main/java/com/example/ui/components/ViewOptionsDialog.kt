package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.PinDrop
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.ListViewMode
import com.example.ui.viewmodel.LibrarySort
import com.example.ui.viewmodel.defaultAscending
import com.example.ui.viewmodel.directionLabels

/** Everything the "View Mode / Layout / Sort / Fields / Advanced" dialog edits. */
data class ViewOptions(
  val viewMode: ListViewMode,
  val isGrid: Boolean,
  val sort: LibrarySort,
  val ascending: Boolean,
  val showLength: Boolean,
  val showHidden: Boolean,
  val recognizeNoMedia: Boolean,
  val fieldSize: Boolean,
  val fieldResolution: Boolean,
  val fieldNewTag: Boolean,
)

private fun LibrarySort.icon(): ImageVector =
  when (this) {
    LibrarySort.NAME -> Icons.Outlined.SortByAlpha
    LibrarySort.RECENT -> Icons.Outlined.CalendarMonth
    LibrarySort.PLAYED_TIME -> Icons.Outlined.History
    LibrarySort.STATUS -> Icons.Outlined.Slideshow
    LibrarySort.DURATION -> Icons.Outlined.OndemandVideo
    LibrarySort.SIZE -> Icons.Outlined.SdStorage
    LibrarySort.RESOLUTION -> Icons.Outlined.HighQuality
    LibrarySort.PATH -> Icons.Outlined.PinDrop
    LibrarySort.FRAME_RATE -> Icons.Outlined.Speed
    LibrarySort.TYPE -> Icons.Outlined.VideoFile
  }

// Same order as the reference layout: two rows of five.
private val SortOrderInDialog =
  listOf(
    LibrarySort.NAME,
    LibrarySort.RECENT,
    LibrarySort.PLAYED_TIME,
    LibrarySort.STATUS,
    LibrarySort.DURATION,
    LibrarySort.SIZE,
    LibrarySort.RESOLUTION,
    LibrarySort.PATH,
    LibrarySort.FRAME_RATE,
    LibrarySort.TYPE,
  )

@Composable
fun ViewOptionsDialog(
  initial: ViewOptions,
  onApply: (ViewOptions) -> Unit,
  onDismiss: () -> Unit,
) {
  var draft by remember { mutableStateOf(initial) }
  var fieldsOpen by remember { mutableStateOf(false) }
  var advancedOpen by remember { mutableStateOf(true) }
  val accent = MaterialTheme.colorScheme.primary
  val muted = MaterialTheme.colorScheme.onSurfaceVariant

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(6.dp),
      modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 640.dp),
    ) {
      Column(modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)) {
        Column(
          modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        ) {
          // View Mode | Layout
          Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(3f)) {
              Text("View Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                ModeCell("All folders", Icons.Outlined.FolderCopy, draft.viewMode == ListViewMode.ALL_FOLDERS, Modifier.weight(1f)) {
                  draft = draft.copy(viewMode = ListViewMode.ALL_FOLDERS)
                }
                ModeCell("Files", Icons.Outlined.Description, draft.viewMode == ListViewMode.FILES, Modifier.weight(1f)) {
                  draft = draft.copy(viewMode = ListViewMode.FILES)
                }
                ModeCell("Folders", Icons.Outlined.FolderOpen, draft.viewMode == ListViewMode.FOLDERS, Modifier.weight(1f)) {
                  draft = draft.copy(viewMode = ListViewMode.FOLDERS)
                }
              }
            }
            Column(modifier = Modifier.weight(2f)) {
              Text("Layout", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp))
              Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                ModeCell("List", Icons.Outlined.ViewAgenda, !draft.isGrid, Modifier.weight(1f)) {
                  draft = draft.copy(isGrid = false)
                }
                ModeCell("Grid", Icons.Outlined.GridView, draft.isGrid, Modifier.weight(1f)) {
                  draft = draft.copy(isGrid = true)
                }
              }
            }
          }

          Divider()
          Text("Sort", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          SortOrderInDialog.chunked(5).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
              rowItems.forEach { option ->
                ModeCell(
                  label = option.label,
                  icon = option.icon(),
                  selected = draft.sort == option,
                  modifier = Modifier.weight(1f),
                  compact = true,
                ) {
                  draft = draft.copy(sort = option, ascending = option.defaultAscending())
                }
              }
            }
          }

          val (lowLabel, highLabel) = draft.sort.directionLabels()
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .padding(top = 18.dp, start = 12.dp, end = 12.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp)),
          ) {
            DirectionCell(lowLabel, Icons.Default.ArrowUpward, draft.ascending, Modifier.weight(1f)) {
              draft = draft.copy(ascending = true)
            }
            DirectionCell(highLabel, Icons.Default.ArrowDownward, !draft.ascending, Modifier.weight(1f)) {
              draft = draft.copy(ascending = false)
            }
          }

          Divider()
          SectionHeader("Fields", fieldsOpen) { fieldsOpen = !fieldsOpen }
          if (fieldsOpen) {
            SwitchRow("Size", draft.fieldSize) { draft = draft.copy(fieldSize = it) }
            SwitchRow("Resolution", draft.fieldResolution) { draft = draft.copy(fieldResolution = it) }
            SwitchRow("NEW tag", draft.fieldNewTag) { draft = draft.copy(fieldNewTag = it) }
          }

          Divider()
          SectionHeader("Advanced", advancedOpen) { advancedOpen = !advancedOpen }
          if (advancedOpen) {
            SwitchRow("Display length over thumbnail", draft.showLength) { draft = draft.copy(showLength = it) }
            SwitchRow("Show hidden files and folders", draft.showHidden) { draft = draft.copy(showHidden = it) }
            SwitchRow("Recognize .nomedia", draft.recognizeNoMedia) { draft = draft.copy(recognizeNoMedia = it) }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp, end = 12.dp),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss) {
            Text("Cancel", color = muted, fontWeight = FontWeight.Bold, fontSize = 18.sp)
          }
          TextButton(onClick = { onApply(draft) }) {
            Text("Done", color = accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
          }
        }
      }
    }
  }
}

@Composable
private fun Divider() {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .padding(vertical = 14.dp)
        .height(1.dp)
        .background(MaterialTheme.colorScheme.outlineVariant),
  )
}

@Composable
private fun ModeCell(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
  onClick: () -> Unit,
) {
  val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
    modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
  ) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(if (compact) 32.dp else 34.dp))
    Text(
      text = label,
      color = tint,
      fontSize = if (compact) 12.sp else 13.sp,
      textAlign = TextAlign.Center,
      maxLines = 1,
    )
  }
}

@Composable
private fun DirectionCell(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val accent = MaterialTheme.colorScheme.primary
  Row(
    modifier =
      modifier
        .background(if (selected) accent.copy(alpha = 0.12f) else Color.Transparent)
        .then(if (selected) Modifier.border(1.5.dp, accent, RoundedCornerShape(6.dp)) else Modifier)
        .clickable(onClick = onClick)
        .padding(vertical = 12.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(icon, null, tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
    Text(
      text = "  $label",
      color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = FontWeight.Medium,
    )
  }
}

@Composable
private fun SectionHeader(title: String, open: Boolean, onToggle: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
    Icon(if (open) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
  }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = onChange)
  }
}
