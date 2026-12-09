package com.klix.code.data.auth

import android.net.Uri
import com.clerk.api.Clerk
import com.clerk.api.network.model.error.ClerkErrorResponse
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.network.serialization.errorMessage
import com.clerk.api.session.Session
import com.clerk.api.signin.SignIn
import com.clerk.api.signup.SignUp
import com.clerk.api.signup.update
import com.clerk.api.sso.OAuthProvider
import com.clerk.api.sso.OAuthResult
import com.clerk.api.user.User
import kotlinx.coroutines.flow.StateFlow

/**
 * Snapshot of Clerk runtime social provider capabilities read directly from
 * Clerk's instance configuration rather than hardcoded client assumptions.
 */
data class AuthCapabilities(
    val googleEnabled: Boolean = false,
    val githubEnabled: Boolean = false
)

/**
 * Snapshot of the currently signed-in Clerk user for UI presentation and profile sync.
 */
data class KlixAuthUserSnapshot(
    val userId: String,
    val displayName: String,
    val primaryEmail: String?,
    val username: String?,
    val connectedProviderLabel: String?
)

sealed interface OAuthOutcome {
    data object Completed : OAuthOutcome
    data class MissingSignUpRequirements(val missingFields: List<String>) : OAuthOutcome
    data class NeedsSignInFollowUp(val status: String) : OAuthOutcome
    data class PendingSessionTasks(val taskKeys: List<String>) : OAuthOutcome
    data class Cancelled(val message: String? = null) : OAuthOutcome
    data class Failed(val message: String) : OAuthOutcome
}

/**
 * Abstraction over Clerk Android SDK auth operations to keep orchestration testable
 * and isolated from direct SDK calls.
 */
interface ClerkAuthGateway {
    val isInitialized: StateFlow<Boolean>
    val initializationError: StateFlow<Throwable?>
    val userFlow: StateFlow<User?>
    val sessionFlow: StateFlow<Session?>

    fun currentCapabilities(): AuthCapabilities
    fun currentPendingSignUpFields(): List<String>
    fun currentPendingSessionTasks(): List<String>
    suspend fun signInWithOAuth(provider: OAuthProvider): OAuthOutcome
    suspend fun submitMissingSignUpFields(
        firstName: String?,
        lastName: String?,
        username: String?,
        legalAccepted: Boolean? = null
    ): OAuthOutcome

    suspend fun signOut(): Result<Unit>
    suspend fun handleDeepLink(uri: Uri?): Boolean
}

class ClerkAuthRepository : ClerkAuthGateway {
    override val isInitialized: StateFlow<Boolean>
        get() = Clerk.isInitialized

    override val initializationError: StateFlow<Throwable?>
        get() = Clerk.initializationError

    override val userFlow: StateFlow<User?>
        get() = Clerk.userFlow

    override val sessionFlow: StateFlow<Session?>
        get() = Clerk.sessionFlow

    override fun currentCapabilities(): AuthCapabilities {
        if (!Clerk.isInitialized.value) {
            return AuthCapabilities()
        }
        val providers = Clerk.socialProviders
        return AuthCapabilities(
            googleEnabled = isProviderEnabled(providers, OAuthProvider.GOOGLE),
            githubEnabled = isProviderEnabled(providers, OAuthProvider.GITHUB)
        )
    }

    override fun currentPendingSignUpFields(): List<String> {
        val signUp = Clerk.auth.currentSignUp ?: return emptyList()
        return if (signUp.status == SignUp.Status.MISSING_REQUIREMENTS) {
            signUp.missingFields
        } else {
            emptyList()
        }
    }

    override fun currentPendingSessionTasks(): List<String> {
        val session = Clerk.session ?: return emptyList()
        return if (session.status == Session.SessionStatus.PENDING) {
            session.tasks.map { it.key }
        } else {
            emptyList()
        }
    }

    override suspend fun signInWithOAuth(provider: OAuthProvider): OAuthOutcome {
        return when (val result = Clerk.auth.signInWithOAuth(provider)) {
            is ClerkResult.Success -> {
                when (val outcome = result.value.outcome) {
                    is OAuthResult.Outcome.SignIn -> {
                        val signIn = outcome.signIn
                        when (signIn.status) {
                            SignIn.Status.COMPLETE -> {
                                val sessionId = signIn.createdSessionId
                                if (sessionId != null && Clerk.session?.id != sessionId) {
                                    Clerk.auth.setActive(sessionId = sessionId)
                                }
                                resolveSessionOutcome()
                            }
                            else -> OAuthOutcome.NeedsSignInFollowUp(signIn.status.name)
                        }
                    }
                    is OAuthResult.Outcome.SignUp -> {
                        val signUp = outcome.signUp
                        when (signUp.status) {
                            SignUp.Status.COMPLETE -> {
                                val sessionId = signUp.createdSessionId
                                if (sessionId != null && Clerk.session?.id != sessionId) {
                                    Clerk.auth.setActive(sessionId = sessionId)
                                }
                                resolveSessionOutcome()
                            }
                            SignUp.Status.MISSING_REQUIREMENTS -> {
                                OAuthOutcome.MissingSignUpRequirements(signUp.missingFields)
                            }
                            else -> OAuthOutcome.Failed("Sign-up requires additional step: ${signUp.status.name}")
                        }
                    }
                    OAuthResult.Outcome.Empty -> OAuthOutcome.Cancelled()
                }
            }
            is ClerkResult.Failure -> mapFailure(result)
        }
    }

