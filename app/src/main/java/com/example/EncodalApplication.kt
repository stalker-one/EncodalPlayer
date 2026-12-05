package com.example

import android.app.Application
import com.example.data.local.MediaDatabase
import com.example.data.local.PlayerPreferences
import com.example.data.repository.MediaRepository
import com.example.data.repository.MediaStoreRepository

class AppContainer(application: Application) {
  private val database by lazy { MediaDatabase.getInstance(application) }
  val mediaRepository by lazy { MediaRepository(application, database.mediaDao()) }
  val mediaStoreRepository by lazy { MediaStoreRepository(application) }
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
