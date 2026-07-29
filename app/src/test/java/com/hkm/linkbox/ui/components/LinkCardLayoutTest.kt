package com.hkm.linkbox.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.data.model.ViewMode
import com.hkm.linkbox.ui.theme.LinkBoxTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class LinkCardLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun compactListAtTwoXFontScaleKeepsPrimaryContentUsable() {
        var clicked = false

        composeRule.setContent {
            LinkBoxTheme(dynamicColor = false, reducedMotion = true) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale = 2f),
                ) {
                    Box(Modifier.width(240.dp)) {
                        LinkCard(
                            link = sampleLink,
                            viewMode = ViewMode.LIST,
                            onClick = { clicked = true },
                            onLongClick = {},
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText(sampleLink.title).assertIsDisplayed()
        composeRule.onNodeWithText("example.com").assertIsDisplayed()
        composeRule.onNode(hasClickAction()).performClick()
        assertThat(clicked).isTrue()
    }

    @Test
    fun minimumGridWidthAtLargeFontKeepsStatusAndTagsVisible() {
        composeRule.setContent {
            LinkBoxTheme(dynamicColor = false, reducedMotion = true) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale = 1.3f),
                ) {
                    Box(Modifier.width(280.dp)) {
                        LinkCard(
                            link = sampleLink,
                            viewMode = ViewMode.GRID,
                            onClick = {},
                            onLongClick = {},
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText(sampleLink.title).assertIsDisplayed()
        composeRule.onNodeWithText("Android").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Pinned").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Favorite").assertIsDisplayed()
    }

    @Test
    fun cardPressUsesMaterialRippleInsteadOfAContentTransform() {
        assertThat(linkCardPressFeedback())
            .isEqualTo(LinkCardPressFeedback.MATERIAL_RIPPLE)
    }

    private val sampleLink = Link(
        id = 7,
        title = "A long production link title that must remain readable",
        description = "Useful supporting copy for a saved article.",
        url = "https://www.example.com/articles/compose",
        canonicalUrl = "https://www.example.com/articles/compose",
        tags = listOf("Android", "Compose", "Accessibility"),
        isFavorite = true,
        isPinned = true,
        colorLabel = "BLUE",
    )
}
