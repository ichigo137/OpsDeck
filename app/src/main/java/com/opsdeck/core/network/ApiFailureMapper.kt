package com.opsdeck.core.network

import com.opsdeck.domain.model.Provider
import com.opsdeck.domain.model.ProviderFailure
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import retrofit2.HttpException
import java.io.IOException

fun Throwable.toProviderFailure(provider: Provider): ProviderFailure = when (this) {
    is ProviderFailure -> this
    is HttpException -> {
        val server = serverMessage()
        when (code()) {
            401, 403 -> ProviderFailure.InvalidCredentials(
                server?.let { "${provider.displayName}: $it" }
                    ?: "${provider.displayName} rejected this credential. Check that it is valid and has the needed scopes.",
            )
            429 -> ProviderFailure.RateLimited()
            in 500..599 -> ProviderFailure.Remote(
                server ?: "${provider.displayName} is unavailable right now. Try again later.",
            )
            else -> ProviderFailure.Remote(
                server ?: "${provider.displayName} returned an error (HTTP ${code()}).",
            )
        }
    }
    is IOException -> ProviderFailure.Network()
    is SerializationException -> ProviderFailure.Remote("${provider.displayName} returned an unexpected response.")
    else -> ProviderFailure.Remote(message ?: "Something went wrong.")
}

private fun HttpException.serverMessage(): String? = runCatching {
    val raw = response()?.errorBody()?.string().orEmpty()
    if (raw.isBlank()) return null
    val obj = Json.parseToJsonElement(raw) as? JsonObject ?: return null
    val element = obj["message"] ?: obj["error"] ?: obj["msg"] ?: return null
    val text = when (element) {
        is JsonPrimitive -> element.contentOrNull
        else -> element.toString()
    }
    text?.takeIf { it.isNotBlank() }?.take(300)
}.getOrNull()
