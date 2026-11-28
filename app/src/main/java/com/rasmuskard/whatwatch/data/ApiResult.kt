package com.rasmuskard.whatwatch.data

sealed interface ApiResult<out T> {
  data class Success<T>(val value: T) : ApiResult<T>

  data class Failure(val error: ApiError) : ApiResult<Nothing>
}

enum class ApiError {
  /** No connection, a dropped connection, or a timeout. */
  Unreachable,

  /** The API answered 429. */
  RateLimited,

  /** Any other non-success status, or a body that does not parse. */
  Unexpected,
}
