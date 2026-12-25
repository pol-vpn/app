package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import com.v2ray.ang.ui.mobile.main.MainStatus
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.SubscriptionUsageInfo
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import com.v2ray.ang.handler.AngConfigManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.PolApps
import com.v2ray.ang.handler.PolAutoPick
import com.v2ray.ang.handler.PolUpdate
import com.v2ray.ang.util.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import com.v2ray.ang.ui.mobile.compose.PolColors
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.vm.MainViewModel

/**
 * The way of the selected server and whether the customer chose it by hand, or null when the
 * account has only one way (then there is nothing to choose and nothing to show).
 */
private fun polRouteOf(guid: String?): Pair<PolAutoPick.Route, Boolean>? = runCatching {
    if (PolAutoPick.candidates(guid).isEmpty()) return@runCatching null
    val profile = guid?.let { MmkvManager.decodeServerConfig(it) } ?: return@runCatching null
    PolAutoPick.routeOf(profile) to PolAutoPick.isManual(guid)
}.getOrNull()

/** The last announcement this customer closed. */
private const val KEY_ANNOUNCE_CLOSED = "pol_announce_closed"

/**
 * Pol VPN home: one big connect button, the current account, and two ways to add a link.
 * The full v2rayNG screen stays reachable through [onOpenAdvanced] for support cases.
 */
