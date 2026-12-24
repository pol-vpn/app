package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.ui.mobile.compose.PolColors
import com.v2ray.ang.ui.mobile.main.MainStatus

/** How the last ping looks to a customer. */
internal enum class PolPingLevel { GOOD, OK, SLOW }

/**
 * The number is the time of a whole request to Google through Pol (a new connection each
 * time), so it is higher than a game's ping. From Iran to the server, under 800 ms is good.
 */
internal fun polPingLevel(millis: Long): PolPingLevel = when {
    millis <= 800 -> PolPingLevel.GOOD
    millis <= 1500 -> PolPingLevel.OK
    else -> PolPingLevel.SLOW
}

private val PingGreen = Color(0xFF34D399)
private val PingRed = Color(0xFFF87171)

/** The small card under "connected": the ping, its colour, and a tap to measure again. */
@Composable
internal fun PolPingChip(status: MainStatus, onTest: () -> Unit) {
    val testing = status is MainStatus.Testing || status is MainStatus.TestProgress
    val result = (status as? MainStatus.ConnectionTest)?.result

    val dot: Color
    val title: String
    val hint: String
    when {
        testing -> {
            dot = Color.White.copy(alpha = 0.4f)
            title = stringResource(R.string.pol_ping_testing)
            hint = ""
        }
        result != null && result.delayMillis >= 0 -> {
            val level = polPingLevel(result.delayMillis)
            dot = when (level) {
                PolPingLevel.GOOD -> PingGreen
                PolPingLevel.OK -> PolColors.Gold
                PolPingLevel.SLOW -> PingRed
            }
            val word = stringResource(
                when (level) {
                    PolPingLevel.GOOD -> R.string.pol_ping_good
                    PolPingLevel.OK -> R.string.pol_ping_ok
                    PolPingLevel.SLOW -> R.string.pol_ping_slow
                }
            )
            title = stringResource(R.string.pol_ping_value, faDigits(result.delayMillis.toString()), word)
            hint = stringResource(R.string.pol_ping_hint)
        }
        result != null -> {
            dot = PingRed
            title = stringResource(R.string.pol_ping_failed)
            hint = stringResource(R.string.pol_ping_retry)
        }
        else -> {
            dot = Color.White.copy(alpha = 0.4f)
            title = stringResource(R.string.pol_ping_measure)
            hint = ""
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
            .clickable(enabled = !testing, onClick = onTest)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dot)
            )
            Box(Modifier.width(8.dp))
            Text(
                text = title,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
        if (hint.isNotEmpty()) {
            Text(
                text = hint,
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
