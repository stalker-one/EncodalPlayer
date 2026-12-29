package com.example.util

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Files hidden inside the app's own storage, behind a PIN (not visible to the gallery). */
object PrivateVault {
  data class Entry(val file: File) {
    val name: String
      get() = file.name
    val sizeBytes: Long
      get() = file.length()
    val uriString: String
      get() = Uri.fromFile(file).toString()
  }

  private fun dir(context: Context): File = File(context.filesDir, "private").also { it.mkdirs() }

  fun hash(pin: String): String =
    MessageDigest.getInstance("SHA-256").digest(("encodal:$pin").toByteArray()).joinToString("") { "%02x".format(it) }

  fun list(context: Context): List<Entry> =
    dir(context).listFiles().orEmpty().filter { it.isFile }.sortedByDescending { it.lastModified() }.map { Entry(it) }

  /** Copies each picked file in, then tries to remove the original. Returns (added, originalsRemoved). */
  suspend fun add(context: Context, uris: List<Uri>): Pair<Int, Int> =
    withContext(Dispatchers.IO) {
      var added = 0
      var removed = 0
      uris.forEach { uri ->
        val name = displayName(context, uri) ?: "file_${System.currentTimeMillis()}"
        var target = File(dir(context), name)
        if (target.exists()) target = File(dir(context), "${System.currentTimeMillis()}_$name")
        val ok =
          runCatching {
              context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { out -> input.copyTo(out, 1 shl 20) }
              } != null
            }
            .getOrDefault(false)
        if (ok) {
          added++
          val gone = runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }.getOrDefault(false)
          if (gone) removed++
        } else {
          target.delete()
        }
      }
      added to removed
    }

  /** Moves a file back to the public Download/Encodal folder (Android 10+). */
  suspend fun export(context: Context, entry: Entry): Boolean =
    withContext(Dispatchers.IO) {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext false
      runCatching {
          val resolver = context.contentResolver
          val values =
            ContentValues().apply {
              put(MediaStore.MediaColumns.DISPLAY_NAME, entry.name)
              put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/Encodal")
            }
          val item = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
          resolver.openOutputStream(item)?.use { out -> entry.file.inputStream().use { it.copyTo(out, 1 shl 20) } }
          entry.file.delete()
        }
        .getOrDefault(false)
    }

  fun delete(entry: Entry): Boolean = entry.file.delete()

  fun rename(context: Context, entry: Entry, newName: String): Boolean {
    val clean = newName.trim().replace('/', '_')
    if (clean.isEmpty()) return false
    val target = File(dir(context), clean)
    return !target.exists() && entry.file.renameTo(target)
  }

  private fun displayName(context: Context, uri: Uri): String? =
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
      if (it.moveToFirst()) it.getString(0) else null
    }
}

/** Recycle Bin for plain files (hidden / .nomedia folders) that MediaStore cannot trash. */
object PlainTrash {
  private const val PREFS = "encodal_plain_trash"
  private const val DAYS_30 = 30L * 86_400L

  private fun dir(): java.io.File =
    java.io.File(Environment.getExternalStorageDirectory(), ".encodal_trash").also {
      it.mkdirs()
      runCatching { java.io.File(it, ".nomedia").createNewFile() }
    }

  private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  fun trash(context: Context, uri: Uri): MediaFileOps.Result {
    val src = java.io.File(uri.path ?: return MediaFileOps.Result.Failed("File not found"))
    val dest = java.io.File(dir(), "${System.currentTimeMillis()}__${src.name}")
    return if (src.renameTo(dest)) {
      prefs(context).edit().putString(dest.name, "${src.absolutePath}|${System.currentTimeMillis() / 1000}").apply()
      com.example.data.repository.HiddenMediaScanner.invalidate()
      MediaFileOps.Result.Done("Moved to Recycle Bin")
    } else {
      MediaFileOps.Result.Failed("Could not move — allow All files access in Settings")
    }
  }

  private fun typeOf(name: String): Int =
    when (name.substringAfterLast('.', "").lowercase()) {
      "mp4", "mkv", "webm", "avi", "mov", "3gp", "flv", "wmv", "m4v", "ts", "mpg", "mpeg" -> MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
      "mp3", "m4a", "aac", "wav", "flac", "ogg", "opus", "wma", "amr" -> MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO
      else -> MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE
    }

  fun list(context: Context): List<RecycleBin.Item> {
    val p = prefs(context)
    return dir().listFiles().orEmpty().filter { it.isFile && it.name != ".nomedia" }.map { f ->
      val trashedAt = p.getString(f.name, null)?.substringAfter('|')?.toLongOrNull() ?: (f.lastModified() / 1000)
      RecycleBin.Item(Uri.fromFile(f), f.name.substringAfter("__"), f.length(), typeOf(f.name), trashedAt + DAYS_30)
    }
  }

