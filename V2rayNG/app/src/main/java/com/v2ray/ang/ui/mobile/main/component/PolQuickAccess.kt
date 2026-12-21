package com.v2ray.ang.ui.mobile.main.component

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.R
import com.v2ray.ang.handler.PolAppsMode
import com.v2ray.ang.handler.PolUpdate
import com.v2ray.ang.handler.SubscriptionInfoParser
import com.v2ray.ang.ui.mobile.compose.PolColors
import com.v2ray.ang.util.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pol's texts are Persian only, so its screens read right to left on every phone language. */
@Composable
fun PolRtl(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, content = content)

/** The everyday tasks, one tap away: choose apps, check for an update, get help, and the Telegram bot. */
@Composable
fun PolQuickAccess(
    appsMode: PolAppsMode,
    appsCount: Int,
    updateReady: Boolean,
    onApps: () -> Unit,
    onUpdate: () -> Unit,
    onSupport: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.pol_quick_title),
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val count = faDigits(appsCount.toString())
            QuickTile(
                icon = R.drawable.ic_pol_apps,
                title = stringResource(R.string.pol_quick_apps),
                status = when {
                    appsMode == PolAppsMode.ALL || appsCount == 0 -> stringResource(R.string.pol_quick_apps_all)
                    appsMode == PolAppsMode.ONLY -> stringResource(R.string.pol_quick_apps_only, count)
                    else -> stringResource(R.string.pol_quick_apps_except, count)
                },
                modifier = Modifier.weight(1f),
                onClick = onApps
            )
            QuickTile(
                icon = R.drawable.ic_pol_update,
                title = stringResource(R.string.pol_quick_update),
                status = if (updateReady) stringResource(R.string.pol_quick_update_ready)
                else stringResource(R.string.pol_quick_version, BuildConfig.VERSION_NAME),
                highlight = updateReady,
                modifier = Modifier.weight(1f),
                onClick = onUpdate
            )
            QuickTile(
                icon = R.drawable.ic_pol_support,
                title = stringResource(R.string.pol_quick_support),
                status = stringResource(R.string.pol_quick_support_body),
                modifier = Modifier.weight(1f),
                onClick = onSupport
            )
        }
        Spacer(Modifier.height(10.dp))
        BotRow()
    }
}

/** Opens Pol's Telegram bot, where customers buy, renew and see their account. */
@Composable
private fun BotRow() {
    val context = LocalContext.current
    val url = stringResource(R.string.pol_bot_url)
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
            .clickable(role = Role.Button) { openLink(context, url) }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoundIcon(R.drawable.ic_telegram_24dp, PolColors.Turquoise, 44)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.pol_quick_bot),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                stringResource(R.string.pol_quick_bot_body),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun QuickTile(
    icon: Int,
    title: String,
    status: String,
    modifier: Modifier,
    highlight: Boolean = false,
    onClick: () -> Unit,
) {
    val accent = if (highlight) PolColors.Gold else PolColors.Turquoise
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, if (highlight) accent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.12f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RoundIcon(icon, accent, 44)
        Spacer(Modifier.height(8.dp))
        Text(
            title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        Spacer(Modifier.height(2.dp))
        Text(
            status,
            color = if (highlight) accent else Color.White.copy(alpha = 0.55f),
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** An icon centred in a soft circle of its own colour. */
@Composable
private fun RoundIcon(icon: Int, color: Color, size: Int) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.15f))
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size((size / 2).dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PolSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = PolColors.Navy,
        contentColor = Color.White,
    ) {
        PolRtl { content() }
    }
}

/** Checks for a newer release as soon as it opens; [onResult] keeps the home screen in step. */
@Composable
fun PolUpdateSheet(isRunning: Boolean, onResult: (String?) -> Unit, onDismiss: () -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<PolUpdate.Result?>(null) }
    LaunchedEffect(attempt) {
        result = null
        val fresh = withContext(Dispatchers.IO) { PolUpdate.checkNow(isRunning) }
        result = fresh
        when (fresh) {
            is PolUpdate.Result.Available -> onResult(fresh.version)
            PolUpdate.Result.UpToDate -> onResult(null)
            PolUpdate.Result.Failed -> Unit
        }
    }
    PolSheet(onDismiss) {
        PolUpdateContent(result, onRetry = { attempt++ }, onDismiss = onDismiss)
    }
}

@Composable
fun PolUpdateContent(result: PolUpdate.Result?, onRetry: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    SheetColumn {
        when (result) {
            null -> {
                CircularProgressIndicator(color = PolColors.Turquoise, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(16.dp))
                SheetText(stringResource(R.string.pol_update_checking), null)
            }

            is PolUpdate.Result.Available -> {
                RoundIcon(R.drawable.ic_pol_update, PolColors.Gold, 64)
                Spacer(Modifier.height(16.dp))
                SheetText(
                    stringResource(R.string.pol_update_available, result.version),
                    stringResource(R.string.pol_update_available_body)
                )
                SheetButton(stringResource(R.string.pol_update_download_new)) {
                    Utils.openUri(context, PolUpdate.downloadUrl())
                    onDismiss()
                }
            }

            PolUpdate.Result.UpToDate -> {
                RoundIcon(R.drawable.ic_action_done, PolColors.Turquoise, 64)
                Spacer(Modifier.height(16.dp))
                SheetText(
                    stringResource(R.string.pol_update_latest),
                    stringResource(R.string.pol_quick_version, BuildConfig.VERSION_NAME)
                )
                SheetButton(stringResource(R.string.pol_guide_ok), onDismiss)
            }

            PolUpdate.Result.Failed -> {
                RoundIcon(R.drawable.ic_pol_update, PolColors.Gold, 64)
                Spacer(Modifier.height(16.dp))
                SheetText(
                    stringResource(R.string.pol_update_failed),
                    stringResource(R.string.pol_update_failed_body)
                )
                SheetButton(stringResource(R.string.pol_update_retry), onRetry)
            }
        }
    }
}

