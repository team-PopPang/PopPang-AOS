package com.poppang.PopPang.view

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.poppang.PopPang.BuildConfig
import com.poppang.PopPang.model.PopupEvent
import com.poppang.PopPang.navigation.OpenSharedPopupLink
import com.poppang.PopPang.navigation.SHARED_POPUP_ROUTE
import com.poppang.PopPang.sharedPopupUuid
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class SharedPopupTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun shareCardsAcceptBothKeysAndPreferPopupUuid() {
        fun read(url: String) = Intent(Intent.ACTION_VIEW, Uri.parse(url)).sharedPopupUuid()
        val kakao = "kakao${BuildConfig.KAKAO_KEY}://kakaolink"
        assertEquals("first", read("$kakao?popupUuid=first&popupId=second"))
        assertEquals("second", read("$kakao?popupId=second"))
        assertEquals("first", read("https://poppang.co.kr/store/detail?popupUuid=first"))
        assertNull(read("$kakao?popupUuid="))
        assertNull(read("https://poppang.co.kr/other?popupUuid=first"))
    }

    @Test fun pendingAndWarmLinksLoadByIdAndBackDoesNotReopenThem() {
        val link = mutableStateOf<String?>("outside-home")
        val signedIn = mutableStateOf(false)
        val requests = mutableListOf<String>()
        compose.setContent {
            val nav = rememberNavController()
            OpenSharedPopupLink(nav, signedIn.value, link.value) { link.value = null }
            NavHost(nav, startDestination = "main") {
                composable("main") { Text("빈 홈 목록") }
                composable(SHARED_POPUP_ROUTE) { entry ->
                    SharedPopupScreen(requireNotNull(entry.arguments?.getString("popupUuid")), { id ->
                        requests.add(id)
                        if (id == "slow") awaitCancellation()
                        if (id == "retry" && requests.count { it == id } == 1) throw IOException()
                        PopupEvent(
                            popupUuid = id, name = id, startDate = "", endDate = "",
                            openingTime = null, closingTime = null, address = "", roadAddressValue = null,
                            region = "", latitude = null, longitude = null, instaPostId = null, instaPostUrl = null,
                            captionSummary = "", imageUrlList = emptyList(), mediaType = null, recommendations = null,
                            favoriteCount = 0, viewCount = 0, isFavorited = false,
                        )
                    }, { nav.popBackStack() }) { popup ->
                        TextButton(onClick = { nav.popBackStack() }) { Text(popup.name) }
                    }
                }
            }
        }
        compose.onNodeWithText("빈 홈 목록").assertIsDisplayed()
        compose.runOnIdle { assertEquals(emptyList<String>(), requests); signedIn.value = true }
        compose.onNodeWithText("outside-home").assertIsDisplayed()
        compose.runOnIdle { link.value = "slow" }
        compose.waitUntil { "slow" in requests }
        compose.runOnIdle { link.value = "retry" }
        compose.onNodeWithText("다시 시도").performClick()
        compose.onNodeWithText("retry").assertIsDisplayed()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("빈 홈 목록").assertIsDisplayed()
        compose.runOnIdle { link.value = "retry" }
        compose.onNodeWithText("retry").performClick()
        compose.onNodeWithText("빈 홈 목록").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf("outside-home", "slow", "retry", "retry", "retry"), requests) }
    }
}
