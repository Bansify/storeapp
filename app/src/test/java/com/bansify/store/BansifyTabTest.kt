package com.bansify.store

import com.bansify.store.data.model.StoreApp
import com.bansify.store.ui.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The bottom bar has five tabs: Home, Apps, Bansify, Games, Profile. Search is
 * not a tab any more — every tab header opens it — and the Bansify tab shows the
 * listings that are live on the Bansify Store web.
 */
class BansifyTabTest {

    @Test
    fun `bansify replaces search in the tab bar`() {
        assertEquals(
            listOf(Routes.HOME, Routes.APPS, Routes.BANSIFY, Routes.GAMES, Routes.ACCOUNT),
            Routes.tabs,
        )
        assertFalse(Routes.tabs.contains(Routes.SEARCH))
        assertEquals(5, Routes.tabs.size)
    }

    @Test
    fun `only web store listings belong to the bansify tab`() {
        val webListing = StoreApp(
            id = "app-44e4ba84",
            packageName = "com.gothwad.browser",
            name = "Gothwad Browser",
        )
        val fdroidListing = StoreApp(
            id = "fdroid:org.fdroid.fdroid",
            packageName = "org.fdroid.fdroid",
            name = "F-Droid",
            source = "F-Droid",
        )

        assertTrue(webListing.isBansifyStoreListing)
        assertFalse(fdroidListing.isBansifyStoreListing)
    }
}
