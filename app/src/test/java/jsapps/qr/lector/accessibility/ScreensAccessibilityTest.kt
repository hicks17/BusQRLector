package jsapps.qr.lector.accessibility

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import jsapps.qr.lector.R
import jsapps.qr.lector.core.device.DeviceStatus
import jsapps.qr.lector.feature.auth.presentation.login.LogInContent
import jsapps.qr.lector.feature.auth.presentation.login.LogInScreenState
import jsapps.qr.lector.feature.auth.presentation.login.PreviewLogInActions
import jsapps.qr.lector.feature.location.domain.GpsIndicator
import jsapps.qr.lector.feature.location.presentation.status.GpsStatusContent
import jsapps.qr.lector.feature.location.presentation.status.GpsStatusHost
import jsapps.qr.lector.feature.profile.presentation.ProfileActions
import jsapps.qr.lector.feature.profile.presentation.ProfileContent
import jsapps.qr.lector.feature.profile.presentation.ProfileUiState
import jsapps.qr.lector.feature.trips.domain.TripDomainTest.Companion.stop
import jsapps.qr.lector.feature.trips.domain.TripDomainTest.Companion.trip
import jsapps.qr.lector.feature.trips.domain.TripStatus
import jsapps.qr.lector.feature.trips.presentation.detail.ServiceDetailActions
import jsapps.qr.lector.feature.trips.presentation.detail.ServiceDetailContent
import jsapps.qr.lector.feature.trips.presentation.detail.ServiceDetailScreenState
import jsapps.qr.lector.feature.trips.presentation.incident.IncidentActions
import jsapps.qr.lector.feature.trips.presentation.incident.IncidentFormState
import jsapps.qr.lector.feature.trips.presentation.incident.TripIncidentContent
import jsapps.qr.lector.feature.trips.presentation.note.NoteFormState
import jsapps.qr.lector.feature.trips.presentation.note.TripNoteContent
import jsapps.qr.lector.presentation.theme.BusQRLectorTheme
import jsapps.qr.lector.testing.FakeCatalogRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Semántica para TalkBack y tamaños táctiles de las pantallas del operador, en la JVM. También comprueba que cada pantalla
 * se dibuja sin errores con datos reales de dominio.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ScreensAccessibilityTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun str(id: Int, vararg args: Any): String = context.getString(id, *args)

    @Test
    fun `trip detail has headings, reads each stop as one item and offers notes and incidents`() {
        val inProgress = trip(status = TripStatus.IN_PROGRESS, stops = listOf(stop(1, registered = true), stop(2, registered = false)))
        compose.setContent {
            // Modo inspección: sin MapLibre nativo.
            CompositionLocalProvider(LocalInspectionMode provides true) {
                BusQRLectorTheme {
                    ServiceDetailContent(
                        tripId = inProgress.id,
                        state = ServiceDetailScreenState(today = inProgress.date, trip = inProgress, isLoaded = true),
                        actions = NoOpDetailActions,
                        onBack = {},
                    )
                }
            }
        }

        // Los datos del servicio van plegados: el título de la ruta aparece al abrir "Detalles del servicio".
        // Plegado, el encabezado del acordeón ya dice la ruta; el título propio de la ruta aparece al abrirlo.
        val routeHeading = isHeading() and hasText("Ruta") and !hasText(str(R.string.trip_details_title))
        compose.onNode(routeHeading).assertDoesNotExist()
        compose.onNode(hasText(str(R.string.trip_details_title)) and hasClickAction()).performClick()
        compose.onNode(routeHeading).assertExists()
        compose.onNode(isHeading() and hasText(str(R.string.trip_stops_title))).assertExists()
        compose.onNode(hasText("Parada 1") and hasContentDescription(str(R.string.stop_registered)) and hasText(str(R.string.stop_arrived, "07:10")))
            .assertExists()
        compose.onNode(hasText("Parada 2") and hasContentDescription(str(R.string.stop_pending))).assertExists()
        compose.onNodeWithContentDescription(str(R.string.trip_add_note)).assertHasClickAction().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription(str(R.string.trip_report_incident)).assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText(str(R.string.trip_open_google_maps)).assertHasClickAction().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText(str(R.string.passengers_scan_qr)).assertExists()
        compose.onNodeWithContentDescription(str(R.string.action_back)).assertHasClickAction()
        compose.onNodeWithText(str(R.string.action_arrive_stop, 2)).assertHasClickAction()
    }

    @Test
    fun `without the passenger QR flag the trip detail offers nothing about passengers`() {
        val inProgress = trip(status = TripStatus.IN_PROGRESS, stops = listOf(stop(1, registered = false)))
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                BusQRLectorTheme {
                    ServiceDetailContent(
                        tripId = inProgress.id,
                        state = ServiceDetailScreenState(
                            today = inProgress.date, trip = inProgress, isLoaded = true, passengerQrEnabled = false,
                        ),
                        actions = NoOpDetailActions,
                        onBack = {},
                    )
                }
            }
        }

        compose.onNodeWithText(str(R.string.passengers_scan_qr)).assertDoesNotExist()
        compose.onNodeWithText(str(R.string.passengers_manual)).assertDoesNotExist()
        compose.onNodeWithText(str(R.string.passengers_on_board)).assertDoesNotExist()
    }

    @Test
    fun `the GPS card sits between the top bar and the content, pushes it down and gives the space back when it hides`() {
        var indicator by mutableStateOf<GpsIndicator>(GpsIndicator.Paused)
        compose.setContent {
            BusQRLectorTheme {
                Scaffold(topBar = { Text("Barra", Modifier.height(64.dp)) }) { padding ->
                    GpsStatusHost(indicator = indicator, onAction = {}, modifier = Modifier.padding(padding)) {
                        Text("Pantalla", Modifier.fillMaxSize())
                    }
                }
            }
        }
        compose.onNodeWithText("Pantalla").assertTopPositionInRootIsEqualTo(64.dp)

        indicator = GpsIndicator.Sending
        compose.waitForIdle()
        val card = compose.onNodeWithText(str(R.string.gps_sending)).getUnclippedBoundsInRoot()
        val screen = compose.onNodeWithText("Pantalla").getUnclippedBoundsInRoot()
        assertTrue("tarjeta desde ${card.top}", card.top >= 64.dp)
        assertTrue("tarjeta hasta ${card.bottom}, pantalla desde ${screen.top}", screen.top >= card.bottom)

        indicator = GpsIndicator.Problem(GpsIndicator.Reason.GPS_OFF)
        compose.waitForIdle()
        compose.onNodeWithText(str(R.string.gps_sending)).assertDoesNotExist()
        compose.onNodeWithText(str(R.string.gps_problem_gps_off)).assertExists()

        indicator = GpsIndicator.Paused
        compose.waitForIdle()
        compose.onNodeWithText(str(R.string.gps_problem_gps_off)).assertDoesNotExist()
        compose.onNodeWithText("Pantalla").assertTopPositionInRootIsEqualTo(64.dp)
    }

    @Test
    fun `login keeps the brand on top, the form below and every action reachable`() {
        compose.setContent {
            BusQRLectorTheme {
                LogInContent(
                    state = LogInScreenState(employeeNumber = "MTY-OP01", pin = "1234"),
                    actions = PreviewLogInActions,
                    onCreatePassword = {},
                )
            }
        }

        val brand = compose.onNode(isHeading() and hasText(str(R.string.login_brand))).getUnclippedBoundsInRoot()
        val title = compose.onNode(isHeading() and hasText(str(R.string.login_title))).getUnclippedBoundsInRoot()
        assertTrue("marca hasta ${brand.bottom}, formulario desde ${title.top}", title.top >= brand.bottom)
        compose.onNodeWithText(str(R.string.login_forgot_password)).performScrollTo().assertHasClickAction()
        compose.onNodeWithText(str(R.string.login_submit)).performScrollTo().assertIsEnabled().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText(str(R.string.login_slogan)).assertExists()
    }

    @Test
    fun `note screen enables Enviar only with text and the close button is labeled`() {
        var state by mutableStateOf(NoteFormState())
        compose.setContent {
            BusQRLectorTheme {
                TripNoteContent(
                    tripId = 252,
                    state = state,
                    onTextChange = { state = state.copy(text = NoteFormState.clamp(it)) },
                    onSubmit = {},
                    onClose = {},
                )
            }
        }

        compose.onNodeWithText(str(R.string.action_send)).assertIsNotEnabled()
        compose.onNodeWithContentDescription(str(R.string.action_close)).assertHasClickAction()
        compose.onNode(hasSetTextAction()).performTextInput("Voy en camino")
        compose.onNodeWithText(str(R.string.action_send)).assertIsEnabled()
        compose.onNodeWithText(str(R.string.text_counter, 13, 980), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `incident formal switch is one toggleable control and asks for cause and effect`() {
        var state by mutableStateOf(IncidentFormState(catalogs = FakeCatalogRepository.SAMPLE))
        val actions = object : IncidentActions {
            override fun onTypeSelected(id: Long?) { state = state.copy(typeId = id) }
            override fun onFormalChange(formal: Boolean) { state = state.copy(formal = formal) }
            override fun onCauseSelected(id: Long) { state = state.copy(causeId = id) }
            override fun onEffectSelected(id: Long) { state = state.copy(effectId = id) }
            override fun onCommentChange(value: String) { state = state.copy(comment = value) }
            override fun onRetryCatalogs() = Unit
            override fun onSubmit() = Unit
        }
        compose.setContent { BusQRLectorTheme { TripIncidentContent(tripId = 252, state = state, actions = actions, onClose = {}) } }

        val formalSwitch = compose.onNode(isToggleable() and hasText(str(R.string.incident_formal_label)))
        formalSwitch.assertIsOff().performClick()
        formalSwitch.assertIsOn()
        compose.onNodeWithText(str(R.string.incident_cause_label), useUnmergedTree = true).assertExists()
        compose.onNodeWithText(str(R.string.incident_effect_label), useUnmergedTree = true).assertExists()
        compose.onNodeWithText(str(R.string.action_send)).assertIsNotEnabled()

        actions.onCauseSelected(4)
        actions.onEffectSelected(2)
        compose.onNodeWithText(str(R.string.action_send)).assertIsEnabled()
    }

    @Test
    fun `profile reads each permission with its status and the actions are reachable`() {
        var reviewed = 0
        compose.setContent {
            BusQRLectorTheme {
                ProfileContent(
                    state = ProfileUiState(
                        operatorName = "Juan Pérez López",
                        employeeNumber = "MTY-OP01",
                        device = DeviceStatus(fineLocation = true, locationEnabled = true, notificationsEnabled = true),
                    ),
                    actions = NoOpProfileActions,
                    onOpenPermissions = { reviewed++ },
                )
            }
        }

        compose.onNode(isHeading() and hasText("Juan Pérez López")).assertExists()
        compose.onNode(isHeading() and hasText(str(R.string.profile_permissions_title))).assertExists()
        compose.onNode(hasText(str(R.string.profile_permission_background)) and hasText(str(R.string.profile_permission_missing)))
            .assertExists()
        compose.onNode(hasText(str(R.string.profile_permission_precise)) and hasText(str(R.string.profile_permission_ok)))
            .assertExists()
        compose.onNodeWithText(str(R.string.profile_review_permissions)).performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, reviewed)
        compose.onNodeWithText(str(R.string.profile_logout)).performScrollTo().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `GPS bar announces changes politely and its action has a full touch target`() {
        var clicked: GpsIndicator.Reason? = null
        compose.setContent {
            BusQRLectorTheme {
                GpsStatusContent(indicator = GpsIndicator.Problem(GpsIndicator.Reason.GPS_OFF), onAction = { clicked = it })
            }
        }

        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)).assertExists()
        val action = compose.onNodeWithText(str(R.string.gps_action_enable))
        // El TextButton mide 40 dp; minimumInteractiveComponentSize lleva su área táctil (el nodo de layout) a ≥ 48 dp.
        val touchHeight = with(Density(context)) { action.fetchSemanticsNode().layoutInfo.height.toDp() }
        assertTrue("área táctil de $touchHeight", touchHeight >= 48.dp)
        action.performClick()
        assertEquals(GpsIndicator.Reason.GPS_OFF, clicked)
    }

    private object NoOpDetailActions : ServiceDetailActions {
        override fun refresh() = Unit
        override fun onMainAction() = Unit
        override fun onEarlyFinish() = Unit
        override fun onConfirmEarlyFinish() = Unit
        override fun onDismissEarlyFinish() = Unit
        override fun onFinishPassengersChange(value: String) = Unit
        override fun onFinishKmChange(value: String) = Unit
        override fun onUseGpsKm() = Unit
        override fun onSubmitFinish() = Unit
        override fun onDismissFinish() = Unit
        override fun onDismissRejection(actionId: Long) = Unit
        override fun onDismissActionError() = Unit
        override fun onPermissionsRequestHandled() = Unit
        override fun onNextStepShown() = Unit
        override fun updatePassengersCount(count: Int) = Unit
        override fun addPassengerWithoutQr() = Unit
        override fun removePassenger() = Unit
    }

    private object NoOpProfileActions : ProfileActions {
        override fun refresh() = Unit
        override fun onShowBatteryGuide() = Unit
        override fun onDismissBatteryGuide() = Unit
        override fun onLogoutClick() = Unit
        override fun onConfirmLogout() = Unit
        override fun onDismissLogout() = Unit
    }
}
