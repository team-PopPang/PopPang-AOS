package com.poppang.PopPang.view

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign.Companion.Center
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.poppang.PopPang.R
import com.poppang.PopPang.model.LoginResponse
import com.poppang.PopPang.model.PopupEvent
import com.poppang.PopPang.ui.theme.Bold15
import com.poppang.PopPang.ui.theme.Medium18
import com.poppang.PopPang.ui.theme.Regular12
import com.poppang.PopPang.ui.theme.mainBlack
import com.poppang.PopPang.ui.theme.mainGray1
import com.poppang.PopPang.viewmodel.FavoriteViewModel
import com.poppang.PopPang.viewmodel.SelectPopupViewModel

@Composable
fun ContentScreen(
    onClose: () -> Unit,
    popupList: List<PopupEvent>,
    showDetail: Boolean = false,
    setShowDetail: (Boolean) -> Unit,
    loginResponse: LoginResponse?,
    favoriteViewModel : FavoriteViewModel,
    selectPopupViewModel: SelectPopupViewModel,
    text:String,
) {
    var selectedPopup by remember { mutableStateOf<PopupEvent?>(null) }
    var selectedPopupUuid by rememberSaveable { mutableStateOf<String?>(null) }
    val selectPopupList by selectPopupViewModel.selectpopupList.collectAsState()
    var detailPopup by remember { mutableStateOf<PopupEvent?>(null) }
    var visible by remember { mutableStateOf(false) }
    var shouldClose by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        visible = true
    }
    LaunchedEffect(visible, shouldClose) {
        if (!visible && shouldClose) {
            onClose()
        }
    }
    LaunchedEffect(showDetail, selectedPopupUuid) {
        val popupUuid = selectedPopupUuid
        if (showDetail && popupUuid != null) {
            selectPopupViewModel.SelectPopupEvents(
                userUuid = loginResponse?.userUuid.orEmpty(),
                popupUuid = popupUuid
            )
        }
    }

    LaunchedEffect(selectPopupList, showDetail, selectedPopupUuid) {
        val popupUuid = selectedPopupUuid
        if (showDetail && popupUuid != null) {
            detailPopup = selectPopupList.firstOrNull { it.popupUuid == popupUuid }
        }
    }
    BackHandler {
        visible = false
        shouldClose = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        PopupCollectionList(
            title = text,
            popups = popupList,
            onSelect = { popup ->
                selectedPopup = popup
                selectedPopupUuid = popup.popupUuid
                setShowDetail(true)
            },
            onBack = onClose,
        )
        if (showDetail && detailPopup != null) {
            ContentDetail(
                popup = detailPopup!!,
                onClose = {
                    selectedPopup = null
                    selectedPopupUuid = null
                    detailPopup = null
                    setShowDetail(false)
                },
                loginResponse = loginResponse,
                favoriteViewModel = favoriteViewModel,
            )
        }
    }
}

@Composable
internal fun PopupCollectionList(
    title: String,
    popups: List<PopupEvent>,
    onSelect: (PopupEvent) -> Unit,
    onBack: () -> Unit,
) {
    Surface(Modifier.fillMaxSize().semantics { paneTitle = title }, color = Color.White) {
        Column {
            ContentTopBar(onClose = onBack, text = title)
            ContentListItem(onShowDetail = onSelect, popupList = popups)
        }
    }
}

@Composable
fun ContentTopBar(onClose: () -> Unit,text:String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 15.dp)
    ) {
        Row(
            verticalAlignment = CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.back_icon),
                contentDescription = "뒤로가기",
                modifier = Modifier
                    .padding(start = 24.dp)
                    .size(14.dp)
                    .clickable { onClose() }
            )
            Text(
                text = text,
                style = Medium18,
                color = mainBlack,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 31.dp)
                    .align(CenterVertically),
                textAlign = Center
            )
        }
    }
}

@Composable
private fun ContentListItem(
    onShowDetail: (PopupEvent) -> Unit,
    popupList: List<PopupEvent>
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 15.dp, end = 15.dp)
    ) {
        items(buildPopupAdListItems(popupList).chunked(2)) { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                pair.forEach { item ->
                    when (item) {
                        is PopupAdListItem.Popup -> {
                            val popup = item.popup
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onShowDetail(popup)
                                        Log.d("LikeListItem", "Popup clicked: ${popup.name}") }
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(217.5.dp),
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(LocalContext.current)
                                                .data(popup.fullImageUrlList.getOrNull(0))
                                                .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                                                .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                                                .build(),
                                            contentDescription = popup.name,
                                            modifier = Modifier
                                                .fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Text(
                                        text = popup.roadAddress.split(" ").take(2).joinToString(" "),
                                        style = Regular12,
                                        color = mainBlack,
                                        modifier = Modifier
                                            .padding(top = 10.dp)
                                    )
                                    Text(
                                        text = popup.name,
                                        style = Bold15,
                                        color = mainBlack,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .padding(top = 5.dp)
                                    )
                                    Text(
                                        text = popup.startDateFormatted + " - " + popup.endDateFormatted,
                                        style = Regular12.copy(letterSpacing = (-1).sp),
                                        color = mainGray1,
                                        modifier = Modifier
                                            .padding(top = 5.dp)
                                    )
                                }
                            }
                        }

                        PopupAdListItem.NativeAd -> {
                            PopupNativeAdCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(POPUP_NATIVE_AD_CARD_HEIGHT_DP.dp)
                            )
                        }
                    }
                }
                if (pair.size == 1)
                    Spacer(
                        modifier = Modifier
                            .weight(1f)
                    )
            }
        }
    }
}
