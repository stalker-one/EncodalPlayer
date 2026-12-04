package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material3.Text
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
) {
  val context = androidx.compose.ui.platform.LocalContext.current
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
      viewModel.onFilesPicked(uris)
    }

  // Keep the screen awake while a transfer is running so Wi-Fi stays at full speed.
  val view = LocalView.current
  val busy = state.sending || state.receiving
  DisposableEffect(busy) {
    view.keepScreenOn = busy
    onDispose { view.keepScreenOn = false }
  }
  LaunchedEffect(Unit) { viewModel.scanForDevices() }

  // Google's code scanner runs in its own UI and needs no camera permission from this app.
  val startScan: () -> Unit = {
    val options =
      GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
    GmsBarcodeScanning.getClient(context, options)
      .startScan()
      .addOnSuccessListener { barcode ->
        val ok = viewModel.onQrScanned(barcode.rawValue.orEmpty())
        if (ok && viewModel.uiState.value.selectedFiles.isEmpty()) picker.launch(arrayOf("*/*"))
      }
      .addOnFailureListener {
        viewModel.reportMessage("QR scanner unavailable (${it.message ?: "needs Google Play services"}). Enter the address instead.")
      }
  }

  Column(modifier = modifier.fillMaxSize()) {
  ScreenTopBar(
    title = "Transfer",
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
      Text(
        "Direct device-to-device over Wi-Fi or hotspot • no mobile data",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        ModeButton("Send Files", state.mode == TransferMode.SEND, Modifier.weight(1f)) {
          viewModel.setMode(TransferMode.SEND)
        }
        ModeButton("Receive", state.mode == TransferMode.RECEIVE, Modifier.weight(1f)) {
          viewModel.setMode(TransferMode.RECEIVE)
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
      item { SpeedCard(state) }
    }

    if (state.mode == TransferMode.SEND) {
      sendSection(state, viewModel, onScanQr = startScan) { picker.launch(arrayOf("*/*")) }
    } else {
      receiveSection(state, viewModel)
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
private fun SpeedCard(state: TransferUiState) {
  Surface(
    color = MintAccent.copy(alpha = 0.12f),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth().border(1.dp, MintAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.Wifi, contentDescription = null, tint = MintAccent)
        Text(
          speedLabel(state.speedBytesPerSecond),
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
        Text(
          "${formatFileSize(state.sentBytes).ifEmpty { "0 B" }} of ${formatFileSize(state.totalBytes)}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

// ---- Send ----------------------------------------------------------------------------------------

private fun androidx.compose.foundation.lazy.LazyListScope.sendSection(
  state: TransferUiState,
  viewModel: TransferViewModel,
  onScanQr: () -> Unit,
  onPickFiles: () -> Unit,
) {
  item {
    Section("1 · Choose files") {
      Button(
        onClick = onPickFiles,
        enabled = !state.sending,
        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
        modifier = Modifier.fillMaxWidth().testTag("transfer_pick_files_btn"),
      ) {
        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Select Files", fontWeight = FontWeight.Bold)
      }
      if (state.selectedFiles.isEmpty()) {
        Text(
          "Videos, music, photos or any other files. Large files are sent over several parallel streams for maximum speed.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }

  if (state.selectedFiles.isNotEmpty()) {
    items(state.selectedFiles, key = { it.uri.toString() }) { file ->
      SelectedFileRow(file, enabled = !state.sending) { viewModel.removeFile(file) }
    }
  }

  item {
    Section("2 · Choose receiving device") {
      Button(
        onClick = onScanQr,
        enabled = !state.sending,
        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
        modifier = Modifier.fillMaxWidth().testTag("transfer_scan_qr_inline_btn"),
      ) {
        Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Scan QR code to connect", fontWeight = FontWeight.Bold)
      }
      Text(
        "Open Receive on the other device and scan the code it shows. Address and PIN are filled in for you.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = viewModel::scanForDevices, enabled = !state.scanning && !state.sending) {
          if (state.scanning) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ElectricCyan)
          } else {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          }
          Spacer(Modifier.width(6.dp))
          Text(if (state.scanning) "Scanning…" else "Scan nearby")
        }
        Text(
          "Open Receive on the other device first",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      state.peers.forEach { peer -> PeerRow(peer, selected = state.selectedPeer == peer) { viewModel.selectPeer(peer) } }
      OutlinedTextField(
        value = state.manualAddress,
        onValueChange = viewModel::setManualAddress,
        label = { Text("Or enter address (e.g. 192.168.1.20)") },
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

  item {
    if (state.sending) {
      OutlinedButton(onClick = viewModel::cancelSending, modifier = Modifier.fillMaxWidth()) { Text("Cancel transfer") }
    } else {
      Button(
        onClick = viewModel::startSending,
        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
        modifier = Modifier.fillMaxWidth().testTag("transfer_send_btn"),
      ) {
        Text("Send ${state.selectedFiles.size.takeIf { it > 0 }?.let { "$it file${if (it == 1) "" else "s"}" } ?: "files"}", fontWeight = FontWeight.Bold)
      }
    }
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
private fun PeerRow(peer: Peer, selected: Boolean, onClick: () -> Unit) {
  Surface(
    color = if (selected) ElectricCyan.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      RadioButton(selected = selected, onClick = onClick)
      Column(modifier = Modifier.weight(1f)) {
        Text(peer.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${peer.host}:${peer.port}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

// ---- Receive -------------------------------------------------------------------------------------

private fun androidx.compose.foundation.lazy.LazyListScope.receiveSection(
  state: TransferUiState,
  viewModel: TransferViewModel,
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
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("PIN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            state.pin,
            fontSize = 40.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 8.sp,
            color = ElectricCyan,
          )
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
        OutlinedButton(onClick = viewModel::stopReceiving, modifier = Modifier.fillMaxWidth()) { Text("Stop Receiving") }
      }
    }
  }

  if (state.incoming.isNotEmpty()) {
    items(state.incoming.asReversed(), key = { it.id }) { IncomingRow(it) }
  }
}

@Composable
private fun IncomingRow(file: IncomingFile) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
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
            "Saved to Downloads/Encodal • ${formatFileSize(file.totalBytes).ifEmpty { "0 B" }}",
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
