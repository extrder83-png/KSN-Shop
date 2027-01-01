package com.example.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CaptionCategory
import com.example.model.CaptionItem
import com.example.model.GradientPresets
import com.example.ui.components.CaptionPictureSurface
import com.example.viewmodel.AdminState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelSheet(
    adminState: AdminState,
    categories: List<CaptionCategory>,
    isUsingDemoData: Boolean,
    onDismiss: () -> Unit,
    onSaveCaption: (CaptionItem?, CaptionCategory, String, String, String) -> Unit,
    onAddCategory: (String, String) -> Unit,
    onDeleteCategory: (CaptionCategory) -> Unit,
    onSeedDefaultData: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }

    val editing = adminState.editingCaption
    var selectedCategory by remember(editing, categories) {
        mutableStateOf(
            categories.firstOrNull { it.id == editing?.categoryId } ?: categories.firstOrNull()
        )
    }
    var captionText by remember(editing) { mutableStateOf(editing?.text.orEmpty()) }
    var selectedGradientId by remember(editing) {
        mutableStateOf(editing?.gradientId ?: GradientPresets.SUNSET_GLOW.id)
    }
    var imageUrl by remember(editing) { mutableStateOf(editing?.imageUrl.orEmpty()) }
    var categoryName by remember { mutableStateOf("") }
    var categoryEmoji by remember { mutableStateOf("✨") }
    var categoryPendingDelete by remember { mutableStateOf<CaptionCategory?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "অ্যাডমিন প্যানেল",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = adminState.email ?: "Firebase Admin",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isUsingDemoData) {
                    OutlinedButton(
                        onClick = onSeedDefaultData,
                        enabled = !adminState.isBusy,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_seed_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "ডিফল্ট ডেটা",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(if (editing != null) "ক্যাপশন এডিট" else "নতুন ক্যাপশন")
                    },
                    modifier = Modifier.testTag("admin_tab_caption"),
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("ক্যাটাগরি") },
                    modifier = Modifier.testTag("admin_tab_category"),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedTab == 0) {
                // Live mini preview
                val previewCategory = selectedCategory ?: categories.firstOrNull()
                if (previewCategory != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CaptionPictureSurface(
                            caption = CaptionItem(
                                id = "preview",
                                categoryId = previewCategory.id,
                                categoryName = previewCategory.name,
                                categoryEmoji = previewCategory.emoji,
                                text = captionText.ifBlank { "এখানে আপনার বাংলা ক্যাপশন দেখা যাবে..." },
                                gradientId = selectedGradientId,
                                imageUrl = imageUrl.trim(),
                            ),
                            isMiniPreview = true,
                            modifier = Modifier.width(176.dp),
                        )
                    }
                }

                Text(
                    text = "ক্যাটাগরি নির্বাচন করুন",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCategory?.id == cat.id,
                            onClick = { selectedCategory = cat },
                            label = { Text("${cat.emoji} ${cat.name}") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = captionText,
                    onValueChange = { if (it.length <= 600) captionText = it },
                    label = { Text("বাংলা ক্যাপশন লিখুন") },
                    placeholder = { Text("মন ছুঁয়ে যাওয়া একটি বাংলা স্ট্যাটাস লিখুন...") },
                    minLines = 3,
                    maxLines = 6,
                    supportingText = { Text("${captionText.length}/600") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_caption_input"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "ব্যাকগ্রাউন্ড গ্রেডিয়েন্ট",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(GradientPresets.all, key = { it.id }) { preset ->
                        val isSelected = selectedGradientId == preset.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(preset.composeColors))
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.White.copy(alpha = 0.4f)
                                        },
                                        shape = CircleShape,
                                    )
                                    .clickable { selectedGradientId = preset.id }
                                    .testTag("gradient_swatch_${preset.id}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = preset.labelBn,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Text(
                                text = preset.labelBn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text("ব্যাকগ্রাউন্ড ছবির লিংক (ঐচ্ছিক HTTPS)") },
                    placeholder = { Text("https://example.com/image.jpg") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_image_url_input"),
                )

                Spacer(modifier = Modifier.height(18.dp))

                val canPublish = selectedCategory != null &&
                    captionText.isNotBlank() &&
                    !adminState.isBusy &&
                    (imageUrl.isBlank() || imageUrl.trim().startsWith("https://"))

                Button(
                    onClick = {
                        selectedCategory?.let { cat ->
                            onSaveCaption(editing, cat, captionText, selectedGradientId, imageUrl)
                        }
                    },
                    enabled = canPublish,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("admin_publish_caption_button"),
                ) {
                    if (adminState.isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = if (editing != null) "ক্যাপশন আপডেট করুন" else "ক্যাপশন প্রকাশ করুন",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else {
                // Tab 2: Add / Delete Category
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    OutlinedTextField(
                        value = categoryEmoji,
                        onValueChange = { if (it.length <= 8) categoryEmoji = it },
                        label = { Text("ইমোজি") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .width(86.dp)
                            .testTag("admin_category_emoji_input"),
                    )
                    OutlinedTextField(
                        value = categoryName,
                        onValueChange = { if (it.length <= 40) categoryName = it },
                        label = { Text("নতুন ক্যাটাগরির নাম") },
                        placeholder = { Text("যেমন: সকালের শুভেচ্ছা") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_category_name_input"),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onAddCategory(categoryName, categoryEmoji)
                        categoryName = ""
                    },
                    enabled = categoryName.isNotBlank() && !adminState.isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_add_category_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = "ক্যাটাগরি যোগ করুন",
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "বিদ্যমান ক্যাটাগরি সমূহ",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(8.dp))

                categories.forEach { cat ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${cat.emoji}  ${cat.name}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            IconButton(
                                onClick = { categoryPendingDelete = cat },
                                modifier = Modifier.testTag("admin_delete_cat_${cat.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "ক্যাটাগরি মুছে ফেলুন",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    categoryPendingDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { categoryPendingDelete = null },
            title = { Text("ক্যাটাগরি মুছে ফেলবেন?") },
            text = { Text("\"${cat.emoji} ${cat.name}\" ক্যাটাগরিটি মুছে ফেলা হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(cat)
                        categoryPendingDelete = null
                    },
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = {
                TextButton(onClick = { categoryPendingDelete = null }) {
                    Text("বাতিল")
                }
            },
        )
    }
}