private const val IMO_SCHEME = "imo:"
private val imoPackages = listOf("com.imo.android.imoim", "com.imo.android.imoimhd", "com.imo.android.imoimbeta")

/** One way to reach support. */
data class PolContact(val icon: Int, val title: Int, val detail: String, val url: String)

/** Telegram, imo, email. A link set in the panel (Support URL) replaces the one of its kind. */
fun polContacts(panelUrl: String?, telegram: String, imo: String, email: String): List<PolContact> {
    val panelIsMail = panelUrl?.startsWith("mailto:", ignoreCase = true) == true
    val panelIsTelegram = SubscriptionInfoParser.isTelegramLink(panelUrl)
    val telegramUrl = panelUrl?.takeIf { panelIsTelegram } ?: telegram
    val mailUrl = panelUrl?.takeIf { panelIsMail } ?: email
    return buildList {
        val name = telegramUrl.trimEnd('/').substringAfterLast('/').substringAfterLast('=')
        add(PolContact(R.drawable.ic_telegram_24dp, R.string.pol_support_telegram, "@$name", telegramUrl))
        add(PolContact(R.drawable.ic_pol_imo, R.string.pol_support_imo, imo, IMO_SCHEME + imo))
        add(PolContact(R.drawable.ic_pol_mail, R.string.pol_support_email, mailUrl.substringAfter(':'), mailUrl))
        if (panelUrl != null && !panelIsMail && !panelIsTelegram) {
            val host = panelUrl.substringAfter("://").substringBefore('/')
            add(PolContact(R.drawable.ic_pol_support, R.string.pol_support_other, host, panelUrl))
        }
    }
}

@Composable
fun PolSupportSheet(contacts: List<PolContact>, onDismiss: () -> Unit) {
    PolSheet(onDismiss) { PolSupportContent(contacts, onDismiss) }
}

@Composable
fun PolSupportContent(contacts: List<PolContact>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    SheetColumn {
        SheetText(stringResource(R.string.pol_support), stringResource(R.string.pol_support_body))
        contacts.forEachIndexed { i, contact ->
            if (i > 0) Spacer(Modifier.height(10.dp))
            ContactRow(contact) {
                openLink(context, contact.url)
                onDismiss()
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.pol_support_note),
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 12.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center
        )
    }
}

private fun openLink(context: Context, url: String) {
    if (url.startsWith(IMO_SCHEME)) return openImo(context, url.removePrefix(IMO_SCHEME))
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        // No app for this link: put the address on the clipboard instead of doing nothing.
        Utils.setClipboard(context, url.removePrefix("mailto:"))
        Toast.makeText(context, R.string.pol_support_copied, Toast.LENGTH_LONG).show()
    }
}

/** imo has no documented link to a chat, so copy the number and open the app to search for it. */
private fun openImo(context: Context, number: String) {
    Utils.setClipboard(context, number)
    val opened = imoPackages.any { name ->
        runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(name) ?: return@runCatching false
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }
    val message = if (opened) R.string.pol_support_imo_opened else R.string.pol_support_imo_missing
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
}

@Composable
private fun ContactRow(contact: PolContact, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoundIcon(contact.icon, PolColors.Turquoise, 40)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(contact.title), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            // The left-to-right mark keeps the leading @ in its place inside right-to-left text.
            Text("‎" + contact.detail, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
    }
}

/** A message from Pol to all customers, set in the panel (Subscription, Announce). */
@Composable
fun PolAnnouncementCard(text: String, onDismiss: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PolColors.Turquoise.copy(alpha = 0.12f))
            .border(1.dp, PolColors.Turquoise.copy(alpha = 0.45f), shape)
            .padding(start = 16.dp, top = 6.dp, end = 6.dp, bottom = 14.dp)
    ) {
        Column(
            Modifier
                .weight(1f)
                .padding(top = 8.dp)
        ) {
            Text(
                stringResource(R.string.pol_announce_title),
                color = PolColors.Turquoise,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(text, color = Color.White, fontSize = 14.sp, lineHeight = 22.sp)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onDismiss)
        ) {
            Icon(
                painterResource(R.drawable.ic_pol_close),
                contentDescription = stringResource(R.string.pol_announce_close),
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SheetColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) { content() }
}

@Composable
private fun SheetText(title: String, body: String?) {
    Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    if (body != null) {
        Spacer(Modifier.height(6.dp))
        Text(
            body,
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 14.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center
        )
    }
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun SheetButton(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = PolColors.NavyDeep,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PolColors.Turquoise)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp)
    )
}
