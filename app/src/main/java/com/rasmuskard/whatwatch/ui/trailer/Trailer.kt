package com.rasmuskard.whatwatch.ui.trailer

import kotlinx.serialization.Serializable

/** The YouTube trailer at [url] of the title [name], released in [year]. */
@Serializable data class Trailer(val url: String, val name: String, val year: Int)
