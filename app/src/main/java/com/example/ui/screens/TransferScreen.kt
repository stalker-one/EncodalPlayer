package com.example.ui.screens

import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Info
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.graphicsLayer
import com.example.transfer.HistoryDirection
import com.example.transfer.HistoryEntry
import java.text.DateFormat
import java.util.Date
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import com.example.transfer.QrCodes
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import com.example.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.transfer.IncomingFile
import com.example.transfer.IncomingStatus
import com.example.transfer.Peer
import com.example.transfer.SendItem
import com.example.transfer.TransferMode
import com.example.transfer.TransferUiState
import com.example.transfer.TransferViewModel
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintAccent
import com.example.ui.theme.ObsidianBg
import com.example.util.formatFileSize
import java.util.Locale

@Composable
fun TransferScreen(
  viewModel: TransferViewModel,
  onBack: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  /** When set, file picking opens the in-app Select Files screen instead of the system picker. */
  onOpenPicker: (() -> Unit)? = null,
  /** Opens a received file inside the app (player / image viewer). Return false to fall back to the system. */
  onOpenReceived: ((IncomingFile) -> Boolean)? = null,
) {
  val context = androidx.compose.ui.platform.LocalContext.current
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val systemPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
      viewModel.onFilesPicked(uris)
    }
  var pendingTurbo by remember { mutableStateOf<(() -> Unit)?>(null) }
  val turboPermissions =
    remember {
      if (android.os.Build.VERSION.SDK_INT >= 33) arrayOf(android.Manifest.permission.NEARBY_WIFI_DEVICES)
      else arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION)
    }
  val turboLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
      if (grants.values.all { it }) pendingTurbo?.invoke()
      else viewModel.reportMessage("Turbo link needs the Nearby devices permission")
      pendingTurbo = null
    }
  val withTurbo: (() -> Unit) -> Unit = { action ->
    val ok =
      turboPermissions.all {
        androidx.core.content.ContextCompat.checkSelfPermission(context, it) ==
          android.content.pm.PackageManager.PERMISSION_GRANTED
      }
    if (ok) action() else { pendingTurbo = action; turboLauncher.launch(turboPermissions) }
  }
  val openFilePicker: () -> Unit = { onOpenPicker?.invoke() ?: systemPicker.launch(arrayOf("*/*")) }

  // Keep the screen awake while a transfer is running so Wi-Fi stays at full speed.
  val view = LocalView.current
  val busy = state.sending || state.receiving
  DisposableEffect(busy) {
    view.keepScreenOn = busy
    onDispose { view.keepScreenOn = false }
  }
  LaunchedEffect(Unit) { viewModel.scanForDevices() }
  // A nearby device was tapped before any files were chosen: open the picker straight away.
  LaunchedEffect(state.pendingPick) {
    if (state.pendingPick) {
      viewModel.consumePendingPick()
      openFilePicker()
    }
  }

  // Google's code scanner runs in its own UI and needs no camera permission from this app.
  val startScan: () -> Unit = {
    val options =
      GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
    GmsBarcodeScanning.getClient(context, options)
      .startScan()
      .addOnSuccessListener { barcode ->
        val ok = viewModel.onQrScanned(barcode.rawValue.orEmpty())
        if (ok && viewModel.uiState.value.selectedFiles.isEmpty()) openFilePicker()
      }
      .addOnFailureListener {
        viewModel.reportMessage("QR scanner unavailable (${it.message ?: "needs Google Play services"}). Enter the address instead.")
      }
  }

  Column(modifier = modifier.fillMaxSize()) {
  ScreenTopBar(
    title = "Transfer",
    subtitle = "Send and receive files over Wi-Fi",
    onBack = onBack,
    actions = {
      IconButton(onClick = startScan, modifier = Modifier.testTag("transfer_scan_qr_btn")) {
        Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR code")
      }
    },
  )
  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.weight(1f).fillMaxWidth(),
  ) {
    item {
      ShareHero(
        state,
        viewModel,
        onSend = {
          viewModel.setMode(TransferMode.SEND)
          if (state.selectedFiles.isEmpty() && !state.sending) openFilePicker()
        },
        onReceive = {
          viewModel.setMode(TransferMode.RECEIVE)
          if (!state.receiving) viewModel.startReceiving()
        },
      )
    }

    state.summary?.let { summary ->
      item {
        Surface(
          color = MintAccent.copy(alpha = 0.14f),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().border(1.dp, MintAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
        ) {
          Row(
            modifier = Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MintAccent)
            Text(summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            IconButton(onClick = viewModel::clearMessage) { Icon(Icons.Default.Close, contentDescription = "Dismiss") }
          }
        }
      }
    }

    state.message?.let { message ->
      item {
        Surface(
          color = ElectricCyan.copy(alpha = 0.14f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().border(1.dp, ElectricCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
        ) {
          Row(
            modifier = Modifier.padding(start = 14.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            IconButton(onClick = viewModel::clearMessage) { Icon(Icons.Default.Close, contentDescription = "Dismiss") }
          }
        }
      }
    }

    if (state.sending || state.incoming.any { it.status == IncomingStatus.RECEIVING }) {
      item { SpeedCard(state, viewModel) }
    }

    when (state.mode) {
      TransferMode.SEND ->
        sendSection(
          state,
          viewModel,
          onScanQr = startScan,
          onBluetooth = { shareViaBluetooth(context, viewModel.selectedUris()) },
          onTurbo = { withTurbo { viewModel.startTurboSearch() } },
        ) {
          openFilePicker()
        }
      TransferMode.RECEIVE ->
        receiveSection(
          state,
          viewModel,
          onTurboHost = { withTurbo { viewModel.startTurboHost() } },
          onOpen = { f ->
            if (onOpenReceived?.invoke(f) != true) openReceivedExternally(context, f)
          },
        )
      TransferMode.HISTORY ->
        historySection(state, viewModel) { e ->
          val f =
            IncomingFile(
              id = 0L, name = e.fileName, totalBytes = e.sizeBytes,
              uri = e.uri.ifBlank { null }, mimeType = e.mimeType.ifBlank { "application/octet-stream" },
            )
          if (onOpenReceived?.invoke(f) != true) openReceivedExternally(context, f)
        }
    }
  }
  }
}

@Composable
private fun ModeButton(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
  Surface(
    color = if (selected) ElectricCyan else MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(14.dp),
    modifier =
      modifier
        .border(1.dp, if (selected) ElectricCyan else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick),
  ) {
    Box(modifier = Modifier.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
      Text(
        label,
        fontWeight = FontWeight.Bold,
        color = if (selected) ObsidianBg else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = ElectricCyan, fontWeight = FontWeight.Bold)
      content()
    }
  }
}

@Composable
private fun SpeedCard(state: TransferUiState, viewModel: TransferViewModel) {
  Surface(
    color = MintAccent.copy(alpha = 0.12f),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth().border(1.dp, MintAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.Wifi, contentDescription = null, tint = MintAccent)
        Text(
          (if ((state.sending && state.sendPaused) || (!state.sending && state.receivePaused)) "Paused" else speedLabel(state.speedBytesPerSecond)),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
          color = MintAccent,
        )
      }
      if (state.sending && state.totalBytes > 0) {
        LinearProgressIndicator(
          progress = { (state.sentBytes.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f) },
          color = MintAccent,
          trackColor = Color.White.copy(alpha = 0.12f),
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
        )
        val etaSeconds =
          if (state.speedBytesPerSecond > 0) (state.totalBytes - state.sentBytes) / state.speedBytesPerSecond else -1L
        Text(
          "${formatFileSize(state.sentBytes).ifEmpty { "0 B" }} of ${formatFileSize(state.totalBytes)}" +
            (if (etaSeconds >= 0) " • ${etaSeconds / 60}:${"%02d".format(etaSeconds % 60)} left" else ""),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (!state.sending) {
        val active = state.incoming.filter { it.status == IncomingStatus.RECEIVING }
        val remaining = active.sumOf { (it.totalBytes - it.receivedBytes).coerceAtLeast(0L) }
        val eta = if (state.speedBytesPerSecond > 0) remaining / state.speedBytesPerSecond else -1L
        Text(
          "${active.size} file${if (active.size == 1) "" else "s"} • ${formatFileSize(remaining)} left" +
            (if (eta >= 0) " • ${eta / 60}:${"%02d".format(eta % 60)} remaining" else ""),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      val paused = if (state.sending) state.sendPaused else state.receivePaused
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
          onClick = {
            if (state.sending) {
              if (state.sendPaused) viewModel.resumeSending() else viewModel.pauseSending()
            } else {
              if (state.receivePaused) viewModel.resumeReceiving() else viewModel.pauseReceiving()
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = MintAccent, contentColor = ObsidianBg),
          modifier = Modifier.weight(1f).testTag("transfer_pause_btn"),
        ) {
          Icon(
            if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(if (paused) "Resume" else "Pause", fontWeight = FontWeight.Bold)
        }
        if (state.sending) {
          OutlinedButton(onClick = viewModel::cancelSending, modifier = Modifier.weight(1f)) { Text("Cancel") }
        }
      }
    }
  }
}

// ---- Send ----------------------------------------------------------------------------------------

private fun androidx.compose.foundation.lazy.LazyListScope.sendSection(
  state: TransferUiState,
  viewModel: TransferViewModel,
  onScanQr: () -> Unit,
  onBluetooth: () -> Unit,
  onTurbo: () -> Unit,
  onPickFiles: () -> Unit,
) {
  // 1. What to send: category tiles + chosen files
  item {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text("What do you want to send?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        CategoryTile("Videos", Icons.Default.Movie, Color(0xFFEF4444), !state.sending, onPickFiles)
        CategoryTile("Music", Icons.Default.MusicNote, Color(0xFF8B5CF6), !state.sending, onPickFiles)
        CategoryTile("Photos", Icons.Default.Image, Color(0xFF10B981), !state.sending, onPickFiles)
        CategoryTile("Files", Icons.Default.Folder, Color(0xFFF59E0B), !state.sending, onPickFiles)
      }
      if (state.selectedFiles.isNotEmpty()) {
        val total = state.selectedFiles.sumOf { it.sizeBytes }
        Text(
          "${state.selectedFiles.size} selected · ${formatFileSize(total).ifEmpty { "0 B" }}",
          style = MaterialTheme.typography.labelLarge,
          color = ElectricCyan,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }

  if (state.selectedFiles.isNotEmpty()) {
    items(state.selectedFiles, key = { it.uri.toString() }) { file ->
      SelectedFileRow(file, enabled = !state.sending) { viewModel.removeFile(file) }
    }
  }

  // 2. Radar with nearby devices orbiting around this phone
  item {
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      shape = RoundedCornerShape(24.dp),
      modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
    ) {
      Column(
        modifier = Modifier.padding(vertical = 16.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          if (state.scanning) "Searching for nearby devices…"
          else if (state.peers.isEmpty()) "No devices found"
          else "Tap a device to select it",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        BigRadar(active = state.scanning || state.sending, modifier = Modifier.fillMaxWidth().height(300.dp)) {
          val count = state.peers.size.coerceAtLeast(1)
          state.peers.forEachIndexed { index, peer ->
            val angle = (2.0 * Math.PI * index / count) - Math.PI / 2
            val r = 108.0
            Box(
              Modifier.offset(
                x = (kotlin.math.cos(angle) * r).dp,
                y = (kotlin.math.sin(angle) * r).dp,
              )
            ) {
              PeerBubble(
                peer = peer,
                selected = "${peer.host}:${peer.port}" in state.selectedPeerKeys || state.selectedPeer == peer,
                enabled = !state.sending,
              ) { viewModel.togglePeerSelected(peer) }
            }
          }
        }
        Text(
          if (state.selectedPeerKeys.size > 1) "Group send: ${state.selectedPeerKeys.size} devices selected"
          else "Open Receive on the other phone. Select several devices to share with a group.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          RoundAction("Rescan", Icons.Default.Refresh, !state.scanning && !state.sending, viewModel::scanForDevices)
          RoundAction("Scan QR", Icons.Default.QrCodeScanner, !state.sending, onScanQr)
          RoundAction("Turbo", Icons.Default.Bolt, !state.sending, onTurbo)
          RoundAction("Bluetooth", Icons.Default.Bluetooth, state.selectedFiles.isNotEmpty() && !state.sending, onBluetooth)
        }
        if (state.turboStatus.isNotBlank() || state.turboPeers.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
              "Turbo (Wi-Fi Direct): ${state.turboStatus}",
              style = MaterialTheme.typography.labelMedium,
              color = ElectricCyan,
            )
            if (!state.turboLinked) {
              state.turboPeers.forEach { tp ->
                OutlinedButton(
                  onClick = { viewModel.connectTurbo(tp) },
                  modifier = Modifier.fillMaxWidth(),
                ) { Text("Connect to ${tp.name}") }
              }
            }
          }
        }
        var manualOpen by rememberSaveable { mutableStateOf(false) }
        Row(
          modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { manualOpen = !manualOpen }.padding(vertical = 6.dp, horizontal = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Connect manually", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
          Icon(if (manualOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
        }
        AnimatedVisibility(visible = manualOpen) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = state.manualAddress,
              onValueChange = viewModel::setManualAddress,
              label = { Text("Address (e.g. 192.168.1.20)") },
              singleLine = true,
              enabled = !state.sending,
              modifier = Modifier.fillMaxWidth().testTag("transfer_address_input"),
            )
            OutlinedTextField(
              value = state.pinInput,
              onValueChange = viewModel::setPinInput,
              label = { Text("PIN shown on the receiver") },
              singleLine = true,
              enabled = !state.sending,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
              modifier = Modifier.fillMaxWidth().testTag("transfer_pin_input"),
            )
          }
        }
      }
    }
  }

  item {
    if (state.sending) {
      OutlinedButton(onClick = viewModel::cancelSending, modifier = Modifier.fillMaxWidth()) { Text("Cancel transfer") }
    } else {
      Button(
        onClick = viewModel::startSending,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("transfer_send_btn"),
      ) {
        val fileLabel = state.selectedFiles.size.takeIf { it > 0 }?.let { "$it file${if (it == 1) "" else "s"}" } ?: "files"
        val groupLabel = if (state.selectedPeerKeys.size > 1) " to ${state.selectedPeerKeys.size} devices" else ""
        Text("Send $fileLabel$groupLabel", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
      }
    }
    Text(
      "Wi-Fi / hotspot is used for fast transfers. Bluetooth is much slower and only a fallback.",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(top = 6.dp),
    )
  }
}

@Composable
private fun CategoryTile(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, enabled: Boolean, onClick: () -> Unit) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable(enabled = enabled, onClick = onClick).padding(6.dp),
  ) {
    Box(
      Modifier.size(58.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)).border(1.5.dp, color.copy(alpha = 0.7f), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(28.dp))
    }
    Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
  }
}

@Composable
private fun RoundAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, onClick: () -> Unit) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 12.dp, vertical = 4.dp),
  ) {
    Box(
      Modifier.size(44.dp).clip(CircleShape).background(ElectricCyan.copy(alpha = if (enabled) 0.18f else 0.06f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = label, tint = ElectricCyan.copy(alpha = if (enabled) 1f else 0.4f), modifier = Modifier.size(22.dp))
    }
    Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 2.dp))
  }
}

