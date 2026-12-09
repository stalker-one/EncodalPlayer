package com.example.util

import android.content.Context
import java.io.File

/**
 * Keeps the app's cache small. Repaired video copies, shared-APK copies and finished update
 * downloads are only needed briefly, so they are removed on every app start; thumbnails are capped.
 */
object CacheCleaner {
  private const val THUMB_LIMIT_BYTES = 60L * 1024 * 1024
  private const val DAY_MS = 24L * 60 * 60 * 1000

  fun cleanOnStart(context: Context) {
    val cache = context.cacheDir
    listOf("repaired", "share_apps", "updates").forEach { File(cache, it).deleteRecursively() }
    runCatching {
      context.getSharedPreferences("repair_cache", Context.MODE_PRIVATE).edit().clear().apply()
    }
    val now = System.currentTimeMillis()
    cache.listFiles()?.forEach { f ->
      if (f.isFile && now - f.lastModified() > DAY_MS) f.delete()
    }
    trimDir(File(cache, "video_thumbs"), THUMB_LIMIT_BYTES)
    context.externalCacheDir?.listFiles()?.forEach { f ->
      if (f.isFile && now - f.lastModified() > DAY_MS) f.delete()
    }
  }

  /** Deletes the oldest files until the folder is under [limit] bytes. */
  fun trimDir(dir: File, limit: Long) {
    val files = dir.listFiles()?.sortedBy { it.lastModified() } ?: return
    var total = files.sumOf { it.length() }
    for (f in files) {
      if (total <= limit) break
      total -= f.length()
      f.delete()
    }
  }
}
