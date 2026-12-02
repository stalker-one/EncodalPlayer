package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.MediaEntryEntity
import com.example.data.repository.DeviceMediaFile
import com.example.ui.components.FolderSummaryCard
import com.example.ui.components.MediaGridCard
import com.example.ui.components.MediaListCard
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.viewmodel.LibraryFilter
import com.example.ui.viewmodel.LibrarySort
import com.example.ui.viewmodel.LibraryUiState
import com.example.ui.viewmodel.MediaStoreFilter
import com.example.ui.viewmodel.MediaStoreUiState
import com.example.util.formatDuration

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
) {
  var sortMenuOpen by remember { mutableStateOf(false) }
  var showDeviceStore by rememberSaveable { mutableStateOf(false) }

  BackHandler(enabled = showDeviceStore && mediaStoreState.selectedFolderBucketId != null) {
    onSelectMediaStoreFolder(null)
  }

  BackHandler(enabled = !showDeviceStore && uiState.isFoldersView && uiState.selectedFolder != null) {
    onFolderSelected(null)
  }

  val showingFoldersList =
    !showDeviceStore &&
      uiState.isFoldersView &&
      uiState.selectedFolder == null &&
      uiState.searchQuery.isBlank() &&
      uiState.selectedFilter == LibraryFilter.ALL &&
      (uiState.folderGroups.isNotEmpty() || mediaStoreState.folders.isNotEmpty())

  // Folder landing screen uses a two-column grid like the supplied MX-style reference.
  val showingGridContent =
    uiState.isGridMode &&
      (!showDeviceStore || mediaStoreState.selectedFolder != null)

  if (showingGridContent) {
    LazyVerticalGrid(
      columns = GridCells.Fixed(if (isExpandedWidth) 3 else 2),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = modifier.fillMaxSize(),
    ) {
      item(span = { GridItemSpan(maxLineSpan) }, contentType = { "header" }) {
        LibraryHeaderSection(
          uiState = uiState,
          mediaStoreState = mediaStoreState,
          showDeviceStore = showDeviceStore,
          sortMenuOpen = sortMenuOpen,
          onSortMenuChange = { sortMenuOpen = it },
          onPickVideos = onPickVideos,
          onOpenDocuments = onOpenDocuments,
          onOpenFolder = onOpenFolder,
          onRescanFolders = onRescanFolders,
          onOpenStreamDialog = onOpenStreamDialog,
          onPlayMedia = onPlayMedia,
          onFolderSelected = onFolderSelected,
          onFilterSelected = {
            showDeviceStore = false
            onFilterSelected(it)
          },
          onSortSelected = onSortSelected,
          onSearchQueryChanged = onSearchQueryChanged,
          onToggleGridMode = onToggleGridMode,
          onToggleFoldersView = {
            showDeviceStore = false
            onToggleFoldersView()
          },
          onSelectDeviceStore = {
            showDeviceStore = true
          },
          onSelectMediaStoreFolder = onSelectMediaStoreFolder,
          onMediaStoreFilterSelected = onMediaStoreFilterSelected,
          onRefreshMediaStore = onRefreshMediaStore,
        )
      }

      if (showingFoldersList) {
        items(uiState.folderGroups, key = { "folder_grid_${it.name}" }, contentType = { "folder_card" }) { folder ->
          FolderSummaryCard(folder = folder, onClick = { onFolderSelected(folder.name) })
        }
        if (mediaStoreState.folders.isNotEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }, contentType = { "device_media_heading" }) {
            Text(
              "DEVICE MEDIA",
              style = MaterialTheme.typography.labelLarge,
              color = ElectricCyan,
              modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
            )
          }
          items(mediaStoreState.folders, key = { "device_folder_grid_${it.bucketId}" }, contentType = { "mediastore_folder" }) { folder ->
            FolderSummaryCard(
              folder = folder.toFolderSummary(),
              onClick = { showDeviceStore = true; onSelectMediaStoreFolder(folder.bucketId) },
            )
          }
        }
      } else if (showDeviceStore && mediaStoreState.selectedFolder == null) {
        items(mediaStoreState.folders, key = { "device_folder_grid_${it.bucketId}" }, contentType = { "mediastore_folder" }) { folder ->
          FolderSummaryCard(
            folder = folder.toFolderSummary(),
            onClick = { onSelectMediaStoreFolder(folder.bucketId) },
          )
        }
      } else if (showDeviceStore) {
        val folderFiles = mediaStoreState.selectedFolderFiles
        if (folderFiles.isEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }, contentType = { "empty" }) {
            MediaStoreEmptyCard(
              errorMessage = mediaStoreState.errorMessage,
              onRefresh = onRefreshMediaStore,
              onPickVideos = onPickVideos,
              onOpenFolder = onOpenFolder,
            )
          }
        } else {
          items(
            folderFiles,
            key = { "ms_grid_${it.type.name}_${it.id}" },
            contentType = { "mediastore_grid" },
          ) { file ->
            val mapped = remember(file) { file.toMediaEntryEntity() }
            MediaGridCard(
              entry = mapped,
              onPlay = { onPlayDeviceMediaFile(file) },
              onToggleFavorite = { onPlayDeviceMediaFile(file) },
            )
          }
        }
      } else if (uiState.filteredItems.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }, contentType = { "empty" }) {
          LibraryEmptyState(
            hasAnyMedia = uiState.allItems.isNotEmpty(),
            onRefreshMediaStore = onRefreshMediaStore,
            onBrowseMedia = onPickVideos,
            onLoadSampleStreams = onLoadSampleStreams,
          )
        }
      } else {
        items(uiState.filteredItems, key = { it.id }, contentType = { "media_grid" }) { entry ->
          MediaGridCard(
            entry = entry,
            onPlay = { onPlayMedia(entry) },
            onToggleFavorite = { onToggleFavorite(entry) },
          )
        }
      }
    }
  } else {
    LazyColumn(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = modifier.fillMaxSize(),
    ) {
      item(contentType = "header") {
        LibraryHeaderSection(
          uiState = uiState,
          mediaStoreState = mediaStoreState,
          showDeviceStore = showDeviceStore,
          sortMenuOpen = sortMenuOpen,
          onSortMenuChange = { sortMenuOpen = it },
          onPickVideos = onPickVideos,
          onOpenDocuments = onOpenDocuments,
          onOpenFolder = onOpenFolder,
          onRescanFolders = onRescanFolders,
          onOpenStreamDialog = onOpenStreamDialog,
          onPlayMedia = onPlayMedia,
          onFolderSelected = onFolderSelected,
          onFilterSelected = {
            showDeviceStore = false
            onFilterSelected(it)
          },
          onSortSelected = onSortSelected,
          onSearchQueryChanged = onSearchQueryChanged,
          onToggleGridMode = onToggleGridMode,
          onToggleFoldersView = {
            showDeviceStore = false
            onToggleFoldersView()
          },
          onSelectDeviceStore = {
            showDeviceStore = true
          },
          onSelectMediaStoreFolder = onSelectMediaStoreFolder,
          onMediaStoreFilterSelected = onMediaStoreFilterSelected,
          onRefreshMediaStore = onRefreshMediaStore,
        )
      }

      if (showDeviceStore) {
        when {
          mediaStoreState.isLoading -> {
            item(contentType = "mediastore_loading") {
              Box(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                contentAlignment = Alignment.Center,
              ) {
                CircularProgressIndicator(color = ElectricCyan)
              }
            }
          }
          mediaStoreState.errorMessage != null || mediaStoreState.folders.isEmpty() -> {
            item(contentType = "mediastore_empty") {
              MediaStoreEmptyCard(
                errorMessage = mediaStoreState.errorMessage,
                onRefresh = onRefreshMediaStore,
                onPickVideos = onPickVideos,
                onOpenFolder = onOpenFolder,
              )
            }
          }
          mediaStoreState.selectedFolder != null -> {
            items(
              mediaStoreState.selectedFolderFiles,
              key = { "ms_item_${it.type.name}_${it.id}" },
              contentType = { "mediastore_list" },
            ) { file ->
              val mapped = remember(file) { file.toMediaEntryEntity() }
              MediaListCard(
                entry = mapped,
                onPlay = { onPlayDeviceMediaFile(file) },
                onToggleFavorite = { onPlayDeviceMediaFile(file) },
                onAddToPlaylist = { onPlayDeviceMediaFile(file) },
                onShowInfo = { onShowInfo(mapped) },
                onDelete = { onPlayDeviceMediaFile(file) },
              )
            }
          }
          else -> {
            items(
              mediaStoreState.folders,
              key = { "ms_folder_${it.bucketId}" },
              contentType = { "mediastore_folder" },
            ) { folder ->
              FolderSummaryCard(
                folder = folder.toFolderSummary(),
                onClick = { onSelectMediaStoreFolder(folder.bucketId) },
              )
            }
          }
        }
      } else if (showingFoldersList) {
        items(uiState.folderGroups, key = { "folder_${it.name}" }, contentType = { "folder_card" }) { folder ->
          FolderSummaryCard(
            folder = folder,
            onClick = { onFolderSelected(folder.name) },
          )
        }
        if (mediaStoreState.folders.isNotEmpty()) {
          if (uiState.folderGroups.isNotEmpty()) {
            item(contentType = "mediastore_section_label") {
              Text(
                text = "Device MediaStore (${mediaStoreState.totalVideoCount} videos, ${mediaStoreState.totalImageCount} photos, ${mediaStoreState.totalAudioCount} audio)",
                style = MaterialTheme.typography.labelLarge,
                color = ElectricCyan,
                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
              )
            }
          }
          items(
            mediaStoreState.folders,
            key = { "ms_home_folder_${it.bucketId}" },
            contentType = { "mediastore_folder" },
          ) { folder ->
            FolderSummaryCard(
              folder = folder.toFolderSummary(),
              onClick = {
                showDeviceStore = true
                onSelectMediaStoreFolder(folder.bucketId)
              },
            )
          }
        }
      } else if (uiState.filteredItems.isEmpty()) {
        item(contentType = "empty") {
          LibraryEmptyState(
            hasAnyMedia = uiState.allItems.isNotEmpty(),
            onRefreshMediaStore = onRefreshMediaStore,
            onBrowseMedia = onPickVideos,
            onLoadSampleStreams = onLoadSampleStreams,
          )
        }
      } else {
        items(uiState.filteredItems, key = { it.id }, contentType = { "media_list" }) { entry ->
          MediaListCard(
            entry = entry,
            onPlay = { onPlayMedia(entry) },
            onToggleFavorite = { onToggleFavorite(entry) },
            onAddToPlaylist = { onAddToPlaylist(entry) },
            onShowInfo = { onShowInfo(entry) },
            onDelete = { onDeleteMedia(entry) },
          )
        }
      }
    }
  }
}

