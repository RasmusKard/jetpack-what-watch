package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first

class FakeCatalogRepository : CatalogRepository {
  private val catalog = MutableSharedFlow<List<CatalogItem>>(replay = 1)

  suspend fun emit(items: List<CatalogItem>) = catalog.emit(items)

  override fun items(): Flow<List<CatalogItem>> = catalog

  override suspend fun item(id: ItemId): CatalogItem? = catalog.first().find { it.id == id }
}
