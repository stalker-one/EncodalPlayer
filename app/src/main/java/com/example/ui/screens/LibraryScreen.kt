package com.example.ui.screens

import android.os.Environment
import android.os.StatFs
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.MediaEntryEntity
import com.example.data.repository.DeviceMediaFile
import com.example.ui.components.FolderGridTile
import com.example.ui.components.FolderListRow
import com.example.ui.components.FolderRowUi
import com.example.ui.components.MediaActionsSheet
import com.example.ui.components.MediaGridCard
import com.example.ui.components.ResumeLastPill
import com.example.ui.components.SheetAction
import com.example.ui.components.VideoListRow
import com.example.ui.components.folderTintFor
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.viewmodel.FolderSummary
import com.example.ui.viewmodel.LibraryFilter
import com.example.ui.viewmodel.LibrarySort
import com.example.ui.viewmodel.LibraryUiState
import com.example.ui.viewmodel.MediaStoreFilter
import com.example.ui.viewmodel.MediaStoreUiState
import com.example.util.formatFileSize
import java.util.Locale

private sealed interface SheetTarget {
  data class Library(val entry: MediaEntryEntity) : SheetTarget

  data class Device(val file: DeviceMediaFile) : SheetTarget
}

/**
 * Local tab. Level 1 shows storage folders (list or grid), level 2 shows the videos inside the
 * chosen folder with a ⋮ actions sheet. Layout follows the supplied MX-style reference design.
 */
