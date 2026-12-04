package com.example.transfer

import android.app.Application
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TransferMode { SEND, RECEIVE }

enum class IncomingStatus { RECEIVING, DONE, FAILED }

data class IncomingFile(
  val id: Long,
  val name: String,
  val totalBytes: Long,
  val receivedBytes: Long = 0L,
  val status: IncomingStatus = IncomingStatus.RECEIVING,
  val error: String? = null,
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
  val manualAddress: String = "",
  val pinInput: String = "",
  val selectedFiles: List<SendItem> = emptyList(),
  val sending: Boolean = false,
  val sentBytes: Long = 0L,
  val totalBytes: Long = 0L,
  // Shared
  val speedBytesPerSecond: Long = 0L,
  val message: String? = null,
)

class TransferViewModel(private val app: Application) : ViewModel() {
  private val _state = MutableStateFlow(TransferUiState())
  val uiState: StateFlow<TransferUiState> = _state.asStateFlow()

  private val sender = FileSender(app)
  private var receiver: FileReceiver? = null
  private var sendJob: Job? = null
  private var scanJob: Job? = null
  private var speedJob: Job? = null
  private val bytesCounter = AtomicLong(0L)

  private val receiveListener =
    object : FileReceiver.Listener {
      override fun onFileStarted(id: Long, name: String, totalBytes: Long) {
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
        _state.update { state ->
          state.copy(
            incoming =
              state.incoming.map {
                if (it.id == id) it.copy(receivedBytes = it.totalBytes, status = IncomingStatus.DONE)
                else it
              }
          )
        }
      }

      override fun onFileFailed(id: Long, reason: String) {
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

  fun setMode(mode: TransferMode) {
    _state.update { it.copy(mode = mode) }
  }

  fun clearMessage() {
    _state.update { it.copy(message = null) }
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

  fun stopReceiving() {
    receiver?.stop()
    receiver = null
    _state.update { it.copy(receiving = false, receiveAddress = null, pin = "") }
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
        val own = PeerDiscovery.localIpv4()
        val peers =
          runCatching { PeerDiscovery.scan() }.getOrDefault(emptyList()).filter { it.host != own }
        _state.update { state ->
          state.copy(
            scanning = false,
            peers = peers,
            selectedPeer =
              state.selectedPeer?.takeIf { sel -> peers.any { it.host == sel.host && it.port == sel.port } }
                ?: peers.singleOrNull(),
          )
        }
      }
  }

  fun selectPeer(peer: Peer?) {
    _state.update { it.copy(selectedPeer = peer) }
  }

  fun setManualAddress(value: String) {
    _state.update { it.copy(manualAddress = value, selectedPeer = null) }
  }

  fun setPinInput(value: String) {
    _state.update { it.copy(pinInput = value.filter(Char::isDigit).take(4)) }
  }

  fun startSending() {
    val state = _state.value
    if (state.sending) return
    if (state.selectedFiles.isEmpty()) {
      _state.update { it.copy(message = "Pick at least one file first") }
      return
    }
    val target = resolveTarget(state)
    if (target == null) {
      _state.update { it.copy(message = "Choose a nearby device or enter its address") }
      return
    }
    if (state.pinInput.length != 4) {
      _state.update { it.copy(message = "Enter the 4-digit PIN shown on the receiving device") }
      return
    }
    val files = state.selectedFiles
    val pin = state.pinInput
    sendJob =
      viewModelScope.launch {
        bytesCounter.set(0L)
        _state.update {
          it.copy(
            sending = true,
            sentBytes = 0L,
            totalBytes = files.sumOf { f -> f.sizeBytes },
            message = null,
          )
        }
        ensureSpeedTicker()
        try {
          sender.send(target.first, target.second, pin, files) { delta ->
            bytesCounter.addAndGet(delta)
            _state.update { it.copy(sentBytes = it.sentBytes + delta) }
          }
          _state.update {
            it.copy(
              sending = false,
              selectedFiles = emptyList(),
              message = "Sent ${files.size} file${if (files.size == 1) "" else "s"}",
            )
          }
        } catch (e: CancellationException) {
          sender.cancel()
          _state.update { it.copy(sending = false) }
          throw e
        } catch (e: Exception) {
          _state.update { it.copy(sending = false, message = e.message ?: "Transfer failed") }
        }
      }
  }

  fun cancelSending() {
    sender.cancel()
    sendJob?.cancel()
    _state.update { it.copy(sending = false, message = "Transfer cancelled") }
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
    sender.cancel()
    super.onCleared()
  }

  class Factory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = TransferViewModel(application) as T
  }
}