/** Concentric radar rings (animated while [active]) with this phone in the centre and [orbit] around it. */
@Composable
private fun BigRadar(active: Boolean, modifier: Modifier = Modifier, orbit: @Composable () -> Unit = {}) {
  val transition = rememberInfiniteTransition(label = "bigRadar")
  val t by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
      label = "bigRadarT",
    )
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    listOf(220.dp, 160.dp, 100.dp).forEach { d ->
      Box(Modifier.size(d).border(1.dp, ElectricCyan.copy(alpha = 0.18f), CircleShape))
    }
    if (active) {
      Box(
        Modifier.size(260.dp)
          .graphicsLayer {
            scaleX = 0.25f + 0.75f * t
            scaleY = 0.25f + 0.75f * t
            alpha = 0.7f * (1f - t)
          }
          .border(2.dp, ElectricCyan, CircleShape)
      )
    }
    Box(
      Modifier.size(64.dp).clip(CircleShape).background(ElectricCyan),
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(32.dp))
    }
    orbit()
  }
}

@Composable
private fun SelectedFileRow(file: SendItem, enabled: Boolean, onRemove: () -> Unit) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
  ) {
    Row(
      modifier = Modifier.padding(start = 14.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
          formatFileSize(file.sizeBytes).ifEmpty { "0 B" },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(onClick = onRemove, enabled = enabled) { Icon(Icons.Default.Close, contentDescription = "Remove") }
    }
  }
}

