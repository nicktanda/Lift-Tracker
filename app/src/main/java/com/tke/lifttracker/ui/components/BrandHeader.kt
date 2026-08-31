package com.tke.lifttracker.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.tke.lifttracker.R
import com.tke.lifttracker.ui.theme.Palette

/**
 * Branded app bar — dark steel background with the TKE logo flush-left. Never
 * recolor or stretch the logo; the drawable itself carries the gradient.
 */
@Composable
fun BrandHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Palette.Steel900)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(id = android.R.drawable.ic_menu_revert),
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
        }
        Image(
            painter = painterResource(id = R.drawable.ic_tke_logo),
            contentDescription = "TKE",
            modifier = Modifier.size(width = 96.dp, height = 28.dp)
        )
        Text(
            text = title,
            color = Color.White,
            style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f)
        )
        androidx.compose.runtime.CompositionLocalProvider(LocalContentColor provides Color.White) {
            trailing?.invoke()
        }
    }
}