@Composable
fun PolHomeScreen(
    mainViewModel: MainViewModel,
    onAction: (MainAction) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenAdvanced: () -> Unit,
    onOpenApps: () -> Unit,
) = PolRtl {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val isRunning = uiState.isRunning
    val selectedGuid = uiState.selectedGuid
    val profileName = remember(selectedGuid, uiState.groups) {
        selectedGuid?.let { MmkvManager.decodeServerConfig(it)?.remarks }
    }
    val hasProfile = !selectedGuid.isNullOrEmpty()
    var showGuide by rememberSaveable { mutableStateOf(false) }

    // Subscription usage (volume and days left), refreshed whenever the app comes to the front
    // and when the connection changes.
    val subscriptionId = remember(selectedGuid, uiState.groups) {
        selectedGuid?.let { MmkvManager.decodeServerConfig(it)?.subscriptionId }
            ?.takeIf { id -> id.isNotEmpty() && !MmkvManager.decodeSubscription(id)?.url.isNullOrBlank() }
            .orEmpty()
    }
    var usage by remember(subscriptionId) {
        mutableStateOf(
            if (subscriptionId.isEmpty()) null
            else MmkvManager.decodeSubscription(subscriptionId)?.usageInfo
        )
    }
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumeTick++ }
    LaunchedEffect(subscriptionId, isRunning, resumeTick) {
        if (subscriptionId.isNotEmpty()) {
            if (isRunning) delay(2500) // give the tunnel a moment before the request
            usage = withContext(Dispatchers.IO) {
                runCatching { AngConfigManager.refreshUsageInfo(subscriptionId) }.getOrNull()
            } ?: usage
        }
    }

    // Ping: measured by itself a few seconds after connecting and whenever the app comes back
    // to the front, so the customer sees a number without having to find the button.
    val currentStatus by rememberUpdatedState(uiState.status)
    // Also after the app moved the connection to another server by itself.
    LaunchedEffect(isRunning, resumeTick, selectedGuid) {
        if (isRunning) {
            delay(4000)
            if (currentStatus !is MainStatus.Testing && currentStatus !is MainStatus.TestProgress) {
                onAction(MainAction.TestCurrentServer)
            }
        }
    }

    // A newer Pol release, if there is one.
    var newVersion by remember { mutableStateOf(PolUpdate.known()) }
    LaunchedEffect(isRunning, resumeTick) {
        if (isRunning) delay(2500)
        newVersion = withContext(Dispatchers.IO) {
            runCatching { PolUpdate.check(isRunning) }.getOrNull()
        } ?: newVersion
    }

    // Quick access: which apps use Pol, and the two sheets.
    val appsMode = remember(resumeTick) { PolApps.mode() }
    val appsCount = remember(resumeTick) { PolApps.selection(appsMode).size }
    var showUpdate by rememberSaveable { mutableStateOf(false) }
    var showSupport by rememberSaveable { mutableStateOf(false) }
    if (showUpdate) {
        PolUpdateSheet(
            isRunning = isRunning,
            onResult = { newVersion = it },
            onDismiss = { showUpdate = false }
        )
    }
    if (showSupport) {
        val panelUrl = usage?.supportUrl
            ?: MmkvManager.decodeSubscriptions().firstNotNullOfOrNull { it.subscription.usageInfo?.supportUrl }
        PolSupportSheet(
            contacts = polContacts(
                panelUrl,
                stringResource(R.string.pol_support_telegram_url),
                stringResource(R.string.pol_support_imo_number),
                stringResource(R.string.pol_support_email_url)
            ),
            onDismiss = { showSupport = false }
        )
    }

    if (showGuide) {
        AlertDialog(
            onDismissRequest = { showGuide = false },
            containerColor = PolColors.Navy,
            title = {
                Text(stringResource(R.string.pol_guide_title), color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = { PolGuideCard(showTroubleshooting = true, framed = false) },
            confirmButton = {
                TextButton(onClick = { showGuide = false }) {
                    Text(stringResource(R.string.pol_guide_ok), color = PolColors.Turquoise)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PolColors.Navy, PolColors.NavyDeep)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: logo, name, about and advanced
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_pol_bridge),
                    contentDescription = null,
                    modifier = Modifier.size(width = 44.dp, height = 28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.pol_brand),
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "POL VPN",
                        color = PolColors.Turquoise,
                        fontSize = 11.sp,
                        letterSpacing = 3.sp
                    )
                }
                IconButton(onClick = { showGuide = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_pol_help),
                        contentDescription = stringResource(R.string.pol_guide_title),
                        tint = Color.White
                    )
                }
                IconButton(onClick = onOpenAbout) {
                    Icon(
                        painter = painterResource(R.drawable.ic_about_24dp),
                        contentDescription = stringResource(R.string.pol_about_title),
                        tint = Color.White
                    )
                }
                IconButton(onClick = onOpenAdvanced) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings_24dp),
                        contentDescription = stringResource(R.string.pol_advanced),
                        tint = Color.White
                    )
                }
            }

            newVersion?.let { version ->
                val updateContext = LocalContext.current
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PolColors.Gold)
                        .clickable { Utils.openUri(updateContext, PolUpdate.downloadUrl()) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.pol_update_ready, version),
                        color = PolColors.NavyDeep,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.pol_update_download),
                        color = PolColors.NavyDeep,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Message to all customers, until this customer closes it.
            var dismissed by remember { mutableStateOf(MmkvManager.decodeSettingsString(KEY_ANNOUNCE_CLOSED)) }
            usage?.announce?.takeIf { it != dismissed }?.let { message ->
                Spacer(Modifier.height(14.dp))
                PolAnnouncementCard(message) {
                    MmkvManager.encodeSettings(KEY_ANNOUNCE_CLOSED, message)
                    dismissed = message
                }
            }

            Spacer(Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.pol_tagline),
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))

            ConnectButton(
                isRunning = isRunning,
                enabled = hasProfile,
                onClick = { onAction(MainAction.ToggleService) }
            )

            Spacer(Modifier.height(20.dp))
            Text(
                text = when {
                    !hasProfile -> stringResource(R.string.pol_status_no_link)
                    isRunning -> stringResource(R.string.pol_status_connected)
                    uiState.polPicking -> stringResource(R.string.pol_route_finding)
                    else -> stringResource(R.string.pol_status_disconnected)
                },
                color = if (isRunning) PolColors.Turquoise else Color.White,
                fontSize = if (!isRunning && uiState.polPicking) 17.sp else 20.sp,
                fontWeight = FontWeight.Bold
            )
            // Which way the app chose (only for accounts with more than one way).
            val route = remember(selectedGuid, uiState.groups, isRunning, uiState.polPicking) {
                polRouteOf(selectedGuid)
            }
            if (isRunning && route != null) {
                Text(
                    text = if (uiState.polPicking) stringResource(R.string.pol_route_finding)
                    else stringResource(
                        R.string.pol_route_line,
                        stringResource(
                            if (route.first == PolAutoPick.Route.FAST) R.string.pol_route_fast
                            else R.string.pol_route_reliable
                        ),
                        stringResource(if (route.second) R.string.pol_route_manual else R.string.pol_route_auto)
                    ),
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (isRunning) {
                PolPingChip(
                    status = uiState.status,
                    onTest = { onAction(MainAction.TestCurrentServer) }
                )
            }

            Spacer(Modifier.height(28.dp))

            // Current account card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.pol_account_label),
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (hasProfile) PolReferral.displayName(profileName).ifEmpty { "—" }
                    else stringResource(R.string.pol_account_empty),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (hasProfile) {
                    val info = usage
                    if (info != null && (info.total > 0 || info.expire > 0 || info.used > 0)) {
                        Spacer(Modifier.height(14.dp))
                        PolUsageSection(info)
                    } else if (subscriptionId.isEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.pol_usage_need_sub),
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            val quickAccess = @Composable {
                PolQuickAccess(
                    appsMode = appsMode,
                    appsCount = appsCount,
                    updateReady = newVersion != null,
                    onApps = onOpenApps,
                    onUpdate = { showUpdate = true },
                    onSupport = { showSupport = true }
                )
            }
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                PolActionButton(
                    text = stringResource(R.string.pol_add_clipboard),
                    icon = R.drawable.ic_copy,
                    modifier = Modifier.weight(1f),
                    onClick = { onAction(MainAction.ImportClipboard) }
                )
                PolActionButton(
                    text = stringResource(R.string.pol_add_qr),
                    icon = R.drawable.ic_scan_24dp,
                    modifier = Modifier.weight(1f),
                    onClick = { onAction(MainAction.ImportQRcode) }
                )
            }

            // Without an account the guide comes first, so the tiles move below it.
            if (hasProfile) {
                Spacer(Modifier.height(18.dp))
                quickAccess()
            }

            // Referral: the account's own code, ready to send to a friend.
            val referralCode = remember(profileName) { PolReferral.codeFrom(profileName) }
            if (referralCode != null) {
                val shareContext = LocalContext.current
                val shareText = stringResource(R.string.pol_ref_share_text, referralCode)
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .border(1.dp, PolColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pol_ref_title),
                        color = PolColors.Gold,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.pol_ref_body),
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    UsageRow(stringResource(R.string.pol_ref_code), referralCode, PolColors.Turquoise)
                    Spacer(Modifier.height(12.dp))
                    PolActionButton(
                        text = stringResource(R.string.pol_ref_share),
                        icon = R.drawable.ic_share_24dp,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            runCatching {
                                shareContext.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND)
                                            .setType("text/plain")
                                            .putExtra(Intent.EXTRA_TEXT, shareText),
                                        null
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    )
                }
            }

            // First run: show the short guide inline until a link has been added.
            if (!hasProfile) {
                Spacer(Modifier.height(18.dp))
                PolGuideCard(showTroubleshooting = false)
                Spacer(Modifier.height(18.dp))
                quickAccess()
            }

            Spacer(Modifier.weight(1f, fill = true))
            Spacer(Modifier.height(32.dp))
        }
    }
}

