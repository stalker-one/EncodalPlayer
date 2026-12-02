package com.example

import android.app.Application
import com.example.data.local.MediaDatabase
import com.example.data.local.PlayerPreferences
import com.example.data.repository.MediaRepository

class AppContainer(application: Application) {
  private val database by lazy { MediaDatabase.getInstance(application) }
  val mediaRepository by lazy { MediaRepository(application, database.mediaDao()) }
  val playerPreferences by lazy { PlayerPreferences(application) }
}

class EncodalApplication : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
  }
}