  fun restore(context: Context, uris: List<Uri>) {
    val p = prefs(context)
    uris.forEach { u ->
      val f = java.io.File(u.path ?: return@forEach)
      val orig = p.getString(f.name, null)?.substringBefore('|')
      val target = java.io.File(orig ?: java.io.File(Environment.getExternalStorageDirectory(), "Restored/" + f.name.substringAfter("__")).path)
      target.parentFile?.mkdirs()
      if (f.renameTo(target)) p.edit().remove(f.name).apply()
    }
    com.example.data.repository.HiddenMediaScanner.invalidate()
  }

  fun deleteForever(context: Context, uris: List<Uri>) {
    val p = prefs(context)
    uris.forEach { u ->
      val f = java.io.File(u.path ?: return@forEach)
      if (f.delete()) p.edit().remove(f.name).apply()
    }
  }
}

/** MediaStore trash (Android 11+): deleted files wait here and can be restored. */
object RecycleBin {
  val supported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

  data class Item(
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val mediaType: Int,
    /** Epoch seconds when the system purges it, or 0. */
    val expiresAtSeconds: Long,
  ) {
    val isVideo: Boolean
      get() = mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
    val isImage: Boolean
      get() = mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE
  }

  suspend fun list(context: Context): List<Item> =
    withContext(Dispatchers.IO) { listMediaStore(context) + runCatching { PlainTrash.list(context) }.getOrDefault(emptyList()) }

  private fun listMediaStore(context: Context): List<Item> {
      if (!supported) return emptyList()
      return runCatching {
          val args =
            Bundle().apply {
              putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_ONLY)
              putString(
                android.content.ContentResolver.QUERY_ARG_SQL_SELECTION,
                "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (1,2,3)",
              )
            }
          val projection =
            arrayOf(
              MediaStore.Files.FileColumns._ID,
              MediaStore.Files.FileColumns.DISPLAY_NAME,
              MediaStore.Files.FileColumns.SIZE,
              MediaStore.Files.FileColumns.MEDIA_TYPE,
              MediaStore.MediaColumns.DATE_EXPIRES,
            )
          val out = mutableListOf<Item>()
          context.contentResolver
            .query(MediaStore.Files.getContentUri("external"), projection, args, null)
            ?.use { c ->
              while (c.moveToNext()) {
                val id = c.getLong(0)
                val type = c.getInt(3)
                val base =
                  when (type) {
                    MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    else -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                  }
                out += Item(ContentUris.withAppendedId(base, id), c.getString(1) ?: "File", c.getLong(2), type, c.getLong(4))
              }
            }
          out.toList()
        }
        .getOrDefault(emptyList())
    }

  /** Moves a file to the bin. The system sheet performs it once the user agrees. */
  fun trash(context: Context, uri: String, consentGranted: Boolean): MediaFileOps.Result {
    val parsedUri = Uri.parse(uri)
    if (parsedUri.scheme == "file") return PlainTrash.trash(context, parsedUri)
    if (!supported || !MediaFileOps.isMediaStoreItem(parsedUri)) return MediaFileOps.delete(context, uri, consentGranted)
    return if (consentGranted) {
      MediaFileOps.Result.Done("Moved to Recycle Bin")
    } else {
      MediaFileOps.Result.Needs(
        MediaStore.createTrashRequest(context.contentResolver, listOf(Uri.parse(uri)), true).intentSender
      )
    }
  }

  /** Bulk version of [trash] for multi-select. */
  fun trashMany(context: Context, uris: List<String>, consentGranted: Boolean): MediaFileOps.Result {
    val allParsed = uris.map { Uri.parse(it) }
    // Plain-file items (hidden-folder scan) can't go through the system sheet: delete them directly.
    allParsed.filter { it.scheme == "file" }.forEach { PlainTrash.trash(context, it) }
    val parsed = allParsed.filter { MediaFileOps.isMediaStoreItem(it) }
    if (parsed.isEmpty()) return MediaFileOps.Result.Done("Moved to Recycle Bin")
    if (!supported) {
      return if (consentGranted) MediaFileOps.Result.Done("Deleted")
      else MediaFileOps.Result.Needs(MediaStore.createDeleteRequest(context.contentResolver, parsed).intentSender)
    }
    return if (consentGranted) MediaFileOps.Result.Done("Moved ${parsed.size} items to Recycle Bin")
    else MediaFileOps.Result.Needs(MediaStore.createTrashRequest(context.contentResolver, parsed, true).intentSender)
  }

  fun restore(context: Context, allUris: List<Uri>, consentGranted: Boolean): MediaFileOps.Result {
    val plain = allUris.filter { it.scheme == "file" }
    if (plain.isNotEmpty()) PlainTrash.restore(context, plain)
    val uris = allUris.filter { it.scheme != "file" }
    if (uris.isEmpty()) return MediaFileOps.Result.Done("Restored")
    return if (consentGranted) {
      MediaFileOps.Result.Done("Restored")
    } else {
      MediaFileOps.Result.Needs(MediaStore.createTrashRequest(context.contentResolver, uris, false).intentSender)
    }
  }

  fun deleteForever(context: Context, allUris: List<Uri>, consentGranted: Boolean): MediaFileOps.Result {
    val plain = allUris.filter { it.scheme == "file" }
    if (plain.isNotEmpty()) PlainTrash.deleteForever(context, plain)
    val uris = allUris.filter { it.scheme != "file" }
    if (uris.isEmpty()) return MediaFileOps.Result.Done("Deleted permanently")
    return if (consentGranted) {
      MediaFileOps.Result.Done("Deleted permanently")
    } else {
      MediaFileOps.Result.Needs(MediaStore.createDeleteRequest(context.contentResolver, uris).intentSender)
    }
  }
}

