package com.poppang.PopPang.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PopupSourceLinkTest {
    @Test
    fun keepsInstagramWebsiteAndXDestinationsDistinct() {
        assertEquals(PopupSource.INSTAGRAM, popupSourceLink("https://www.instagram.com/p/abc", null)?.source)
        assertEquals(PopupSource.WEBSITE, popupSourceLink("https://example.org/event", null)?.source)
        for (url in listOf("https://x.com/poppang/status/123", "https://twitter.com/poppang/status/123")) {
            assertEquals(PopupSourceLink(PopupSource.X, url), popupSourceLink(url, null))
            assertEquals(PopupSourceLink(PopupSource.X, url), popupSourceLink("x_$url", null))
        }
    }

    @Test
    fun resolvesPrefixedXStatusIdsAndHidesUnusableLinks() {
        val post = PopupSourceLink(PopupSource.X, "https://x.com/i/web/status/1234567890123456789")
        assertEquals(post, popupSourceLink("x_1234567890123456789", null))
        assertEquals(post, popupSourceLink(null, "x_1234567890123456789"))
        assertNull(popupSourceLink(" ", null))
        assertNull(popupSourceLink("x_unknown", null))
        assertNull(popupSourceLink("javascript:alert(1)", null))
    }
}
