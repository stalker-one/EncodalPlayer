package com.example.transfer

import android.app.Application
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TransferMode { SEND, RECEIVE, HISTORY }

enum class IncomingStatus { RECEIVING, DONE, FAILED }

data class IncomingFile(
  val id: Long,
  val name: String,
  val totalBytes: Long,
  val receivedBytes: Long = 0L,
  val status: IncomingStatus = IncomingStatus.RECEIVING,
  val error: String? = null,
  val uri: String? = null,
  val mimeType: String = "application/octet-stream",
)

data class TransferUiState(
  val mode: TransferMode = TransferMode.SEND,
  // Receive side
  val receiving: Boolean = false,
  val receiveAddress: String? = null,
  val pin: String = "",
  val incoming: List<IncomingFile> = emptyList(),
  // Send side
  val peers: List<Peer> = emptyList(),
  val scanning: Boolean = false,
  val selectedPeer: Peer? = null,
  /** "host:port" keys of every device ticked for group sending. */
  val selectedPeerKeys: Set<String> = emptySet(),
  val sendPaused: Boolean = false,
  val receivePaused: Boolean = false,
  val turboStatus: String = "",
  val turboPeers: List<TurboPeer> = emptyList(),
  val turboLinked: Boolean = false,
  val manualAddress: String = "",
  val pinInput: String = "",
  val selectedFiles: List<SendItem> = emptyList(),
  val sending: Boolean = false,
  val sentBytes: Long = 0L,
  val totalBytes: Long = 0L,
  // Shared
  val speedBytesPerSecond: Long = 0L,
  val message: String? = null,
  /** Result of the last finished transfer, e.g. "Sent 3 files • 120 MB • 0:42 • 2.9 MB/s". */
  val summary: String? = null,
  val deviceName: String = "",
  val history: List<HistoryEntry> = emptyList(),
  /** Set when the screen should open the file picker (e.g. after tapping a nearby device). */
  val pendingPick: Boolean = false,
)

class TransferViewModel(private val app: Application) : ViewModel() {
  private val _state = MutableStateFlow(TransferUiState())
  val uiState: StateFlow<TransferUiState> = _state.asStateFlow()

  private var senders: List<FileSender> = emptyList()
  private val wifiDirect = WifiDirect(app)
  private val historyStore = TransferHistoryStore(app)
  private val receiveMeta = ConcurrentHashMap<Long, Pair<String, Long>>() // id -> (sender host, start ms)
  /** Start sending as soon as files are picked (set when a device was chosen before any files). */
  private var autoSendAfterPick = false

  init {
    viewModelScope.launch { wifiDirect.status.collect { t -> _state.update { it.copy(turboStatus = t) } } }
    viewModelScope.launch { wifiDirect.peers.collect { p -> _state.update { it.copy(turboPeers = p) } } }
    viewModelScope.launch {
      wifiDirect.linkedOwner.collect { owner ->
        _state.update { it.copy(turboLinked = owner != null) }
        // Sender joined the receiver's group: find it over the direct link and select it.
        if (owner != null && _state.value.mode == TransferMode.SEND) scanForDevices()
      }
    }
    _state.update { it.copy(deviceName = Build.MODEL ?: "This device") }
    viewModelScope.launch {
      val loaded = withContext(Dispatchers.IO) { historyStore.load() }
      _state.update { it.copy(history = loaded) }
    }
  }

  private fun nameForHost(host: String): String =
    _state.value.peers.firstOrNull { it.host == host }?.name
      ?: _state.value.history.firstOrNull { it.deviceAddress == host }?.deviceName
      ?: host.ifBlank { "Unknown device" }

  private fun record(entry: HistoryEntry) {
    val updated = historyStore.add(entry)
    _state.update { it.copy(history = updated) }
  }

  fun clearHistory(deviceKey: String? = null) {
    val updated = historyStore.clear(deviceKey)
    _state.update { it.copy(history = updated) }
  }
  private var receiver: FileReceiver? = null
  private var sendJob: Job? = null
  private var scanJob: Job? = null
  private var speedJob: Job? = null
  private val bytesCounter = AtomicLong(0L)
  private var recvSessionStart = 0L
  private var recvSessionBytes = 0L
  private var recvLastDone = 0L

