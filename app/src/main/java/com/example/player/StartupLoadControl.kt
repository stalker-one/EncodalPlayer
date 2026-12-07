package com.example.player

import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.LoadControl

/** True once the player reached READY after the last prepare/seek. */
object PlaybackProgress {
  @Volatile var settled: Boolean = false
}

/**
 * Fixes "video frame shows, nothing plays, no sound" on files whose audio is stored far from its
 * video (typical for converted / joined downloads).
 *
 * The stock load control stops loading once ~60 s of *video* is buffered. If the first audio chunk
 * sits further into the file, audio never arrives and the player waits forever (BUFFERING,
 * loading=false). Until playback has actually started we keep loading (bounded by memory) so the
 * audio chunk is reached; afterwards the normal rules apply.
 */
@UnstableApi
class StartupLoadControl(private val base: DefaultLoadControl) : LoadControl by base {
  private val maxStartupBytes = 96L * 1024 * 1024

  override fun shouldContinueLoading(parameters: LoadControl.Parameters): Boolean {
    if (!PlaybackProgress.settled && base.getAllocator(parameters.playerId).totalBytesAllocated < maxStartupBytes) return true
    return base.shouldContinueLoading(parameters)
  }
}