    override suspend fun submitMissingSignUpFields(
        firstName: String?,
        lastName: String?,
        username: String?,
        legalAccepted: Boolean?
    ): OAuthOutcome {
        val signUp = Clerk.auth.currentSignUp
            ?: return OAuthOutcome.Failed("No active sign-up session to complete.")

        val cleanFirstName = firstName?.trim()?.takeIf { it.isNotEmpty() }
        val cleanLastName = lastName?.trim()?.takeIf { it.isNotEmpty() }
        val cleanUsername = username?.trim()?.takeIf { it.isNotEmpty() }

        return when (
            val updateResult = signUp.update {
                cleanFirstName?.let { this.firstName = it }
                cleanLastName?.let { this.lastName = it }
                cleanUsername?.let { this.username = it }
                legalAccepted?.let { this.legalAccepted = it }
            }
        ) {
            is ClerkResult.Success -> {
                val updated = updateResult.value
                when (updated.status) {
                    SignUp.Status.COMPLETE -> {
                        val sessionId = updated.createdSessionId
                            ?: return OAuthOutcome.Failed("Missing session ID after sign-up.")
                        when (val activeResult = Clerk.auth.setActive(sessionId = sessionId)) {
                            is ClerkResult.Success -> resolveSessionOutcome()
                            is ClerkResult.Failure -> mapFailure(activeResult)
                        }
                    }
                    SignUp.Status.MISSING_REQUIREMENTS -> {
                        OAuthOutcome.MissingSignUpRequirements(updated.missingFields)
                    }
                    else -> OAuthOutcome.Failed("Unable to complete sign-up (${updated.status.name}).")
                }
            }
            is ClerkResult.Failure -> mapFailure(updateResult)
        }
    }

    override suspend fun signOut(): Result<Unit> {
        return when (val result = Clerk.auth.signOut()) {
            is ClerkResult.Success -> Result.success(Unit)
            is ClerkResult.Failure -> Result.failure(IllegalStateException(result.errorMessage))
        }
    }

    override suspend fun handleDeepLink(uri: Uri?): Boolean {
        if (uri == null) return false
        return try {
            Clerk.auth.handle(uri)
        } catch (_: Throwable) {
            false
        }
    }

    private fun resolveSessionOutcome(): OAuthOutcome {
        val pendingTasks = currentPendingSessionTasks()
        return if (pendingTasks.isNotEmpty()) {
            OAuthOutcome.PendingSessionTasks(pendingTasks)
        } else {
            OAuthOutcome.Completed
        }
    }

    private fun isProviderEnabled(
        providers: Map<String, com.clerk.api.network.model.environment.UserSettings.SocialConfig>,
        provider: OAuthProvider
    ): Boolean {
        return providers.values.any { config ->
            config.strategy == provider.strategy &&
                config.enabled &&
                config.authenticatable &&
                !config.notSelectable
        }
    }

    private fun mapFailure(failure: ClerkResult.Failure<ClerkErrorResponse>): OAuthOutcome {
        val throwableName = failure.throwable?.javaClass?.simpleName.orEmpty()
        val msg = failure.errorMessage
        if (throwableName.contains("Cancellation", ignoreCase = true) ||
            msg.contains("cancel", ignoreCase = true) ||
            msg.contains("dismissed", ignoreCase = true)
        ) {
            return OAuthOutcome.Cancelled(msg)
        }
        return OAuthOutcome.Failed(msg.ifBlank { "Authentication failed. Please try again." })
    }
}

fun User.toKlixSnapshot(): KlixAuthUserSnapshot {
    val fullName = listOfNotNull(
        firstName?.trim()?.takeIf { it.isNotEmpty() },
        lastName?.trim()?.takeIf { it.isNotEmpty() }
    ).joinToString(" ")

    val email = primaryEmailAddress?.emailAddress
        ?: emailAddresses?.firstOrNull()?.emailAddress

    val resolvedName = when {
        fullName.isNotEmpty() -> fullName
        !username.isNullOrBlank() -> username.orEmpty()
        !email.isNullOrBlank() -> email.substringBefore("@")
        else -> "Klix Developer"
    }

    val providerLabel = externalAccounts
        ?.firstOrNull()
        ?.provider
        ?.removePrefix("oauth_")
        ?.replaceFirstChar { it.uppercase() }

    return KlixAuthUserSnapshot(
        userId = id,
        displayName = resolvedName,
        primaryEmail = email,
        username = username,
        connectedProviderLabel = providerLabel
    )
}