@Composable
private fun LibraryHeaderSection(
  uiState: LibraryUiState,
  mediaStoreState: MediaStoreUiState,
  showDeviceStore: Boolean,
  sortMenuOpen: Boolean,
  onSortMenuChange: (Boolean) -> Unit,
  onPickVideos: () -> Unit,
  onOpenDocuments: () -> Unit,
  onOpenFolder: () -> Unit,
  onRescanFolders: () -> Unit,
  onOpenStreamDialog: () -> Unit,
  onPlayMedia: (MediaEntryEntity) -> Unit,
  onFolderSelected: (String?) -> Unit,
  onFilterSelected: (LibraryFilter) -> Unit,
  onSortSelected: (LibrarySort) -> Unit,
  onSearchQueryChanged: (String) -> Unit,
  onToggleGridMode: () -> Unit,
  onToggleFoldersView: () -> Unit,
  onSelectDeviceStore: () -> Unit,
  onSelectMediaStoreFolder: (String?) -> Unit,
  onMediaStoreFilterSelected: (MediaStoreFilter) -> Unit,
  onRefreshMediaStore: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Compact Encodal brand header and resume card, inspired by the supplied MX-style prototype.
    Row(
      modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
      Box(
        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
          .background(Brush.linearGradient(listOf(CobaltBlue, ElectricCyan))),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.PlayArrow,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(25.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Encodal Player",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "PRO MEDIA ENGINE",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          letterSpacing = 1.2.sp,
        )
      }
      if (uiState.isImporting) {
        CircularProgressIndicator(
          color = ElectricCyan,
          modifier = Modifier.size(23.dp),
          strokeWidth = 2.5.dp,
        )
      }
    }

    val lastPlayed = uiState.lastPlayed
    if (lastPlayed != null) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
          .border(1.dp, ElectricCyan.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
          .clip(RoundedCornerShape(16.dp))
          .clickable { onPlayMedia(lastPlayed) }
          .testTag("resume_last_card"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(ElectricCyan),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Default.PlayArrow, contentDescription = "Resume last video", tint = Color.White)
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              "CONTINUE WATCHING",
              style = MaterialTheme.typography.labelSmall,
              color = ElectricCyan,
              fontWeight = FontWeight.Bold,
            )
            Text(
              lastPlayed.title,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (lastPlayed.lastPositionMs > 0L) {
            Text(
              formatDuration(lastPlayed.lastPositionMs),
              style = MaterialTheme.typography.labelMedium,
              color = ElectricCyan,
            )
          }
        }
      }
    }

    // Horizontal utility shortcuts mirror the reference while retaining real Android actions.
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilterChip(
        selected = showDeviceStore,
        onClick = onSelectDeviceStore,
        label = { Text("Device media") },
        leadingIcon = { Icon(Icons.Default.PermMedia, contentDescription = null, modifier = Modifier.size(16.dp)) },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = ElectricCyan.copy(alpha = 0.18f),
          selectedLabelColor = ElectricCyan,
          selectedLeadingIconColor = ElectricCyan,
        ),
      )
      FilterChip(
        selected = false,
        onClick = onOpenFolder,
        label = { Text("Link folder") },
        leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp)) },
      )
      FilterChip(
        selected = false,
        onClick = onOpenStreamDialog,
        label = { Text("Stream URL") },
        leadingIcon = { Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
      )
      FilterChip(
        selected = false,
        onClick = onRefreshMediaStore,
        label = { Text("Refresh media") },
        leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp)) },
      )
    }

    var addMenuOpen by remember { mutableStateOf(false) }

    // Search + Add + Sort + Layout toggle
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = uiState.searchQuery,
        onValueChange = onSearchQueryChanged,
        placeholder = { Text("Search videos, folders, streams...") },
        leadingIcon = { Icon(Icons.Default.Search, null) },
        trailingIcon = {
          if (uiState.searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChanged("") }) {
              Icon(Icons.Default.Close, "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricCyan,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
        modifier = Modifier.weight(1f).testTag("library_search_input"),
      )

      Box {
        Surface(
          color = ElectricCyan.copy(alpha = 0.16f),
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier.size(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { addMenuOpen = true }
              .testTag("library_add_menu_btn"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = "Add media or stream",
              tint = ElectricCyan,
            )
          }
        }
        DropdownMenu(expanded = addMenuOpen, onDismissRequest = { addMenuOpen = false }) {
          DropdownMenuItem(
            text = { Text("Browse Media & Photos") },
            leadingIcon = { Icon(Icons.Default.VideoLibrary, null) },
            onClick = {
              addMenuOpen = false
              onPickVideos()
            },
          )
          DropdownMenuItem(
            text = { Text("Browse Device Files") },
            leadingIcon = { Icon(Icons.Default.FolderOpen, null) },
            onClick = {
              addMenuOpen = false
              onOpenDocuments()
            },
          )
          DropdownMenuItem(
            text = { Text("Link Storage Folder") },
            leadingIcon = { Icon(Icons.Default.CreateNewFolder, null) },
            onClick = {
              addMenuOpen = false
              onOpenFolder()
            },
          )
          DropdownMenuItem(
            text = { Text("Open Stream URL") },
            leadingIcon = { Icon(Icons.Default.Link, null) },
            onClick = {
              addMenuOpen = false
              onOpenStreamDialog()
            },
          )
        }
      }

      Box {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier.size(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { onSortMenuChange(true) }
              .testTag("sort_menu_btn"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort media")
          }
        }
        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { onSortMenuChange(false) }) {
          LibrarySort.entries.forEach { sort ->
            DropdownMenuItem(
              text = {
                Text(
                  text = sort.label,
                  fontWeight =
                    if (uiState.sortOrder == sort) FontWeight.Bold else FontWeight.Normal,
                  color =
                    if (uiState.sortOrder == sort) ElectricCyan
                    else MaterialTheme.colorScheme.onSurface,
                )
              },
              onClick = {
                onSortSelected(sort)
                onSortMenuChange(false)
              },
            )
          }
        }
      }

      if (uiState.settings.linkedFolderUris.isNotEmpty()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier.size(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onRescanFolders)
              .testTag("rescan_folders_btn"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.Sync,
              contentDescription = "Rescan linked folders",
              tint = ElectricCyan,
            )
          }
        }
      }

      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggleGridMode)
            .testTag("view_mode_toggle_btn"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector =
              if (uiState.isGridMode) Icons.AutoMirrored.Filled.ViewList
              else Icons.Default.GridView,
            contentDescription = "Toggle list or grid view",
          )
        }
      }
    }

    // Category filter chips + Folders + Device MediaStore toggle
    LibraryFilterChipsRow(
      isFoldersView = uiState.isFoldersView,
      showDeviceStore = showDeviceStore,
      selectedFilter = uiState.selectedFilter,
      onToggleFoldersView = onToggleFoldersView,
      onSelectDeviceStore = onSelectDeviceStore,
      onFilterSelected = onFilterSelected,
    )

    if (showDeviceStore) {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        MediaStoreFilter.entries.forEach { msFilter ->
          FilterChip(
            selected = mediaStoreState.filter == msFilter,
            onClick = { onMediaStoreFilterSelected(msFilter) },
            label = { Text(msFilter.label) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                selectedLabelColor = ElectricCyan,
              ),
            modifier = Modifier.testTag("mediastore_filter_${msFilter.name.lowercase()}"),
          )
        }
        IconButton(
          onClick = onRefreshMediaStore,
          modifier = Modifier.testTag("refresh_mediastore_btn"),
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Refresh MediaStore",
            tint = ElectricCyan,
          )
        }
      }

      val selectedMsFolder = mediaStoreState.selectedFolder
      if (selectedMsFolder != null) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier.fillMaxWidth()
              .border(1.dp, ElectricCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
              .clip(RoundedCornerShape(12.dp))
              .clickable { onSelectMediaStoreFolder(null) }
              .testTag("mediastore_folder_back_breadcrumb"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back to MediaStore folders",
              tint = ElectricCyan,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "Device Store  /  ${selectedMsFolder.folderName}",
              style = MaterialTheme.typography.titleSmall,
              color = ElectricCyan,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = "${mediaStoreState.selectedFolderFiles.size} file(s)",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else if (uiState.isFoldersView && uiState.selectedFolder != null) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        modifier =
          Modifier.fillMaxWidth()
            .border(1.dp, ElectricCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable { onFolderSelected(null) }
            .testTag("folder_back_breadcrumb"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back to all folders",
            tint = ElectricCyan,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "All Folders  /  ${uiState.selectedFolder}",
            style = MaterialTheme.typography.titleSmall,
            color = ElectricCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = "${uiState.filteredItems.size} file(s)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else if (!uiState.isFoldersView && uiState.folders.size > 1) {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = uiState.selectedFolder == null,
          onClick = { onFolderSelected(null) },
          label = { Text("All Folders") },
        )
        uiState.folders.forEach { folder ->
          FilterChip(
            selected = uiState.selectedFolder == folder,
            onClick = { onFolderSelected(if (uiState.selectedFolder == folder) null else folder) },
            label = { Text(folder) },
          )
        }
      }
    }
  }
}

