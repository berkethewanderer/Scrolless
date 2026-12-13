/*
 * Copyright (C) 2026 Scrolless
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.scrolless.app.accessibility

import com.scrolless.app.core.model.BlockableApp
import com.scrolless.app.core.model.ResolvedBlockableApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28, 35, 37], shadows = [IndexedTestNode::class])
class InstagramReelsScannerTest {
    private var allowDm: Boolean? = true
    private var includeStories = false
    private val service = Robolectric.buildService(TestAccessibilityService::class.java).create().get()
    private val scanner = ContentScanner(service, { false }, { allowDm }, { includeStories })
    private val instagramPackage = "com.instagram.android"
    private val reelsApp = ResolvedBlockableApp(BlockableApp.REELS, instagramPackage)
    private val dmViewIds = listOf(
        "sender_username_or_fullname",
        "sender_timestamp",
        "reply_bar_edittext",
    )

    @Test
    fun `service package restriction stays strictly limited to Instagram`() {
        assertEquals(listOf(instagramPackage), ScrollessBlockAccessibilityService.allowedPackageNames().toList())
        assertTrue(ScrollessBlockAccessibilityService.isEnabledPackage(instagramPackage))
        assertFalse(ScrollessBlockAccessibilityService.isEnabledPackage("com.android.settings"))
        assertFalse(ScrollessBlockAccessibilityService.isEnabledPackage("com.google.android.youtube"))
        assertFalse(ScrollessBlockAccessibilityService.isEnabledPackage(null))
    }

    @Test
    fun `default scanner ignores disabled apps`() {
        val disabledPackages = listOf(
            "com.google.android.youtube" to "reel_player_page_container",
            "com.zhiliaoapp.musically" to "player_view",
            "com.instagram.lite" to "video_view",
            "com.facebook.katana" to "video_view",
            "com.snapchat.android" to "spotlight_container",
        )
        for ((packageId, viewId) in disabledPackages) {
            service.showTestWindow(packageId = packageId, viewId = viewId)
            val result = scanner.scan(
                eventPackage = packageId,
                windowsChanged = false,
                trackedApp = null,
                foregroundApp = null,
            )
            assertNull(packageId, result.foregroundApp)
            assertNull(packageId, result.content)
        }
    }

    @Test
    fun `DM exemption requires all three DM view IDs`() {
        service.showTestWindow(
            packageId = instagramPackage,
            viewId = "clips_viewer_view_pager",
            childViewIds = dmViewIds,
        )
        val exempted = scanInstagram()
        assertNotNull(exempted.content)
        assertTrue(exempted.content!!.blockingSuppressed)

        for (missingId in dmViewIds) {
            service.showTestWindow(
                packageId = instagramPackage,
                viewId = "clips_viewer_view_pager",
                childViewIds = dmViewIds.filterNot { it == missingId },
            )
            val result = scanInstagram()
            assertNotNull(missingId, result.content)
            assertFalse(missingId, result.content!!.blockingSuppressed)
        }
    }

    @Test
    fun `DM exemption rejects screens with suggested_title`() {
        service.showTestWindow(
            packageId = instagramPackage,
            viewId = "clips_viewer_view_pager",
            childViewIds = dmViewIds + "suggested_title",
        )
        val result = scanInstagram()
        assertNotNull(result.content)
        assertFalse(result.content!!.blockingSuppressed)
    }

    @Test
    fun `DM exemption is disabled when preference is false`() {
        allowDm = false
        service.showTestWindow(
            packageId = instagramPackage,
            viewId = "clips_viewer_view_pager",
            childViewIds = dmViewIds,
        )
        val result = scanInstagram()
        assertNotNull(result.content)
        assertFalse(result.content!!.blockingSuppressed)
    }

    @Test
    fun `DM exemption is preserved while IME covers DM views unless suggested_title appears`() {
        service.showTestWindow(
            packageId = instagramPackage,
            viewId = "clips_viewer_view_pager",
            childViewIds = dmViewIds,
        )
        assertTrue(scanInstagram().content!!.blockingSuppressed)

        service.showTestWindow(
            packageId = instagramPackage,
            viewId = "clips_viewer_view_pager",
            childViewIds = listOf("sender_username_or_fullname"),
            imeVisible = true,
        )
        val withIme = scanInstagram(trackedApp = reelsApp, previousBlockingSuppressed = true)
        assertNotNull(withIme.content)
        assertTrue(withIme.content!!.blockingSuppressed)

        service.showTestWindow(
            packageId = instagramPackage,
            viewId = "clips_viewer_view_pager",
            childViewIds = listOf("sender_username_or_fullname", "suggested_title"),
            imeVisible = true,
        )
        val withForbiddenTitle = scanInstagram(trackedApp = reelsApp, previousBlockingSuppressed = true)
        assertNotNull(withForbiddenTitle.content)
        assertFalse(withForbiddenTitle.content!!.blockingSuppressed)

        service.showTestWindow(
            packageId = instagramPackage,
            viewId = "clips_viewer_view_pager",
            childViewIds = listOf("sender_username_or_fullname"),
            imeVisible = false,
        )
        val withoutIme = scanInstagram(trackedApp = reelsApp, previousBlockingSuppressed = true)
        assertNotNull(withoutIme.content)
        assertFalse(withoutIme.content!!.blockingSuppressed)
    }

    @Test
    fun `cold start suppresses DM Reels until preference loads while blocking ordinary Reels`() {
        allowDm = null
        service.showTestWindow(
            packageId = instagramPackage,
            viewId = "clips_viewer_view_pager",
            childViewIds = dmViewIds,
        )
        assertTrue(scanInstagram().content!!.blockingSuppressed)

        service.showTestWindow(
            packageId = instagramPackage,
            viewId = "clips_viewer_view_pager",
        )
        assertFalse(scanInstagram().content!!.blockingSuppressed)
    }

    private fun scanInstagram(
        trackedApp: ResolvedBlockableApp? = null,
        previousBlockingSuppressed: Boolean = false,
    ): ContentScanner.Result = scanner.scan(
        eventPackage = instagramPackage,
        windowsChanged = false,
        trackedApp = trackedApp,
        foregroundApp = reelsApp,
        previousBlockingSuppressed = previousBlockingSuppressed,
    )
}
