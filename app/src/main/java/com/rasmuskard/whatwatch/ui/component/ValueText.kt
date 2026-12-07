package com.rasmuskard.whatwatch.ui.component

private const val TENTHS_PER_POINT = 10.0

internal val TemplatePlaceholder = Regex("""%(\d+)\$([^a-zA-Z%]*[a-zA-Z])""")

/** A rating given in tenths, such as 75, with one decimal as the default locale writes it. */
internal fun ratingText(tenths: Int): String = "%.1f".format(tenths / TENTHS_PER_POINT)
