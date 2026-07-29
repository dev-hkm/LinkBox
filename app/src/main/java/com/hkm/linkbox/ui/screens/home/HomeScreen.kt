package com.hkm.linkbox.ui.screens.home

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.net.toUri
import com.hkm.linkbox.data.model.FilterOption
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.data.model.SortOption
import com.hkm.linkbox.data.model.ViewMode
import com.hkm.linkbox.ui.MainViewModel
import com.hkm.linkbox.ui.components.EmptyState
import com.hkm.linkbox.ui.components.LinkCard
import com.hkm.linkbox.ui.foundation.LocalLinkBoxMotion
import com.hkm.linkbox.ui.foundation.rememberLinkBoxHaptics
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    favoritesOnly: Boolean,
    onAddLink: () -> Unit,
    onEditLink: (Link) -> Unit,
) {
    val filteredLinks by viewModel.filteredLinks.collectAsStateWithLifecycle()
    val favoriteLinks by viewModel.favoriteLinks.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filter by viewModel.currentFilter.collectAsStateWithLifecycle()
    val sort by viewModel.currentSort.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedTag by viewModel.selectedTag.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val tags by viewModel.allTags.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val searchFocusRequest by viewModel.searchFocusRequest.collectAsStateWithLifecycle()
    val links = if (favoritesOnly) {
        favoriteLinks.filter { link ->
            query.isBlank() || listOf(link.title, link.url, link.description, link.notes)
                .any { it.contains(query, ignoreCase = true) }
        }
    } else {
        filteredLinks
    }

    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptics = rememberLinkBoxHaptics(hapticsEnabled)
    val motion = LocalLinkBoxMotion.current
    var actionLink by remember { mutableStateOf<Link?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }

    LaunchedEffect(favoritesOnly) {
        if (!favoritesOnly && viewModel.currentFilter.value == FilterOption.FAVORITE) {
            viewModel.setFilter(FilterOption.ALL)
        }
    }
    LaunchedEffect(searchFocusRequest) {
        if (searchFocusRequest > 0 && !favoritesOnly) focusRequester.requestFocus()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (favoritesOnly) "Favorites" else "LinkBox",
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = "${links.size} ${if (links.size == 1) "link" else "links"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    if (!favoritesOnly) {
                        Box {
                            IconButton(onClick = {
                                haptics.selection()
                                showSortMenu = true
                            }) {
                                Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Sort links")
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                            ) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.label) },
                                        onClick = {
                                            viewModel.setSort(option)
                                            showSortMenu = false
                                        },
                                        leadingIcon = if (sort == option) {
                                            { Icon(Icons.Filled.PushPin, contentDescription = null) }
                                        } else null,
                                    )
                                }
                            }
                        }
                        IconButton(onClick = {
                            haptics.selection()
                            viewModel.toggleViewMode()
                        }) {
                            Icon(
                                imageVector = if (viewMode == ViewMode.GRID) {
                                    Icons.AutoMirrored.Outlined.ViewList
                                } else {
                                    Icons.Outlined.GridView
                                },
                                contentDescription = if (viewMode == ViewMode.GRID) {
                                    "Use list layout"
                                } else {
                                    "Use grid layout"
                                },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (links.isEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = {
                        haptics.confirmation()
                        onAddLink()
                    },
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text("Save a link") },
                )
            } else {
                FloatingActionButton(onClick = {
                    haptics.confirmation()
                    onAddLink()
                }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Save a new link")
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
        ) {
            TextField(
                value = query,
                onValueChange = viewModel::setSearchQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .focusRequester(focusRequester),
                placeholder = { Text("Search title, URL, notes…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            )

            if (!favoritesOnly) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(FilterOption.entries, key = { it.name }) { option ->
                        FilterChip(
                            selected = filter == option && selectedCategory == null,
                            onClick = {
                                haptics.selection()
                                viewModel.setFilter(option)
                            },
                            label = { Text(option.label) },
                        )
                    }
                    items(categories, key = { "category-$it" }) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                haptics.selection()
                                viewModel.setCategory(
                                    category.takeUnless { selectedCategory == category },
                                )
                            },
                            label = { Text(category) },
                        )
                    }
                    items(tags, key = { "tag-$it" }) { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = {
                                haptics.selection()
                                viewModel.setTag(tag.takeUnless { selectedTag == tag })
                            },
                            label = { Text("#$tag") },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            if (links.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        title = when {
                            favoritesOnly -> "No favorites yet"
                            query.isNotBlank() -> "No matching links"
                            else -> "Your links, ready when you are"
                        },
                        description = when {
                            favoritesOnly -> "Tap the heart on any saved link to keep it here."
                            query.isNotBlank() -> "Try fewer words or clear the active filters."
                            else -> "Save your first link from the button below or Android's Share menu."
                        },
                        icon = if (favoritesOnly) Icons.Outlined.FavoriteBorder else Icons.Outlined.Link,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = if (viewMode == ViewMode.LIST) {
                        GridCells.Fixed(1)
                    } else {
                        GridCells.Adaptive(minSize = 280.dp)
                    },
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(links, key = Link::id) { link ->
                        LinkCard(
                            link = link,
                            viewMode = viewMode,
                            onClick = {
                                haptics.selection()
                                viewModel.openLink(link)
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, link.url.toUri()))
                                } catch (_: ActivityNotFoundException) {
                                    scope.launch { snackbarHostState.showSnackbar("No app can open this address") }
                                }
                            },
                            onLongClick = {
                                haptics.warning()
                                actionLink = link
                            },
                            modifier = Modifier.animateItem(
                                fadeInSpec = null,
                                placementSpec = motion.placementSpec().takeIf {
                                    links.size <= MAX_ANIMATED_LIBRARY_ITEMS &&
                                        query.isBlank() &&
                                        filter == FilterOption.ALL &&
                                        selectedCategory == null &&
                                        selectedTag == null
                                },
                                fadeOutSpec = null,
                            ),
                        )
                    }
                }
            }
        }
    }

    actionLink?.let { link ->
        ModalBottomSheet(onDismissRequest = { actionLink = null }) {
            Text(
                text = link.title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            LinkActionRow(
                icon = Icons.Outlined.Edit,
                title = "Edit",
                description = "Change title, notes, tags, or category",
            ) {
                haptics.selection()
                actionLink = null
                onEditLink(link)
            }
            LinkActionRow(
                icon = if (link.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                title = if (link.isFavorite) "Remove favorite" else "Add to favorites",
                description = "Keep important links within reach",
            ) {
                haptics.selection()
                viewModel.toggleFavorite(link)
                actionLink = null
            }
            LinkActionRow(
                icon = if (link.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                title = if (link.isPinned) "Unpin" else "Pin to top",
                description = "Pinned links stay above the rest",
            ) {
                haptics.selection()
                viewModel.togglePinned(link)
                actionLink = null
            }
            LinkActionRow(
                icon = Icons.Outlined.ContentCopy,
                title = "Copy address",
                description = link.url,
            ) {
                haptics.confirmation()
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("LinkBox URL", link.url))
                viewModel.showMessage("Address copied")
                actionLink = null
            }
            LinkActionRow(
                icon = Icons.Outlined.Share,
                title = "Share",
                description = link.domain,
            ) {
                haptics.selection()
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "${link.title}\n${link.url}")
                }
                context.startActivity(Intent.createChooser(share, "Share link"))
                actionLink = null
            }
            LinkActionRow(
                icon = Icons.Outlined.Archive,
                title = "Archive",
                description = "Hide now; restore later from Settings",
                destructive = true,
            ) {
                haptics.warning()
                viewModel.deleteLink(link)
                actionLink = null
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private const val MAX_ANIMATED_LIBRARY_ITEMS = 16

@Composable
private fun LinkActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
        supportingContent = { Text(description, maxLines = 1) },
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    )
    HorizontalDivider(Modifier.padding(horizontal = 24.dp))
}
