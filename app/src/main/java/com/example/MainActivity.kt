package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.core.content.ContextCompat
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.MediaEntryEntity
import com.example.data.repository.MediaStoreItemType
import com.example.ui.components.AddStreamDialog
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.ImageViewerDialog
import com.example.ui.components.MediaInfoDialog
import com.example.ui.components.StartupSplashOverlay
import com.example.ui.navigation.LibraryRoute
import com.example.ui.navigation.PlayerRoute
import com.example.ui.navigation.PlaylistsRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.StreamsRoute
import com.example.ui.navigation.TransferRoute
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StreamsScreen
import com.example.ui.screens.TransferScreen
import com.example.transfer.TransferViewModel
import com.example.ui.theme.EncodalPlayerTheme
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.MediaStoreFilter
import com.example.ui.viewmodel.MediaStoreViewModel
import com.example.ui.viewmodel.PlayerViewModel

private data class TopLevelTab(
  val route: Any,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String,
)

class MainActivity : ComponentActivity() {
  private val externalLaunchUri = mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleIntent(intent)

    val appContainer = (application as EncodalApplication).container

    setContent {
      val libraryViewModel: LibraryViewModel =
        viewModel(
          factory =
            LibraryViewModel.Factory(
              appContainer.mediaRepository,
              appContainer.playerPreferences,
            )
        )
      val mediaStoreViewModel: MediaStoreViewModel =
        viewModel(
          factory = MediaStoreViewModel.Factory(appContainer.mediaStoreRepository)
        )
      val playerViewModel: PlayerViewModel =
        viewModel(
          factory =
            PlayerViewModel.Factory(
              application,
              appContainer.mediaRepository,
              appContainer.playerPreferences,
            )
        )

      val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()

      EncodalPlayerTheme(darkTheme = libraryState.settings.useDarkTheme) {
        EncodalAppShell(
          libraryViewModel = libraryViewModel,
          mediaStoreViewModel = mediaStoreViewModel,
          playerViewModel = playerViewModel,
          externalUri = externalLaunchUri.value,
          onConsumedExternalUri = { externalLaunchUri.value = null },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    handleIntent(intent)
  }

  private fun handleIntent(intent: Intent?) {
    if (intent?.action == Intent.ACTION_VIEW) {
      intent.dataString?.let { externalLaunchUri.value = it }
    }
  }
}

@Composable
private fun EncodalAppShell(
  libraryViewModel: LibraryViewModel,
  mediaStoreViewModel: MediaStoreViewModel,
  playerViewModel: PlayerViewModel,
  externalUri: String?,
  onConsumedExternalUri: () -> Unit,
) {
  val context = LocalContext.current
  val mediaPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
      mediaStoreViewModel.refresh()
    }

  val mediaPermissions =
    remember {
      when {
        Build.VERSION.SDK_INT >= 34 ->
          arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
          )
        Build.VERSION.SDK_INT >= 33 ->
          arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_IMAGES,
          )
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
      }
    }

  LaunchedEffect(Unit) {
    val requiredPermissions =
      if (Build.VERSION.SDK_INT >= 34) {
        mediaPermissions.filter {
          it != Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        }
      } else {
        mediaPermissions.toList()
      }
    val hasSelectedVisualMediaAccess =
      Build.VERSION.SDK_INT >= 34 &&
        ContextCompat.checkSelfPermission(
          context,
          Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        ) == PackageManager.PERMISSION_GRANTED

    val missingPermissions =
      requiredPermissions.filter { permission ->
        val isVisualMediaPermission =
          permission == Manifest.permission.READ_MEDIA_IMAGES ||
            permission == Manifest.permission.READ_MEDIA_VIDEO
        !(hasSelectedVisualMediaAccess && isVisualMediaPermission) &&
          ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
      }
    if (missingPermissions.isNotEmpty()) {
      mediaPermissionLauncher.launch(mediaPermissions)
    }
    // The ViewModel observer performs the initial scan when permissions are already granted.
  }

  val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
  val mediaStoreState by mediaStoreViewModel.uiState.collectAsStateWithLifecycle()
  val updateState by libraryViewModel.updateState.collectAsStateWithLifecycle()
  val deviceAudioFiles = remember(mediaStoreState.folders) {
    mediaStoreState.folders.flatMap { it.audioFiles }.distinctBy { it.id }
  }
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  var showStartupSplash by rememberSaveable { mutableStateOf(externalUri.isNullOrBlank()) }
  var showAddStreamDialog by remember { mutableStateOf(false) }
  var showCreatePlaylistDialog by remember { mutableStateOf(false) }
  var mediaForInfo by remember { mutableStateOf<MediaEntryEntity?>(null) }
  var mediaForPlaylist by remember { mutableStateOf<MediaEntryEntity?>(null) }
  var mediaForImageViewer by remember { mutableStateOf<MediaEntryEntity?>(null) }

  // Zero-permission Photo Picker for multiple videos & images across all device albums
  val videoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris ->
      libraryViewModel.importPickedUris(uris, folderName = "Media & Photos")
    }

  // Zero-permission SAF multi-file picker (video + audio + images)
  val documentPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
      libraryViewModel.importPickedUris(uris, folderName = "Opened Files")
    }

  // Zero-permission SAF folder tree picker
  val folderPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
      treeUri?.let { libraryViewModel.importFolderTree(it) }
    }

  // Zero-permission SAF external subtitle picker (.srt, .vtt, .ass)
  val subtitlePickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
      uri?.let { playerViewModel.attachExternalSubtitle(it) }
    }

  LaunchedEffect(libraryState.message) {
    val msg = libraryState.message
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      libraryViewModel.clearMessage()
    }
  }

  LaunchedEffect(externalUri) {
    if (!externalUri.isNullOrBlank()) {
      showStartupSplash = false
      navController.navigate(PlayerRoute(directUri = externalUri))
      onConsumedExternalUri()
    }
  }

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val isPlayerScreen = currentDestination?.hasRoute<PlayerRoute>() == true

  val tabs =
    listOf(
      TopLevelTab(
        LibraryRoute,
        R.string.nav_library,
        Icons.Default.VideoLibrary,
        Icons.Outlined.VideoLibrary,
        "nav_library",
      ),
      TopLevelTab(
        StreamsRoute,
        R.string.nav_streams,
        Icons.Default.Public,
        Icons.Outlined.Public,
        "nav_streams",
      ),
      TopLevelTab(
        PlaylistsRoute,
        R.string.nav_playlists,
        Icons.Filled.MusicNote,
        Icons.Outlined.MusicNote,
        "nav_playlists",
      ),
      TopLevelTab(
        SettingsRoute,
        R.string.nav_settings,
        Icons.Default.Settings,
        Icons.Outlined.Settings,
        "nav_settings",
      ),
    )

  val navigateToTab: (Any) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isExpanded = maxWidth >= 600.dp

    Scaffold(
      snackbarHost = { SnackbarHost(snackbarHostState) },
      containerColor = MaterialTheme.colorScheme.background,
      bottomBar = {
        if (!isPlayerScreen && !isExpanded) {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            tabs.forEach { tab ->
              val selected =
                when (tab.route) {
                  LibraryRoute ->
                    currentDestination?.hasRoute<LibraryRoute>() == true ||
                      currentDestination?.hasRoute<TransferRoute>() == true
                  PlaylistsRoute -> currentDestination?.hasRoute<PlaylistsRoute>() == true
                  StreamsRoute -> currentDestination?.hasRoute<StreamsRoute>() == true
                  SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                  else -> false
                }
              NavigationBarItem(
                selected = selected,
                onClick = {
                  navController.navigate(tab.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = stringResource(tab.labelRes),
                  )
                },
                label = { Text(stringResource(tab.labelRes)) },
                modifier = Modifier.testTag(tab.tag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier =
          Modifier.fillMaxSize()
            .then(if (isPlayerScreen) Modifier else Modifier.padding(innerPadding)),
      ) {
        if (!isPlayerScreen && isExpanded) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
            tabs.forEach { tab ->
              val selected =
                when (tab.route) {
                  LibraryRoute ->
                    currentDestination?.hasRoute<LibraryRoute>() == true ||
                      currentDestination?.hasRoute<TransferRoute>() == true
                  PlaylistsRoute -> currentDestination?.hasRoute<PlaylistsRoute>() == true
                  StreamsRoute -> currentDestination?.hasRoute<StreamsRoute>() == true
                  SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                  else -> false
                }
              NavigationRailItem(
                selected = selected,
                onClick = {
                  navController.navigate(tab.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = stringResource(tab.labelRes),
                  )
                },
                label = { Text(stringResource(tab.labelRes)) },
                modifier = Modifier.testTag(tab.tag),
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = LibraryRoute,
          enterTransition = { fadeIn(animationSpec = tween(100)) },
          exitTransition = { fadeOut(animationSpec = tween(80)) },
          popEnterTransition = { fadeIn(animationSpec = tween(100)) },
          popExitTransition = { fadeOut(animationSpec = tween(80)) },
          modifier = Modifier.weight(1f).fillMaxSize(),
        ) {
          composable<LibraryRoute> {
            LibraryScreen(
              uiState = libraryState,
              mediaStoreState = mediaStoreState,
              onPickVideos = {
                videoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                )
              },
              onOpenDocuments = {
                documentPickerLauncher.launch(arrayOf("video/*", "audio/*", "image/*"))
              },
              onOpenFolder = { folderPickerLauncher.launch(null) },
              onRescanFolders = { libraryViewModel.rescanLinkedFolders() },
              onOpenStreamDialog = { showAddStreamDialog = true },
              onLoadSampleStreams = { libraryViewModel.loadSampleStreams() },
              onPlayMedia = { entry ->
                if (entry.isImage) {
                  mediaForImageViewer = entry
                } else {
                  navController.navigate(PlayerRoute(mediaId = entry.id))
                }
              },
              onPlayDeviceMediaFile = { file ->
                if (file.type == MediaStoreItemType.IMAGE) {
                  mediaForImageViewer = file.toMediaEntryEntity()
                } else {
                  navController.navigate(
                    PlayerRoute(
                      directUri = file.contentUri,
                      title = file.title,
                    )
                  )
                }
              },
              onToggleFavorite = { libraryViewModel.toggleFavorite(it) },
              onAddToPlaylist = { mediaForPlaylist = it },
              onShowInfo = { mediaForInfo = it },
              onDeleteMedia = { libraryViewModel.deleteMedia(it) },
              onFolderSelected = { libraryViewModel.setFolder(it) },
              onFilterSelected = { libraryViewModel.setFilter(it) },
              onSortSelected = { libraryViewModel.setSortOrder(it) },
              onSearchQueryChanged = { query ->
                libraryViewModel.setSearchQuery(query)
                mediaStoreViewModel.setSearchQuery(query)
              },
              onToggleGridMode = { libraryViewModel.toggleGridMode() },
              onToggleFoldersView = { libraryViewModel.toggleFoldersView() },
              onSelectMediaStoreFolder = { mediaStoreViewModel.selectFolder(it) },
              onMediaStoreFilterSelected = { filter: MediaStoreFilter ->
                mediaStoreViewModel.setFilter(filter)
              },
              onRefreshMediaStore = { mediaStoreViewModel.refresh() },
              isExpandedWidth = isExpanded,
              onOpenTransfer = { navController.navigate(TransferRoute) { launchSingleTop = true } },
              onOpenSettings = { navigateToTab(SettingsRoute) },
            )
          }

          composable<PlaylistsRoute> {
            PlaylistsScreen(
              playlists = libraryState.playlists,
              recentlyPlayed = libraryState.recentlyPlayed,
              onCreatePlaylistClick = { showCreatePlaylistDialog = true },
              onPlayPlaylist = { pl ->
                val first = pl.items.firstOrNull()
                if (first != null) {
                  navController.navigate(
                    PlayerRoute(mediaId = first.id, playlistId = pl.playlist.id)
                  )
                }
              },
              onDeletePlaylist = { libraryViewModel.deletePlaylist(it) },
              onPlayRecent = { entry -> navController.navigate(PlayerRoute(mediaId = entry.id)) },
              audioFiles = deviceAudioFiles,
              onPlayDeviceAudio = { file ->
                navController.navigate(
                  PlayerRoute(directUri = file.contentUri, title = file.title)
                )
              },
            )
          }

          composable<StreamsRoute> {
            StreamsScreen(
              streams = libraryState.streams,
              onAddAndPlayStream = { url, title ->
                libraryViewModel.addStream(url, title) { entry ->
                  navController.navigate(PlayerRoute(mediaId = entry.id))
                }
              },
              onLoadSampleStreams = { libraryViewModel.loadSampleStreams() },
              onPlayStream = { entry -> navController.navigate(PlayerRoute(mediaId = entry.id)) },
              onToggleFavorite = { libraryViewModel.toggleFavorite(it) },
              onAddToPlaylist = { mediaForPlaylist = it },
              onShowInfo = { mediaForInfo = it },
              onDeleteStream = { libraryViewModel.deleteMedia(it) },
            )
          }

          composable<SettingsRoute> {
            SettingsScreen(
              settings = libraryState.settings,
              updateState = updateState,
              onDoubleTapSeekChange = { libraryViewModel.updateDoubleTapSeek(it) },
              onDefaultSpeedChange = { libraryViewModel.updateDefaultSpeed(it) },
              onDefaultAspectChange = { libraryViewModel.updateDefaultAspect(it) },
              onResumePlaybackChange = { libraryViewModel.setResumePlayback(it) },
              onBrightnessGestureChange = { libraryViewModel.setBrightnessGesture(it) },
              onVolumeGestureChange = { libraryViewModel.setVolumeGesture(it) },
              onSeekGestureChange = { libraryViewModel.setSeekGesture(it) },
              onBackgroundPlayChange = { libraryViewModel.setBackgroundPlay(it) },
              onAutoPlayNextChange = { libraryViewModel.setAutoPlayNext(it) },
              onSubtitleFontSizeChange = { libraryViewModel.setSubtitleFontSize(it) },
              onDarkThemeChange = { libraryViewModel.setUseDarkTheme(it) },
              onDecoderModeChange = { libraryViewModel.setDecoderMode(it) },
              onOpenTransfer = { navController.navigate(TransferRoute) { launchSingleTop = true } },
              onOpenFolderPicker = { folderPickerLauncher.launch(null) },
              onRescanFolders = { libraryViewModel.rescanLinkedFolders() },
              onUnlinkFolder = { libraryViewModel.unlinkFolder(it) },
              onUpdateGithubRepo = { libraryViewModel.updateGithubRepo(it) },
              onCheckForUpdates = { libraryViewModel.checkForUpdates() },
            )
          }

          composable<TransferRoute> {
            val transferViewModel: TransferViewModel =
              viewModel(
                factory = TransferViewModel.Factory(context.applicationContext as android.app.Application)
              )
            TransferScreen(
              viewModel = transferViewModel,
              onBack = { navController.popBackStack() },
            )
          }

          composable<PlayerRoute> { backStackEntry ->
            val route: PlayerRoute = backStackEntry.toRoute()
            LaunchedEffect(route) {
              playerViewModel.loadPlayback(
                mediaId = route.mediaId,
                directUri = route.directUri,
                titleHint = route.title,
                playlistId = route.playlistId,
              )
            }
            PlayerScreen(
              viewModel = playerViewModel,
              onPickExternalSubtitle = {
                subtitlePickerLauncher.launch(
                  arrayOf("application/x-subrip", "text/vtt", "text/plain", "*/*")
                )
              },
              onSubtitleSizeChange = { libraryViewModel.setSubtitleFontSize(it) },
              onBack = { navController.popBackStack() },
            )
          }
        }
      }
    }
  }

  if (showAddStreamDialog) {
    AddStreamDialog(
      onDismiss = { showAddStreamDialog = false },
      onConfirm = { url, title ->
        showAddStreamDialog = false
        libraryViewModel.addStream(url, title) { entry ->
          navController.navigate(PlayerRoute(mediaId = entry.id))
        }
      },
    )
  }

  if (showCreatePlaylistDialog) {
    CreatePlaylistDialog(
      onDismiss = { showCreatePlaylistDialog = false },
      onCreate = { name ->
        showCreatePlaylistDialog = false
        libraryViewModel.createPlaylist(name)
      },
    )
  }

  mediaForInfo?.let { entry ->
    MediaInfoDialog(entry = entry, onDismiss = { mediaForInfo = null })
  }

    mediaForPlaylist?.let { entry ->
      AddToPlaylistDialog(
        playlists = libraryState.playlists,
        onSelectPlaylist = { playlistId ->
          libraryViewModel.addToPlaylist(playlistId, entry.id)
          mediaForPlaylist = null
        },
        onCreateNew = {
          mediaForPlaylist = null
          showCreatePlaylistDialog = true
        },
        onDismiss = { mediaForPlaylist = null },
      )
    }

    mediaForImageViewer?.let { entry ->
      val latest = libraryState.allItems.firstOrNull { it.id == entry.id } ?: entry
      ImageViewerDialog(
        entry = latest,
        onToggleFavorite = { libraryViewModel.toggleFavorite(latest) },
        onShowInfo = { mediaForInfo = latest },
        onDismiss = { mediaForImageViewer = null },
      )
    }

    StartupSplashOverlay(
      visible = showStartupSplash,
      onFinished = { showStartupSplash = false },
    )
  }
}
