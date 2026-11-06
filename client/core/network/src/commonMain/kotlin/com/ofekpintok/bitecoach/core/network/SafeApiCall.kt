package com.ofekpintok.bitecoach.core.network

import com.ofekpintok.bitecoach.core.common.AppException
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.JsonConvertException
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException

public suspend inline fun <reified T> safeApiCall(
    crossinline block: suspend () -> HttpResponse
): Result<T> {
    return try {
        val response = block()
        val code = response.status.value
        when {
            code in 200..299 -> {
                try {
                    Result.success(response.body<T>())
                } catch (e: SerializationException) {
                    Result.failure(AppException.ParsingException("Failed to deserialize response body", e))
                } catch (e: JsonConvertException) {
                    Result.failure(AppException.ParsingException("Failed to convert JSON response", e))
                } catch (e: NoTransformationFoundException) {
                    Result.failure(AppException.ParsingException("No transformation found for response", e))
                }
            }
            response.status == HttpStatusCode.Unauthorized -> {
                Result.failure(AppException.UnauthorizedException())
            }
            response.status == HttpStatusCode.Conflict -> {
                val message = runCatching { response.bodyAsText() }.getOrDefault("Conflict ($code)")
                Result.failure(AppException.ValidationException(message.ifBlank { "Conflict ($code)" }))
            }
            code in 500..599 -> {
                val message = runCatching { response.bodyAsText() }.getOrDefault("Server error ($code)")
                Result.failure(AppException.ServerException(httpCode = code, message = message.ifBlank { "Server error ($code)" }))
            }
            else -> {
                val message = runCatching { response.bodyAsText() }.getOrDefault("HTTP error $code")
                Result.failure(
                    AppException.NetworkException(
                        message = message.ifBlank { "HTTP error $code" },
                        httpCode = code
                    )
                )
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: AppException) {
        Result.failure(e)
    } catch (e: SerializationException) {
        Result.failure(AppException.ParsingException("Serialization failure", e))
    } catch (e: JsonConvertException) {
        Result.failure(AppException.ParsingException("JSON conversion failure", e))
    } catch (e: IOException) {
        Result.failure(AppException.NetworkException(message = e.message ?: "Network I/O error", cause = e))
    } catch (e: Throwable) {
        Result.failure(AppException.NetworkException(message = e.message ?: "Network request failed", cause = e))
    }
}
