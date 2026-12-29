package com.example.data.repository

import android.net.Uri
import android.os.Build
import android.os.Environment
import android.webkit.MimeTypeMap
import java.io.File

/**
 * MediaStore never lists folders that contain a ".nomedia" file, and some phones skip dot-folders.
 * With "All files access" granted we walk the storage ourselves and surface those files.
 */
object HiddenMediaScanner {
  private val video = setOf("mp4", "mkv", "webm", "avi", "mov", "3gp", "flv", "wmv", "m4v", "ts", "mpg", "mpeg")
  private val audio = setOf("mp3", "m4a", "aac", "wav", "flac", "ogg", "opus", "wma", "amr")
  private val image = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic")

  /** Bumped whenever a hidden file is deleted/moved so the cached scan is redone. */
  @Volatile var generation: Int = 0

  fun invalidate() {
    generation++
  }

  fun hasAccess(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()

  fun scan(existing: List<DeviceMediaFile>): List<DeviceMediaFile> {
    if (!hasAccess()) return emptyList()
    val root = Environment.getExternalStorageDirectory() ?: return emptyList()
    val known = existing.mapTo(HashSet()) { "${it.displayName}|${it.sizeBytes}" }
    val top = root.listFiles() ?: return emptyList()
    val result = java.util.Collections.synchronizedList(ArrayList<DeviceMediaFile>())
    // Top-level folders are walked in parallel: the storage walk is I/O bound, so this is much quicker.
    top.toList().parallelStream().forEach { f ->
      if (f.isDirectory) {
        if (f.name == "Android" || f.name == ".encodal_trash") return@forEach
        val part = ArrayList<DeviceMediaFile>()
        walk(root, f, hidden = false, depth = 1, known = known, out = part)
        result.addAll(part)
      }
    }
    return result.take(20000)
  }

  private fun walk(root: File, dir: File, hidden: Boolean, depth: Int, known: Set<String>, out: MutableList<DeviceMediaFile>) {
    if (depth > 9 || out.size > 8000) return
    val children = dir.listFiles() ?: return
    val isHidden = hidden || dir.name.startsWith(".") || children.any { it.name == ".nomedia" }
    for (f in children) {
      if (f.isDirectory) {
        if (depth == 0 && (f.name == "Android" || f.name == ".encodal_trash")) continue
        walk(root, f, isHidden, depth + 1, known, out)
      } else if (isHidden && !f.name.startsWith(".")) {
        val ext = f.extension.lowercase()
        val type =
          when (ext) {
            in video -> MediaStoreItemType.VIDEO
            in audio -> MediaStoreItemType.AUDIO
            in image -> MediaStoreItemType.IMAGE
            else -> continue
          }
        if ("${f.name}|${f.length()}" in known) continue
        out += build(root, f, dir, type, ext)
      }
    }
  }

  private fun typeOf(ext: String): MediaStoreItemType? =
    when (ext) {
      in video -> MediaStoreItemType.VIDEO
      in audio -> MediaStoreItemType.AUDIO
      in image -> MediaStoreItemType.IMAGE
      else -> null
    }

  private fun build(root: File, f: File, dir: File, type: MediaStoreItemType, ext: String): DeviceMediaFile {
    val rel = dir.relativeTo(root).path
    return DeviceMediaFile(
      id = (f.absolutePath.hashCode().toLong() and 0x7fffffffL) + 5_000_000_000L,
      contentUri = Uri.fromFile(f).toString(),
      title = f.nameWithoutExtension,
      displayName = f.name,
      mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream",
      durationMs = 0L,
      sizeBytes = f.length(),
      width = 0,
      height = 0,
      dateAddedSeconds = f.lastModified() / 1000L,
      bucketId = "hidden:" + dir.absolutePath,
      folderName = dir.name,
      relativePath = "$rel/",
      type = type,
    )
  }

  /** Rebuild the previous scan result from a saved list of paths (no storage walk needed). */
  fun fromPaths(paths: List<String>): List<DeviceMediaFile> {
    val root = Environment.getExternalStorageDirectory() ?: return emptyList()
    return paths.mapNotNull { path ->
      val f = File(path)
      if (!f.isFile) return@mapNotNull null
      val ext = f.extension.lowercase()
      val type = typeOf(ext) ?: return@mapNotNull null
      val dir = f.parentFile ?: return@mapNotNull null
      build(root, f, dir, type, ext)
    }
  }
}
