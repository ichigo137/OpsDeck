package com.opsdeck.domain.model

/**
 * Failures from provider calls. Each failure carries a message that is safe to show in the UI.
 */
sealed class ProviderFailure(message: String) : Exception(message) {
    class InvalidCredentials(message: String) : ProviderFailure(message)
    class Network(message: String = "No connection. Showing cached data.") : ProviderFailure(message)
    class RateLimited(message: String = "Provider rate limit reached. Try again soon.") : ProviderFailure(message)
    class Remote(message: String) : ProviderFailure(message)
}