@Composable
fun LibraryScreen(
  uiState: LibraryUiState,
  mediaStoreState: MediaStoreUiState,
  onPickVideos: () -> Unit,
  onOpenDocuments: () -> Unit,
  onOpenFolder: () -> Unit,
  onRescanFolders: () -> Unit,
  onOpenStreamDialog: () -> Unit,
  onLoadSampleStreams: () -> Unit,
  onPlayMedia: (MediaEntryEntity) -> Unit,
  onPlayDeviceMediaFile: (DeviceMediaFile) -> Unit,
  onToggleFavorite: (MediaEntryEntity) -> Unit,
  onAddToPlaylist: (MediaEntryEntity) -> Unit,
  onShowInfo: (MediaEntryEntity) -> Unit,
  onDeleteMedia: (MediaEntryEntity) -> Unit,
  onFolderSelected: (String?) -> Unit,
  onFilterSelected: (LibraryFilter) -> Unit,
  onSortSelected: (LibrarySort) -> Unit,
  onSearchQueryChanged: (String) -> Unit,
  onToggleGridMode: () -> Unit,
  onToggleFoldersView: () -> Unit,
  onSelectMediaStoreFolder: (String?) -> Unit,
  onMediaStoreFilterSelected: (MediaStoreFilter) -> Unit,
  onRefreshMediaStore: () -> Unit,
  isExpandedWidth: Boolean,
  modifier: Modifier = Modifier,
  onOpenTransfer: () -> Unit = {},
  onOpenSettings: () -> Unit = {},
) {
  var sheetTarget by remember { mutableStateOf<SheetTarget?>(null) }

  val deviceFolder = mediaStoreState.selectedFolder
  val libraryFolder = uiState.selectedFolder
  val inFolder = deviceFolder != null || libraryFolder != null
  val searching = uiState.searchQuery.isNotBlank()

  BackHandler(enabled = inFolder) {
    onSelectMediaStoreFolder(null)
    onFolderSelected(null)
  }

  Box(modifier = modifier.fillMaxSize()) {
    if (inFolder) {
      FolderContents(
        uiState = uiState,
        mediaStoreState = mediaStoreState,
        title = deviceFolder?.folderName ?: libraryFolder.orEmpty(),
        isExpandedWidth = isExpandedWidth,
        onBack = {
          onSelectMediaStoreFolder(null)
          onFolderSelected(null)
        },
        onSortSelected = onSortSelected,
        onPlayMedia = onPlayMedia,
        onPlayDeviceMediaFile = onPlayDeviceMediaFile,
        onToggleFavorite = onToggleFavorite,
        onMore = { sheetTarget = it },
        onRefreshMediaStore = onRefreshMediaStore,
        onPickVideos = onPickVideos,
        onOpenFolder = onOpenFolder,
      )
    } else {
      FoldersRoot(
        uiState = uiState,
        mediaStoreState = mediaStoreState,
        searching = searching,
        isExpandedWidth = isExpandedWidth,
        onPickVideos = onPickVideos,
        onOpenFolder = onOpenFolder,
        onOpenStreamDialog = onOpenStreamDialog,
        onLoadSampleStreams = onLoadSampleStreams,
        onPlayMedia = onPlayMedia,
        onPlayDeviceMediaFile = onPlayDeviceMediaFile,
        onFolderSelected = {
          onSelectMediaStoreFolder(null)
          onFolderSelected(it)
        },
        onSelectMediaStoreFolder = {
          onFolderSelected(null)
          onSelectMediaStoreFolder(it)
        },
        onSearchQueryChanged = onSearchQueryChanged,
        onToggleGridMode = onToggleGridMode,
        onRefreshMediaStore = onRefreshMediaStore,
        onOpenTransfer = onOpenTransfer,
        onOpenSettings = onOpenSettings,
        onMore = { sheetTarget = it },
      )
      val last = uiState.lastPlayed
      if (last != null && !searching) {
        ResumeLastPill(
          onClick = { onPlayMedia(last) },
          modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
      }
    }
  }

  sheetTarget?.let { target ->
    when (target) {
      is SheetTarget.Library -> {
        val entry = target.entry
        MediaActionsSheet(
          title = entry.title,
          onDismiss = { sheetTarget = null },
          actions =
            listOf(
              SheetAction("Play", Icons.Default.PlayArrow) { onPlayMedia(entry) },
              SheetAction(
                if (entry.isFavorite) "Remove from Favorites" else "Add to Favorites",
                if (entry.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
              ) {
                onToggleFavorite(entry)
              },
              SheetAction("Add to Playlist", Icons.AutoMirrored.Filled.PlaylistAdd) {
                onAddToPlaylist(entry)
              },
              SheetAction("File Properties & Codec", Icons.Default.Info) { onShowInfo(entry) },
              SheetAction("Remove from Library", Icons.Default.DeleteOutline, destructive = true) {
                onDeleteMedia(entry)
              },
            ),
        )
      }
      is SheetTarget.Device -> {
        val file = target.file
        MediaActionsSheet(
          title = file.title.ifBlank { file.displayName },
          onDismiss = { sheetTarget = null },
          actions =
            listOf(
              SheetAction("Play", Icons.Default.PlayArrow) { onPlayDeviceMediaFile(file) },
              SheetAction("File Properties & Codec", Icons.Default.Info) {
                onShowInfo(file.toMediaEntryEntity())
              },
            ),
        )
      }
    }
  }
}

// ---------------------------------------------------------------------------------------------
// Level 1: folders
// ---------------------------------------------------------------------------------------------

@Composable
private fun FoldersRoot(
  uiState: LibraryUiState,
  mediaStoreState: MediaStoreUiState,
  searching: Boolean,
  isExpandedWidth: Boolean,
  onPickVideos: () -> Unit,
  onOpenFolder: () -> Unit,
  onOpenStreamDialog: () -> Unit,
  onLoadSampleStreams: () -> Unit,
  onPlayMedia: (MediaEntryEntity) -> Unit,
  onPlayDeviceMediaFile: (DeviceMediaFile) -> Unit,
  onFolderSelected: (String) -> Unit,
  onSelectMediaStoreFolder: (String) -> Unit,
  onSearchQueryChanged: (String) -> Unit,
  onToggleGridMode: () -> Unit,
  onRefreshMediaStore: () -> Unit,
  onOpenTransfer: () -> Unit,
  onOpenSettings: () -> Unit,
  onMore: (SheetTarget) -> Unit,
) {
  val focusRequester = remember { FocusRequester() }
  val freeStorage = remember { freeInternalStorageLabel() }

  val folderRows =
    remember(uiState.folderGroups, mediaStoreState.folders) {
      buildList {
        mediaStoreState.folders.forEach { folder ->
          add(
            folderRowOf(
              key = "device_${folder.bucketId}",
              summary = folder.toFolderSummary(),
              subtitle = folder.relativePath.trim('/').let { if (it.isEmpty()) "Internal storage" else "/$it" },
              onClick = { onSelectMediaStoreFolder(folder.bucketId) },
            )
          )
        }
        val deviceNames = mediaStoreState.folders.map { it.folderName.lowercase() }.toSet()
        uiState.folderGroups
          .filter { it.name.lowercase() !in deviceNames }
          .forEach { group ->
            add(
              folderRowOf(
                key = "library_${group.name}",
                summary = group,
                subtitle = "Linked library",
                onClick = { onFolderSelected(group.name) },
              )
            )
          }
      }
    }

  val header: @Composable () -> Unit = {
    FoldersHeader(
      query = uiState.searchQuery,
      isGridMode = uiState.isGridMode && !searching,
      showGridToggle = !searching,
      focusRequester = focusRequester,
      folderCount = folderRows.size,
      freeStorage = freeStorage,
      searching = searching,
      isImporting = uiState.isImporting,
      onSearchQueryChanged = onSearchQueryChanged,
      onToggleGridMode = onToggleGridMode,
      onOpenSettings = onOpenSettings,
      onOpenTransfer = onOpenTransfer,
      onPickVideos = onPickVideos,
      onOpenFolder = onOpenFolder,
      onOpenStreamDialog = onOpenStreamDialog,
    )
  }

  val deviceHits =
    remember(mediaStoreState.folders, searching) {
      if (searching) mediaStoreState.folders.flatMap { it.allFiles }.distinctBy { it.contentUri } else emptyList()
    }
  val libraryHits = if (searching) uiState.filteredItems else emptyList()
  val bottomSpace = 88.dp // keeps the last row clear of the floating Resume Last button

  if (searching) {
    LazyColumn(
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomSpace),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      item(contentType = "header") { header() }
      if (deviceHits.isEmpty() && libraryHits.isEmpty()) {
        item(contentType = "empty") {
          LibraryEmptyState(
            hasAnyMedia = true,
            onRefreshMediaStore = onRefreshMediaStore,
            onBrowseMedia = onPickVideos,
            onLoadSampleStreams = onLoadSampleStreams,
          )
        }
      }
      items(deviceHits, key = { "hit_dev_${it.type.name}_${it.id}" }, contentType = { "row" }) { file ->
        val entry = remember(file) { file.toMediaEntryEntity() }
        VideoListRow(
          entry = entry,
          onPlay = { onPlayDeviceMediaFile(file) },
          onMore = { onMore(SheetTarget.Device(file)) },
        )
      }
      items(libraryHits, key = { "hit_lib_${it.id}" }, contentType = { "row" }) { entry ->
        VideoListRow(
          entry = entry,
          onPlay = { onPlayMedia(entry) },
          onMore = { onMore(SheetTarget.Library(entry)) },
        )
      }
    }
    return
  }

  val emptyContent: @Composable () -> Unit = {
    when {
      mediaStoreState.isLoading && folderRows.isEmpty() ->
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = ElectricCyan)
        }
      folderRows.isEmpty() && mediaStoreState.errorMessage != null ->
        MediaStoreEmptyCard(
          errorMessage = mediaStoreState.errorMessage,
          onRefresh = onRefreshMediaStore,
          onPickVideos = onPickVideos,
          onOpenFolder = onOpenFolder,
        )
      folderRows.isEmpty() ->
        LibraryEmptyState(
          hasAnyMedia = false,
          onRefreshMediaStore = onRefreshMediaStore,
          onBrowseMedia = onPickVideos,
          onLoadSampleStreams = onLoadSampleStreams,
        )
      else -> Unit
    }
  }

  if (uiState.isGridMode) {
    LazyVerticalGrid(
      columns = GridCells.Fixed(if (isExpandedWidth) 3 else 2),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomSpace),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      item(span = { GridItemSpan(maxLineSpan) }, contentType = "header") { header() }
      if (folderRows.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }, contentType = "empty") { emptyContent() }
      }
      items(folderRows, key = { it.key }, contentType = { "folder_tile" }) { FolderGridTile(it) }
    }
  } else {
    LazyColumn(
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomSpace),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      item(contentType = "header") { header() }
      if (folderRows.isEmpty()) {
        item(contentType = "empty") { emptyContent() }
      }
      items(folderRows, key = { it.key }, contentType = { "folder_row" }) { FolderListRow(it) }
    }
  }
}