@Composable
private fun LibraryFilterChipsRow(
  isFoldersView: Boolean,
  showDeviceStore: Boolean,
  selectedFilter: LibraryFilter,
  onToggleFoldersView: () -> Unit,
  onSelectDeviceStore: () -> Unit,
  onFilterSelected: (LibraryFilter) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    FilterChip(
      selected = !showDeviceStore && isFoldersView && selectedFilter == LibraryFilter.ALL,
      onClick = {
        if (showDeviceStore || selectedFilter != LibraryFilter.ALL) {
          onFilterSelected(LibraryFilter.ALL)
          if (!isFoldersView) onToggleFoldersView()
        } else {
          onToggleFoldersView()
        }
      },
      leadingIcon = {
        Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
      },
      label = { Text("Folders") },
      colors =
        FilterChipDefaults.filterChipColors(
          selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
          selectedLabelColor = ElectricCyan,
          selectedLeadingIconColor = ElectricCyan,
        ),
      modifier = Modifier.testTag("folders_view_chip"),
    )
    FilterChip(
      selected = showDeviceStore,
      onClick = onSelectDeviceStore,
      leadingIcon = {
        Icon(Icons.Default.PermMedia, contentDescription = null, modifier = Modifier.size(16.dp))
      },
      label = { Text("MediaStore") },
      colors =
        FilterChipDefaults.filterChipColors(
          selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
          selectedLabelColor = ElectricCyan,
          selectedLeadingIconColor = ElectricCyan,
        ),
      modifier = Modifier.testTag("device_store_chip"),
    )
    LibraryFilter.entries.forEach { filter ->
      val selected =
        !showDeviceStore &&
          selectedFilter == filter &&
          (!isFoldersView || filter != LibraryFilter.ALL)
      FilterChip(
        selected = selected,
        onClick = {
          if (filter == LibraryFilter.ALL && isFoldersView) {
            onToggleFoldersView()
          }
          onFilterSelected(filter)
        },
        label = { Text(filter.label) },
        colors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
            selectedLabelColor = ElectricCyan,
          ),
        modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
      )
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


