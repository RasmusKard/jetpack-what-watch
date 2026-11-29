package com.rasmuskard.whatwatch.data

sealed interface ApiResult<out T> {
  data class Success<T>(val value: T) : ApiResult<T>

  data class Failure(val error: ApiError) : ApiResult<Nothing>
}

/** The value of a success, or null for a failure. */
fun <T> ApiResult<T>.getOrNull(): T? = (this as? ApiResult.Success)?.value

enum class ApiError {
  /** No connection, a dropped connection, or a timeout. */
  Unreachable,
  RateLimited,

  /** Any other non-success status, or a body that does not parse. */
  Unexpected,
}
