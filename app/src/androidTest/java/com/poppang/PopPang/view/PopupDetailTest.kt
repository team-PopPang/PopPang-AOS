package com.poppang.PopPang.view

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.assertIsNotDisplayed
import android.view.KeyEvent
import androidx.test.platform.app.InstrumentationRegistry
import com.poppang.PopPang.model.PopupEvent
import com.poppang.PopPang.network.PopuprelatedApi
import com.poppang.PopPang.network.SelectPopupApi
import com.poppang.PopPang.network.ViewCountIncrementApi
import com.poppang.PopPang.ui.theme.PopPangAOSTheme
import com.poppang.PopPang.viewmodel.FavoriteViewModel
import com.poppang.PopPang.viewmodel.PopupRelatedViewModel
import com.poppang.PopPang.viewmodel.ViewCountViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PopupDetailTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun directionsUseThePopupAsDestinationAndFallBackToAddressSearch() {
        val appId = "com.poppang.PopPang"
        val route = requireNotNull(naverMapUri(37.55, 127.0, "성수 & 팝팡", "서울", appId))
        assertEquals("nmap", route.scheme)
        assertEquals("route", route.host)
        assertEquals("/public", route.path)
        assertEquals("37.55", route.getQueryParameter("dlat"))
        assertEquals("127.0", route.getQueryParameter("dlng"))
        assertEquals("성수 & 팝팡", route.getQueryParameter("dname"))
        assertEquals(appId, route.getQueryParameter("appname"))
        assertNull(route.getQueryParameter("slat"))
        val search = requireNotNull(naverMapUri(0.0, 0.0, "팝팡", "서울 성수동", appId))
        assertEquals("search", search.host)
        assertEquals("서울 성수동", search.getQueryParameter("query"))
        assertNull(naverMapUri(100.0, null, "팝팡", "  ", appId))
    }

    private val parent = PopupEvent(
        popupUuid = "parent", name = "부모 팝업", startDate = "2026-12-01", endDate = "2026-12-31",
        openingTime = null, closingTime = null, address = "서울 성동구", roadAddressValue = null,
        region = "서울", latitude = 37.55, longitude = 127.0, instaPostId = "x_42", instaPostUrl = null,
        captionSummary = "팝업 소개", imageUrlList = emptyList(), mediaType = null, recommendations = emptyList(),
        favoriteCount = 0, viewCount = 0, isFavorited = false, recommendedAudience = "소품을 좋아하는 분",
    )

    @Test
    fun nearbyCardOpensItsOwnDetailAndBackRestoresTheServerOrderedList() {
        val near = parent.copy(popupUuid = "near", name = "하늘 팝업", instaPostId = null, recommendedAudience = " ")
        val far = near.copy(popupUuid = "far", name = "가방 팝업")
        val lists = object : PopuprelatedApi {
            override suspend fun getPopupRelatedEvent(popupUuid: String) = emptyList<PopupEvent>()
            override suspend fun getNearbyPopups(popupUuid: String) =
                if (popupUuid == parent.popupUuid) listOf(near, far) else emptyList()
        }
        val details = object : SelectPopupApi {
            override suspend fun getSelectPopup(popupUuid: String): PopupEvent {
                check(popupUuid == near.popupUuid)
                return near.copy(captionSummary = "새로 조회한 상세 소개")
            }
        }
        val related = PopupRelatedViewModel(lists, details)
        val favorites = FavoriteViewModel()
        val views = ViewCountViewModel(object : ViewCountIncrementApi {
            override suspend fun incrementViewCount(popupUuid: String) = Unit
        })
        compose.setContent {
            PopPangAOSTheme(false) {
                ContentDetail(
                    popup = parent, onClose = {}, loginResponse = null, favoriteViewModel = favorites,
                    viewCountViewModel = views, popupRelatedViewModel = related,
                )
            }
        }
        val back = compose.onNodeWithContentDescription("뒤로가기")
        back.assertIsDisplayed()
        compose.onNodeWithText("지도 앱으로 길찾기").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("소품을 좋아하는 분").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("X에서 보기").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("이 근처 다른 팝업").performScrollTo().assertIsDisplayed()
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performTouchInput { swipeUp() }
        val first = compose.onNodeWithText(near.name)
        back.assertIsNotDisplayed()
        assertTrue(first.getUnclippedBoundsInRoot().left < compose.onNodeWithText(far.name).getUnclippedBoundsInRoot().left)
        first.assertIsDisplayed().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("새로 조회한 상세 소개").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("새로 조회한 상세 소개").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("이런 분께 추천해요").assertDoesNotExist()
        compose.onNodeWithText("SNS · 홈페이지").assertDoesNotExist()
        compose.onNodeWithText("이 근처 다른 팝업").assertDoesNotExist()
        back.performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("이 근처 다른 팝업").performScrollTo().assertIsDisplayed()
        back.assertIsNotDisplayed()
        first.performScrollTo().performClick()
        compose.onNodeWithText("새로 조회한 상세 소개").performScrollTo().assertIsDisplayed()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.onNodeWithText("이 근처 다른 팝업").assertIsDisplayed()
        back.performScrollTo().assertIsDisplayed()
    }

    @Test
    fun bothCollectionsCoverTheCallerFromTheFirstFrameAndRestoreEachScreenOnBack() {
        val related = parent.copy(popupUuid = "related", name = "추천 목록 팝업")
        val nearby = parent.copy(popupUuid = "nearby", name = "근처 목록 팝업")
        val nearbyList = (1..7).map { nearby.copy(popupUuid = "near-$it", name = "근처 팝업 $it") } + nearby
        val lists = object : PopuprelatedApi {
            override suspend fun getPopupRelatedEvent(popupUuid: String) =
                if (popupUuid == parent.popupUuid) listOf(related) else emptyList()
            override suspend fun getNearbyPopups(popupUuid: String) =
                if (popupUuid == parent.popupUuid) nearbyList else emptyList()
        }
        val details = object : SelectPopupApi {
            override suspend fun getSelectPopup(popupUuid: String) =
                listOf(related, nearby).first { it.popupUuid == popupUuid }
        }
        val favorites = FavoriteViewModel()
        val relatedViewModel = PopupRelatedViewModel(lists, details)
        val views = ViewCountViewModel(object : ViewCountIncrementApi {
            override suspend fun incrementViewCount(popupUuid: String) = Unit
        })
        var callerClicks = 0
        var detailCloses = 0
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.Magenta).clickable { callerClicks++ })
                ContentDetail(
                    popup = parent, onClose = { detailCloses++ }, loginResponse = null,
                    favoriteViewModel = favorites, popupRelatedViewModel = relatedViewModel, viewCountViewModel = views,
                )
            }
        }
        for ((index, item) in listOf(related, nearby).withIndex()) {
            val more = compose.onAllNodesWithText("더보기")[index]
            more.performScrollTo().assertIsDisplayed()
            val originalTop = more.getUnclippedBoundsInRoot().top
            compose.mainClock.autoAdvance = false
            try {
                more.performClick()
                compose.mainClock.advanceTimeByFrame()
                val frame = compose.onRoot().captureToImage().toPixelMap()
                val background = frame[3, frame.height * 3 / 4]
                assertTrue("목록의 빈 영역에 뒤 화면이 비칩니다: $background",
                    background.green > .95f && kotlin.math.abs(background.red - background.green) < .01f)
            } finally {
                compose.mainClock.autoAdvance = true
            }
            compose.onNodeWithText("친구에게 공유하기").assertDoesNotExist()
            compose.onRoot().performTouchInput { click(Offset(3f, height * .75f)) }
            compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
                .performScrollToNode(hasText(item.name))
            val card = compose.onNodeWithText(item.name)
            val cardTop = card.getUnclippedBoundsInRoot().top
            card.assertIsDisplayed().performClick()
            compose.onNodeWithText("친구에게 공유하기").assertIsDisplayed()
            compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
            card.assertIsDisplayed()
            assertEquals(cardTop, card.getUnclippedBoundsInRoot().top)
            compose.onNodeWithText("친구에게 공유하기").assertDoesNotExist()
            if (index == 0) compose.onNodeWithContentDescription("뒤로가기").performClick()
            else compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
            more.assertIsDisplayed()
            assertEquals(originalTop, more.getUnclippedBoundsInRoot().top)
        }
        assertEquals(0, callerClicks)
        assertEquals(0, detailCloses)
    }
}
