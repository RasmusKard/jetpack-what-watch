package com.rasmuskard.whatwatch.ui.component

import android.icu.text.CompactDecimalFormat
import android.icu.text.NumberFormat
import java.util.Locale

private const val TENTHS_PER_POINT = 10.0

internal val TemplatePlaceholder = Regex("""%(\d+)\$([^a-zA-Z%]*[a-zA-Z])""")

/** A rating given in tenths, such as 75, with one decimal as the default locale writes it. */
internal fun ratingText(tenths: Int): String = "%.1f".format(tenths / TENTHS_PER_POINT)

/** [votes] as a whole number grouped as [locale] writes it, such as 15,000. */
internal fun votesText(votes: Int, locale: Locale): String =
    NumberFormat.getIntegerInstance(locale).format(votes)

/** [votes] in [locale]'s short compact form, such as 15K. */
internal fun compactVotesText(votes: Int, locale: Locale): String =
    CompactDecimalFormat.getInstance(locale, CompactDecimalFormat.CompactStyle.SHORT).format(votes)
