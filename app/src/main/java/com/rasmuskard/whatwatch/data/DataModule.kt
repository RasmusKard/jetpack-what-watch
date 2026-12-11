package com.rasmuskard.whatwatch.data

import android.content.Context
import android.provider.Settings
import com.rasmuskard.whatwatch.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
  @Provides @Singleton fun okHttpClient(): OkHttpClient = OkHttpClient()

  @Provides @Singleton fun json(): Json = Json { ignoreUnknownKeys = true }

  @Provides fun apiBaseUrl(): HttpUrl = BuildConfig.API_BASE_URL.toHttpUrl()

  @Provides
  @Singleton
  fun titleRepository(repository: ApiTitleRepository): TitleRepository = repository

  @Provides
  @Singleton
  fun releaseRepository(client: OkHttpClient, json: Json): ReleaseRepository =
      GitHubReleaseRepository(
          client,
          json,
          BuildConfig.RELEASES_URL.toHttpUrlOrNull(),
          checkNotNull(AppVersion.parse(BuildConfig.VERSION_NAME)),
      )

  @Provides
  @Singleton
  fun deviceCredentialsStore(@ApplicationContext context: Context): DeviceCredentialsStore {
    context.deleteSharedPreferences("device_credentials")
    val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    return SharedPreferencesDeviceCredentialsStore(
        DeviceId(checkNotNull(androidId)),
        context.getSharedPreferences("account", Context.MODE_PRIVATE),
    )
  }

  @Provides
  fun filterPresetStore(
      @ApplicationContext context: Context,
      json: Json,
  ): FilterPresetStore =
      SharedPreferencesFilterPresetStore(
          context.getSharedPreferences("filter_presets", Context.MODE_PRIVATE),
          json,
      )

  @Provides
  fun lastFiltersStore(
      @ApplicationContext context: Context,
      json: Json,
  ): LastFiltersStore =
      SharedPreferencesLastFiltersStore(
          context.getSharedPreferences("last_filters", Context.MODE_PRIVATE),
          json,
      )

  @Provides
  fun watchlistStore(@ApplicationContext context: Context, json: Json): WatchlistStore =
      SharedPreferencesWatchlistStore(
          context.getSharedPreferences("watchlist", Context.MODE_PRIVATE),
          json,
      )

  @Provides
  @Singleton
  fun marksRepository(titles: TitleRepository, watchlist: WatchlistStore): MarksRepository =
      MarksRepository(titles, watchlist, CoroutineScope(SupervisorJob()))
}