  private fun summaryText(verb: String, files: Int, bytes: Long, elapsedMs: Long): String {
    val secs = (elapsedMs / 1000.0).coerceAtLeast(0.001)
    val total = elapsedMs / 1000
    val time = if (total >= 3600) "%d:%02d:%02d".format(total / 3600, (total % 3600) / 60, total % 60)
      else "%d:%02d".format(total / 60, total % 60)
    val speed = bytes / secs / (1024.0 * 1024.0)
    val size = android.text.format.Formatter.formatShortFileSize(app, bytes)
    return "$verb $files file${if (files == 1) "" else "s"} • $size • took $time (${"%.1f".format(java.util.Locale.US, speed)} MB/s avg)"
  }

  private val receiveListener =
    object : FileReceiver.Listener {
      override fun onFileStarted(id: Long, name: String, totalBytes: Long, senderHost: String) {
        receiveMeta[id] = senderHost to System.currentTimeMillis()
        val now = System.currentTimeMillis()
        val idle = _state.value.incoming.none { it.status == IncomingStatus.RECEIVING }
        if (recvSessionStart == 0L || (idle && now - recvLastDone > 5_000L)) {
          recvSessionStart = now
          recvSessionBytes = 0L
          _state.update { it.copy(summary = null) }
        }
        _state.update { it.copy(incoming = it.incoming + IncomingFile(id, name, totalBytes)) }
        viewModelScope.launch { ensureSpeedTicker() }
      }

      override fun onBytesReceived(id: Long, bytes: Long) {
        bytesCounter.addAndGet(bytes)
        _state.update { state ->
          state.copy(
            incoming =
              state.incoming.map {
                if (it.id == id) it.copy(receivedBytes = it.receivedBytes + bytes) else it
              }
          )
        }
      }

      override fun onFileCompleted(id: Long, savedUri: Uri?) {
        logIncoming(id, success = true)
        recvLastDone = System.currentTimeMillis()
        _state.update { state ->
          val updated =
            state.incoming.map {
              if (it.id == id) {
                val ext = it.name.substringAfterLast('.', "").lowercase()
                val mime =
                  android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                    ?: "application/octet-stream"
                it.copy(
                  receivedBytes = it.totalBytes,
                  status = IncomingStatus.DONE,
                  uri = savedUri?.toString(),
                  mimeType = mime,
                )
              } else it
            }
          val finished = updated.firstOrNull { it.id == id }
          if (finished != null) recvSessionBytes += finished.totalBytes
          val allDone = updated.none { it.status == IncomingStatus.RECEIVING }
          val doneCount = updated.count { it.status == IncomingStatus.DONE }
          state.copy(
            incoming = updated,
            summary =
              if (allDone && recvSessionStart > 0L)
                summaryText("Received", doneCount, recvSessionBytes, System.currentTimeMillis() - recvSessionStart)
              else state.summary,
          )
        }
      }

      override fun onFileFailed(id: Long, reason: String) {
        logIncoming(id, success = false)
        _state.update { state ->
          state.copy(
            incoming =
              state.incoming.map {
                if (it.id == id) it.copy(status = IncomingStatus.FAILED, error = reason) else it
              }
          )
        }
      }
    }

  private fun logIncoming(id: Long, success: Boolean) {
    val file = _state.value.incoming.firstOrNull { it.id == id } ?: return
    val (host, startedAt) = receiveMeta.remove(id) ?: ("" to System.currentTimeMillis())
    val seconds = ((System.currentTimeMillis() - startedAt) / 1000.0).coerceAtLeast(0.001)
    record(
      HistoryEntry(
        deviceName = nameForHost(host),
        deviceAddress = host,
        direction = HistoryDirection.RECEIVED,
        fileName = file.name,
        sizeBytes = file.totalBytes,
        timestamp = System.currentTimeMillis(),
        success = success,
        avgSpeedBytesPerSecond = if (success) (file.totalBytes / seconds).toLong() else 0L,
        uri = file.uri.orEmpty(),
        mimeType = file.mimeType,
      )
    )
  }

  fun setMode(mode: TransferMode) {
    _state.update { it.copy(mode = mode) }
  }