private fun folderRowOf(
  key: String,
  summary: FolderSummary,
  subtitle: String,
  onClick: () -> Unit,
): FolderRowUi {
  val countLabel =
    when {
      summary.videoCount > 0 -> "${summary.videoCount} video${if (summary.videoCount == 1) "" else "s"}"
      summary.audioCount > 0 -> "${summary.audioCount} audio"
      summary.imageCount > 0 -> "${summary.imageCount} photo${if (summary.imageCount == 1) "" else "s"}"
      else -> "${summary.fileCount} item${if (summary.fileCount == 1) "" else "s"}"
    }
  return FolderRowUi(
    key = key,
    name = summary.name,
    subtitle = subtitle,
    countLabel = countLabel,
    sizeLabel = formatFileSize(summary.totalSizeBytes),
    tint = folderTintFor(summary.name),
    onClick = onClick,
  )
}

private fun freeInternalStorageLabel(): String =
  runCatching {
      val bytes = StatFs(Environment.getDataDirectory().path).availableBytes
      String.format(Locale.US, "%.1f GB Free", bytes / (1024.0 * 1024.0 * 1024.0))
    }
    .getOrDefault("")

@Composable
private fun FoldersHeader(
  query: String,
  isGridMode: Boolean,
  showGridToggle: Boolean,
  focusRequester: FocusRequester,
  folderCount: Int,
  freeStorage: String,
  searching: Boolean,
  isImporting: Boolean,
  onSearchQueryChanged: (String) -> Unit,
  onToggleGridMode: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenTransfer: () -> Unit,
  onPickVideos: () -> Unit,
  onOpenFolder: () -> Unit,
  onOpenStreamDialog: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
      Box(
        modifier =
          Modifier.size(42.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(Brush.linearGradient(listOf(CobaltBlue, ElectricCyan))),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(25.dp))
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Encodal Player",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
        )
        Text(
          text = "PRO MEDIA ENGINE",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          letterSpacing = 1.2.sp,
        )
      }
      if (isImporting) {
        CircularProgressIndicator(color = ElectricCyan, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
      }
      HeaderIconButton(Icons.Default.Search, "Search", ElectricCyan) {
        runCatching { focusRequester.requestFocus() }
      }
      if (showGridToggle) {
        HeaderIconButton(
          icon = if (isGridMode) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
          description = "Toggle list or grid view",
          tint = ElectricCyan,
          testTag = "view_mode_toggle_btn",
          onClick = onToggleGridMode,
        )
      }
      HeaderIconButton(Icons.Default.Settings, "Settings", ElectricCyan, onClick = onOpenSettings)
    }

    OutlinedTextField(
      value = query,
      onValueChange = onSearchQueryChanged,
      placeholder = { Text("Search device folders or videos...") },
      leadingIcon = { Icon(Icons.Default.Search, null) },
      trailingIcon = {
        if (query.isNotEmpty()) {
          IconButton(onClick = { onSearchQueryChanged("") }) { Icon(Icons.Default.Close, "Clear search") }
        }
      },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedBorderColor = ElectricCyan,
          unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
          focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
      modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).testTag("library_search_input"),
    )

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ActionChip("File Transfer", Icons.Default.Share, Color(0xFF34D399), onOpenTransfer)
      ActionChip("Add Media", Icons.Default.PermMedia, ElectricCyan, onPickVideos)
      ActionChip("Link Folder", Icons.Default.CreateNewFolder, Color(0xFFA78BFA), onOpenFolder)
      ActionChip("Stream URL", Icons.Default.Link, Color(0xFFFBBF24), onOpenStreamDialog)
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = if (searching) "SEARCH RESULTS" else "INTERNAL STORAGE ($folderCount FOLDERS)",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
      )
      if (!searching && freeStorage.isNotEmpty()) {
        Text(
          text = freeStorage,
          style = MaterialTheme.typography.labelMedium,
          color = ElectricCyan,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun HeaderIconButton(
  icon: ImageVector,
  description: String,
  tint: Color,
  testTag: String? = null,
  onClick: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = CircleShape,
    modifier =
      Modifier.size(38.dp)
        .clip(CircleShape)
        .clickable(onClick = onClick)
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(19.dp))
    }
  }
}

