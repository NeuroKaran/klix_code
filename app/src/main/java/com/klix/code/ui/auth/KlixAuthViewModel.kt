package com.klix.code.ui.auth

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.clerk.api.sso.OAuthProvider
import com.klix.code.data.auth.AuthCapabilities
import com.klix.code.data.auth.ClerkAuthGateway
import com.klix.code.data.auth.ClerkAuthRepository
import com.klix.code.data.auth.KlixAuthUserSnapshot
import com.klix.code.data.auth.OAuthOutcome
import com.klix.code.data.auth.toKlixSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Persistence interface for local guest-mode bypass state.
 */
interface GuestAuthStore {
    fun isGuestBypassEnabled(): Boolean
    fun setGuestBypassEnabled(enabled: Boolean)
}

class SharedPrefsGuestAuthStore(context: Context) : GuestAuthStore {
    private val prefs = context.applicationContext.getSharedPreferences("klix_prefs", Context.MODE_PRIVATE)

    override fun isGuestBypassEnabled(): Boolean = prefs.getBoolean(KEY_GUEST_MODE, false)

    override fun setGuestBypassEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GUEST_MODE, enabled).apply()
    }

    private companion object {
        const val KEY_GUEST_MODE = "auth_guest_mode"
    }
}

sealed interface KlixAuthStep {
    data object Initializing : KlixAuthStep
    data class WelcomeChoices(val capabilities: AuthCapabilities) : KlixAuthStep
    data class Authenticating(val provider: OAuthProvider) : KlixAuthStep
    data class MissingSignUpFields(val missingFields: List<String>) : KlixAuthStep
    data class NeedsSignInFollowUp(val status: String) : KlixAuthStep
    data class PendingSessionTasks(val taskKeys: List<String>) : KlixAuthStep
    data class Authenticated(val user: KlixAuthUserSnapshot) : KlixAuthStep
}

data class KlixAuthUiState(
    val step: KlixAuthStep = KlixAuthStep.Initializing,
    val capabilities: AuthCapabilities = AuthCapabilities(),
    val user: KlixAuthUserSnapshot? = null,
    val isGuestMode: Boolean = false,
    val isPromptingAuthFromGuest: Boolean = false,
    val isSigningOut: Boolean = false,
    val errorMessage: String? = null,
    val initFailedOffline: Boolean = false
) {
    val shouldShowAuthGate: Boolean
        get() = user == null && (!isGuestMode || isPromptingAuthFromGuest)
}

/**
 * Pure coroutine coordinator driving Clerk custom auth state and guest mode transitions.
 */
