package com.ventario.lir.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ventario.lir.R
import com.ventario.lir.domain.Airline
import com.ventario.lir.ui.theme.VentarioColors

/**
 * Official carrier marks bundled offline for Delta, KLM, Air France and Air Canada.
 * Wordmarks are used where the full brand fits; marks are used inside compact avatars.
 */
@DrawableRes
fun Airline.markRes(): Int? = when (this) {
    Airline.DELTA -> R.drawable.airline_delta_mark
    Airline.KLM -> R.drawable.airline_klm_mark
    Airline.AIR_FRANCE -> R.drawable.airline_airfrance_mark
    Airline.AIR_CANADA -> R.drawable.airline_aircanada_mark
    Airline.UNKNOWN -> null
}

@DrawableRes
fun Airline.wordmarkRes(): Int? = when (this) {
    Airline.DELTA -> R.drawable.airline_delta_wordmark
    Airline.KLM -> R.drawable.airline_klm_wordmark
    Airline.AIR_FRANCE -> R.drawable.airline_airfrance_wordmark
    Airline.AIR_CANADA -> R.drawable.airline_aircanada_wordmark
    Airline.UNKNOWN -> null
}

/**
 * White circular carrier badge. White keeps every official mark legible on the OLED shell.
 */
@Composable
fun AirlineLogoBadge(
    airline: Airline,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
) {
    val mark = airline.markRes()
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (mark != null) {
                Image(
                    painter = painterResource(mark),
                    contentDescription = airline.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(size * 0.16f),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = airline.displayName,
                    tint = VentarioColors.TextMuted,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(size * 0.24f),
                )
            }
        }
    }
}

/**
 * Official wordmark on a white chip, used by the airline information cards.
 */
@Composable
fun AirlineWordmark(
    airline: Airline,
    modifier: Modifier = Modifier,
    height: Dp = 15.dp,
) {
    val wordmark = airline.wordmarkRes()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.White)
            .padding(horizontal = 5.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (wordmark != null) {
            Image(
                painter = painterResource(wordmark),
                contentDescription = airline.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(height)
                    .widthIn(max = 86.dp),
            )
        }
    }
}
