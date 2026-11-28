package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.flow.Flow

interface CatalogRepository {
  fun items(): Flow<List<CatalogItem>>

  suspend fun item(id: ItemId): CatalogItem?
}
