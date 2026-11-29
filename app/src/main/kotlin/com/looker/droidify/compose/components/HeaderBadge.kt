package com.looker.droidify.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp
import com.looker.droidify.R
import com.looker.droidify.compose.theme.LocalOnAccentBarColor

/**
 * The rounded square beside a header's title, ringed in the header's contrasting colour, [content] on the
 * dark ground of Omnify's launcher icon so it reads the same on any accent: Omnify's logo on the home, a
 * reminder of it on the pages that take after the home.
 */
@Composable
fun HeaderBadge(content: @Composable BoxScope.() -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(42.dp)
            .background(LocalOnAccentBarColor.current.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
            .padding(2.dp)
            .background(colorResource(R.color.ic_launcher_background), RoundedCornerShape(12.dp)),
        content = content,
    )
}