  fun clearMessage() {
    _state.update { it.copy(message = null, summary = null) }
  }

  fun reportMessage(text: String) {
    _state.update { it.copy(message = text) }
  }

  /**
   * Handles the text of a scanned QR code. Fills in address and PIN so the sender is connected
   * immediately; if files are already chosen the transfer starts right away.
   * Returns true when the code was a valid Encodal code.
   */
  fun onQrScanned(text: String): Boolean {
    val target = QrCodes.parse(text)
    if (target == null) {
      _state.update { it.copy(message = "That QR code isn't from Encodal Player") }
      return false
    }
    _state.update {
      it.copy(
        mode = TransferMode.SEND,
        selectedPeer = null,
        manualAddress = "${target.host}:${target.port}",
        pinInput = target.pin,
        message =
          if (it.selectedFiles.isEmpty()) "Connected to ${target.host}. Choose files to send."
          else null,
      )
    }
    if (_state.value.selectedFiles.isNotEmpty() && !_state.value.sending) startSending()
    else autoSendAfterPick = true
    return true
  }

  // ---- Receiving -------------------------------------------------------------------------------

  fun startReceiving() {
    if (receiver != null) return
    val pin = String.format("%04d", SecureRandom().nextInt(10_000))
    val candidate = FileReceiver(app, pin, receiveListener)
    receiver = candidate
    viewModelScope.launch(Dispatchers.IO) {
      try {
        val port = candidate.start(Build.MODEL ?: "Android")
        val address = PeerDiscovery.localIpv4()?.let { "$it:$port" } ?: "port $port"
        _state.update { it.copy(receiving = true, pin = pin, receiveAddress = address) }
      } catch (e: Exception) {
        receiver = null
        _state.update { it.copy(message = "Could not start receiving: ${e.message}") }
      }
    }
  }

  /** Receiver: open a Wi-Fi Direct group so a sender can join at full direct-link speed. */
  fun startTurboHost() {
    wifiDirect.createGroup()
  }

  fun startTurboSearch() {
    wifiDirect.discover()
  }

  fun connectTurbo(peer: TurboPeer) {
    wifiDirect.connect(peer.address)
  }

  fun stopReceiving() {
    receiver?.stop()
    receiver = null
    wifiDirect.stop()
    _state.update { it.copy(receiving = false, receivePaused = false, receiveAddress = null, pin = "") }
  }

  // ---- Sending ---------------------------------------------------------------------------------

  fun onFilesPicked(uris: List<Uri>) {
    if (uris.isEmpty()) return
    viewModelScope.launch {
      val items = withContext(Dispatchers.IO) { uris.map { FileSender.describe(app, it) } }
      _state.update { state ->
        val known = state.selectedFiles.map { it.uri }.toSet()
        state.copy(selectedFiles = state.selectedFiles + items.filter { it.uri !in known })
      }
      if (autoSendAfterPick) {
        autoSendAfterPick = false
        if (!_state.value.sending) startSending()
      }
    }
  }

  fun consumePendingPick() {
    _state.update { it.copy(pendingPick = false) }
  }

  /**
   * A nearby device was tapped: its address and PIN (announced by the receiver) are filled in, and
   * the transfer starts right away if files are already chosen; otherwise the picker opens first.
   */
  fun onPeerTapped(peer: Peer) {
    if (_state.value.sending) return
    _state.update {
      it.copy(selectedPeer = peer, manualAddress = "", pinInput = peer.pin.filter(Char::isDigit).take(4))
    }
    if (_state.value.selectedFiles.isNotEmpty()) {
      startSending()
    } else {
      autoSendAfterPick = true
      _state.update { it.copy(pendingPick = true) }
    }
  }

  fun removeFile(item: SendItem) {
    _state.update { it.copy(selectedFiles = it.selectedFiles - item) }
  }

