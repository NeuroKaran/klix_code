package com.klix.code.data.agent.provider

/**
 * Structured API error that carries the HTTP status code, raw provider message,
 * and a user-friendly message that can be displayed directly in the chat.
 */
sealed class ApiError(
    val httpCode: Int,
    val providerName: String,
    val rawMessage: String,
    userMessage: String
) : Exception(userMessage) {

    /** 400 – The request was malformed or contained invalid parameters. */
    class BadRequest(providerName: String, rawMessage: String) : ApiError(
        httpCode = 400,
        providerName = providerName,
        rawMessage = rawMessage,
        userMessage = "Something went wrong with the request. Please try again or switch to a different model."
    )

    /** 401 – The API key is invalid or has been revoked. */
    class Unauthorized(providerName: String, rawMessage: String) : ApiError(
        httpCode = 401,
        providerName = providerName,
        rawMessage = rawMessage,
        userMessage = "Your $providerName API key appears to be invalid or expired. Please check it in Agent Settings."
    )

    /** 403 – The key lacks permissions, or the model/feature is restricted. */
    class Forbidden(providerName: String, rawMessage: String) : ApiError(
        httpCode = 403,
        providerName = providerName,
        rawMessage = rawMessage,
        userMessage = "Your API key doesn't have permission to use this model. Please check your $providerName account or try a different model."
    )

    /** 404 – The model no longer exists or was renamed. */
    class ModelNotFound(providerName: String, rawMessage: String, val modelId: String? = null) : ApiError(
        httpCode = 404,
        providerName = providerName,
        rawMessage = rawMessage,
        userMessage = buildString {
            append("This model is no longer available")
            if (modelId != null) append(" ($modelId)")
            append(". Please switch to a different model in Agent Settings.")
        }
    )

    /** 429 – Rate limit exceeded or quota exhausted. */
    class RateLimited(providerName: String, rawMessage: String) : ApiError(
        httpCode = 429,
        providerName = providerName,
        rawMessage = rawMessage,
        userMessage = buildString {
            append("You've hit the $providerName rate limit. ")
            if (rawMessage.contains("quota", ignoreCase = true) ||
                rawMessage.contains("exceeded", ignoreCase = true) ||
                rawMessage.contains("billing", ignoreCase = true)
            ) {
                append("Your usage quota may be exhausted — check your $providerName billing dashboard.")
            } else {
                append("Please wait a moment and try again.")
            }
        }
    )

    /** 500 – Internal server error on the provider side. */
    class InternalServerError(providerName: String, rawMessage: String) : ApiError(
        httpCode = 500,
        providerName = providerName,
        rawMessage = rawMessage,
        userMessage = "The $providerName server ran into an internal error. This isn't your fault — please try again in a moment."
    )

    /** 503 – The model is overloaded or temporarily unavailable. */
    class ServiceOverloaded(providerName: String, rawMessage: String) : ApiError(
        httpCode = 503,
        providerName = providerName,
        rawMessage = rawMessage,
        userMessage = "The $providerName servers are busy right now. Please wait a moment and try again, or switch to a different model."
    )

    /** Any other HTTP error code. */
    class Unknown(httpCode: Int, providerName: String, rawMessage: String) : ApiError(
        httpCode = httpCode,
        providerName = providerName,
        rawMessage = rawMessage,
        userMessage = "Something went wrong while contacting $providerName. Please try again or switch models."
    )

    /** Network-level failure (no HTTP code). */
    class NetworkError(providerName: String, cause: Throwable) : ApiError(
        httpCode = 0,
        providerName = providerName,
        rawMessage = cause.message ?: "Network error",
        userMessage = when {
            cause is java.net.UnknownHostException ||
                cause.message?.contains("Unable to resolve host", ignoreCase = true) == true ->
                "No internet connection. Please check your network and try again."

            cause is java.net.SocketTimeoutException ||
                cause.message?.contains("timeout", ignoreCase = true) == true ->
                "The request timed out. The model might be processing a complex request — please try again."

            cause is javax.net.ssl.SSLException ||
                cause.message?.contains("SSL", ignoreCase = true) == true ->
                "A secure connection couldn't be established. Please check your network settings."

            cause is java.net.ConnectException ->
                "Couldn't reach the $providerName servers. Please check your internet connection."

            else ->
                "A connection error occurred. Please check your internet and try again."
        }
    )

    /** The provider returned an empty or unparseable response. */
    class EmptyResponse(providerName: String) : ApiError(
        httpCode = 0,
        providerName = providerName,
        rawMessage = "Empty or invalid response",
        userMessage = "Received an empty response from $providerName. Please try again."
    )

    companion object {
        /**
         * Create the right [ApiError] subclass from an HTTP status code and raw error body.
         */
        fun fromHttpResponse(
            httpCode: Int,
            providerName: String,
            rawMessage: String,
            modelId: String? = null
        ): ApiError = when (httpCode) {
            400 -> BadRequest(providerName, rawMessage)
            401 -> Unauthorized(providerName, rawMessage)
            403 -> Forbidden(providerName, rawMessage)
            404 -> ModelNotFound(providerName, rawMessage, modelId)
            429 -> RateLimited(providerName, rawMessage)
            in 500..502 -> InternalServerError(providerName, rawMessage)
            503 -> ServiceOverloaded(providerName, rawMessage)
            else -> Unknown(httpCode, providerName, rawMessage)
        }

        /**
         * Wrap a network/IO exception into an [ApiError.NetworkError].
         */
        fun fromException(providerName: String, cause: Throwable): ApiError {
            return if (cause is ApiError) cause
            else NetworkError(providerName, cause)
        }
    }
}

