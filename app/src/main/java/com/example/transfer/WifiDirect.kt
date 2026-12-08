package com.example.transfer

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pManager
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TurboPeer(val name: String, val address: String)

/**
 * Wi-Fi Direct ("Turbo") link: the two phones talk straight to each other over a private 5 GHz-capable
 * Wi-Fi connection instead of going through a router, which is how SHAREit-style apps get their speed.
 * The normal TCP transfer then runs over that link (group owner is 192.168.49.1).
 */
class WifiDirect(private val context: Context) {
  private val manager = context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
  private var channel: WifiP2pManager.Channel? = null
  private var registered = false

  private val _peers = MutableStateFlow<List<TurboPeer>>(emptyList())
  val peers: StateFlow<List<TurboPeer>> = _peers.asStateFlow()

  /** Human readable status ("Searching…", "Linked", errors). */
  private val _status = MutableStateFlow("")
  val status: StateFlow<String> = _status.asStateFlow()

  /** Set once a Wi-Fi Direct group exists: this phone's role and the group owner's address. */
  private val _linkedOwner = MutableStateFlow<String?>(null)
  val linkedOwner: StateFlow<String?> = _linkedOwner.asStateFlow()

  val isSupported: Boolean get() = manager != null

  private val events =
    object : BroadcastReceiver() {
      @SuppressLint("MissingPermission")
      override fun onReceive(c: Context, intent: Intent) {
        val ch = channel ?: return
        when (intent.action) {
          WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION ->
            runCatching {
              manager?.requestPeers(ch) { list ->
                _peers.value = list.deviceList.map { TurboPeer(it.deviceName.ifBlank { "Device" }, it.deviceAddress) }
              }
            }
          WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION ->
            runCatching {
              manager?.requestConnectionInfo(ch) { info ->
                if (info.groupFormed) {
                  _linkedOwner.value = info.groupOwnerAddress?.hostAddress
                  _status.value = "Turbo link ready"
                } else {
                  _linkedOwner.value = null
                }
              }
            }
        }
      }
    }

  @SuppressLint("UnspecifiedRegisterReceiverFlag")
  private fun ensureStarted(): WifiP2pManager.Channel? {
    val m = manager ?: return null
    channel?.let { return it }
    val ch = m.initialize(context, Looper.getMainLooper(), null) ?: return null
    channel = ch
    if (!registered) {
      val filter =
        IntentFilter().apply {
          addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
          addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
        }
      context.registerReceiver(events, filter)
      registered = true
    }
    return ch
  }

  /** Receiver side: creates the Wi-Fi Direct group the sender will join. */
  @SuppressLint("MissingPermission")
  fun createGroup() {
    val ch = ensureStarted() ?: run { _status.value = "Wi-Fi Direct not supported"; return }
    runCatching {
      manager?.removeGroup(ch, null)
      manager?.createGroup(
        ch,
        object : WifiP2pManager.ActionListener {
          override fun onSuccess() { _status.value = "Turbo link on - waiting for sender" }
          override fun onFailure(reason: Int) { _status.value = "Turbo link failed (code $reason)" }
        },
      )
    }.onFailure { _status.value = "Turbo link needs Wi-Fi and permission" }
  }

  /** Sender side: looks for phones that opened a Turbo link. */
  @SuppressLint("MissingPermission")
  fun discover() {
    val ch = ensureStarted() ?: run { _status.value = "Wi-Fi Direct not supported"; return }
    _status.value = "Searching for Turbo devices…"
    runCatching {
      manager?.discoverPeers(
        ch,
        object : WifiP2pManager.ActionListener {
          override fun onSuccess() = Unit
          override fun onFailure(reason: Int) { _status.value = "Search failed (code $reason). Turn Wi-Fi on" }
        },
      )
    }.onFailure { _status.value = "Turbo search needs Wi-Fi and permission" }
  }

  @SuppressLint("MissingPermission")
  fun connect(address: String) {
    val ch = ensureStarted() ?: return
    val config = WifiP2pConfig().apply {
      deviceAddress = address
      groupOwnerIntent = 0 // the receiver stays group owner
    }
    _status.value = "Connecting… accept the request on the other phone"
    runCatching {
      manager?.connect(
        ch,
        config,
        object : WifiP2pManager.ActionListener {
          override fun onSuccess() = Unit
          override fun onFailure(reason: Int) { _status.value = "Could not connect (code $reason)" }
        },
      )
    }.onFailure { _status.value = "Turbo connect needs permission" }
  }

  @SuppressLint("MissingPermission")
  fun stop() {
    val ch = channel
    runCatching { if (ch != null) manager?.removeGroup(ch, null) }
    runCatching { if (ch != null) manager?.stopPeerDiscovery(ch, null) }
    if (registered) runCatching { context.unregisterReceiver(events) }
    registered = false
    channel = null
    _peers.value = emptyList()
    _linkedOwner.value = null
    _status.value = ""
  }
}
