package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import com.example.data.local.MediaEntryEntity
import com.example.data.repository.DeviceMediaFile
import com.example.data.repository.MediaStoreItemType

enum class MediaMenuAction {
  PLAY,
  CONVERT,
  SHARE,
  RENAME,
  CUT,
  PROPERTIES,
  DELETE,
  FAVORITE,
  ADD_TO_PLAYLIST,
}

/** What the ⋮ menu acts on: either a linked-library entry or a file found through MediaStore. */
data class MediaTarget(
  val title: String,
  val uri: String,
  val mimeType: String,
  val isAudio: Boolean,
  val isVideo: Boolean,
  val isDevice: Boolean,
  val isFavorite: Boolean = false,
)

fun mediaTargetOf(entry: MediaEntryEntity) =
  MediaTarget(
    title = entry.title,
    uri = entry.uri,
    mimeType = entry.mimeType,
    isAudio = entry.isAudioOnly,
    isVideo = !entry.isAudioOnly && !entry.isImage && !entry.isStream,
    isDevice = false,
    isFavorite = entry.isFavorite,
  )

fun mediaTargetOf(file: DeviceMediaFile) =
  MediaTarget(
    title = file.title.ifBlank { file.displayName },
    uri = file.contentUri,
    mimeType = file.mimeType,
    isAudio = file.type == MediaStoreItemType.AUDIO,
    isVideo = file.type == MediaStoreItemType.VIDEO,
    isDevice = true,
  )

/**
 * Menu rows in the same order as the reference design: Convert, Share, Rename, Cut, Properties,
 * Delete. Convert and Cut only make sense for video; rename/delete only touch real device files.
 */
fun buildMediaMenu(target: MediaTarget, onAction: (MediaMenuAction) -> Unit): List<SheetAction> =
  buildList {
    if (target.isVideo) {
      add(SheetAction("Extract audio (M4A)", Icons.Outlined.Headphones) { onAction(MediaMenuAction.CONVERT) })
    }
    add(SheetAction("Share", Icons.Outlined.Share) { onAction(MediaMenuAction.SHARE) })
    if (target.isDevice) {
      add(SheetAction("Rename", Icons.Outlined.Edit) { onAction(MediaMenuAction.RENAME) })
    }
    if (target.isVideo && target.isDevice) {
      add(SheetAction("Cut", Icons.Outlined.ContentCut) { onAction(MediaMenuAction.CUT) })
    }
    if (!target.isDevice) {
      add(
        SheetAction(
          if (target.isFavorite) "Remove from Favorites" else "Add to Favorites",
          if (target.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
        ) {
          onAction(MediaMenuAction.FAVORITE)
        }
      )
      add(SheetAction("Add to Playlist", Icons.AutoMirrored.Filled.PlaylistAdd) { onAction(MediaMenuAction.ADD_TO_PLAYLIST) })
    }
    add(SheetAction("Properties", Icons.Outlined.Info) { onAction(MediaMenuAction.PROPERTIES) })
    add(
      SheetAction(
        if (target.isDevice) "Delete" else "Remove from Library",
        Icons.Outlined.DeleteOutline,
        destructive = true,
      ) {
        onAction(MediaMenuAction.DELETE)
      }
    )
  }
