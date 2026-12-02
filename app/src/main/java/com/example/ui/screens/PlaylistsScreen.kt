package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MediaEntryEntity
import com.example.data.local.PlaylistWithItems
import com.example.data.repository.DeviceMediaFile
import com.example.ui.components.MediaThumbnailBox
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg

@Composable
fun PlaylistsScreen(
  playlists: List<PlaylistWithItems>,
  recentlyPlayed: List<MediaEntryEntity>,
  onCreatePlaylistClick: () -> Unit,
  onPlayPlaylist: (PlaylistWithItems) -> Unit,
  onDeletePlaylist: (Long) -> Unit,
  onPlayRecent: (MediaEntryEntity) -> Unit,
  audioFiles: List<DeviceMediaFile>,
  onPlayDeviceAudio: (DeviceMediaFile) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    modifier = modifier.fillMaxSize(),
  ) {
    item(contentType = "music_hero") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text("Encodal Music", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
          Text(
            "HI-RES LOSSLESS AUDIO ENGINE",
            style = MaterialTheme.typography.labelSmall,
            color = ElectricCyan,
            letterSpacing = 1.1.sp,
          )
        }
        Button(
          onClick = onCreatePlaylistClick,
          colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
          modifier = Modifier.testTag("new_playlist_btn"),
        ) {
          Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Playlist", fontWeight = FontWeight.Bold)
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, ElectricCyan.copy(alpha = 0.28f), RoundedCornerShape(22.dp)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Surface(
            color = ElectricCyan.copy(alpha = 0.14f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.size(104.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.Default.MusicNote, null, tint = ElectricCyan, modifier = Modifier.size(54.dp))
            }
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Your Sound. Your Space.", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              "Device audio, favourites, recent tracks and playlists in one place.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf("DEVICE AUDIO", "PLAYLISTS").forEach { tag ->
                Surface(color = ElectricCyan.copy(alpha = 0.12f), shape = RoundedCornerShape(6.dp)) {
                  Text(tag, color = ElectricCyan, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                }
              }
            }
          }
        }
      }
    }

    if (recentlyPlayed.isNotEmpty()) {
      item {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Default.History, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
          Text("Recently Played", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(recentlyPlayed, key = { "recent_${it.id}" }) { entry ->
            Column(
              modifier =
                Modifier.width(156.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onPlayRecent(entry) },
            ) {
              MediaThumbnailBox(
                entry = entry,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = entry.title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }


    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(Icons.Default.MusicNote, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
        Text("Device Music (${audioFiles.size})", style = MaterialTheme.typography.titleMedium)
      }
    }

    if (audioFiles.isEmpty()) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(Icons.Default.MusicNote, null, tint = ElectricCyan, modifier = Modifier.size(28.dp))
            Column {
              Text("No device audio found", style = MaterialTheme.typography.titleSmall)
              Text(
                "Audio files on your device will appear here automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    } else {
      items(audioFiles, key = { "audio_${it.id}_${it.bucketId}" }, contentType = { "audio_file" }) { audio ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().clickable { onPlayDeviceAudio(audio) },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              color = ElectricCyan.copy(alpha = 0.14f),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.size(44.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.MusicNote, null, tint = ElectricCyan, modifier = Modifier.size(24.dp))
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(audio.title.ifBlank { audio.displayName }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(
                audio.folderName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Icon(Icons.Default.PlayArrow, "Play audio", tint = ElectricCyan)
          }
        }
      }
    }

    item {
      Text("Your Playlists", style = MaterialTheme.typography.titleMedium)
    }

    if (playlists.isEmpty()) {
      item {
        Card(
          colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          shape = RoundedCornerShape(18.dp),
          modifier =
            Modifier.fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.AutoMirrored.Filled.PlaylistPlay,
              null,
              tint = ElectricCyan,
              modifier = Modifier.size(36.dp),
            )
            Text("No custom playlists yet", style = MaterialTheme.typography.titleSmall)
            Text(
              "Tap New above or use the menu on any video to build a custom queue.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(playlists, key = { it.playlist.id }) { pl ->
        Card(
          colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          shape = RoundedCornerShape(16.dp),
          modifier =
            Modifier.fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
              .clip(RoundedCornerShape(16.dp))
              .clickable(enabled = pl.items.isNotEmpty()) { onPlayPlaylist(pl) },
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = ElectricCyan.copy(alpha = 0.16f),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.size(48.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.AutoMirrored.Filled.PlaylistPlay,
                  null,
                  tint = ElectricCyan,
                  modifier = Modifier.size(26.dp),
                )
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(pl.playlist.name, style = MaterialTheme.typography.titleMedium)
              Text(
                "${pl.items.size} item(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (pl.items.isNotEmpty()) {
              IconButton(onClick = { onPlayPlaylist(pl) }) {
                Icon(Icons.Default.PlayArrow, "Play playlist", tint = ElectricCyan)
              }
            }
            IconButton(onClick = { onDeletePlaylist(pl.playlist.id) }) {
              Icon(
                Icons.Default.DeleteOutline,
                "Delete playlist",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}
