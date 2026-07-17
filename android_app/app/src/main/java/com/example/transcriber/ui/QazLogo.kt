package com.example.transcriber.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.transcriber.R

/** Theme-aware mark recreated from the supplied light and dark SVG logo files. */
@Composable
fun QazLogo(size: Dp = 36.dp, contentDescription: String? = "Qaztribber") {
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f
    Image(
        painter = painterResource(if (isDark) R.drawable.qaztribber_logo_dark else R.drawable.qaztribber_logo_light),
        contentDescription = contentDescription,
        modifier = Modifier.size(size)
    )
}