  fun scanForDevices() {
    scanJob?.cancel()
    scanJob =
      viewModelScope.launch {
        _state.update { it.copy(scanning = true) }
        delay(250) // let the first frame draw before network work starts
        val own = withContext(Dispatchers.IO) { runCatching { PeerDiscovery.localIpv4() }.getOrNull() }
        val peers =
          runCatching { PeerDiscovery.scan() }.getOrDefault(emptyList()).filter { it.host != own }
        _state.update { state ->
          // Keep the selection on the same device and refresh its PIN (it changes per receive session).
          val selected =
            peers.firstOrNull { sel -> state.selectedPeer?.let { it.host == sel.host && it.port == sel.port } == true }
              ?: peers.singleOrNull()
          state.copy(
            scanning = false,
            peers = peers,
            selectedPeer = selected,
            pinInput = selected?.pin?.filter(Char::isDigit)?.take(4)?.ifEmpty { null } ?: state.pinInput,
          )
        }
      }
  }

  fun selectPeer(peer: Peer?) {
    _state.update {
      it.copy(selectedPeer = peer, pinInput = peer?.pin?.filter(Char::isDigit)?.take(4) ?: it.pinInput)
    }
  }

  /** Files currently chosen, for handing to a system share sheet (e.g. Bluetooth). */
  fun selectedUris(): List<Uri> = _state.value.selectedFiles.map { it.uri }

  fun setManualAddress(value: String) {
    _state.update { it.copy(manualAddress = value, selectedPeer = null) }
  }

  fun setPinInput(value: String) {
    _state.update { it.copy(pinInput = value.filter(Char::isDigit).take(4)) }
  }

  private data class SendTarget(val host: String, val port: Int, val name: String, val pin: String)

  fun togglePeerSelected(peer: Peer) {
    if (_state.value.sending) return
    _state.update { st ->
      val key = "${peer.host}:${peer.port}"
      val keys = if (key in st.selectedPeerKeys) st.selectedPeerKeys - key else st.selectedPeerKeys + key
      val single = st.peers.firstOrNull { "${it.host}:${it.port}" in keys }.takeIf { keys.size == 1 }
      st.copy(
        selectedPeerKeys = keys,
        selectedPeer = single,
        manualAddress = "",
        pinInput = single?.pin?.filter(Char::isDigit)?.take(4) ?: st.pinInput,
      )
    }
  }

  fun startSending() {
    val state = _state.value
    if (state.sending) return
    if (state.selectedFiles.isEmpty()) {
      _state.update { it.copy(message = "Pick at least one file first") }
      return
    }
    val targets: List<SendTarget> =
      if (state.selectedPeerKeys.size >= 2) {
        state.peers
          .filter { "${it.host}:${it.port}" in state.selectedPeerKeys }
          .map { SendTarget(it.host, it.port, it.name, it.pin.filter(Char::isDigit).take(4)) }
      } else {
        val target = resolveTarget(state)
        if (target == null) {
          _state.update { it.copy(message = "Choose a nearby device or enter its address") }
          return
        }
        if (state.pinInput.length != 4) {
          _state.update { it.copy(message = "Enter the 4-digit PIN shown on the receiving device") }
          return
        }
        listOf(
          SendTarget(
            target.first,
            target.second,
            state.selectedPeer?.name ?: nameForHost(target.first),
            state.pinInput,
          )
        )
      }
    if (targets.isEmpty() || targets.any { it.pin.length != 4 }) {
      _state.update { it.copy(message = "Selected devices are not ready. Tap Scan and try again") }
      return
    }
    val files = state.selectedFiles
    val startedAt = System.currentTimeMillis()
    val active = targets.map { FileSender(app) }
    senders = active
    sendJob =
      viewModelScope.launch {
        bytesCounter.set(0L)
        _state.update {
          it.copy(
            sending = true,
            sendPaused = false,
            sentBytes = 0L,
            totalBytes = files.sumOf { f -> f.sizeBytes } * targets.size,
            message = null,
            summary = null,
          )
        }
        ensureSpeedTicker()
        var failures = 0
        var lastError: String? = null
        try {
          kotlinx.coroutines.coroutineScope {
            targets
              .mapIndexed { index, target ->
                async {
                  val done = ConcurrentHashMap.newKeySet<Uri>()
                  try {
                    active[index].send(
                      target.host,
                      target.port,
                      target.pin,
                      files,
                      onItemDone = { item ->
                        done.add(item.uri)
                        val seconds =
                          ((System.currentTimeMillis() - startedAt) / 1000.0).coerceAtLeast(0.001)
                        record(
                          HistoryEntry(
                            target.name, target.host, HistoryDirection.SENT, item.name,
                            item.sizeBytes, System.currentTimeMillis(), true,
                            (bytesCounter.get() / seconds / targets.size).toLong(),
                            item.uri.toString(), item.mimeType,
                          )
                        )
                      },
                    ) { delta ->
                      bytesCounter.addAndGet(delta)
                      _state.update { it.copy(sentBytes = it.sentBytes + delta) }
                    }
                  } catch (e: CancellationException) {
                    throw e
                  } catch (e: Exception) {
                    failures++
                    lastError = e.message
                    files.filter { it.uri !in done }.forEach { item ->
                      record(
                        HistoryEntry(
                          target.name, target.host, HistoryDirection.SENT, item.name,
                          item.sizeBytes, System.currentTimeMillis(), false, 0L,
                        )
                      )
                    }
                  }
                }
              }
              .awaitAll()
          }
          val ok = targets.size - failures
          val elapsed = System.currentTimeMillis() - startedAt
          _state.update {
            it.copy(
              sending = false,
              sendPaused = false,
              summary =
                if (ok > 0) summaryText(
                  if (targets.size > 1) "Sent to $ok device${if (ok == 1) "" else "s"}:" else "Sent",
                  files.size, files.sumOf { f -> f.sizeBytes } * ok, elapsed,
                ) else null,
              selectedFiles = if (failures == 0) emptyList() else it.selectedFiles,
              message =
                when {
                  failures == 0 && targets.size == 1 ->
                    "Sent ${files.size} file${if (files.size == 1) "" else "s"}"
                  failures == 0 -> "Sent to ${targets.size} devices"
                  ok == 0 -> lastError ?: "Transfer failed"
                  else -> "Sent to $ok of ${targets.size} devices"
                },
            )
          }
        } catch (e: CancellationException) {
          active.forEach { it.cancel() }
          _state.update { it.copy(sending = false, sendPaused = false) }
          throw e
        }
      }
  }