@Composable
private fun PeerBubble(peer: Peer, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.width(76.dp).clip(RoundedCornerShape(14.dp)).clickable(enabled = enabled, onClick = onClick).padding(4.dp),
  ) {
    Box(contentAlignment = Alignment.BottomEnd) {
      Box(
        modifier =
          Modifier.size(60.dp)
            .clip(CircleShape)
            .background(if (selected) ElectricCyan.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(2.dp, if (selected) ElectricCyan else Color.Transparent, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(28.dp))
      }
      if (selected) {
        Box(
          modifier = Modifier.size(20.dp).clip(CircleShape).background(ElectricCyan),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Default.Check, contentDescription = "Selected", tint = ObsidianBg, modifier = Modifier.size(14.dp))
        }
      }
    }
    Text(
      peer.name,
      style = MaterialTheme.typography.labelMedium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(top = 4.dp),
    )
  }
}

@Composable
private fun PeerRow(peer: Peer, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
  Surface(
    color = if (selected) ElectricCyan.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(14.dp),
    modifier =
      Modifier.fillMaxWidth()
        .border(1.dp, if (selected) ElectricCyan else Color.Transparent, RoundedCornerShape(14.dp))
        .clip(RoundedCornerShape(14.dp))
        .clickable(enabled = enabled, onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).background(ElectricCyan.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = ElectricCyan)
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(peer.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${peer.host} • Wi-Fi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Text("Send", color = ElectricCyan, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun DeviceHeader(name: String) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Box(
      modifier = Modifier.size(44.dp).clip(CircleShape).background(ElectricCyan.copy(alpha = 0.18f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = ElectricCyan)
    }
    Column {
      Text(name.ifBlank { "This device" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Text(
        "Direct over Wi-Fi or hotspot • no mobile data",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

/** Expanding rings while scanning; a still dot otherwise. */
@Composable
private fun RadarPulse(active: Boolean) {
  val transition = rememberInfiniteTransition(label = "radar")
  val t by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
      label = "radarT",
    )
  Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
    if (active) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .graphicsLayer {
              scaleX = 0.4f + 0.6f * t
              scaleY = 0.4f + 0.6f * t
              alpha = 1f - t
            }
            .border(2.dp, ElectricCyan, CircleShape)
      )
    }
    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(ElectricCyan))
  }
}

private fun shareViaBluetooth(context: android.content.Context, rawUris: List<Uri>) {
  if (rawUris.isEmpty()) return
  val uris = rawUris.map { com.example.util.MediaFileOps.shareableUri(context, it.toString()) }
  val base =
    Intent(Intent.ACTION_SEND_MULTIPLE).apply {
      type = "*/*"
      putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
      clipData = ClipData.newRawUri("files", uris.first()).also { c -> uris.drop(1).forEach { c.addItem(ClipData.Item(it)) } }
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  // Try the system Bluetooth share target first; fall back to the normal share sheet.
  val direct = Intent(base).setPackage("com.android.bluetooth")
  try {
    context.startActivity(direct)
  } catch (_: Exception) {
    try {
      context.startActivity(Intent.createChooser(base, "Send via Bluetooth").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
      Toast.makeText(context, "No app available to share these files", Toast.LENGTH_SHORT).show()
    }
  }
}

// ---- History -------------------------------------------------------------------------------------

private fun androidx.compose.foundation.lazy.LazyListScope.historySection(
  state: TransferUiState,
  viewModel: TransferViewModel,
  onOpenEntry: (HistoryEntry) -> Unit,
) {
  if (state.history.isEmpty()) {
    item {
      Section("History") {
        Text(
          "Files you send or receive will be listed here, grouped by device.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    return
  }
  item {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        "${state.history.size} transfers • ${state.history.map { it.deviceKey }.distinct().size} devices",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.weight(1f),
      )
      OutlinedButton(onClick = { viewModel.clearHistory(null) }) {
        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Clear all")
      }
    }
  }
  val groups = state.history.groupBy { it.deviceKey }.values.toList()
  items(groups, key = { it.first().deviceKey }) { entries -> HistoryDeviceCard(entries, onOpenEntry) { viewModel.clearHistory(entries.first().deviceKey) } }
}

@Composable
private fun HistoryDeviceCard(entries: List<HistoryEntry>, onOpenEntry: (HistoryEntry) -> Unit, onClear: () -> Unit) {
  val first = entries.first()
  var detail by remember { mutableStateOf<HistoryEntry?>(null) }
  val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
          modifier = Modifier.size(38.dp).clip(CircleShape).background(ElectricCyan.copy(alpha = 0.18f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = ElectricCyan)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(first.deviceName.ifBlank { first.deviceAddress }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(
            "${entries.size} files • ${formatFileSize(entries.sumOf { it.sizeBytes }).ifEmpty { "0 B" }}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onClear) { Icon(Icons.Default.Close, contentDescription = "Clear this device") }
      }
      entries.take(30).forEach { e ->
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { if (e.success && e.uri.isNotBlank()) onOpenEntry(e) else detail = e }.padding(vertical = 4.dp),
        ) {
          Icon(
            if (e.direction == HistoryDirection.SENT) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
            contentDescription = if (e.direction == HistoryDirection.SENT) "Sent" else "Received",
            tint = if (e.success) MintAccent else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(e.fileName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
              buildString {
                append(formatter.format(Date(e.timestamp)))
                append(" • ")
                append(formatFileSize(e.sizeBytes).ifEmpty { "0 B" })
                if (e.success && e.avgSpeedBytesPerSecond > 0) append(" • ${speedLabel(e.avgSpeedBytesPerSecond)}")
                if (!e.success) append(" • failed")
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = { detail = e }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Info, contentDescription = "Details", modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
  detail?.let { e ->
    androidx.compose.material3.AlertDialog(
      onDismissRequest = { detail = null },
      title = { Text(e.fileName, maxLines = 2, overflow = TextOverflow.Ellipsis) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("${if (e.direction == HistoryDirection.SENT) "Sent to" else "Received from"}: ${e.deviceName.ifBlank { e.deviceAddress }}")
          Text("Size: ${formatFileSize(e.sizeBytes).ifEmpty { "0 B" }}")
          Text("When: ${formatter.format(Date(e.timestamp))}")
          Text("Status: ${if (e.success) "Completed" else "Failed"}")
          if (e.success && e.avgSpeedBytesPerSecond > 0) Text("Speed: ${speedLabel(e.avgSpeedBytesPerSecond)}")
          if (e.mimeType.isNotBlank()) Text("Type: ${e.mimeType}")
        }
      },
      confirmButton = {
        if (e.success && e.uri.isNotBlank()) {
          androidx.compose.material3.TextButton(onClick = { detail = null; onOpenEntry(e) }) { Text("Open") }
        }
      },
      dismissButton = { androidx.compose.material3.TextButton(onClick = { detail = null }) { Text("Close") } },
    )
  }
}

// ---- Receive -------------------------------------------------------------------------------------

private fun androidx.compose.foundation.lazy.LazyListScope.receiveSection(
  state: TransferUiState,
  viewModel: TransferViewModel,
  onTurboHost: () -> Unit,
  onOpen: (IncomingFile) -> Unit,
) {
  item {
    Section(if (state.receiving) "Ready to receive" else "Receive files") {
      if (!state.receiving) {
        Text(
          "Start receiving, then enter the PIN on the sending device. Both devices must be on the same Wi-Fi network, or one of them can share a hotspot. Files are saved to Downloads/Encodal.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
          onClick = viewModel::startReceiving,
          colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
          modifier = Modifier.fillMaxWidth().testTag("transfer_start_receiving_btn"),
        ) {
          Text("Start Receiving", fontWeight = FontWeight.Bold)
        }
      } else {
        BigRadar(active = true, modifier = Modifier.fillMaxWidth().height(220.dp))
        Text(
          "Waiting for a sender…",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          textAlign = androidx.compose.ui.text.style.TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
          Text("PIN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.pin.forEach { digit ->
              Box(
                Modifier.size(width = 52.dp, height = 64.dp).clip(RoundedCornerShape(14.dp)).background(ElectricCyan.copy(alpha = 0.16f)).border(1.dp, ElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
              ) {
                Text(digit.toString(), fontSize = 32.sp, fontWeight = FontWeight.Black, color = ElectricCyan)
              }
            }
          }
        }
        state.receiveAddress?.let { address ->
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Address", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(address, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          }
        }
        QrCodes.payload(state.receiveAddress, state.pin)?.let { payload ->
          val qr = remember(payload) { QrCodes.bitmap(payload).asImageBitmap() }
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Image(
              bitmap = qr,
              contentDescription = "QR code for connecting to this device",
              modifier =
                Modifier.size(220.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color.White)
                  .padding(8.dp)
                  .testTag("transfer_qr_image"),
            )
            Text(
              "Scan this with the sending device",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Text(
          "Keep this screen open while receiving.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
          onClick = onTurboHost,
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6), contentColor = Color.White),
          modifier = Modifier.fillMaxWidth().testTag("transfer_turbo_host_btn"),
        ) {
          Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Turbo link (Wi-Fi Direct) - fastest", fontWeight = FontWeight.Bold)
        }
        if (state.turboStatus.isNotBlank()) {
          Text(state.turboStatus, style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
        }
        OutlinedButton(onClick = viewModel::stopReceiving, modifier = Modifier.fillMaxWidth()) { Text("Stop Receiving") }
      }
    }
  }

  if (state.incoming.isNotEmpty()) {
    items(state.incoming.asReversed(), key = { it.id }) { IncomingRow(it, onOpen) }
  }
}

@Composable
private fun IncomingRow(file: IncomingFile, onOpen: (IncomingFile) -> Unit = {}) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(14.dp),
    modifier =
      Modifier.fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
        .clip(RoundedCornerShape(14.dp))
        .clickable(enabled = file.status == IncomingStatus.DONE && file.uri != null) { onOpen(file) },
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          file.name,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        when (file.status) {
          IncomingStatus.DONE -> Icon(Icons.Default.CheckCircle, contentDescription = "Received", tint = MintAccent)
          IncomingStatus.FAILED -> Icon(Icons.Default.ErrorOutline, contentDescription = "Failed", tint = MaterialTheme.colorScheme.error)
          IncomingStatus.RECEIVING -> Unit
        }
      }
      when (file.status) {
        IncomingStatus.RECEIVING -> {
          val progress = if (file.totalBytes > 0) file.receivedBytes.toFloat() / file.totalBytes.toFloat() else 0f
          LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = ElectricCyan,
            trackColor = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
          )
          Text(
            "${formatFileSize(file.receivedBytes).ifEmpty { "0 B" }} of ${formatFileSize(file.totalBytes).ifEmpty { "0 B" }}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IncomingStatus.DONE ->
          Text(
            "Tap to open • ${formatFileSize(file.totalBytes).ifEmpty { "0 B" }}",
            style = MaterialTheme.typography.labelSmall,
            color = MintAccent,
          )
        IncomingStatus.FAILED ->
          Text(file.error ?: "Transfer failed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
      }
    }
  }
}

private fun speedLabel(bytesPerSecond: Long): String =
  String.format(Locale.US, "%.1f MB/s", bytesPerSecond / (1024.0 * 1024.0))


/** SHAREit-style hero: gradient banner with two big round Send / Receive buttons and a History chip. */
@Composable
private fun ShareHero(state: TransferUiState, viewModel: TransferViewModel, onSend: () -> Unit, onReceive: () -> Unit) {
  Surface(
    shape = RoundedCornerShape(26.dp),
    color = Color.Transparent,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier =
        Modifier.background(
            androidx.compose.ui.graphics.Brush.linearGradient(
              listOf(Color(0xFF0E7490), Color(0xFF6D28D9))
            )
          )
          .padding(horizontal = 20.dp, vertical = 22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = Color.White)
        Column {
          Text(
            state.deviceName.ifBlank { "This device" },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Text(
            "Share anything at full Wi-Fi speed · no mobile data",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f),
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        HeroCircle("Send", Icons.Default.FileUpload, state.mode == TransferMode.SEND, "transfer_mode_send", onSend)
        HeroCircle("Receive", Icons.Default.FileDownload, state.mode == TransferMode.RECEIVE, "transfer_mode_receive", onReceive)
      }
      Surface(
        color = Color.White.copy(alpha = if (state.mode == TransferMode.HISTORY) 0.35f else 0.16f),
        shape = RoundedCornerShape(20.dp),
        modifier =
          Modifier.clip(RoundedCornerShape(20.dp))
            .clickable { viewModel.setMode(TransferMode.HISTORY) }
            .testTag("transfer_mode_history"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Default.History, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
          Text("History", color = Color.White, fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

@Composable
private fun HeroCircle(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, tag: String, onClick: () -> Unit) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
      modifier =
        Modifier.size(88.dp)
          .clip(CircleShape)
          .background(if (selected) Color.White else Color.White.copy(alpha = 0.2f))
          .border(3.dp, Color.White.copy(alpha = if (selected) 0.9f else 0.4f), CircleShape)
          .clickable(onClick = onClick)
          .testTag(tag),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        icon,
        contentDescription = label,
        tint = if (selected) Color(0xFF0E7490) else Color.White,
        modifier = Modifier.size(40.dp),
      )
    }
    Text(
      label,
      color = Color.White,
      fontWeight = FontWeight.Bold,
      style = MaterialTheme.typography.titleSmall,
      modifier = Modifier.padding(top = 8.dp),
    )
  }
}


/** Fallback for apk / documents / archives: let Android's viewer for that type open the saved file. */
private fun openReceivedExternally(context: android.content.Context, file: IncomingFile) {
  val uri = file.uri?.let { com.example.util.MediaFileOps.shareableUri(context, it) } ?: return
  val intent =
    android.content.Intent(android.content.Intent.ACTION_VIEW)
      .setDataAndType(uri, file.mimeType)
      .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
  try {
    context.startActivity(intent)
  } catch (e: Exception) {
    android.widget.Toast.makeText(context, "No app can open this file", android.widget.Toast.LENGTH_SHORT).show()
  }
}