@Composable
private fun ActionChip(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(12.dp),
    modifier =
      Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
      Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
  }
}

// ---------------------------------------------------------------------------------------------
// Level 2: folder contents
// ---------------------------------------------------------------------------------------------

@Composable
private fun FolderContents(
  uiState: LibraryUiState,
  mediaStoreState: MediaStoreUiState,
  title: String,
  isExpandedWidth: Boolean,
  onBack: () -> Unit,
  onSortSelected: (LibrarySort) -> Unit,
  onPlayMedia: (MediaEntryEntity) -> Unit,
  onPlayDeviceMediaFile: (DeviceMediaFile) -> Unit,
  onToggleFavorite: (MediaEntryEntity) -> Unit,
  onMore: (SheetTarget) -> Unit,
  onRefreshMediaStore: () -> Unit,
  onPickVideos: () -> Unit,
  onOpenFolder: () -> Unit,
) {
  val isDevice = mediaStoreState.selectedFolder != null
  val sort = uiState.sortOrder

  val deviceFiles =
    remember(mediaStoreState.selectedFolderFiles, sort) {
      val files = mediaStoreState.selectedFolderFiles
      when (sort) {
        LibrarySort.RECENT -> files.sortedByDescending { it.dateAddedSeconds }
        LibrarySort.NAME -> files.sortedBy { it.title.lowercase() }
        LibrarySort.DURATION -> files.sortedByDescending { it.durationMs }
        LibrarySort.SIZE -> files.sortedByDescending { it.sizeBytes }
      }
    }
  val libraryItems = uiState.filteredItems

  val count = if (isDevice) deviceFiles.size else libraryItems.size
  val totalBytes =
    if (isDevice) deviceFiles.sumOf { it.sizeBytes.coerceAtLeast(0L) }
    else libraryItems.sumOf { it.fileSizeBytes.coerceAtLeast(0L) }
  val allVideos =
    if (isDevice) deviceFiles.all { it.type == com.example.data.repository.MediaStoreItemType.VIDEO }
    else libraryItems.all { !it.isAudioOnly && !it.isImage }
  val noun = if (allVideos) (if (count == 1) "Video" else "Videos") else (if (count == 1) "Item" else "Items")
  val subtitle =
    listOf("$count $noun", formatFileSize(totalBytes)).filter { it.isNotEmpty() }.joinToString(" • ")

  Column(modifier = Modifier.fillMaxSize()) {
    FolderTopBar(
      title = title,
      subtitle = subtitle,
      sort = sort,
      onBack = onBack,
      onSortSelected = onSortSelected,
    )

    val bottomPadding = 24.dp
    when {
      count == 0 -> {
        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          item {
            if (isDevice) {
              MediaStoreEmptyCard(
                errorMessage = mediaStoreState.errorMessage,
                onRefresh = onRefreshMediaStore,
                onPickVideos = onPickVideos,
                onOpenFolder = onOpenFolder,
              )
            } else {
              LibraryEmptyState(
                hasAnyMedia = uiState.allItems.isNotEmpty(),
                onRefreshMediaStore = onRefreshMediaStore,
                onBrowseMedia = onPickVideos,
                onLoadSampleStreams = {},
              )
            }
          }
        }
      }
      uiState.isGridMode -> {
        LazyVerticalGrid(
          columns = GridCells.Fixed(if (isExpandedWidth) 3 else 2),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          if (isDevice) {
            items(deviceFiles, key = { "grid_dev_${it.type.name}_${it.id}" }, contentType = { "media_grid" }) { file ->
              val entry = remember(file) { file.toMediaEntryEntity() }
              MediaGridCard(
                entry = entry,
                onPlay = { onPlayDeviceMediaFile(file) },
                onToggleFavorite = { onMore(SheetTarget.Device(file)) },
              )
            }
          } else {
            items(libraryItems, key = { "grid_lib_${it.id}" }, contentType = { "media_grid" }) { entry ->
              MediaGridCard(
                entry = entry,
                onPlay = { onPlayMedia(entry) },
                onToggleFavorite = { onToggleFavorite(entry) },
              )
            }
          }
        }
      }
      else -> {
        LazyColumn(
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          if (isDevice) {
            items(deviceFiles, key = { "row_dev_${it.type.name}_${it.id}" }, contentType = { "media_row" }) { file ->
              val entry = remember(file) { file.toMediaEntryEntity() }
              VideoListRow(
                entry = entry,
                onPlay = { onPlayDeviceMediaFile(file) },
                onMore = { onMore(SheetTarget.Device(file)) },
              )
            }
          } else {
            items(libraryItems, key = { "row_lib_${it.id}" }, contentType = { "media_row" }) { entry ->
              VideoListRow(
                entry = entry,
                onPlay = { onPlayMedia(entry) },
                onMore = { onMore(SheetTarget.Library(entry)) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FolderTopBar(
  title: String,
  subtitle: String,
  sort: LibrarySort,
  onBack: () -> Unit,
  onSortSelected: (LibrarySort) -> Unit,
) {
  var sortMenuOpen by remember { mutableStateOf(false) }
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    HeaderIconButton(
      icon = Icons.AutoMirrored.Filled.ArrowBack,
      description = "Back to all folders",
      tint = MaterialTheme.colorScheme.onSurface,
      testTag = "folder_back_breadcrumb",
      onClick = onBack,
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Box {
      HeaderIconButton(
        icon = Icons.AutoMirrored.Filled.Sort,
        description = "Sort media",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        testTag = "sort_menu_btn",
        onClick = { sortMenuOpen = true },
      )
      DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
        LibrarySort.entries.forEach { option ->
          DropdownMenuItem(
            text = {
              Text(
                text = option.label,
                fontWeight = if (sort == option) FontWeight.Bold else FontWeight.Normal,
                color = if (sort == option) ElectricCyan else MaterialTheme.colorScheme.onSurface,
              )
            },
            onClick = {
              onSortSelected(option)
              sortMenuOpen = false
            },
          )
        }
      }
    }
  }
}

@Composable
private fun LibraryEmptyState(
  hasAnyMedia: Boolean,
  onRefreshMediaStore: () -> Unit,
  onBrowseMedia: () -> Unit,
  onLoadSampleStreams: () -> Unit,
) {
  Card(
    colors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(20.dp),
    modifier =
      Modifier.fillMaxWidth()
        .padding(top = 8.dp)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(64.dp)
            .clip(CircleShape)
            .background(CobaltBlue.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.VideoLibrary,
          contentDescription = null,
          tint = ElectricCyan,
          modifier = Modifier.size(32.dp),
        )
      }
      Text(
        text =
          if (hasAnyMedia) "No matching media"
          else stringResource(R.string.empty_library_title),
        style = MaterialTheme.typography.titleLarge,
      )
      Text(
        text =
          if (hasAnyMedia) "Try clearing your search or switching folder/category filters."
          else "No MediaStore items are currently visible. Refresh device media, add media from your gallery, or try sample streams.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (!hasAnyMedia) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = onBrowseMedia,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
            modifier = Modifier.testTag("empty_browse_media_btn"),
          ) {
            Text("Add Media", fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = onRefreshMediaStore,
            modifier = Modifier.testTag("empty_refresh_mediastore_btn"),
          ) {
            Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Refresh")
          }
        }
        OutlinedButton(
          onClick = onLoadSampleStreams,
          modifier = Modifier.testTag("load_sample_streams_btn"),
        ) {
          Icon(Icons.Default.Public, null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.action_load_samples))
        }
      }
    }
  }
}

@Composable
private fun MediaStoreEmptyCard(
  errorMessage: String?,
  onRefresh: () -> Unit,
  onPickVideos: () -> Unit,
  onOpenFolder: () -> Unit,
) {
  Card(
    colors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(20.dp),
    modifier =
      Modifier.fillMaxWidth()
        .padding(top = 8.dp)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(58.dp)
            .clip(CircleShape)
            .background(CobaltBlue.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.PermMedia,
          contentDescription = null,
          tint = ElectricCyan,
          modifier = Modifier.size(28.dp),
        )
      }
      Text(
        text = errorMessage ?: "No MediaStore folders visible",
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text =
          "Android scoped storage limits automatic MediaStore indexing to app-visible media. Use Refresh or the + menu to add media or link a folder.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onRefresh, modifier = Modifier.testTag("mediastore_retry_btn")) {
          Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Refresh")
        }
        Button(
          onClick = onPickVideos,
          colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
        ) {
          Text("Add Media", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(onClick = onOpenFolder) {
          Text("Link Folder")
        }
      }
    }
  }
}