  fun cancelSending() {
    senders.forEach { it.cancel() }
    sendJob?.cancel()
    _state.update { it.copy(sending = false, sendPaused = false, message = "Transfer cancelled") }
  }

  fun pauseSending() {
    senders.forEach { it.paused = true }
    _state.update { it.copy(sendPaused = true) }
  }

  fun resumeSending() {
    senders.forEach { it.paused = false }
    _state.update { it.copy(sendPaused = false) }
  }

  fun pauseReceiving() {
    receiver?.paused = true
    _state.update { it.copy(receivePaused = true) }
  }

  fun resumeReceiving() {
    receiver?.paused = false
    _state.update { it.copy(receivePaused = false) }
  }

  private fun resolveTarget(state: TransferUiState): Pair<String, Int>? {
    state.selectedPeer?.let { return it.host to it.port }
    val raw = state.manualAddress.trim()
    if (raw.isEmpty()) return null
    val host = raw.substringBefore(':')
    val port = raw.substringAfter(':', "").toIntOrNull() ?: TransferProtocol.TCP_PORT
    return if (host.isNotEmpty()) host to port else null
  }

  // ---- Speed -----------------------------------------------------------------------------------

  private fun ensureSpeedTicker() {
    if (speedJob?.isActive == true) return
    speedJob =
      viewModelScope.launch {
        var last = bytesCounter.get()
        var idleTicks = 0
        while (true) {
          delay(500L)
          val now = bytesCounter.get()
          val perSecond = (now - last) * 2L
          last = now
          _state.update { it.copy(speedBytesPerSecond = perSecond) }
          val busy =
            _state.value.sending || _state.value.incoming.any { it.status == IncomingStatus.RECEIVING }
          if (perSecond == 0L && !busy) {
            idleTicks++
            if (idleTicks >= 2) break
          } else {
            idleTicks = 0
          }
        }
        _state.update { it.copy(speedBytesPerSecond = 0L) }
      }
  }

  override fun onCleared() {
    receiver?.stop()
    receiver = null
    wifiDirect.stop()
    senders.forEach { it.cancel() }
    super.onCleared()
  }

  class Factory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = TransferViewModel(application) as T
  }
}
