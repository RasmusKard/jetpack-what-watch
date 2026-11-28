package com.rasmuskard.whatwatch.data

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
  @Provides
  @Singleton
  fun catalogRepository(): CatalogRepository = InMemoryCatalogRepository(SampleCatalog)
}
