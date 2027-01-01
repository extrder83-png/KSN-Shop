package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Adsterra-ready ad banner container supporting 3 placements:
 * 1. [AdPlacement.TOP_BANNER]    -> "ad-top-banner"    (below category tabs)
 * 2. [AdPlacement.BOTTOM_BANNER] -> "ad-bottom-banner" (sticky bottom bar, 56.dp)
 * 3. [AdPlacement.MODAL_BANNER]  -> "ad-modal-banner"  (inside 3-second download modal)
 *
 * TODO: When live Adsterra ad codes / links are provided, replace the placeholder
 *       content inside the matching placement branch with an AndroidView WebView
 *       loading your Adsterra banner/script snippet (or direct ad link).
 */
enum class AdPlacement(
    val slotId: String,
    val heightDp: Int,
) {
    TOP_BANNER(slotId = "ad-top-banner", heightDp = 56),
    BOTTOM_BANNER(slotId = "ad-bottom-banner", heightDp = 56),
    MODAL_BANNER(slotId = "ad-modal-banner", heightDp = 96),
}

@Composable
fun AdBanner(
    placement: AdPlacement,
    modifier: Modifier = Modifier,
) {
    // Replace this placeholder Box with a WebView / Adsterra script once ad links are configured.
    val shape = when (placement) {
        AdPlacement.BOTTOM_BANNER -> RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
        else -> RoundedCornerShape(14.dp)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(placement.heightDp.dp)
            .testTag(placement.slotId.replace('-', '_')),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Campaign,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.height(18.dp),
                )
                Text(
                    text = "বিজ্ঞাপন স্থান",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.3.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                )
            }
        }
    }
}
