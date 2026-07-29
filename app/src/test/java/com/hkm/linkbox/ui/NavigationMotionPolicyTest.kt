package com.hkm.linkbox.ui

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NavigationMotionPolicyTest {
    @Test
    fun topLevelDestinationsNeverUseScreenMotion() {
        val routes = listOf(LibraryRoute, FavoritesRoute, StatisticsRoute, SettingsRoute)

        routes.forEach { route ->
            assertThat(routeMotionRole(route)).isEqualTo(RouteMotionRole.TOP_LEVEL)
        }
    }

    @Test
    fun editorDestinationsUseOneTaskTransition() {
        assertThat(routeMotionRole(AddLinkRoute()))
            .isEqualTo(RouteMotionRole.TASK)
        assertThat(routeMotionRole(EditLinkRoute(linkId = 7)))
            .isEqualTo(RouteMotionRole.TASK)
    }
}
