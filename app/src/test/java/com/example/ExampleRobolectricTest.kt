package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.network.CyberOsintEngine
import com.example.util.BrowserSearchCategory
import com.example.util.CyberBrowserEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Remix Aegis CyberAI", appName)
    }

    @Test
    fun `sanitizeTrackingUrl strips known tracking parameters`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = CyberOsintEngine(context)
        val (cleanUrl, removed) = engine.sanitizeTrackingUrl(
            "https://example.com/article?id=99&utm_source=ads&fbclid=12345&gclid=abcde"
        )
        assertEquals("https://example.com/article?id=99", cleanUrl)
        assertTrue(removed.containsAll(listOf("utm_source", "fbclid", "gclid")))
    }

    @Test
    fun `cyberBrowserEngine generates deep web onion results and people photos videos`() {
        val mediaItems = CyberBrowserEngine.buildMediaItemsForQuery(
            "Carlos Mendoza",
            BrowserSearchCategory.PEOPLE_OSINT
        )
        assertEquals(6, mediaItems.size)
        assertTrue(mediaItems.any { it.type == "IMAGE" && it.label.contains("Carlos Mendoza") })
        assertTrue(mediaItems.any { it.type == "VIDEO" && it.label.contains("Carlos Mendoza") })

        val deepWebResults = CyberBrowserEngine.buildWebSearchResults("Carlos Mendoza")
        assertTrue(deepWebResults.isNotEmpty())
        assertTrue(deepWebResults.any { it.displayUrl.contains(".onion") && it.isOnion })
    }
}
