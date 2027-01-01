package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AuthHelper
import com.example.model.CaptionItem
import com.example.ui.admin.AdminAuthDialog
import com.example.ui.admin.AdminPanelSheet
import com.example.ui.components.AdBanner
import com.example.ui.components.AdPlacement
import com.example.ui.components.CaptionCard
import com.example.ui.components.DownloadModal
import com.example.ui.theme.AdminEmerald
import com.example.ui.theme.AdminEmeraldBg
import com.example.ui.theme.AdminEmeraldDarkBg
import com.example.util.CaptionImageExporter
import com.example.viewmodel.CaptionViewModel

@Composable
fun HomeScreen(viewModel: CaptionViewModel) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val captions by viewModel.filteredCaptions.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isSearchVisible by viewModel.isSearchVisible.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val adminState by viewModel.adminState.collectAsStateWithLifecycle()
    val isUsingDemoData by viewModel.isUsingDemoData.collectAsStateWithLifecycle()
    val isFirestoreConnected by viewModel.isFirestoreConnected.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var captionPendingDelete by remember { mutableStateOf<CaptionItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 64.dp),
            )
        },
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding(),
                ) {
                    // Main sticky header (5-tap secret trigger on title — zero visible admin hints)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    if (viewModel.onHeaderTitleTapped()) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                                .testTag("app_header_title"),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = "বাংলা ক্যাপশন ও স্ট্যাটাস",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        IconButton(
                            onClick = viewModel::toggleSearch,
                            modifier = Modifier.testTag("search_toggle_button"),
                        ) {
                            Icon(
                                imageVector = if (isSearchVisible) Icons.Outlined.Close else Icons.Outlined.Search,
                                contentDescription = if (isSearchVisible) "সার্চ বন্ধ করুন" else "ক্যাপশন খুঁজুন",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    // Expandable Search Bar
                    AnimatedVisibility(
                        visible = isSearchVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            placeholder = { Text("ক্যাপশন বা ক্যাটাগরি খুঁজুন...") },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Outlined.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "মুছুন")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .testTag("search_input"),
                        )
                    }

                    // Admin Mode Status Banner (visible ONLY when logged in as Admin)
                    AnimatedVisibility(visible = adminState.isAdmin) {
                        val bannerBg = if (isSystemInDarkTheme()) AdminEmeraldDarkBg else AdminEmeraldBg
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bannerBg)
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                                .testTag("admin_status_banner"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = AdminEmerald,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "অ্যাডমিন মোড চালু",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminEmerald,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { viewModel.openAdminPanel(null) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("open_admin_panel_button"),
                                ) {
                                    Text(
                                        text = "অ্যাডমিন প্যানেল",
                                        fontWeight = FontWeight.Bold,
                                        color = AdminEmerald,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        AuthHelper.signOut(credentialManager, scope) {
                                            viewModel.notifyMessage("অ্যাডমিন লগআউট সম্পন্ন হয়েছে।")
                                        }
                                    },
                                    modifier = Modifier.testTag("admin_logout_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Logout,
                                        contentDescription = "লগআউট",
                                        tint = AdminEmerald,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Horizontal Scrollable Category Tabs
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("category_tabs"),
                    ) {
                        item(key = CaptionViewModel.ALL_CATEGORY_ID) {
                            val selected = selectedCategoryId == CaptionViewModel.ALL_CATEGORY_ID
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectCategory(CaptionViewModel.ALL_CATEGORY_ID) },
                                label = {
                                    Text(
                                        text = "✨ সব",
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("category_chip_all"),
                            )
                        }
                        items(categories, key = { it.id }) { cat ->
                            val selected = selectedCategoryId == cat.id
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectCategory(cat.id) },
                                label = {
                                    Text(
                                        text = "${cat.emoji} ${cat.name}",
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("category_chip_${cat.id}"),
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                }
            }
        },
        bottomBar = {
            // Fixed sticky bottom Adsterra-ready banner bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    AdBanner(placement = AdPlacement.BOTTOM_BANNER)
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .testTag("caption_feed"),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 12.dp,
                    bottom = 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Top Ad Banner right below category tabs
                item(key = "ad_top_banner_item") {
                    AdBanner(placement = AdPlacement.TOP_BANNER)
                }

                if (captions.isEmpty()) {
                    item(key = "empty_state") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "কোনো ক্যাপশন পাওয়া যায়নি",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "অন্য কোনো ক্যাটাগরি নির্বাচন করুন বা নতুন শব্দ দিয়ে খুঁজুন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    items(captions, key = { it.id }) { caption ->
                        CaptionCard(
                            caption = caption,
                            isAdmin = adminState.isAdmin,
                            onDownloadClick = { viewModel.startDownloadFlow(context, caption) },
                            onCopyClick = {
                                clipboard.setText(AnnotatedString(caption.text))
                                viewModel.notifyMessage("ক্যাপশন কপি করা হয়েছে!")
                            },
                            onShareClick = {
                                CaptionImageExporter.shareText(context, caption.text)
                            },
                            onEditClick = { viewModel.openAdminPanel(caption) },
                            onDeleteClick = { captionPendingDelete = caption },
                        )
                    }
                }
            }
        }
    }

    // 3-Second Download Countdown Modal
    DownloadModal(
        state = downloadState,
        onDismiss = viewModel::dismissDownloadModal,
        onRetry = { caption -> viewModel.startDownloadFlow(context, caption) },
    )

    // Secret Admin Login Modal (triggered by 5 taps on header title within 3s)
    if (adminState.showAuthDialog) {
        AdminAuthDialog(
            adminState = adminState,
            isFirestoreConnected = isFirestoreConnected,
            isUsingDemoData = isUsingDemoData,
            onDismiss = viewModel::dismissAuthDialog,
            onOpenPanel = { viewModel.openAdminPanel(null) },
        )
    }

    // Secret Admin Dashboard Modal
    if (adminState.showPanelSheet && adminState.isAdmin) {
        AdminPanelSheet(
            adminState = adminState,
            categories = categories,
            isUsingDemoData = isUsingDemoData,
            onDismiss = viewModel::closeAdminPanel,
            onSaveCaption = viewModel::saveCaption,
            onAddCategory = viewModel::addCategory,
            onDeleteCategory = viewModel::deleteCategory,
            onSeedDefaultData = viewModel::seedDefaultDataToFirestore,
        )
    }

    // Confirm Caption Delete Dialog (Admin only)
    captionPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { captionPendingDelete = null },
            title = { Text("ক্যাপশন মুছে ফেলবেন?") },
            text = { Text("এই ক্যাপশনটি স্থায়ীভাবে মুছে ফেলা হবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteCaption(target)
                        captionPendingDelete = null
                    },
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = {
                TextButton(onClick = { captionPendingDelete = null }) {
                    Text("বাতিল")
                }
            },
        )
    }
}
