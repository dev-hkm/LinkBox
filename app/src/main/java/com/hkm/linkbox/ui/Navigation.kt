package com.hkm.linkbox.ui

import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hkm.linkbox.EntryEnvelope
import com.hkm.linkbox.data.model.FilterOption
import com.hkm.linkbox.data.repository.SaveLinkResult
import com.hkm.linkbox.ui.foundation.LinkBoxWidthClass
import com.hkm.linkbox.ui.foundation.LocalLinkBoxMotion
import com.hkm.linkbox.ui.foundation.rememberLinkBoxHaptics
import com.hkm.linkbox.ui.foundation.widthClass
import com.hkm.linkbox.ui.navigation.AppEntryAction
import com.hkm.linkbox.ui.screens.addlink.AddLinkScreen
import com.hkm.linkbox.ui.screens.editlink.EditLinkScreen
import com.hkm.linkbox.ui.screens.home.HomeScreen
import com.hkm.linkbox.ui.screens.settings.SettingsScreen
import com.hkm.linkbox.ui.screens.statistics.StatisticsScreen
import kotlinx.serialization.Serializable

@Serializable
data object LibraryRoute

@Serializable
data object FavoritesRoute

@Serializable
data object StatisticsRoute

@Serializable
data object SettingsRoute

@Serializable
data class AddLinkRoute(val url: String? = null)

@Serializable
data class EditLinkRoute(val linkId: Long)

private data class TopLevelDestination(
    val label: String,
    val icon: ImageVector,
    val route: Any,
)

private val topLevelDestinations = listOf(
    TopLevelDestination("Library", Icons.Outlined.FolderOpen, LibraryRoute),
    TopLevelDestination("Favorites", Icons.Outlined.FavoriteBorder, FavoritesRoute),
    TopLevelDestination("Statistics", Icons.Outlined.BarChart, StatisticsRoute),
    TopLevelDestination("Settings", Icons.Outlined.Settings, SettingsRoute),
)

@Composable
fun LinkBoxApp(
    viewModel: MainViewModel,
    entryEnvelope: EntryEnvelope?,
    hapticsEnabled: Boolean,
    onEntryConsumed: (Long) -> Unit,
) {
    val navController = rememberNavController()
    val haptics = rememberLinkBoxHaptics(hapticsEnabled)
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showNavigation = destination.isTopLevel()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.LinkArchived -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Archived ${event.link.title}",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreArchivedLink(event.link)
                    }
                }
                is UiEvent.Message -> snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    LaunchedEffect(entryEnvelope?.id) {
        val envelope = entryEnvelope ?: return@LaunchedEffect
        when (val action = envelope.action) {
            is AppEntryAction.AddUrl -> navController.navigate(AddLinkRoute(action.url))
            AppEntryAction.AddBlank -> navController.navigate(AddLinkRoute())
            AppEntryAction.OpenFavorites -> navigateTopLevel(navController, FavoritesRoute)
            AppEntryAction.OpenRecent -> {
                viewModel.setFilter(FilterOption.RECENTLY_OPENED)
                navigateTopLevel(navController, LibraryRoute)
            }
            AppEntryAction.OpenSearch -> {
                navigateTopLevel(navController, LibraryRoute)
                viewModel.requestSearchFocus()
            }
        }
        onEntryConsumed(envelope.id)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val expanded = widthClass(maxWidth) == LinkBoxWidthClass.Expanded
        Row(Modifier.fillMaxSize()) {
            if (expanded && showNavigation) {
                NavigationRail {
                    topLevelDestinations.forEach { item ->
                        NavigationRailItem(
                            selected = destination.matches(item.route),
                            onClick = {
                                haptics.selection()
                                navigateTopLevel(navController, item.route)
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets(0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!expanded && showNavigation) {
                        NavigationBar {
                            topLevelDestinations.forEach { item ->
                                NavigationBarItem(
                                    selected = destination.matches(item.route),
                                    onClick = {
                                        haptics.selection()
                                        navigateTopLevel(navController, item.route)
                                    },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label) },
                                )
                            }
                        }
                    }
                },
            ) { contentPadding ->
                LinkBoxNavHost(
                    navController = navController,
                    viewModel = viewModel,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.padding(contentPadding),
                )
            }
        }
    }
}

