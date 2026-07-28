package com.hkm.linkbox.ui.screens.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hkm.linkbox.data.model.*
import com.hkm.linkbox.ui.MainViewModel
import com.hkm.linkbox.ui.components.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onAddLink: () -> Unit,
    onEditLink: (Link) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val filteredLinks by viewModel.filteredLinks.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val currentSort by viewModel.currentSort.collectAsState()
    val currentFilter by viewModel.currentFilter.collectAsState()
    val viewMode by viewModel.viewMode.collectAsState()
    val totalLinks by viewModel.totalLinks.collectAsState()

    var selectedLink by remember { mutableStateOf<Link?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showQuickActions by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddLink,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add Link") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Top App Bar
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "LinkBox",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "$totalLinks links saved",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showQuickActions = true }) {
                        Icon(Icons.Outlined.Bolt, contentDescription = "Quick Actions")
                    }
                    IconButton(onClick = { viewModel.toggleViewMode() }) {
                        Icon(
                            if (viewMode == ViewMode.GRID) Icons.Outlined.ViewList else Icons.Outlined.GridView,
                            contentDescription = "Toggle View"
                        )
                    }
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.Outlined.Sort, contentDescription = "Sort")
                    }
                    IconButton(onClick = { showFilterMenu = true }) {
                        Icon(Icons.Outlined.FilterList, contentDescription = "Filter")
                    }
                }
            )

            // Search Bar
            SearchBar(
                query = searchQuery,
                onQueryChange = { viewModel.setSearchQuery(it) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Filter Chips - horizontally scrollable
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(FilterOption.entries) { filter ->
                    FilterChip(
                        selected = currentFilter == filter,
                        onClick = { viewModel.setFilter(filter) },
                        label = { Text(filter.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Sort indicator + count
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sorted by: ${currentSort.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${filteredLinks.size} links",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Links List/Grid with AnimatedContent
            AnimatedContent(
                targetState = filteredLinks.isEmpty(),
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                },
                label = "links_content"
            ) { isEmpty ->
                if (isEmpty) {
                    EmptyState(
                        title = "No links yet",
                        description = "Start by adding your first link.\nSave once. Open instantly.",
                        actionLabel = "Add First Link",
                        onAction = onAddLink
                    )
                } else {
                    if (viewMode == ViewMode.GRID) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 170.dp),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = filteredLinks,
                                key = { it.id }
                            ) { link ->
                                LinkCard(
                                    link = link,
                                    viewMode = viewMode,
                                    onClick = {
                                        viewModel.openLink(link)
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link.url))
                                        context.startActivity(intent)
                                    },
                                    onLongClick = { selectedLink = link }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(
                                items = filteredLinks,
                                key = { it.id }
                            ) { link ->
                                LinkCard(
                                    link = link,
                                    viewMode = viewMode,
                                    onClick = {
                                        viewModel.openLink(link)
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link.url))
                                        context.startActivity(intent)
                                    },
                                    onLongClick = { selectedLink = link }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Sort Menu
    DropdownMenu(
        expanded = showSortMenu,
        onDismissRequest = { showSortMenu = false }
    ) {
        SortOption.entries.forEach { sort ->
            DropdownMenuItem(
                text = { Text(sort.label) },
                onClick = {
                    viewModel.setSort(sort)
                    showSortMenu = false
                },
                leadingIcon = {
                    if (currentSort == sort) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                    }
                }
            )
        }
    }

    // Filter Menu (Category + Tag)
    DropdownMenu(
        expanded = showFilterMenu,
        onDismissRequest = { showFilterMenu = false }
    ) {
        val categories = viewModel.categories.value
        val tags = viewModel.allTags.value

        Text(
            "Category",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        if (categories.isNotEmpty()) {
            categories.forEach { cat ->
                DropdownMenuItem(
                    text = { Text(cat) },
                    onClick = {
                        viewModel.setCategory(cat)
                        showFilterMenu = false
                    },
                    leadingIcon = {
                        Icon(Icons.Outlined.Category, contentDescription = null)
                    }
                )
            }
        }

        if (tags.isNotEmpty()) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
                "Tags",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            tags.take(10).forEach { tag ->
                DropdownMenuItem(
                    text = { Text(tag) },
                    onClick = {
                        viewModel.setTag(tag)
                        showFilterMenu = false
                    },
                    leadingIcon = {
                        Icon(Icons.Outlined.Tag, contentDescription = null)
                    }
                )
            }
        }
    }

    // Quick Actions Sheet
    if (showQuickActions) {
        ModalBottomSheet(
            onDismissRequest = { showQuickActions = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text(
                    "Quick Actions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                QuickActionItem(
                    icon = Icons.Outlined.Add,
                    title = "Add Link",
                    subtitle = "Save a new URL",
                    onClick = {
                        showQuickActions = false
                        onAddLink()
                    }
                )

                QuickActionItem(
                    icon = Icons.Outlined.Search,
                    title = "Search",
                    subtitle = "Find a saved link",
                    onClick = {
                        showQuickActions = false
                    }
                )

                QuickActionItem(
                    icon = Icons.Outlined.Casino,
                    title = "Random Link",
                    subtitle = "Open a surprise link",
                    onClick = {
                        showQuickActions = false
                        scope.launch {
                            val random = viewModel.getRandomLink()
                            if (random != null) {
                                viewModel.openLink(random)
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(random.url))
                                context.startActivity(intent)
                            } else {
                                snackbarHostState.showSnackbar("No links available")
                            }
                        }
                    }
                )

                QuickActionItem(
                    icon = Icons.Outlined.History,
                    title = "Open Last Link",
                    subtitle = "Reopen your most recent link",
                    onClick = {
                        showQuickActions = false
                        scope.launch {
                            val last = viewModel.getLastOpenedLink()
                            if (last != null) {
                                viewModel.openLink(last)
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(last.url))
                                context.startActivity(intent)
                            } else {
                                snackbarHostState.showSnackbar("No recently opened links")
                            }
                        }
                    }
                )
            }
        }
    }

    // Link Action Sheet
    selectedLink?.let { link ->
        LinkActionBottomSheet(
            link = link,
            onDismiss = { selectedLink = null },
            onCopyUrl = {
                val clipboard = context.getSystemService("clipboard") as ClipboardManager
                val clip = ClipData.newPlainText("URL", link.url)
                clipboard.setPrimaryClip(clip)
                scope.launch { snackbarHostState.showSnackbar("URL copied") }
            },
            onShare = {
                val shareIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_TEXT, link.url)
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Link"))
            },
            onEdit = { onEditLink(link) },
            onDelete = {
                viewModel.deleteLink(link)
                scope.launch { snackbarHostState.showSnackbar("Link deleted") }
            },
            onDuplicate = {
                viewModel.duplicateLink(link)
                scope.launch { snackbarHostState.showSnackbar("Link duplicated") }
            },
            onTogglePin = { viewModel.togglePinned(link) },
            onToggleFavorite = { viewModel.toggleFavorite(link) }
        )
    }
}

@Composable
private fun QuickActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
