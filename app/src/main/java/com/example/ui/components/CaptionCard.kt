package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.CaptionItem
import com.example.model.GradientPresets

@Composable
fun CaptionPictureSurface(
    caption: CaptionItem,
    modifier: Modifier = Modifier,
    isMiniPreview: Boolean = false,
) {
    val preset = GradientPresets.byId(caption.gradientId)
    val hasImage = caption.imageUrl.startsWith("https://")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(if (isMiniPreview) 16.dp else 20.dp)),
    ) {
        if (hasImage) {
            AsyncImage(
                model = caption.imageUrl,
                contentDescription = caption.categoryName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x8809090B),
                                Color(0xAA09090B),
                                Color(0xC809090B),
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = preset.composeColors,
                            start = Offset(0f, 0f),
                            end = Offset(900f, 900f),
                        )
                    )
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = preset.composeAccentGlow,
                    radius = size.minDimension * 0.42f,
                    center = Offset(size.width * 0.86f, size.height * 0.16f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.36f,
                    center = Offset(size.width * 0.12f, size.height * 0.88f),
                )
            }
        }

        // Subtle inner editorial hairline border
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isMiniPreview) 8.dp else 12.dp)
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(if (isMiniPreview) 12.dp else 14.dp),
                ),
        )

        // Centered content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isMiniPreview) 16.dp else 28.dp, vertical = if (isMiniPreview) 14.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top category pill
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.20f),
            ) {
                Text(
                    text = "${caption.categoryEmoji}  ${caption.categoryName}",
                    style = if (isMiniPreview) {
                        MaterialTheme.typography.labelSmall
                    } else {
                        MaterialTheme.typography.labelMedium
                    },
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(
                        horizontal = if (isMiniPreview) 8.dp else 12.dp,
                        vertical = if (isMiniPreview) 2.dp else 5.dp,
                    ),
                )
            }

            // Quote mark + centered Bengali caption text
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "“",
                    fontSize = if (isMiniPreview) 26.sp else 48.sp,
                    lineHeight = if (isMiniPreview) 22.sp else 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.42f),
                )
                val fontSize = when {
                    isMiniPreview -> 13.sp
                    caption.text.length <= 60 -> 23.sp
                    caption.text.length <= 120 -> 20.sp
                    caption.text.length <= 200 -> 17.sp
                    else -> 15.sp
                }
                Text(
                    text = caption.text,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.48f,
                    fontWeight = FontWeight.Bold,
                    color = preset.composeTextColor,
                    textAlign = TextAlign.Center,
                    maxLines = if (isMiniPreview) 4 else 10,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Subtle divider + footer text
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isMiniPreview) 3.dp else 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(if (isMiniPreview) 24.dp else 44.dp)
                        .height(if (isMiniPreview) 1.dp else 2.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.45f)),
                )
                Text(
                    text = "বাংলা ক্যাপশন ও স্ট্যাটাস",
                    fontSize = if (isMiniPreview) 9.sp else 11.sp,
                    color = Color.White.copy(alpha = 0.80f),
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.3.sp,
                )
            }
        }
    }
}

@Composable
fun CaptionCard(
    caption: CaptionItem,
    isAdmin: Boolean,
    onDownloadClick: () -> Unit,
    onCopyClick: () -> Unit,
    onShareClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("caption_card_${caption.id}"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                CaptionPictureSurface(caption = caption)

                // Quick Edit & Delete buttons visible ONLY to logged-in Admin
                if (isAdmin) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = onEditClick,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.55f),
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.testTag("admin_edit_${caption.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "ক্যাপশন এডিট করুন",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = onDeleteClick,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = Color(0xCC991B1B),
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.testTag("admin_delete_${caption.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "ক্যাপশন মুছে ফেলুন",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // 3 clean action buttons below the card: ডাউনলোড, কপি, শেয়ার
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, start = 2.dp, end = 2.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onDownloadClick,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 48.dp)
                        .testTag("download_button_${caption.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "ডাউনলোড",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 5.dp),
                    )
                }

                FilledTonalButton(
                    onClick = onCopyClick,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("copy_button_${caption.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = "কপি",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 5.dp),
                    )
                }

                FilledTonalButton(
                    onClick = onShareClick,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("share_button_${caption.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = "শেয়ার",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 5.dp),
                    )
                }
            }
        }
    }
}
