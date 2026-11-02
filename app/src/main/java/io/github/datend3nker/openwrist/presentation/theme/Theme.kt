package io.github.datend3nker.openwrist.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.colorResource
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import io.github.datend3nker.openwrist.R

/**
 * OpenWrist's theme: the Wear Material 3 defaults with the colors of the icon.
 * The colors are resources, so release builds are blue and debug builds orange.
 */
@Composable
fun OpenWristTheme(content: @Composable () -> Unit) {
    val colorScheme =
        ColorScheme(
            primary = colorResource(R.color.theme_primary),
            onPrimary = colorResource(R.color.theme_on_primary),
            primaryContainer = colorResource(R.color.theme_primary_container),
            onPrimaryContainer = colorResource(R.color.theme_on_primary_container),
            secondaryContainer = colorResource(R.color.theme_secondary_container),
            onSecondaryContainer = colorResource(R.color.theme_on_secondary_container),
        )
    MaterialTheme(colorScheme = colorScheme, content = content)
}
