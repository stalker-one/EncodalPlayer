package com.example.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.awaitFirstDown
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.local.MediaEntryEntity
import com.example.ui.theme.ElectricCyan
import com.example.util.formatFileSize

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ImageViewerDialog(
  entry: MediaEntryEntity,
  siblings: List<MediaEntryEntity> = listOf(entry),
  onToggleFavorite: (MediaEntryEntity) -> Unit,
  onShowInfo: (MediaEntryEntity) -> Unit,
  onMore: (MediaEntryEntity) -> Unit = {},
  onDismiss: () -> Unit,
) {
  val pages = remember(entry.uri, siblings) { if (siblings.any { it.uri == entry.uri }) siblings else listOf(entry) }
  val startIndex = remember(entry.uri, pages) { pages.indexOfFirst { it.uri == entry.uri }.coerceAtLeast(0) }
  val pagerState = androidx.compose.foundation.pager.rememberPagerState(initialPage = startIndex) { pages.size }
  // Latest data (favorite state) for the page being shown.
  val current = pages.getOrElse(pagerState.currentPage) { entry }
  val latestFavorite = siblings.firstOrNull { it.uri == current.uri }?.isFavorite ?: current.isFavorite

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .testTag("image_viewer_dialog"),
    ) {
      androidx.compose.foundation.pager.HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        modifier = Modifier.fillMaxSize(),
      ) { page ->
        ZoomableImage(pages[page])
      }

      Surface(
        color = Color.Black.copy(alpha = 0.68f),
        modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            IconButton(onClick = onDismiss, modifier = Modifier.testTag("image_viewer_close")) {
              Icon(Icons.Default.Close, contentDescription = "Close image", tint = Color.White)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = current.title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val meta = buildList {
                add(current.formatBadge)
                if (current.width > 0 && current.height > 0) add("${current.width}×${current.height}")
                val sizeStr = formatFileSize(current.fileSizeBytes)
                if (sizeStr.isNotEmpty()) add(sizeStr)
                if (pages.size > 1) add("${pagerState.currentPage + 1}/${pages.size}")
              }.joinToString(" • ")
              Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
              )
            }
          }
          Row {
            IconButton(onClick = { onToggleFavorite(current) }) {
              Icon(
                imageVector =
                  if (latestFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (latestFavorite) MaterialTheme.colorScheme.error else Color.White,
              )
            }
            IconButton(onClick = { onShowInfo(current) }) {
              Icon(Icons.Default.Info, contentDescription = "Details", tint = Color.White)
            }
            IconButton(onClick = { onMore(current) }) {
              Icon(Icons.Default.MoreVert, contentDescription = "More", tint = Color.White)
            }
          }
        }
      }
    }
  }
}

/** One page: pinch / double-tap zoom. Swipes only reach the pager while the image is not zoomed. */
@Composable
private fun ZoomableImage(entry: MediaEntryEntity) {
  var scale by remember(entry.uri) { mutableFloatStateOf(1f) }
  var offset by remember(entry.uri) { mutableStateOf(Offset.Zero) }
  AsyncImage(
    model = Uri.parse(entry.uri),
    contentDescription = entry.title,
    contentScale = ContentScale.Fit,
    modifier =
      Modifier.fillMaxSize()
        .pointerInput(entry.uri) {
          awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            do {
              val event = awaitPointerEvent()
              val pressed = event.changes.count { it.pressed }
              if (pressed >= 2 || scale > 1f) {
                val zoom = event.calculateZoom()
                val pan = event.calculatePan()
                val next = (scale * zoom).coerceIn(1f, 5f)
                scale = next
                offset = if (next > 1f) Offset(offset.x + pan.x, offset.y + pan.y) else Offset.Zero
                event.changes.forEach { if (it.positionChanged()) it.consume() }
              }
            } while (event.changes.any { it.pressed })
          }
        }
        .pointerInput(entry.uri) {
          detectTapGestures(
            onDoubleTap = {
              if (scale > 1.2f) {
                scale = 1f
                offset = Offset.Zero
              } else {
                scale = 2.5f
              }
            }
          )
        }
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
          translationX = offset.x
          translationY = offset.y
        },
  )
}
