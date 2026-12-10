package com.dyno.navi_noti.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dyno.navi_noti.R
import com.dyno.navi_noti.ui.MainViewModel
import com.dyno.navi_noti.ui.screens.components.AlertCard
import com.dyno.navi_noti.ui.screens.components.DiagnosticsCard
import com.dyno.navi_noti.ui.screens.components.GuideCard
import com.dyno.navi_noti.ui.screens.components.JourneyCard
import com.dyno.navi_noti.ui.screens.components.ListenerDisclosureDialog
import com.dyno.navi_noti.ui.screens.components.SettingsCard
import com.dyno.navi_noti.ui.screens.components.SetupActions
import com.dyno.navi_noti.ui.screens.components.SetupCard
import com.dyno.navi_noti.ui.screens.components.SetupStatus
import com.dyno.navi_noti.util.withAppLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val currentState by viewModel.currentState.collectAsState()
    val currentStep by viewModel.currentStep.collectAsState()
    val isSimulatorRunning by viewModel.isSimulatorRunning.collectAsState()
    val isListenerGranted by viewModel.isNotificationListenerGranted.collectAsState()
    val isPostGranted by viewModel.isPostNotificationGranted.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()
    val notificationStyle by viewModel.notificationStyle.collectAsState()
    val notificationTemplate by viewModel.notificationTemplate.collectAsState()
    val alertPreset by viewModel.alertPreset.collectAsState()
    val showEta by viewModel.showEta.collectAsState()
    val isTripMuted by viewModel.isTripMuted.collectAsState()
    val customAlertSettings by viewModel.customAlertSettings.collectAsState()
    val isServiceConnected by viewModel.isServiceConnected.collectAsState()
    val isBatteryUnrestricted by viewModel.isBatteryUnrestricted.collectAsState()
    val diagnosticsEnabled by viewModel.diagnosticsEnabled.collectAsState()
    val diagnosticsCount by viewModel.diagnosticsCount.collectAsState()
    val context = LocalContext.current
    var showDisclosure by remember { mutableStateOf(false) }
    val isListenerStalled = rememberListenerStalled(isListenerGranted, isServiceConnected)

    if (showDisclosure) {
        ListenerDisclosureDialog(
            onAccept = {
                showDisclosure = false
                context.openListenerSettings()
            },
            onDecline = { showDisclosure = false }
        )
    }
    // LocalContext có thể là context đổi ngôn ngữ (không phải Activity); context của View luôn là Activity
    val hingeWidth = rememberVerticalHingeWidth(LocalView.current.context)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compactHeight = maxHeight < 480.dp
        Scaffold(
            topBar = { HomeTopBar(showSubtitle = !compactHeight) },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                val wideLayout = maxWidth >= 600.dp
                // Điện thoại nhỏ (dưới 360 dp) hoặc màn thấp (nằm ngang): thu gọn khoảng cách và kích thước
                val narrow = maxWidth < 360.dp
                val compactCards = narrow || compactHeight
                val spacing = if (compactHeight) 12.dp else 16.dp
                val localizedContext = context.withAppLanguage(appLanguage)
                val setupStatus = SetupStatus(
                    isListenerGranted = isListenerGranted,
                    isPostGranted = isPostGranted,
                    isListenerStalled = isListenerStalled,
                    isBatteryUnrestricted = isBatteryUnrestricted
                )
                val setupReady = setupStatus.ready

                val journey: @Composable () -> Unit = {
                    JourneyCard(
                        state = currentState,
                        step = currentStep,
                        localizedContext = localizedContext,
                        notificationStyle = notificationStyle,
                        notificationTemplate = notificationTemplate,
                        isSimulatorRunning = isSimulatorRunning,
                        compact = compactCards,
                        isTripMuted = isTripMuted,
                        onUnmuteTrip = { viewModel.setTripMuted(false) },
                        onOpenMaps = { context.openGoogleMaps() },
                        onStartSimulation = viewModel::startSimulation,
                        onStopSimulation = viewModel::stopSimulation
                    )
                }
                val setup: @Composable () -> Unit = {
                    SetupCard(
                        status = setupStatus,
                        actions = SetupActions(
                            // Đã cấp quyền (chỉ cần bật lại) thì không cần công bố lại
                            onRequestListenerAccess = {
                                if (isListenerGranted) context.openListenerSettings() else showDisclosure = true
                            },
                            onOpenNotificationSettings = { context.openAppNotificationSettings() },
                            onOpenBatterySettings = { context.openBatterySettings() },
                            onOpenBackgroundGuide = { context.openUrl(backgroundGuideUrl()) }
                        ),
                        oemHint = localizedContext.getString(oemBackgroundHintRes())
                    )
                }
                val settings: @Composable () -> Unit = {
                    SettingsCard(
                        notificationStyle = notificationStyle,
                        notificationTemplate = notificationTemplate,
                        showEta = showEta,
                        onShowEtaChanged = viewModel::setShowEta,
                        themeMode = themeMode,
                        appLanguage = appLanguage,
                        onNotificationStyleSelected = viewModel::setNotificationStyle,
                        onNotificationTemplateChanged = viewModel::setNotificationTemplate,
                        onThemeModeSelected = viewModel::setThemeMode,
                        onLanguageSelected = viewModel::setAppLanguage
                    )
                }
                // Chưa cấp đủ quyền thì việc cần làm đầu tiên là thiết lập, đưa lên trên cùng
                val primary = if (setupReady) listOf(journey, setup) else listOf(setup, journey)
                val alerts: @Composable () -> Unit = {
                    AlertCard(
                        preset = alertPreset,
                        customSettings = customAlertSettings,
                        onPresetSelected = viewModel::setAlertPreset,
                        onCustomSettingsChanged = viewModel::setCustomAlertSettings
                    )
                }
                val diagnostics: @Composable () -> Unit = {
                    DiagnosticsCard(
                        enabled = diagnosticsEnabled,
                        recordedCount = diagnosticsCount,
                        onEnabledChange = viewModel::setDiagnosticsEnabled,
                        onShare = {
                            context.shareText(
                                viewModel.exportDiagnostics(),
                                localizedContext.getString(R.string.diagnostics_share_title)
                            )
                        },
                        onClear = viewModel::clearDiagnostics,
                        onOpenPrivacyPolicy = {
                            context.openUrl(localizedContext.getString(R.string.privacy_policy_url))
                        }
                    )
                }
                val secondary = listOf(alerts, settings, { GuideCard() }, diagnostics)

                Column(
                    modifier = Modifier
                        .widthIn(max = if (wideLayout) 1200.dp else 680.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = if (compactCards) 12.dp else 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    if (wideLayout) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(hingeWidth?.plus(spacing) ?: spacing),
                            verticalAlignment = Alignment.Top
                        ) {
                            CardColumn(primary, spacing, Modifier.weight(1f))
                            CardColumn(secondary, spacing, Modifier.weight(1f))
                        }
                    } else {
                        (primary + secondary).forEach { it() }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(showSubtitle: Boolean) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showSubtitle) {
                    Text(
                        text = stringResource(R.string.subtitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    )
}

@Composable
private fun CardColumn(cards: List<@Composable () -> Unit>, spacing: Dp, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        cards.forEach { it() }
    }
}
