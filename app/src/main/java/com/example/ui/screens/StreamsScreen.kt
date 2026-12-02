package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.MediaEntryEntity
import com.example.ui.components.MediaListCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg

@Composable
fun StreamsScreen(
  streams: List<MediaEntryEntity>,
  onAddAndPlayStream: (url: String, title: String?) -> Unit,
  onLoadSampleStreams: () -> Unit,
  onPlayStream: (MediaEntryEntity) -> Unit,
  onToggleFavorite: (MediaEntryEntity) -> Unit,
  onAddToPlaylist: (MediaEntryEntity) -> Unit,
  onShowInfo: (MediaEntryEntity) -> Unit,
  onDeleteStream: (MediaEntryEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  var url by remember { mutableStateOf("") }
  var title by remember { mutableStateOf("") }
  val isValidUrl = url.trim().startsWith("http://", true) ||
    url.trim().startsWith("https://", true) ||
    url.trim().startsWith("rtsp://", true)

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = modifier.fillMaxSize(),
  ) {
    item {
      Text("Encodal Tube", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
      Text(
        "Watch online media and play HTTP, HLS, DASH, MP4, MKV, and RTSP links",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    item {
      Card(
        colors =
          CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(18.dp),
        modifier =
          Modifier.fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("HLS", "DASH", "MP4", "MKV", "RTSP").forEach { proto ->
              Surface(
                color = ElectricCyan.copy(alpha = 0.14f),
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = proto,
                  style = MaterialTheme.typography.labelSmall,
                  color = ElectricCyan,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
              }
            }
          }

          OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("Paste Stream URL") },
            placeholder = { Text("https://example.com/playlist.m3u8") },
            leadingIcon = { Icon(Icons.Default.Link, null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("streams_tab_url_input"),
          )

          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Custom Name (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("streams_tab_title_input"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Button(
              onClick = {
                onAddAndPlayStream(url.trim(), title.trim().ifBlank { null })
                url = ""
                title = ""
              },
              enabled = isValidUrl,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = ElectricCyan,
                  contentColor = ObsidianBg,
                ),
              modifier = Modifier.weight(1f).testTag("streams_tab_play_btn"),
            ) {
              Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Stream Now", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
              onClick = onLoadSampleStreams,
              modifier = Modifier.testTag("streams_tab_samples_btn"),
            ) {
              Icon(Icons.Default.Public, null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Samples")
            }
          }
        }
      }
    }

    item {
      Text(
        text = "Saved Streams (${streams.size})",
        style = MaterialTheme.typography.titleMedium,
      )
    }

    if (streams.isEmpty()) {
      item {
        Text(
          text = "No saved streams yet. Paste a media URL above or tap Samples to test HLS/MP4 playback.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      items(streams, key = { it.id }) { stream ->
        MediaListCard(
          entry = stream,
          onPlay = { onPlayStream(stream) },
          onToggleFavorite = { onToggleFavorite(stream) },
          onAddToPlaylist = { onAddToPlaylist(stream) },
          onShowInfo = { onShowInfo(stream) },
          onDelete = { onDeleteStream(stream) },
        )
      }
    }
  }
}