/** Remaining volume with a bar, and days left, from the panel's Subscription-Userinfo header. */
@Composable
private fun PolUsageSection(info: SubscriptionUsageInfo) {
    val warn = PolColors.Gold
    // Volume
    val unlimitedText = stringResource(R.string.pol_usage_unlimited)
    val remaining = (info.total - info.used).coerceAtLeast(0)
    val fraction = if (info.total > 0) remaining.toFloat() / info.total else 1f
    val volumeText = if (info.total > 0) {
        stringResource(R.string.pol_usage_of, polSize(remaining), polSize(info.total))
    } else unlimitedText
    val volumeLow = info.total > 0 && fraction < 0.1f

    // Days
    val nowSec = System.currentTimeMillis() / 1000
    val secondsLeft = info.expire - nowSec
    val daysText = when {
        info.expire <= 0 -> unlimitedText
        secondsLeft <= 0 -> stringResource(R.string.pol_usage_expired)
        secondsLeft < 86_400 -> stringResource(R.string.pol_usage_less_than_day)
        else -> stringResource(R.string.pol_usage_days_value, faDigits((secondsLeft / 86_400).toString()))
    }
    val daysLow = info.expire > 0 && secondsLeft < 3 * 86_400

    UsageRow(stringResource(R.string.pol_usage_volume), volumeText, if (volumeLow) warn else PolColors.Turquoise)
    if (info.total > 0) {
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.10f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (volumeLow) warn else PolColors.Turquoise)
            )
        }
    }
    Spacer(Modifier.height(10.dp))
    UsageRow(stringResource(R.string.pol_usage_days), daysText, if (daysLow) warn else PolColors.Turquoise)
}

