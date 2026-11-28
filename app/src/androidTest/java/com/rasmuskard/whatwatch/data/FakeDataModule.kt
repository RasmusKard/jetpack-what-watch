package com.rasmuskard.whatwatch.data

import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

val FakeCatalog =
    List(3) { CatalogItem(ItemId("$it"), "Fake title $it", "https://example.com/$it.jpg") }

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DataModule::class])
object FakeDataModule {
  @Provides
  @Singleton
  fun catalogRepository(): CatalogRepository = InMemoryCatalogRepository(FakeCatalog)
}
