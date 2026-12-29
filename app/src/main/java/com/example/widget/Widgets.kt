package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.runtime.mutableStateOf
import com.example.MainActivity
import com.example.R
import com.example.player.PlaybackService

/** Route requested by tapping a home-screen widget; the app shell consumes it and switches tab. */
object WidgetNav {
  val route = mutableStateOf<String?>(null)
}

/** Last known playback state, written by the playback service and read when widgets are drawn. */
object WidgetState {
  private const val PREFS = "encodal_widget"

  fun save(context: Context, title: String?, subtitle: String?, playing: Boolean, hasMedia: Boolean) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
      .putString("title", title.orEmpty())
      .putString("subtitle", subtitle.orEmpty())
      .putBoolean("playing", playing)
      .putBoolean("hasMedia", hasMedia)
      .apply()
  }

  fun title(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("title", "").orEmpty()
  fun subtitle(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("subtitle", "").orEmpty()
  fun playing(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("playing", false)
  fun hasMedia(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("hasMedia", false)
}

object WidgetUpdater {
  const val ACTION_TOGGLE = "com.example.widget.TOGGLE"
  const val ACTION_NEXT = "com.example.widget.NEXT"
  const val ACTION_PREV = "com.example.widget.PREV"
  const val EXTRA_ROUTE = "widget_route"

  private val providers =
    listOf(
      PlayerLargeWidget::class.java,
      PlayerMiniWidget::class.java,
      AudioWidget::class.java,
      VideoWidget::class.java,
      TransferWidget::class.java,
    )

  fun refreshAll(context: Context) {
    val mgr = AppWidgetManager.getInstance(context)
    providers.forEach { cls ->
      val ids = mgr.getAppWidgetIds(ComponentName(context, cls))
      if (ids.isNotEmpty()) update(context, mgr, cls, ids)
    }
  }

  fun update(context: Context, mgr: AppWidgetManager, cls: Class<*>, ids: IntArray) {
    val views = runCatching { build(context, cls) }.getOrNull() ?: return
    ids.forEach { runCatching { mgr.updateAppWidget(it, views) } }
  }

  private fun open(context: Context, route: String, code: Int): PendingIntent =
    PendingIntent.getActivity(
      context,
      code,
      Intent(context, MainActivity::class.java)
        .setAction("com.example.widget.OPEN.$route")
        .putExtra(EXTRA_ROUTE, route)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

  private fun service(context: Context, action: String, code: Int): PendingIntent =
    PendingIntent.getService(
      context,
      code,
      Intent(context, PlaybackService::class.java).setAction(action),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

  private fun build(context: Context, cls: Class<*>): RemoteViews =
    when (cls) {
      PlayerLargeWidget::class.java -> player(context, RemoteViews(context.packageName, R.layout.widget_player_large), true)
      PlayerMiniWidget::class.java -> player(context, RemoteViews(context.packageName, R.layout.widget_player_mini), false)
      AudioWidget::class.java ->
        RemoteViews(context.packageName, R.layout.widget_shortcut).apply {
          setImageViewResource(R.id.icon, R.drawable.ic_w_music)
          setTextViewText(R.id.label, "Audio Playlist")
          setTextViewText(R.id.hint, "Open music")
          setOnClickPendingIntent(R.id.root, open(context, "audio", 10))
        }
      VideoWidget::class.java ->
        RemoteViews(context.packageName, R.layout.widget_shortcut).apply {
          setImageViewResource(R.id.icon, R.drawable.ic_w_video)
          setTextViewText(R.id.label, "Video Playlist")
          setTextViewText(R.id.hint, "Open videos")
          setOnClickPendingIntent(R.id.root, open(context, "video", 11))
        }
      else ->
        RemoteViews(context.packageName, R.layout.widget_transfer).apply {
          setOnClickPendingIntent(R.id.send, open(context, "transfer", 12))
          setOnClickPendingIntent(R.id.receive, open(context, "transfer", 13))
        }
    }

  private fun player(context: Context, v: RemoteViews, large: Boolean): RemoteViews {
    val has = WidgetState.hasMedia(context)
    val playing = WidgetState.playing(context)
    val title = WidgetState.title(context).ifBlank { "Encodal Player" }
    v.setTextViewText(R.id.title, title)
    if (large) {
      v.setTextViewText(R.id.subtitle, if (has) WidgetState.subtitle(context).ifBlank { if (playing) "Playing" else "Paused" } else "Tap to open your music")
    }
    v.setImageViewResource(R.id.play, if (playing) R.drawable.ic_w_pause else R.drawable.ic_w_play)
    val salt = if (large) 0 else 100
    if (has) {
      v.setOnClickPendingIntent(R.id.play, service(context, ACTION_TOGGLE, 1 + salt))
      v.setOnClickPendingIntent(R.id.next, service(context, ACTION_NEXT, 2 + salt))
      v.setOnClickPendingIntent(R.id.prev, service(context, ACTION_PREV, 3 + salt))
    } else {
      // Nothing loaded yet: every button just opens the music library.
      val o = open(context, "audio", 14 + salt)
      v.setOnClickPendingIntent(R.id.play, o)
      v.setOnClickPendingIntent(R.id.next, o)
      v.setOnClickPendingIntent(R.id.prev, o)
    }
    v.setOnClickPendingIntent(R.id.title, open(context, "player", 15 + salt))
    return v
  }
}

abstract class BaseWidget : AppWidgetProvider() {
  override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
    WidgetUpdater.update(context, appWidgetManager, javaClass, appWidgetIds)
  }
}

class PlayerLargeWidget : BaseWidget()

class PlayerMiniWidget : BaseWidget()

class AudioWidget : BaseWidget()

class VideoWidget : BaseWidget()

class TransferWidget : BaseWidget()
