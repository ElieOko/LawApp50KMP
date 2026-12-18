package emy.partners.lawapp

import emy.partners.lawapp.data.local.AppUiSettings
import emy.partners.lawapp.presentation.components.basics.commentAuthorInitials
import emy.partners.lawapp.presentation.components.basics.formatEngagementCount
import emy.partners.lawapp.presentation.components.basics.resolveTopBarChrome
import emy.partners.lawapp.presentation.components.basics.shouldPlayFeedVideo
import emy.partners.lawapp.presentation.pages.home.adjacentFeedIndexes
import emy.partners.lawapp.presentation.pages.home.homeFeedBeyondViewportPageCount
import emy.partners.lawapp.presentation.pages.home.homePullRefreshColors
import emy.partners.lawapp.presentation.pages.home.homeAuthorDisplayName
import emy.partners.lawapp.presentation.pages.home.homeRefreshTargetPage
import emy.partners.lawapp.presentation.pages.home.isHomeTabReselect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeFeedPresentationTest {

    @Test
    fun formatsEngagementCountsLikeAFeed() {
        assertEquals("0", formatEngagementCount(0))
        assertEquals("999", formatEngagementCount(999))
        assertEquals("1k", formatEngagementCount(1000))
        assertEquals("1.5k", formatEngagementCount(1500))
        assertEquals("12k", formatEngagementCount(12000))
        assertEquals("1M", formatEngagementCount(1_000_000))
    }

    @Test
    fun pausesVideoWhenLeavingTheAppByDefault() {
        assertFalse(AppUiSettings().playVideoInBackground)
        assertFalse(
            shouldPlayFeedVideo(
                pageActive = true,
                userPaused = false,
                appInForeground = false,
                playInBackground = false,
            ),
        )
        assertTrue(
            shouldPlayFeedVideo(
                pageActive = true,
                userPaused = false,
                appInForeground = true,
                playInBackground = false,
            ),
        )
        assertTrue(
            shouldPlayFeedVideo(
                pageActive = true,
                userPaused = false,
                appInForeground = false,
                playInBackground = true,
            ),
        )
        assertFalse(
            shouldPlayFeedVideo(
                pageActive = false,
                userPaused = false,
                appInForeground = true,
                playInBackground = true,
            ),
        )
    }

    @Test
    fun exploreCreateButtonUsesDarkContainerInDarkMode() {
        val dark = resolveTopBarChrome(frosted = true, isScrolled = false, darkMode = true)
        val light = resolveTopBarChrome(frosted = true, isScrolled = false, darkMode = false)
        assertTrue(dark.actionContainer.red + dark.actionContainer.green + dark.actionContainer.blue < 1.6f)
        assertTrue(light.actionContainer.red + light.actionContainer.green + light.actionContainer.blue > 2.4f)
        assertTrue(dark.icon.red > 0.8f)
        assertTrue(light.icon.red < 0.2f)
    }

    @Test
    fun homeFeedShowsCivilNameInsteadOfGeneratedHandle() {
        assertEquals(
            "Ada Okito",
            homeAuthorDisplayName(
                resolved = "Ada Okito",
                authorName = "user10005",
                authorUsername = "@user10005",
            ),
        )
        assertEquals(
            "Ada Okito",
            homeAuthorDisplayName(
                resolved = null,
                authorName = "Ada Okito",
                authorUsername = "@ada.okito",
            ),
        )
        assertEquals(
            "ada.okito",
            homeAuthorDisplayName(
                resolved = null,
                authorName = "user10005",
                authorUsername = "@ada.okito",
            ),
        )
    }

    @Test
    fun homeTabAppearsImmediatelyWithoutLeavingExploreVisible() {
        assertEquals(1f, keptTabAlpha(isSelected = true))
        assertEquals(0f, keptTabAlpha(isSelected = false))
        assertTrue(keptTabZIndex(isSelected = true) > keptTabZIndex(isSelected = false))
    }

    @Test
    fun homeTabReselectOnlyWhenAlreadyOnHomeRoot() {
        assertTrue(isHomeTabReselect(selectedId = "Home", clickedId = "Home", onTabRoot = true))
        assertFalse(isHomeTabReselect(selectedId = "Home", clickedId = "Home", onTabRoot = false))
        assertFalse(isHomeTabReselect(selectedId = "Explore", clickedId = "Home", onTabRoot = true))
        assertFalse(isHomeTabReselect(selectedId = "Home", clickedId = "Explore", onTabRoot = true))
    }

    @Test
    fun homePullRefreshUsesHighContrastOnBlackFeed() {
        val colors = homePullRefreshColors()
        assertTrue(colors.container.red + colors.container.green + colors.container.blue > 2.8f)
        assertTrue(colors.indicator.red + colors.indicator.green + colors.indicator.blue < 0.6f)
    }

    @Test
    fun homeRefreshAlwaysOpensAtTheTop() {
        assertEquals(0, homeRefreshTargetPage())
    }

    @Test
    fun homeFeedKeepsTheAdjacentPageComposed() {
        assertTrue(homeFeedBeyondViewportPageCount() >= 1)
    }

    @Test
    fun adjacentFeedIndexesPrefetchCurrentAndNeighbors() {
        assertEquals(listOf(0, 1), adjacentFeedIndexes(current = 0, size = 3))
        assertEquals(listOf(0, 1, 2), adjacentFeedIndexes(current = 1, size = 3))
        assertEquals(listOf(1, 2, 3), adjacentFeedIndexes(current = 2, size = 4))
        assertEquals(emptyList(), adjacentFeedIndexes(current = 0, size = 0))
    }

    @Test
    fun commentAuthorInitialsTakeTwoLettersFromTheName() {
        assertEquals("EO", commentAuthorInitials("Elie Oko"))
        assertEquals("EA", commentAuthorInitials("Elie A."))
        assertEquals("UL", commentAuthorInitials("Utilisateur LawApp"))
        assertEquals("JE", commentAuthorInitials("Jean"))
        assertEquals("LA", commentAuthorInitials("@lawapp"))
        assertEquals("US", commentAuthorInitials("user10005"))
        assertEquals("?", commentAuthorInitials("   "))
    }
}
