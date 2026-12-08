package com.poppang.PopPang.view

import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kakao.sdk.share.ShareClient
import com.kakao.sdk.share.WebSharerClient
import com.kakao.sdk.template.model.Content
import com.kakao.sdk.template.model.FeedTemplate
import com.kakao.sdk.template.model.Link
import com.kakao.sdk.template.model.TextTemplate
import com.poppang.PopPang.datastore.AuthTokenStore
import com.poppang.PopPang.model.LoginResponse
import com.poppang.PopPang.model.PopupEvent
import com.poppang.PopPang.ui.theme.Medium12
import com.poppang.PopPang.ui.theme.Medium15
import com.poppang.PopPang.ui.theme.mainBlack
import com.poppang.PopPang.ui.theme.mainGray1
import com.poppang.PopPang.viewmodel.*
import kotlinx.coroutines.CancellationException

@Composable
fun ContentDetail(
    popup: PopupEvent,
    onClose: () -> Unit,
    loginResponse: LoginResponse?,
    favoriteViewModel: FavoriteViewModel,
    showDetail: Boolean = false,
    setShowDetail: (Boolean) -> Unit,
    viewCountViewModel: ViewCountViewModel = viewModel(),
    popupRelatedViewModel: PopupRelatedViewModel = viewModel(),
    selectPopupViewModel: SelectPopupViewModel,
    adminPopupViewModel: AdminPopupViewModel = viewModel(),
    onPopupDeactivated: (String) -> Unit = {}
) {
    val favoritePopupUuids by favoriteViewModel.favoritePopupUuids.collectAsState()
    val viewCounts by viewCountViewModel.viewCounts.collectAsState()
    val userUuid = loginResponse?.userUuid.orEmpty()
    val popuprelatedList by key(userUuid, popup.popupUuid) {
        remember { popupRelatedViewModel.relatedPopups(popup.popupUuid) }.collectAsState(emptyList())
    }
    val nearbyPopups by key(userUuid, popup.popupUuid) {
        remember { popupRelatedViewModel.nearbyPopups(popup.popupUuid) }.collectAsState(emptyList())
    }
    val detailScroll = rememberScrollState()
    val favoriteCounts by favoriteViewModel.favoriteCounts.collectAsState()
    val favoriteCount = favoriteCounts[popup.popupUuid] ?: popup.favoriteCount
    val isLikedFromServer = if (favoriteViewModel.hasFavoriteList) popup.popupUuid in favoritePopupUuids else popup.isFavorited
    val viewCount = viewCounts[popup.popupUuid] ?: popup.viewCount
    val context = LocalContext.current
    var visible by remember { mutableStateOf(false) }
    var shouldClose by remember { mutableStateOf(false) }
    var selectedPopup by remember(userUuid, popup.popupUuid) { mutableStateOf<PopupEvent?>(null) }
    val child = selectedPopup
    var collection by remember(userUuid, popup.popupUuid) { mutableStateOf<DetailCollection?>(null) }
    val openedCollection = collection
    var showDeactivateDialog by remember { mutableStateOf(false) }
    val isAdmin = loginResponse?.role.equals("ADMIN", ignoreCase = true)

    LaunchedEffect(Unit) {
        visible = true
    }
    LaunchedEffect(visible, shouldClose) {
        if (!visible && shouldClose) {
            onClose()
        }
    }
    LaunchedEffect(popup.popupUuid) {
        viewCountViewModel.incrementViewCount(popup.popupUuid)
    }
    BackHandler {
        visible = false
        shouldClose = true
    }
    LaunchedEffect(popup) {
        favoriteViewModel.updateCountsFromList(listOf(popup))
        viewCountViewModel.updateCountsFromList(listOf(popup))
    }
    if (openedCollection != null) {
        var listDetailOpen by remember(openedCollection) { mutableStateOf(false) }
        ContentScreen(
            onClose = { collection = null },
            popupList = if (openedCollection == DetailCollection.NEARBY) nearbyPopups else popuprelatedList,
            showDetail = listDetailOpen,
            setShowDetail = { listDetailOpen = it },
            loginResponse = loginResponse,
            favoriteViewModel = favoriteViewModel,
            selectPopupViewModel = selectPopupViewModel,
            text = openedCollection.title
        )
    }
    else if (child == null) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            PopupDetailLayout(
                popup = popup,
                scroll = detailScroll,
                views = viewCount,
                favorites = favoriteCount,
                liked = isLikedFromServer,
                related = popuprelatedList,
                nearby = nearbyPopups,
                onBack = { visible = false; shouldClose = true },
                onShare = { sharePopup(context, popup) },
                onFavorite = {
                    if (isLikedFromServer) favoriteViewModel.deleteFavorite(userUuid, popup.popupUuid)
                    else favoriteViewModel.addFavorite(userUuid, popup.popupUuid)
                },
                onSelect = { selectedPopup = it },
                onCollection = { collection = it },
                onDeactivate = if (isAdmin && !adminPopupViewModel.isDeactivating) {
                    { showDeactivateDialog = true }
                } else null,
            )
        }
    } else {
        key(userUuid, child.popupUuid) {
            LinkedPopupDetail(child, popupRelatedViewModel) { detail ->
                ContentDetail(
                    popup = detail,
                    onClose = { selectedPopup = null },
                    loginResponse = loginResponse,
                    favoriteViewModel = favoriteViewModel,
                    viewCountViewModel = viewCountViewModel,
                    popupRelatedViewModel = popupRelatedViewModel,
                    showDetail = showDetail,
                    setShowDetail = setShowDetail,
                    selectPopupViewModel = selectPopupViewModel,
                    adminPopupViewModel = adminPopupViewModel,
                    onPopupDeactivated = onPopupDeactivated,
                )
            }
        }
    }

    if (showDeactivateDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!adminPopupViewModel.isDeactivating) {
                    showDeactivateDialog = false
                }
            },
            title = {
                Text(
                    text = "팝업 비활성화",
                    style = Medium15,
                    color = mainBlack
                )
            },
            text = {
                Text(
                    text = "이 팝업을 비활성화하시겠습니까? 비활성화하면 일반 사용자 목록에서 노출되지 않습니다.",
                    style = Medium12,
                    color = mainGray1
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !adminPopupViewModel.isDeactivating,
                    onClick = {
                        val authorization = AuthTokenStore.getAuthorizationHeader(context)
                        if (authorization == null) {
                            showDeactivateDialog = false
                            Toast.makeText(
                                context,
                                "관리자 인증 토큰이 없습니다. 다시 로그인해 주세요.",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            adminPopupViewModel.deactivatePopup(
                                popupUuid = popup.popupUuid,
                                authorization = authorization,
                                onSuccess = {
                                    showDeactivateDialog = false
                                    Toast.makeText(
                                        context,
                                        "팝업을 비활성화했습니다.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onPopupDeactivated(popup.popupUuid)
                                    visible = false
                                    shouldClose = true
                                },
                                onError = { message ->
                                    showDeactivateDialog = false
                                    Toast.makeText(
                                        context,
                                        message,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }
                    }
                ) {
                    Text(
                        text = if (adminPopupViewModel.isDeactivating) "처리 중..." else "비활성화",
                        style = Medium12,
                        color = Color(0xFFD94B4B)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !adminPopupViewModel.isDeactivating,
                    onClick = { showDeactivateDialog = false }
                ) {
                    Text(text = "취소", style = Medium12, color = mainGray1)
                }
            }
        )
    }
}

@Composable
private fun LinkedPopupDetail(
    summary: PopupEvent,
    viewModel: PopupRelatedViewModel,
    content: @Composable (PopupEvent) -> Unit,
) {
    var detail by remember { mutableStateOf(summary) }
    LaunchedEffect(summary.popupUuid) {
        try {
            detail = viewModel.getDetail(summary.popupUuid)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("ContentDetail", "팝업 상세 갱신 실패", error)
        }
    }
    content(detail)
}

private fun sharePopup(context: Context, popup: PopupEvent) {
    val page = "https://poppang.co.kr/store/detail?popupUuid=${popup.popupUuid}"
    val link = Link(webUrl = page, mobileWebUrl = page,
        androidExecutionParams = mapOf("popupUuid" to popup.popupUuid),
        iosExecutionParams = mapOf("popupUuid" to popup.popupUuid))
    val image = popup.fullImageUrlList.firstOrNull()
    val template = if (image == null) TextTemplate(text = popup.captionSummary, link = link, buttonTitle = "앱에서 보기")
        else FeedTemplate(content = Content(title = popup.name, description = popup.captionSummary, imageUrl = image, link = link))
    if (ShareClient.instance.isKakaoTalkSharingAvailable(context)) {
        ShareClient.instance.shareDefault(context, template) { result, error ->
            if (result != null) context.startActivity(result.intent)
            else Log.w("ContentDetail", "카카오톡 공유 실패", error)
        }
    } else {
        context.startActivity(Intent(Intent.ACTION_VIEW, WebSharerClient.instance.makeDefaultUrl(template)))
    }
}
