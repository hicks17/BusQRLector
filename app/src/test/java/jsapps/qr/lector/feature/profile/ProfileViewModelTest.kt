package jsapps.qr.lector.feature.profile

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import jsapps.qr.lector.BuildConfig
import jsapps.qr.lector.core.common.AppResult
import jsapps.qr.lector.core.device.DeviceInfo
import jsapps.qr.lector.core.device.DeviceStatus
import jsapps.qr.lector.core.device.DeviceStatusReader
import jsapps.qr.lector.core.network.ServerUrlSettings
import jsapps.qr.lector.feature.auth.domain.OperatorProfile
import jsapps.qr.lector.feature.location.presentation.permissions.ManufacturerGuide
import jsapps.qr.lector.feature.profile.domain.LogoutUseCase
import jsapps.qr.lector.feature.profile.domain.ObservePendingDataCountUseCase
import jsapps.qr.lector.feature.profile.presentation.PermissionCheck
import jsapps.qr.lector.feature.profile.presentation.ProfileUiState
import jsapps.qr.lector.feature.profile.presentation.ProfileViewModel
import jsapps.qr.lector.testing.FakeAuthRepository
import jsapps.qr.lector.testing.FakeLocationRepository
import jsapps.qr.lector.testing.FakeTripRepository
import jsapps.qr.lector.testing.FakeTripSync
import jsapps.qr.lector.testing.MainDispatcherRule
import jsapps.qr.lector.testing.TestEnvironment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ProfileViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val auth = FakeAuthRepository()
    private val trips = FakeTripRepository()
    private val points = FakeLocationRepository()
    private val sync = FakeTripSync()

    private val profile = OperatorProfile(
        id = 1, employeeNumber = "MTY-OP01", name = "Juan Pérez López", phone = "8110000001", companyId = 1,
        companyName = "Transportes del Norte", unitId = 1, unitName = "MTY-101", plates = "ABC-123", deviceRecordId = 3,
        deviceId = "3f2a7c1e-9b0d-4c55-8a51-0d6b2f6a9e10", lastHeartbeat = null,
    )

    @After
    fun tearDown() {
        scope.cancel()
    }

    private fun test(block: suspend (ProfileViewModel) -> Unit) = runBlocking {
        val env = TestEnvironment(scope, tmp.root)
        env.login()
        val viewModel = ProfileViewModel(
            authRepository = auth,
            logout = LogoutUseCase(auth, sync),
            deviceStatusReader = DeviceStatusReader(ApplicationProvider.getApplicationContext()),
            sessionManager = env.sessionManager,
            secureStore = env.secureStore,
            serverUrlSettings = ServerUrlSettings(env.secureStore),
            deviceInfoProvider = { DeviceInfo("Xiaomi 2201117TL", "android", "13", "1.0.0", manufacturer = "Xiaomi") },
            observePendingDataCount = ObservePendingDataCountUseCase(trips, points),
        )
        withTimeout(15_000) { block(viewModel) }
    }

    private suspend fun ProfileViewModel.settled(predicate: (ProfileUiState) -> Boolean) = uiState.first(predicate)

    @Test
    fun `offline it shows the operator from the login and a notice instead of failing`() = test { viewModel ->
        val state = viewModel.settled { it.operatorName != null && !it.isRefreshing && it.deviceId != null }

        assertEquals("Juan Pérez López", state.operatorName)
        assertEquals("MTY-OP01", state.employeeNumber)
        assertNull(state.unitLabel)
        assertNotNull(state.profileError)
        assertEquals("1.0.0", state.appVersion)
        assertEquals(ManufacturerGuide.XIAOMI, state.batteryGuide)
        assertEquals(8, state.deviceIdShort!!.length)
        // La URL del servidor solo se muestra en builds de desarrollo.
        if (BuildConfig.ALLOW_SERVER_URL_OVERRIDE) {
            assertNotNull(viewModel.settled { it.serverUrl != null }.serverUrl)
        } else {
            assertNull(state.serverUrl)
        }
    }

    @Test
    fun `with network it adds company, unit and plates from GET yo`() {
        auth.profileResult = AppResult.Success(profile)
        test { viewModel ->
            val state = viewModel.settled { it.companyName != null }

            assertEquals("Transportes del Norte", state.companyName)
            assertEquals("MTY-101 · ABC-123", state.unitLabel)
            assertNull(state.profileError)
        }
    }

    @Test
    fun `logout with pending data tries to send it first`() = test { viewModel ->
        trips.pendingActionCount.value = 2
        points.pendingPointCount.value = 30
        viewModel.settled { it.pendingData == 32 }
        var flushedBeforeLogout = false
        auth.onLogout = { flushedBeforeLogout = sync.flushes == 1 }

        viewModel.onLogoutClick()
        viewModel.onConfirmLogout()
        viewModel.settled { !it.showLogoutDialog }

        assertEquals(1, auth.logouts)
        assertEquals(true, flushedBeforeLogout)
    }

    @Test
    fun `logout without pending data does not wait for the network`() = test { viewModel ->
        viewModel.onLogoutClick()
        viewModel.onConfirmLogout()
        viewModel.settled { !it.showLogoutDialog }

        assertEquals(1, auth.logouts)
        assertEquals(0, sync.flushes)
    }

    @Test
    fun `permission checks list what is missing`() {
        val state = ProfileUiState(
            device = DeviceStatus(fineLocation = true, backgroundLocation = false, notificationsEnabled = true, locationEnabled = true),
        )

        assertEquals(
            listOf(
                PermissionCheck(PermissionCheck.Kind.PRECISE_LOCATION, true),
                PermissionCheck(PermissionCheck.Kind.BACKGROUND_LOCATION, false),
                PermissionCheck(PermissionCheck.Kind.GPS, true),
                PermissionCheck(PermissionCheck.Kind.NOTIFICATIONS, true),
                PermissionCheck(PermissionCheck.Kind.BATTERY, false),
            ),
            state.permissionChecks,
        )
        assertEquals(2, state.missingPermissions)
    }
}
