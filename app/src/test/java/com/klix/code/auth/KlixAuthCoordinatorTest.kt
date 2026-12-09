package com.klix.code.auth

import android.net.Uri
import com.clerk.api.session.Session
import com.clerk.api.sso.OAuthProvider
import com.clerk.api.user.User
import com.klix.code.data.auth.AuthCapabilities
import com.klix.code.data.auth.ClerkAuthGateway
import com.klix.code.data.auth.OAuthOutcome
import com.klix.code.ui.auth.GuestAuthStore
import com.klix.code.ui.auth.KlixAuthCoordinator
import com.klix.code.ui.auth.KlixAuthStep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KlixAuthCoordinatorTest {

    private class FakeGuestStore(initial: Boolean = false) : GuestAuthStore {
        var guest = initial
        override fun isGuestBypassEnabled(): Boolean = guest
        override fun setGuestBypassEnabled(enabled: Boolean) {
            guest = enabled
        }
    }

    private class FakeAuthGateway(
        var capabilities: AuthCapabilities = AuthCapabilities(googleEnabled = true, githubEnabled = true)
    ) : ClerkAuthGateway {
        override val isInitialized = MutableStateFlow(false)
        override val initializationError = MutableStateFlow<Throwable?>(null)
        override val userFlow = MutableStateFlow<User?>(null)
        override val sessionFlow = MutableStateFlow<Session?>(null)

        var pendingSignUpFields: List<String> = emptyList()
        var pendingSessionTasks: List<String> = emptyList()
        var nextOAuthOutcome: OAuthOutcome = OAuthOutcome.Completed
        var nextSubmitFieldsOutcome: OAuthOutcome = OAuthOutcome.Completed
        var lastRequestedProvider: OAuthProvider? = null
        var signOutResult: Result<Unit> = Result.success(Unit)

        override fun currentCapabilities(): AuthCapabilities = capabilities
        override fun currentPendingSignUpFields(): List<String> = pendingSignUpFields
        override fun currentPendingSessionTasks(): List<String> = pendingSessionTasks

        override suspend fun signInWithOAuth(provider: OAuthProvider): OAuthOutcome {
            lastRequestedProvider = provider
            return nextOAuthOutcome
        }

        override suspend fun submitMissingSignUpFields(
            firstName: String?,
            lastName: String?,
            username: String?,
            legalAccepted: Boolean?
        ): OAuthOutcome = nextSubmitFieldsOutcome

        override suspend fun signOut(): Result<Unit> {
            if (signOutResult.isSuccess) {
                userFlow.value = null
                sessionFlow.value = null
            }
            return signOutResult
        }

        override suspend fun handleDeepLink(uri: Uri?): Boolean = uri != null
    }

    private fun testUser(id: String = "user_123"): User = User(
        id = id,
        hasImage = false,
        imageUrl = "",
        passwordEnabled = false,
        phoneNumbers = emptyList(),
        passkeys = emptyList(),
        totpEnabled = false,
        twoFactorEnabled = false,
        updatedAt = 0L,
        firstName = "Ada",
        lastName = "Lovelace"
    )

    @Test
    fun capabilitiesDriveWelcomeStepAfterInitialization() = runBlocking {
        val gateway = FakeAuthGateway(
            capabilities = AuthCapabilities(googleEnabled = true, githubEnabled = false)
        )
        val guestStore = FakeGuestStore()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val coordinator = KlixAuthCoordinator(gateway, guestStore, scope)
            assertEquals(KlixAuthStep.Initializing, coordinator.uiState.value.step)
            assertTrue(coordinator.uiState.value.shouldShowAuthGate)

            gateway.isInitialized.value = true
            delay(10)

            val step = coordinator.uiState.value.step
            assertTrue(step is KlixAuthStep.WelcomeChoices)
            val welcome = step as KlixAuthStep.WelcomeChoices
            assertTrue(welcome.capabilities.googleEnabled)
            assertFalse(welcome.capabilities.githubEnabled)

            coordinator.signInWithGithub()
            assertNull(gateway.lastRequestedProvider)
            assertTrue(coordinator.uiState.value.errorMessage?.contains("not enabled") == true)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun googleOAuthSignInTransitionsToAuthenticatedAndClearsGuestMode() = runBlocking {
        val gateway = FakeAuthGateway()
        val guestStore = FakeGuestStore(initial = true)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val coordinator = KlixAuthCoordinator(gateway, guestStore, scope)
            gateway.isInitialized.value = true
            delay(10)

            coordinator.openSignInFromGuest()
            assertTrue(coordinator.uiState.value.shouldShowAuthGate)

            coordinator.signInWithGoogle()
            gateway.userFlow.value = testUser()
            delay(10)

            assertEquals(OAuthProvider.GOOGLE, gateway.lastRequestedProvider)
            assertFalse(guestStore.guest)
            assertFalse(coordinator.uiState.value.shouldShowAuthGate)
            assertTrue(coordinator.uiState.value.step is KlixAuthStep.Authenticated)
            assertEquals("Ada Lovelace", coordinator.uiState.value.user?.displayName)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun missingSignUpFieldsAdvancesStepAndCompletes() = runBlocking {
        val gateway = FakeAuthGateway()
        gateway.nextOAuthOutcome = OAuthOutcome.MissingSignUpRequirements(listOf("username"))
        val guestStore = FakeGuestStore()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val coordinator = KlixAuthCoordinator(gateway, guestStore, scope)
            gateway.isInitialized.value = true
            delay(10)

            coordinator.signInWithGithub()
            delay(10)

            val step = coordinator.uiState.value.step
            assertTrue(step is KlixAuthStep.MissingSignUpFields)
            assertEquals(listOf("username"), (step as KlixAuthStep.MissingSignUpFields).missingFields)

            coordinator.submitMissingFields(firstName = null, lastName = null, username = "ada_dev", legalAccepted = null)
            gateway.userFlow.value = testUser()
            delay(10)

            assertTrue(coordinator.uiState.value.step is KlixAuthStep.Authenticated)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun guestModeAndSignOutResetGateCleanly() = runBlocking {
        val gateway = FakeAuthGateway()
        val guestStore = FakeGuestStore()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val coordinator = KlixAuthCoordinator(gateway, guestStore, scope)
            gateway.isInitialized.value = true
            delay(10)

            coordinator.continueAsGuest()
            assertTrue(guestStore.guest)
            assertFalse(coordinator.uiState.value.shouldShowAuthGate)

            gateway.userFlow.value = testUser()
            delay(10)
            assertFalse(guestStore.guest)

            coordinator.signOut()
            delay(10)
            assertNull(coordinator.uiState.value.user)
            assertTrue(coordinator.uiState.value.shouldShowAuthGate)
        } finally {
            scope.cancel()
        }
    }
}

