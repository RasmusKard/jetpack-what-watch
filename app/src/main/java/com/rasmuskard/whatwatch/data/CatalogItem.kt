package com.rasmuskard.whatwatch.data

import kotlinx.serialization.Serializable

@JvmInline @Serializable value class ItemId(val value: String)

data class CatalogItem(val id: ItemId, val title: String, val imageUrl: String)