/** Lists WhatsApp statuses from a folder the user granted, and saves them to the gallery. */
object StatusSaver {
  data class Status(val uri: Uri, val name: String, val mime: String, val sizeBytes: Long, val modified: Long) {
    val isVideo: Boolean
      get() = mime.startsWith("video/")
  }

  private const val PREFS = "encodal_me"
  private const val KEY_TREE = "status_tree"

  private fun key(business: Boolean) = if (business) "status_tree_business" else KEY_TREE

  fun savedTree(context: Context, business: Boolean = false): Uri? =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key(business), null)?.let(Uri::parse)

  fun saveTree(context: Context, uri: Uri?, business: Boolean = false) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
      if (uri == null) remove(key(business)) else putString(key(business), uri.toString())
    }.apply()
  }

  /** Where the file picker should start so the user only has to press "Use this folder". */
  fun initialPickerUri(business: Boolean = false): Uri {
    val path =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        if (business) "primary:Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses"
        else "primary:Android/media/com.whatsapp/WhatsApp/Media/.Statuses"
      } else {
        if (business) "primary:WhatsApp Business/Media/.Statuses" else "primary:WhatsApp/Media/.Statuses"
      }
    return DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", path)
  }

  suspend fun list(context: Context, tree: Uri): List<Status> =
    withContext(Dispatchers.IO) {
      runCatching {
          val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
          val out = mutableListOf<Status>()
          context.contentResolver
            .query(
              children,
              arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
              ),
              null,
              null,
              null,
            )
            ?.use { c ->
              while (c.moveToNext()) {
                val mime = c.getString(2) ?: continue
                if (!mime.startsWith("image/") && !mime.startsWith("video/")) continue
                out += Status(
                  DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0)),
                  c.getString(1) ?: "status",
                  mime,
                  c.getLong(3),
                  c.getLong(4),
                )
              }
            }
          out.sortedByDescending { it.modified }
        }
        .getOrDefault(emptyList())
    }

  /** Statuses already saved by this app (Movies/Pictures → "Encodal Status"). */
  suspend fun listSaved(context: Context): List<Status> =
    withContext(Dispatchers.IO) {
      val out = mutableListOf<Status>()
      listOf(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).forEach { base ->
        runCatching {
          val q = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
          val col = if (q) MediaStore.MediaColumns.RELATIVE_PATH else MediaStore.MediaColumns.DATA
          context.contentResolver
            .query(
              base,
              arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.MIME_TYPE,
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.DATE_MODIFIED,
              ),
              "$col LIKE ?",
              arrayOf("%Encodal Status%"),
              null,
            )
            ?.use { c ->
              while (c.moveToNext()) {
                out += Status(
                  android.content.ContentUris.withAppendedId(base, c.getLong(0)),
                  c.getString(1) ?: "status",
                  c.getString(2) ?: "video/mp4",
                  c.getLong(3),
                  c.getLong(4) * 1000L,
                )
              }
            }
        }
      }
      out.sortedByDescending { it.modified }
    }

  /** Removes a status that this app saved earlier. */
  suspend fun deleteSaved(context: Context, status: Status): Boolean =
    withContext(Dispatchers.IO) {
      runCatching { context.contentResolver.delete(status.uri, null, null) > 0 }.getOrDefault(false)
    }

  suspend fun save(context: Context, status: Status): Boolean =
    withContext(Dispatchers.IO) {
      runCatching {
          val resolver = context.contentResolver
          val collection =
            if (status.isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
          val values =
            ContentValues().apply {
              put(MediaStore.MediaColumns.DISPLAY_NAME, status.name)
              put(MediaStore.MediaColumns.MIME_TYPE, status.mime)
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                  MediaStore.MediaColumns.RELATIVE_PATH,
                  if (status.isVideo) "Movies/Encodal Status" else "Pictures/Encodal Status",
                )
              }
            }
          val item = resolver.insert(collection, values) ?: return@runCatching false
          resolver.openInputStream(status.uri)?.use { input ->
            resolver.openOutputStream(item)?.use { out -> input.copyTo(out, 1 shl 20) }
          }
          true
        }
        .getOrDefault(false)
    }
}
