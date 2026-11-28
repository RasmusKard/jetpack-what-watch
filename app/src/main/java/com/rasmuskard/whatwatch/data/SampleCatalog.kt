package com.rasmuskard.whatwatch.data

private const val SAMPLE_ITEM_COUNT = 8

val SampleCatalog: List<CatalogItem> =
    List(SAMPLE_ITEM_COUNT) { index ->
      val id = "${index + 1}"
      CatalogItem(ItemId(id), "Sample title $id", "https://picsum.photos/seed/$id/480/270")
    }
