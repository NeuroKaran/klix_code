package com.klix.code.data.agent.provider

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

class ApiErrorTest {

    @Test
    fun `404 maps to ModelNotFound with friendly message`() {
        val err = ApiError.fromHttpResponse(
            httpCode = 404,
            providerName = "Gemini",
            rawMessage = "This model models/gemini-2.5-flash is no longer available to new users.",
            modelId = "gemini-2.5-flash"
        )
        assertTrue(err is ApiError.ModelNotFound)
        assertTrue(err.message!!.contains("no longer available"))
        assertTrue(err.message!!.contains("gemini-2.5-flash"))
        assertTrue(err.message!!.contains("Agent Settings"))
    }

    @Test
    fun `503 maps to ServiceOverloaded with friendly message`() {
        val err = ApiError.fromHttpResponse(
            httpCode = 503,
            providerName = "Gemini",
            rawMessage = "This model is currently experiencing high demand."
        )
        assertTrue(err is ApiError.ServiceOverloaded)
        assertTrue(err.message!!.contains("busy right now"))
        assertTrue(err.message!!.contains("try again"))
    }

    @Test
    fun `401 maps to Unauthorized with friendly message`() {
        val err = ApiError.fromHttpResponse(
            httpCode = 401,
            providerName = "OpenAI",
            rawMessage = "Incorrect API key provided"
        )
        assertTrue(err is ApiError.Unauthorized)
        assertTrue(err.message!!.contains("OpenAI API key"))
        assertTrue(err.message!!.contains("Agent Settings"))
    }

    @Test
    fun `403 maps to Forbidden with friendly message`() {
        val err = ApiError.fromHttpResponse(
            httpCode = 403,
            providerName = "Anthropic",
            rawMessage = "Permission denied"
        )
        assertTrue(err is ApiError.Forbidden)
        assertTrue(err.message!!.contains("permission"))
    }

    @Test
    fun `429 maps to RateLimited distinguishing quota vs rate limit`() {
        val rateLimitErr = ApiError.fromHttpResponse(
            httpCode = 429,
            providerName = "Gemini",
            rawMessage = "Too many requests"
        )
        assertTrue(rateLimitErr is ApiError.RateLimited)
        assertTrue(rateLimitErr.message!!.contains("wait a moment"))

        val quotaErr = ApiError.fromHttpResponse(
            httpCode = 429,
            providerName = "OpenAI",
            rawMessage = "You exceeded your current quota, please check your plan and billing details."
        )
        assertTrue(quotaErr is ApiError.RateLimited)
        assertTrue(quotaErr.message!!.contains("quota"))
    }

    @Test
    fun `500 and 502 map to InternalServerError`() {
        val err500 = ApiError.fromHttpResponse(500, "Anthropic", "Internal error")
        val err502 = ApiError.fromHttpResponse(502, "Anthropic", "Bad gateway")
        assertTrue(err500 is ApiError.InternalServerError)
        assertTrue(err502 is ApiError.InternalServerError)
        assertTrue(err500.message!!.contains("internal error"))
    }

    @Test
    fun `400 maps to BadRequest`() {
        val err = ApiError.fromHttpResponse(400, "Gemini", "Invalid argument")
        assertTrue(err is ApiError.BadRequest)
        assertTrue(err.message!!.contains("Something went wrong"))
    }

    @Test
    fun `unmapped HTTP code maps to Unknown`() {
        val err = ApiError.fromHttpResponse(418, "OpenAI", "I'm a teapot")
        assertTrue(err is ApiError.Unknown)
        assertEquals(418, err.httpCode)
        assertTrue(err.message!!.contains("OpenAI"))
    }

    @Test
    fun `network exceptions map to friendly NetworkError messages`() {
        val noNet = ApiError.fromException("Gemini", UnknownHostException("generativelanguage.googleapis.com"))
        assertTrue(noNet is ApiError.NetworkError)
        assertTrue(noNet.message!!.contains("No internet connection"))

        val timeout = ApiError.fromException("Gemini", SocketTimeoutException("timeout"))
        assertTrue(timeout is ApiError.NetworkError)
        assertTrue(timeout.message!!.contains("timed out"))

        val ssl = ApiError.fromException("Anthropic", SSLException("handshake failed"))
        assertTrue(ssl is ApiError.NetworkError)
        assertTrue(ssl.message!!.contains("secure connection"))

        val connect = ApiError.fromException("OpenAI", ConnectException("Failed to connect"))
        assertTrue(connect is ApiError.NetworkError)
        assertTrue(connect.message!!.contains("Couldn't reach"))
    }

    @Test
    fun `fromException returns existing ApiError unchanged`() {
        val original = ApiError.Unauthorized("Gemini", "bad key")
        val wrapped = ApiError.fromException("Gemini", original)
        assertTrue(wrapped === original)
    }
}

