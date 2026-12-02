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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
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
import com.example.R
import com.example.data.local.MediaEntryEntity
import com.example.ui.components.FolderSummaryCard
import com.example.ui.components.MediaGridCard
import com.example.ui.components.MediaListCard
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.viewmodel.LibraryFilter
import com.example.ui.viewmodel.LibrarySort
import com.example.ui.viewmodel.LibraryUiState
import com.example.util.formatDuration

@Composable
fun LibraryScreen(
  uiState: LibraryUiState,
  onPickVideos: () -> Unit,
  onOpenDocuments: () -> Unit,
  onOpenFolder: () -> Unit,
  onRescanFolders: () -> Unit,
  onOpenStreamDialog: () -> Unit,
  onLoadSampleStreams: () -> Unit,
  onPlayMedia: (MediaEntryEntity) -> Unit,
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
  isExpandedWidth: Boolean,
  modifier: Modifier = Modifier,
) {
  var sortMenuOpen by remember { mutableStateOf(false) }

  BackHandler(enabled = uiState.isFoldersView && uiState.selectedFolder != null) {
    onFolderSelected(null)
  }

  val showingFoldersList =
    uiState.isFoldersView &&
      uiState.selectedFolder == null &&
      uiState.searchQuery.isBlank() &&
      uiState.selectedFilter == LibraryFilter.ALL &&
      uiState.folderGroups.isNotEmpty()

  if (uiState.isGridMode && !showingFoldersList) {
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
          sortMenuOpen = sortMenuOpen,
          onSortMenuChange = { sortMenuOpen = it },
          onPickVideos = onPickVideos,
          onOpenDocuments = onOpenDocuments,
          onOpenFolder = onOpenFolder,
          onRescanFolders = onRescanFolders,
          onOpenStreamDialog = onOpenStreamDialog,
          onPlayMedia = onPlayMedia,
          onFolderSelected = onFolderSelected,
          onFilterSelected = onFilterSelected,
          onSortSelected = onSortSelected,
          onSearchQueryChanged = onSearchQueryChanged,
          onToggleGridMode = onToggleGridMode,
          onToggleFoldersView = onToggleFoldersView,
        )
      }

      if (uiState.filteredItems.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }, contentType = { "empty" }) {
          LibraryEmptyState(
            hasAnyMedia = uiState.allItems.isNotEmpty(),
            onPickVideos = onPickVideos,
            onOpenFolder = onOpenFolder,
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
          sortMenuOpen = sortMenuOpen,
          onSortMenuChange = { sortMenuOpen = it },
          onPickVideos = onPickVideos,
          onOpenDocuments = onOpenDocuments,
          onOpenFolder = onOpenFolder,
          onRescanFolders = onRescanFolders,
          onOpenStreamDialog = onOpenStreamDialog,
          onPlayMedia = onPlayMedia,
          onFolderSelected = onFolderSelected,
          onFilterSelected = onFilterSelected,
          onSortSelected = onSortSelected,
          onSearchQueryChanged = onSearchQueryChanged,
          onToggleGridMode = onToggleGridMode,
          onToggleFoldersView = onToggleFoldersView,
        )
      }

      if (showingFoldersList) {
        items(uiState.folderGroups, key = { "folder_${it.name}" }, contentType = { "folder_card" }) { folder ->
          FolderSummaryCard(
            folder = folder,
            onClick = { onFolderSelected(folder.name) },
          )
        }
      } else if (uiState.filteredItems.isEmpty()) {
        item(contentType = "empty") {
          LibraryEmptyState(
            hasAnyMedia = uiState.allItems.isNotEmpty(),
            onPickVideos = onPickVideos,
            onOpenFolder = onOpenFolder,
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
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Hero cinema banner
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(152.dp)
          .clip(RoundedCornerShape(22.dp))
          .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp)),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_encodal_hero_1796204880736),
        contentDescription = "Encodal Player cinema banner",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.horizontalGradient(
                colors = listOf(ObsidianBg.copy(alpha = 0.92f), ObsidianBg.copy(alpha = 0.35f))
              )
            )
      )
      Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "ENCODAL PLAYER",
              style = MaterialTheme.typography.labelMedium,
              color = ElectricCyan,
            )
            Text(
              text = "HD Hardware Media Hub",
              style = MaterialTheme.typography.headlineSmall,
              color = Color.White,
            )
          }
          if (uiState.isImporting) {
            CircularProgressIndicator(
              color = ElectricCyan,
              modifier = Modifier.size(24.dp),
              strokeWidth = 2.5.dp,
            )
          }
        }

        val lastPlayed = uiState.lastPlayed
        if (lastPlayed != null) {
          Surface(
            color = Color.Black.copy(alpha = 0.65f),
            shape = RoundedCornerShape(14.dp),
            modifier =
              Modifier.fillMaxWidth()
                .border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .clickable { onPlayMedia(lastPlayed) }
                .testTag("resume_last_card"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(32.dp)
                    .clip(CircleShape)
                    .background(ElectricCyan),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.PlayArrow,
                  contentDescription = stringResource(R.string.action_resume_last),
                  tint = ObsidianBg,
                  modifier = Modifier.size(20.dp),
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "CONTINUE WATCHING",
                  style = MaterialTheme.typography.labelSmall,
                  color = ElectricCyan,
                )
                Text(
                  text = lastPlayed.title,
                  style = MaterialTheme.typography.titleSmall,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (lastPlayed.lastPositionMs > 0L) {
                Text(
                  text = formatDuration(lastPlayed.lastPositionMs),
                  style = MaterialTheme.typography.labelMedium,
                  color = ElectricCyan,
                )
              }
            }
          }
        } else {
          Text(
            text = "Swipe gestures • HW+ decoding • Subtitles • Equalizer",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.85f),
          )
        }
      }
    }

    // Quick Action Row (Zero-permission Pickers + Stream)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      QuickImportButton(
        icon = Icons.Default.VideoLibrary,
        label = stringResource(R.string.action_pick_videos),
        onClick = onPickVideos,
        modifier = Modifier.weight(1f).testTag("pick_videos_btn"),
      )
      QuickImportButton(
        icon = Icons.Default.FolderOpen,
        label = stringResource(R.string.action_open_files),
        onClick = onOpenDocuments,
        modifier = Modifier.weight(1f).testTag("open_files_btn"),
      )
      QuickImportButton(
        icon = Icons.Default.CreateNewFolder,
        label = stringResource(R.string.action_open_folder),
        onClick = onOpenFolder,
        modifier = Modifier.weight(1f).testTag("open_folder_btn"),
      )
      QuickImportButton(
        icon = Icons.Default.Link,
        label = stringResource(R.string.action_add_stream),
        onClick = onOpenStreamDialog,
        modifier = Modifier.weight(1f).testTag("open_stream_dialog_btn"),
      )
    }

    // Search + Sort + Layout toggle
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

    // Category filter chips + Folders toggle
    LibraryFilterChipsRow(
      isFoldersView = uiState.isFoldersView,
      selectedFilter = uiState.selectedFilter,
      onToggleFoldersView = onToggleFoldersView,
      onFilterSelected = onFilterSelected,
    )

    // Folder breadcrumb when inside a folder in Folders View, or folder chips in flat view
    if (uiState.isFoldersView && uiState.selectedFolder != null) {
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
  selectedFilter: LibraryFilter,
  onToggleFoldersView: () -> Unit,
  onFilterSelected: (LibraryFilter) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    FilterChip(
      selected = isFoldersView && selectedFilter == LibraryFilter.ALL,
      onClick = {
        if (selectedFilter != LibraryFilter.ALL) {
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
    LibraryFilter.entries.forEach { filter ->
      val selected = selectedFilter == filter && (!isFoldersView || filter != LibraryFilter.ALL)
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
private fun QuickImportButton(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(14.dp),
    modifier =
      modifier
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = ElectricCyan,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun LibraryEmptyState(
  hasAnyMedia: Boolean,
  onPickVideos: () -> Unit,
  onOpenFolder: () -> Unit,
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
          else stringResource(R.string.empty_library_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (!hasAnyMedia) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = onPickVideos,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
            modifier = Modifier.testTag("empty_pick_videos_btn"),
          ) {
            Text("Media & Photos", fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = onOpenFolder,
            modifier = Modifier.testTag("empty_open_folder_btn"),
          ) {
            Text("Open Folder")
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
