package com.rasmuskard.whatwatch.update

import android.content.Context
import com.rasmuskard.whatwatch.data.ReleaseRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient

@Module
@InstallIn(SingletonComponent::class)
object UpdateModule {
  @Provides
  @Singleton
  fun appUpdater(
      @ApplicationContext context: Context,
      releases: ReleaseRepository,
      client: OkHttpClient,
  ): AppUpdater = AppUpdater(context, releases, client, CoroutineScope(SupervisorJob()))
}
