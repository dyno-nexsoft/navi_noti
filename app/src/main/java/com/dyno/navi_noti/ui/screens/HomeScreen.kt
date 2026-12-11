package com.dyno.navi_noti.ui.screens

import android.widget.Toast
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
    val isChannelAlerting by viewModel.isChannelAlerting.collectAsState()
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
    // Máy không có cài đặt Truy cập thông báo (vd Android Go): báo thay vì để nút bấm không phản hồi.
    val listenerUnavailableMessage = stringResource(R.string.setup_listener_unavailable)
    val openListenerAccess = {
        if (!context.openListenerSettings()) {
            Toast.makeText(context, listenerUnavailableMessage, Toast.LENGTH_LONG).show()
        }
    }
    val isListenerStalled = rememberListenerStalled(isListenerGranted, isServiceConnected)

    if (showDisclosure) {
        ListenerDisclosureDialog(
            onAccept = {
                showDisclosure = false
                openListenerAccess()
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
                // 1 cột trên điện thoại dọc, 2 cột từ 600 dp, 3 cột trên màn rất rộng. Máy gập có bản lề
                // chia màn thì luôn 2 cột để mỗi nửa màn là một cột, không có card nào nằm đè lên bản lề
                val columnCount = when {
                    maxWidth < TWO_COLUMN_MIN_WIDTH -> 1
                    hingeWidth != null || maxWidth < THREE_COLUMN_MIN_WIDTH -> 2
                    else -> 3
                }
                // Điện thoại nhỏ (dưới 360 dp) hoặc màn thấp (nằm ngang): thu gọn khoảng cách và kích thước
                val narrow = maxWidth < 360.dp
                val horizontalPadding = if (narrow || compactHeight) 12.dp else 20.dp
                val spacing = if (compactHeight) 12.dp else 16.dp
                val columnGap = if (columnCount == 2 && hingeWidth != null) hingeWidth + spacing else spacing
                val contentWidth = minOf(maxWidth, if (columnCount > 1) 1200.dp else 680.dp) - horizontalPadding * 2
                val columnWidth = (contentWidth - columnGap * (columnCount - 1)) / columnCount
                // Xét theo độ rộng cột chứ không theo cả màn: 2 cột trên màn 600 dp chỉ còn ~270 dp mỗi cột
                val compactCards = narrow || compactHeight || columnWidth < COMPACT_COLUMN_WIDTH
                val localizedContext = context.withAppLanguage(appLanguage)
                val setupStatus = SetupStatus(
                    isListenerGranted = isListenerGranted,
                    isPostGranted = isPostGranted,
                    isChannelAlerting = isChannelAlerting,
                    isListenerStalled = isListenerStalled,
                    isBatteryUnrestricted = isBatteryUnrestricted,
                    hasOemBackgroundSettings = hasOemBackgroundSettings()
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
                                if (isListenerGranted) openListenerAccess() else showDisclosure = true
                            },
                            onOpenNotificationSettings = { context.openAppNotificationSettings() },
                            onOpenChannelSettings = { context.openNavigationChannelSettings() },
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
                val guide: @Composable () -> Unit = { GuideCard() }

                // Chia cố định theo chiều cao ước lượng để các cột gần bằng nhau. Không tự xếp vào cột
                // thấp nhất (kiểu staggered grid) vì card đổi chiều cao khi bật Tùy chỉnh sẽ nhảy cột
                val columns: List<List<@Composable () -> Unit>> = when (columnCount) {
                    1 -> listOf(primary + listOf(alerts, settings, guide, diagnostics))
                    2 -> listOf(primary + alerts, listOf(settings, guide, diagnostics))
                    else -> listOf(primary, listOf(alerts, settings), listOf(guide, diagnostics))
                }

                Column(
                    modifier = Modifier
                        .widthIn(max = if (columnCount > 1) 1200.dp else 680.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = horizontalPadding, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    if (columnCount == 1) {
                        columns.single().forEach { it() }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(columnGap),
                            verticalAlignment = Alignment.Top
                        ) {
                            columns.forEach { CardColumn(it, spacing, Modifier.weight(1f)) }
                        }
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

private val TWO_COLUMN_MIN_WIDTH = 600.dp
/// Từ đây mỗi cột trong 3 cột còn khoảng 320 dp trở lên
private val THREE_COLUMN_MIN_WIDTH = 1040.dp
/// Cột hẹp hơn mức này thì card Hành trình dùng icon và chữ nhỏ hơn
private val COMPACT_COLUMN_WIDTH = 320.dp