internal class KlixAuthCoordinator(
    private val gateway: ClerkAuthGateway,
    private val guestStore: GuestAuthStore,
    private val scope: CoroutineScope
) {
    private val _uiState = MutableStateFlow(
        KlixAuthUiState(isGuestMode = guestStore.isGuestBypassEnabled())
    )
    val uiState: StateFlow<KlixAuthUiState> = _uiState.asStateFlow()

    private val activeProviderInFlight = MutableStateFlow<OAuthProvider?>(null)

    init {
        combine(
            gateway.isInitialized,
            gateway.initializationError,
            gateway.userFlow,
            gateway.sessionFlow,
            activeProviderInFlight
        ) { isInitialized, initError, user, _, inFlightProvider ->
            val current = _uiState.value
            val capabilities = if (isInitialized) {
                gateway.currentCapabilities()
            } else {
                current.capabilities
            }

            if (user != null) {
                val pendingTasks = gateway.currentPendingSessionTasks()
                val snapshot = user.toKlixSnapshot()
                guestStore.setGuestBypassEnabled(false)
                val nextStep = if (pendingTasks.isNotEmpty()) {
                    KlixAuthStep.PendingSessionTasks(pendingTasks)
                } else {
                    KlixAuthStep.Authenticated(snapshot)
                }
                current.copy(
                    step = nextStep,
                    capabilities = capabilities,
                    user = snapshot,
                    isGuestMode = false,
                    isPromptingAuthFromGuest = false,
                    isSigningOut = false,
                    errorMessage = if (nextStep is KlixAuthStep.Authenticated) null else current.errorMessage,
                    initFailedOffline = false
                )
            } else {
                val pendingFields = if (isInitialized) gateway.currentPendingSignUpFields() else emptyList()
                val nextStep = when {
                    inFlightProvider != null -> KlixAuthStep.Authenticating(inFlightProvider)
                    !isInitialized -> KlixAuthStep.Initializing
                    pendingFields.isNotEmpty() -> KlixAuthStep.MissingSignUpFields(pendingFields)
                    current.step is KlixAuthStep.MissingSignUpFields -> current.step
                    current.step is KlixAuthStep.NeedsSignInFollowUp -> current.step
                    else -> KlixAuthStep.WelcomeChoices(capabilities)
                }
                current.copy(
                    step = nextStep,
                    capabilities = capabilities,
                    user = null,
                    initFailedOffline = initError != null && !isInitialized
                )
            }
        }
            .let { flow ->
                scope.launch {
                    flow.collect { next -> _uiState.value = next }
                }
            }
    }

    fun signInWithGoogle() {
        startOAuth(OAuthProvider.GOOGLE)
    }

    fun signInWithGithub() {
        startOAuth(OAuthProvider.GITHUB)
    }

    private fun startOAuth(provider: OAuthProvider) {
        if (activeProviderInFlight.value != null) return
        if (!gateway.isInitialized.value) {
            _uiState.update {
                it.copy(errorMessage = "Still connecting to Clerk. Wait a moment or continue as Guest.")
            }
            return
        }

        val capabilities = gateway.currentCapabilities()
        val isSupported = when (provider) {
            OAuthProvider.GOOGLE -> capabilities.googleEnabled
            OAuthProvider.GITHUB -> capabilities.githubEnabled
            else -> true
        }
        if (!isSupported) {
            val label = when (provider) {
                OAuthProvider.GOOGLE -> "Google"
                OAuthProvider.GITHUB -> "GitHub"
                else -> provider.name
            }
            _uiState.update {
                it.copy(
                    capabilities = capabilities,
                    errorMessage = "$label sign-in is not enabled on this Clerk instance."
                )
            }
            return
        }

        _uiState.update { it.copy(errorMessage = null) }
        activeProviderInFlight.value = provider

        scope.launch {
            val outcome = try {
                gateway.signInWithOAuth(provider)
            } finally {
                activeProviderInFlight.value = null
            }

            when (outcome) {
                    OAuthOutcome.Completed -> {
                        guestStore.setGuestBypassEnabled(false)
                        _uiState.update {
                            it.copy(
                                isGuestMode = false,
                                isPromptingAuthFromGuest = false,
                                errorMessage = null
                            )
                        }
                    }
                    is OAuthOutcome.MissingSignUpRequirements -> {
                        _uiState.update {
                            it.copy(
                                step = KlixAuthStep.MissingSignUpFields(outcome.missingFields),
                                errorMessage = null
                            )
                        }
                    }
                    is OAuthOutcome.NeedsSignInFollowUp -> {
                        _uiState.update {
                            it.copy(
                                step = KlixAuthStep.NeedsSignInFollowUp(outcome.status),
                                errorMessage = "Additional sign-in verification required (${outcome.status})."
                            )
                        }
                    }
                    is OAuthOutcome.PendingSessionTasks -> {
                        _uiState.update {
                            it.copy(
                                step = KlixAuthStep.PendingSessionTasks(outcome.taskKeys),
                                errorMessage = null
                            )
                        }
                    }
                    is OAuthOutcome.Cancelled -> {
                        // Dismissing browser OAuth cleanly returns to welcome buttons without noisy error.
                        _uiState.update {
                            it.copy(
                                step = KlixAuthStep.WelcomeChoices(gateway.currentCapabilities()),
                                errorMessage = null
                            )
                        }
                    }
                    is OAuthOutcome.Failed -> {
                        _uiState.update {
                            it.copy(
                                step = KlixAuthStep.WelcomeChoices(gateway.currentCapabilities()),
                                errorMessage = outcome.message
                            )
                        }
                    }
            }
        }
    }

    fun submitMissingFields(
        firstName: String?,
        lastName: String?,
        username: String?,
        legalAccepted: Boolean?
    ) {
        if (activeProviderInFlight.value != null) return
        _uiState.update { it.copy(errorMessage = null) }

        scope.launch {
            when (val outcome = gateway.submitMissingSignUpFields(firstName, lastName, username, legalAccepted)) {
                OAuthOutcome.Completed -> {
                    guestStore.setGuestBypassEnabled(false)
                    _uiState.update {
                        it.copy(
                            isGuestMode = false,
                            isPromptingAuthFromGuest = false,
                            errorMessage = null
                        )
                    }
                }
                is OAuthOutcome.MissingSignUpRequirements -> {
                    _uiState.update {
                        it.copy(
                            step = KlixAuthStep.MissingSignUpFields(outcome.missingFields),
                            errorMessage = "Please complete all required fields to finish sign-up."
                        )
                    }
                }
                is OAuthOutcome.PendingSessionTasks -> {
                    _uiState.update {
                        it.copy(step = KlixAuthStep.PendingSessionTasks(outcome.taskKeys))
                    }
                }
                is OAuthOutcome.NeedsSignInFollowUp -> {
                    _uiState.update {
                        it.copy(step = KlixAuthStep.NeedsSignInFollowUp(outcome.status))
                    }
                }
                is OAuthOutcome.Cancelled -> Unit
                is OAuthOutcome.Failed -> {
                    _uiState.update { it.copy(errorMessage = outcome.message) }
                }
            }
        }
    }

    fun continueAsGuest() {
        guestStore.setGuestBypassEnabled(true)
        _uiState.update {
            it.copy(
                isGuestMode = true,
                isPromptingAuthFromGuest = false,
                errorMessage = null
            )
        }
    }

    fun openSignInFromGuest() {
        _uiState.update {
            it.copy(
                isPromptingAuthFromGuest = true,
                errorMessage = null,
                step = if (gateway.isInitialized.value) {
                    KlixAuthStep.WelcomeChoices(gateway.currentCapabilities())
                } else {
                    KlixAuthStep.Initializing
                }
            )
        }
    }

    fun returnToWelcomeStep() {
        _uiState.update {
            it.copy(
                errorMessage = null,
                step = if (gateway.isInitialized.value) {
                    KlixAuthStep.WelcomeChoices(gateway.currentCapabilities())
                } else {
                    KlixAuthStep.Initializing
                }
            )
        }
    }

    fun signOut() {
        if (_uiState.value.isSigningOut) return
        _uiState.update { it.copy(isSigningOut = true, errorMessage = null) }
        scope.launch {
            gateway.signOut()
                .onSuccess {
                    guestStore.setGuestBypassEnabled(false)
                    _uiState.update {
                        it.copy(
                            user = null,
                            isGuestMode = false,
                            isPromptingAuthFromGuest = false,
                            isSigningOut = false,
                            step = KlixAuthStep.WelcomeChoices(gateway.currentCapabilities())
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSigningOut = false,
                            errorMessage = err.message ?: "Unable to sign out right now."
                        )
                    }
                }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun handleDeepLink(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            gateway.handleDeepLink(uri)
        }
    }
}

class KlixAuthViewModel(application: Application) : AndroidViewModel(application) {
    private val coordinator = KlixAuthCoordinator(
        gateway = ClerkAuthRepository(),
        guestStore = SharedPrefsGuestAuthStore(application),
        scope = viewModelScope
    )

    val uiState: StateFlow<KlixAuthUiState> = coordinator.uiState

    fun signInWithGoogle() = coordinator.signInWithGoogle()

    fun signInWithGithub() = coordinator.signInWithGithub()

    fun submitMissingFields(
        firstName: String? = null,
        lastName: String? = null,
        username: String? = null,
        legalAccepted: Boolean? = null
    ) = coordinator.submitMissingFields(firstName, lastName, username, legalAccepted)

    fun continueAsGuest() = coordinator.continueAsGuest()

    fun openSignInFromGuest() = coordinator.openSignInFromGuest()

    fun returnToWelcomeStep() = coordinator.returnToWelcomeStep()

    fun signOut() = coordinator.signOut()

    fun dismissError() = coordinator.dismissError()

    fun handleDeepLink(uri: Uri?) = coordinator.handleDeepLink(uri)
}

