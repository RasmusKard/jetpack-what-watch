package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class InMemoryCatalogRepository(private val catalog: List<CatalogItem>) : CatalogRepository {
  override fun items(): Flow<List<CatalogItem>> = flowOf(catalog)

  override suspend fun item(id: ItemId): CatalogItem? = catalog.find { it.id == id }
}