@Composable
private fun LinkBoxNavHost(
    navController: NavHostController,
    viewModel: MainViewModel,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = LocalLinkBoxMotion.current
    val haptics = rememberLinkBoxHaptics(hapticsEnabled)
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val fetchMetadata by viewModel.fetchMetadata.collectAsStateWithLifecycle()
    NavHost(
        navController = navController,
        startDestination = LibraryRoute,
        modifier = modifier.fillMaxSize(),
        enterTransition = {
            slideInHorizontally(motion.standard()) { it / 8 } +
                scaleIn(motion.standard(), initialScale = 0.985f)
        },
        exitTransition = {
            slideOutHorizontally(motion.quick()) { -it / 12 } +
                scaleOut(motion.quick(), targetScale = 0.99f)
        },
        popEnterTransition = {
            slideInHorizontally(motion.standard()) { -it / 8 } +
                scaleIn(motion.standard(), initialScale = 0.985f)
        },
        popExitTransition = {
            slideOutHorizontally(motion.quick()) { it / 12 } +
                scaleOut(motion.quick(), targetScale = 0.99f)
        },
    ) {
        composable<LibraryRoute> {
            HomeScreen(
                viewModel = viewModel,
                favoritesOnly = false,
                onAddLink = { navController.navigate(AddLinkRoute()) },
                onEditLink = { navController.navigate(EditLinkRoute(it.id)) },
            )
        }
        composable<FavoritesRoute> {
            HomeScreen(
                viewModel = viewModel,
                favoritesOnly = true,
                onAddLink = { navController.navigate(AddLinkRoute()) },
                onEditLink = { navController.navigate(EditLinkRoute(it.id)) },
            )
        }
        composable<StatisticsRoute> {
            StatisticsScreen(
                viewModel = viewModel,
                onTagSelected = { tag ->
                    haptics.selection()
                    viewModel.setTag(tag)
                    navigateTopLevel(navController, LibraryRoute)
                },
            )
        }
        composable<SettingsRoute> {
            SettingsScreen(viewModel = viewModel)
        }
        composable<AddLinkRoute> { entry ->
            val route = entry.toRoute<AddLinkRoute>()
            AddLinkScreen(
                initialUrl = route.url.orEmpty(),
                onNavigateBack = navController::popBackStack,
                onSave = { link ->
                    viewModel.addLink(link) { result ->
                        when (result) {
                            is SaveLinkResult.Created,
                            is SaveLinkResult.Updated -> navController.popBackStack()
                            is SaveLinkResult.Duplicate -> {
                                navController.popBackStack()
                                navController.navigate(EditLinkRoute(result.existing.id))
                            }
                            is SaveLinkResult.Invalid -> Unit
                        }
                    }
                },
                categories = categories,
                fetchMetadata = fetchMetadata,
                hapticsEnabled = hapticsEnabled,
            )
        }
        composable<EditLinkRoute> { entry ->
            val route = entry.toRoute<EditLinkRoute>()
            val link by produceState<com.hkm.linkbox.data.model.Link?>(
                initialValue = null,
                key1 = route.linkId,
            ) {
                value = viewModel.getLinkById(route.linkId)
            }
            link?.let { current ->
                EditLinkScreen(
                    link = current,
                    onNavigateBack = navController::popBackStack,
                    onSave = { updated ->
                        viewModel.updateLink(updated) { result ->
                            if (result is SaveLinkResult.Updated) navController.popBackStack()
                        }
                    },
                    onDelete = {
                        viewModel.deleteLink(current)
                        navController.popBackStack()
                    },
                    categories = categories,
                    fetchMetadata = fetchMetadata,
                    hapticsEnabled = hapticsEnabled,
                )
            }
        }
    }
}

private fun navigateTopLevel(navController: NavHostController, route: Any) {
    when (route) {
        LibraryRoute -> navController.navigate(LibraryRoute) {
            popUpTo<LibraryRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        FavoritesRoute -> navController.navigate(FavoritesRoute) {
            popUpTo<LibraryRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        StatisticsRoute -> navController.navigate(StatisticsRoute) {
            popUpTo<LibraryRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        SettingsRoute -> navController.navigate(SettingsRoute) {
            popUpTo<LibraryRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
}

private fun NavDestination?.isTopLevel(): Boolean = this?.hierarchy?.any { destination ->
    destination.hasRoute<LibraryRoute>() ||
        destination.hasRoute<FavoritesRoute>() ||
        destination.hasRoute<StatisticsRoute>() ||
        destination.hasRoute<SettingsRoute>()
} == true

private fun NavDestination?.matches(route: Any): Boolean = this?.hierarchy?.any { destination ->
    when (route) {
        LibraryRoute -> destination.hasRoute<LibraryRoute>()
        FavoritesRoute -> destination.hasRoute<FavoritesRoute>()
        StatisticsRoute -> destination.hasRoute<StatisticsRoute>()
        SettingsRoute -> destination.hasRoute<SettingsRoute>()
        else -> false
    }
} == true