@Composable
private fun UsageRow(label: String, value: String, valueColor: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun polSize(bytes: Long): String {
    val gb = bytes / 1_073_741_824.0
    return if (gb >= 1) {
        val n = if (gb >= 10) "%.0f".format(Locale.US, gb) else "%.1f".format(Locale.US, gb)
        stringResource(R.string.pol_usage_gb, faDigits(n))
    } else {
        stringResource(R.string.pol_usage_mb, faDigits("%.0f".format(Locale.US, bytes / 1_048_576.0)))
    }
}

internal fun faDigits(s: String): String = buildString {
    for (c in s) append(
        when (c) {
            in '0'..'9' -> '۰' + (c - '0')
            '.' -> '٫'
            else -> c
        }
    )
}

@Composable
private fun ConnectButton(isRunning: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val ring by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "ring"
    )
    val core by animateColorAsState(
        targetValue = if (isRunning) PolColors.Turquoise else PolColors.NavyLight,
        animationSpec = tween(500),
        label = "core"
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(240.dp)) {
        // Soft glow ring, breathing while connected
        Box(
            modifier = Modifier
                .size(210.dp)
                .scale(if (isRunning) ring else 1f)
                .clip(CircleShape)
                .background(
                    if (isRunning) PolColors.Turquoise.copy(alpha = 0.18f)
                    else Color.White.copy(alpha = 0.05f)
                )
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(176.dp)
                .shadow(16.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(core, core.copy(alpha = 0.75f))))
                .border(3.dp, PolColors.Turquoise.copy(alpha = if (isRunning) 1f else 0.5f), CircleShape)
                .clickable(enabled = enabled, onClick = onClick)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(R.drawable.ic_pol_power),
                    contentDescription = null,
                    tint = if (isRunning) PolColors.NavyDeep else Color.White,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(if (isRunning) R.string.pol_disconnect else R.string.pol_connect),
                    color = if (isRunning) PolColors.NavyDeep else Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PolGuideCard(showTroubleshooting: Boolean, framed: Boolean = true) {
    val steps = listOf(
        stringResource(R.string.pol_guide_step1),
        stringResource(R.string.pol_guide_step2),
        stringResource(R.string.pol_guide_step3),
    )
    val base = Modifier.fillMaxWidth()
    Column(
        modifier = if (framed) base
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
            .padding(16.dp)
        else base
    ) {
        if (framed) {
            Text(
                text = stringResource(R.string.pol_guide_title),
                color = PolColors.Turquoise,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
        }
        steps.forEachIndexed { i, step ->
            Row(
                modifier = Modifier.padding(vertical = 5.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(PolColors.Turquoise)
                ) {
                    Text("${'۱' + i}", color = PolColors.NavyDeep, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Text(step, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, lineHeight = 21.sp)
            }
        }
        if (showTroubleshooting) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.pol_guide_trouble_title),
                color = PolColors.Gold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.pol_guide_trouble_body),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                lineHeight = 21.sp
            )
        }
    }
}

@Composable
private fun PolActionButton(text: String, icon: Int, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PolColors.Turquoise.copy(alpha = 0.15f))
            .border(1.dp, PolColors.Turquoise.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = PolColors.Turquoise,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(text = text, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
