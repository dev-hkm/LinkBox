package com.hkm.linkbox.ui

import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.ui.screens.addlink.AddLinkScreen
import com.hkm.linkbox.ui.screens.editlink.EditLinkScreen
import com.hkm.linkbox.ui.screens.home.HomeScreen
import com.hkm.linkbox.ui.screens.settings.SettingsScreen
import com.hkm.linkbox.ui.screens.statistics.StatisticsScreen

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object AddLink : Screen("add_link?url={url}") {
        fun createRoute(url: String? = null) = if (url != null) "add_link?url=$url" else "add_link"
    }
    data object EditLink : Screen("edit_link/{linkId}") {
        fun createRoute(linkId: Long) = "edit_link/$linkId"
    }
    data object Statistics : Screen("statistics")
    data object Settings : Screen("settings")
}

@Composable
fun LinkBoxNavHost(
    navController: NavHostController = rememberNavController(),
    viewModel: MainViewModel = viewModel(),
    startDestination: String = Screen.Home.route,
    sharedLinkUrl: String? = null
) {
    // If shared URL, navigate to AddLink directly
    LaunchedEffect(sharedLinkUrl) {
        if (sharedLinkUrl != null) {
            navController.navigate(Screen.AddLink.createRoute(sharedLinkUrl))
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                viewModel = viewModel,
                onAddLink = { navController.navigate(Screen.AddLink.createRoute()) },
                onEditLink = { link -> navController.navigate(Screen.EditLink.createRoute(link.id)) }
            )
        }

        composable(
            route = Screen.AddLink.route,
            arguments = listOf(
                androidx.navigation.navArgument("url") {
                    type = androidx.navigation.NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val url = backStackEntry.arguments?.getString("url")
            AddLinkScreen(
                initialUrl = url ?: "",
                onNavigateBack = { navController.popBackStack() },
                onSave = { link ->
                    viewModel.addLink(link)
                }
            )
        }

        composable(
            route = Screen.EditLink.route,
            arguments = listOf(
                androidx.navigation.navArgument("linkId") { type = androidx.navigation.NavType.LongType }
            )
        ) { backStackEntry ->
            val linkId = backStackEntry.arguments?.getLong("linkId") ?: return@composable
            val link = viewModel.filteredLinks.value.find { it.id == linkId }
            if (link != null) {
                EditLinkScreen(
                    link = link,
                    onNavigateBack = { navController.popBackStack() },
                    onSave = { updatedLink ->
                        viewModel.updateLink(updatedLink)
                    },
                    onDelete = {
                        viewModel.deleteLink(link)
                    }
                )
            }
        }

        composable(Screen.Statistics.route) {
            StatisticsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}