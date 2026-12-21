package com.looker.droidify.compose.settings.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looker.droidify.R
import com.looker.droidify.compose.components.tvFocusScale

// The card keeps the colours of the author's logo, in both themes: it is that logo's frame.
private val Ember = Color(0xFF5A1A05)
private val Coal = Color(0xFF1A0904)
private val Night = Color(0xFF0B0605)
private val Flame = Color(0xFFFF7A00)
private val Gold = Color(0xFFFFC02E)
private val Halo = Color(0x80FF6A00)
private val Ring = Color(0x55FFB02E)
private val Ash = Color(0xFFE9D6C8)

/**
 * The author's card at the head of Settings' Author section: logo, name and a line about them, with
 * their GitHub profile and Omnify's repository as the two ways on.
 */
@Composable
internal fun AuthorCard(
    name: String,
    onGithub: () -> Unit,
    onRepository: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val githubLabel = stringResource(R.string.follow_on_github)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .settingsTarget(githubLabel)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.radialGradient(0f to Ember, 0.55f to Coal, 1f to Night, radius = 900f))
            .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 22.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(150.dp)) {
            Box(
                Modifier
                    .size(150.dp)
                    .background(Brush.radialGradient(listOf(Halo, Color.Transparent))),
            )
            Image(
                painter = painterResource(R.drawable.author_logo),
                contentDescription = null,
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .border(3.dp, Ring, CircleShape),
            )
        }
        Text(
            text = name,
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.3.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            text = stringResource(R.string.author_bio),
            color = Ash,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = spacedBy(16.dp)) {
            Pill(
                label = githubLabel,
                onClick = onGithub,
                fill = Brush.horizontalGradient(listOf(Flame, Gold)),
                textColor = Coal,
            )
            Pill(
                label = stringResource(R.string.author_repo_subtitle),
                onClick = onRepository,
                fill = SolidColor(Color(0x1AFFFFFF)),
                textColor = Color.White,
                border = BorderStroke(1.dp, Color(0x30FFFFFF)),
            )
        }
    }
}

@Composable
private fun Pill(
    label: String,
    onClick: () -> Unit,
    fill: Brush,
    textColor: Color,
    border: BorderStroke? = null,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = textColor,
        border = border,
        modifier = Modifier.tvFocusScale(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .background(fill)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}
