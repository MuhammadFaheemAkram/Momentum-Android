package co.bitfuse.momentum.core.network

import co.bitfuse.momentum.core.network.dto.ApiErrorDto
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

/**
 * Turning network failures into errors the UI can show (Phase 8A).
 *
 * The ViewModels already show `throwable.message` in a snackbar, so these
 * exceptions carry a message written for the USER, and the extra fields
 * (code, requestId) for the code and for support.
 */

/** The server answered with an error (4xx / 5xx), parsed from its JSON body. */
class ApiException(
    val httpStatus: Int,
    /** Stable machine code from the API: NOT_FOUND, SYNC_RESET_REQUIRED, RATE_LIMITED, ... */
    val code: String,
    message: String,
    /** Quote this in a bug report: the same id is in the server's logs. */
    val requestId: String?,
    val fieldErrors: Map<String, String> = emptyMap(),
    /**
     * On 429 RATE_LIMITED (login, backend Phase 1) the server says how
     * many seconds to wait, in the `Retry-After` header. null otherwise.
     */
    val retryAfterSeconds: Long? = null,
) : Exception(message)

/** No answer at all: no connection, timeout, server down. */
class NetworkException(cause: Throwable) :
    Exception("Can't reach the Momentum server. Check your connection and try again.", cause)

/**
 * Wrap every API call:  `apiCall(json) { api.getChanges(since) }`
 *
 *   HttpException (4xx/5xx)  -> ApiException with the server's `detail` message
 *   IOException (no network) -> NetworkException
 *   anything else            -> unchanged (bugs should crash loudly in development)
 *
 * CancellationException is NOT caught (it isn't an IOException): coroutine
 * cancellation must always propagate.
 */
suspend fun <T> apiCall(json: Json, block: suspend () -> T): T =
    try {
        block()
    } catch (error: HttpException) {
        throw error.toApiException(json)
    } catch (error: IOException) {
        throw NetworkException(error)
    }

fun HttpException.toApiException(json: Json): ApiException {
    val status = code()
    val body = response()?.errorBody()?.string()
    val retryAfterSeconds = response()?.headers()?.get("Retry-After")?.toLongOrNull()
    val parsed = body?.let {
        try {
            json.decodeFromString<ApiErrorDto>(it)
        } catch (notOurFormat: SerializationException) {
            null // e.g. an HTML error page from a proxy
        } catch (notOurFormat: IllegalArgumentException) {
            null
        }
    }
    if (parsed == null) {
        return ApiException(
            status,
            "HTTP_$status",
            "The server returned an error (HTTP $status).",
            requestId = null,
            retryAfterSeconds = retryAfterSeconds,
        )
    }

    val fieldErrors = mutableMapOf<String, String>()
    for (fieldError in parsed.errors.orEmpty()) {
        fieldErrors[fieldError.field ?: "request"] = fieldError.message
    }
    // "Some fields are invalid." alone isn't helpful in a snackbar: add the first problem.
    val message = if (parsed.code == "VALIDATION_ERROR" && fieldErrors.isNotEmpty()) {
        val first = fieldErrors.entries.first()
        "${parsed.detail} ${first.key}: ${first.value}"
    } else if (retryAfterSeconds != null) {
        // "Too many attempts. Please wait a moment and try again. (Try again in 42 s.)"
        "${parsed.detail} (Try again in $retryAfterSeconds s.)"
    } else {
        parsed.detail
    }
    return ApiException(status, parsed.code, message, parsed.requestId, fieldErrors, retryAfterSeconds)
}
