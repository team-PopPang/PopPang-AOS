package com.poppang.PopPang.view

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.poppang.PopPang.R
import com.poppang.PopPang.model.PopupEvent
import com.poppang.PopPang.model.popupSourceLink
import com.poppang.PopPang.view.renewal.renewalNotoText

internal enum class DetailCollection(val title: String) {
    RELATED("이런 팝업은 어때요?"),
    NEARBY("이 근처 다른 팝업"),
}

private val posterBackground = Color(0xFFF2EFEA)
private val sectionDivider = Color(0xFFF2F3F5)
internal val detailOrange = Color(0xFFE8590C)
internal val detailInk = Color(0xFF111111)

internal fun detailText(size: Int, weight: FontWeight = FontWeight.Normal, line: Int = 0) =
    renewalNotoText(size).copy(
        fontWeight = weight,
        letterSpacing = (-size * if (size == 26) 0.02f else 0.01f).sp,
        lineHeight = (if (line > 0) line.toFloat() else size * 1.25f).sp,
        color = detailInk,
    )

@Composable
internal fun PopupDetailLayout(
    popup: PopupEvent, scroll: ScrollState, views: Long, favorites: Long, liked: Boolean,
    related: List<PopupEvent>, nearby: List<PopupEvent>,
    onBack: () -> Unit, onShare: () -> Unit, onFavorite: () -> Unit,
    onSelect: (PopupEvent) -> Unit, onCollection: (DetailCollection) -> Unit, onDeactivate: (() -> Unit)?,
) {
    Column(Modifier.fillMaxSize().background(Color.White).semantics { paneTitle = "팝업 상세" }
        .pointerInput(Unit) {
            // This screen overlays its caller. Empty areas must also intercept hits to the screen underneath.
            awaitPointerEventScope { while (true) awaitPointerEvent() }
        }) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                key(popup.popupUuid) {
                    PopupDetailHero(popup.name, popup.fullImageUrlList, views, onDeactivate)
                }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (popup.recommendList.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            popup.recommendList.forEach { category ->
                                Text(category, Modifier.background(Color(0xFFFDEFE6), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                    color = Color(0xFFD9530B), style = detailText(13, FontWeight.Bold))
                            }
                        }
                    }
                    Text(popup.name, style = detailText(26, FontWeight.Bold, 36))
                }
                PopupVisitInfo(popup)
                val audience = popup.recommendedAudience?.trim().orEmpty()
                if (popup.captionSummary.isNotBlank() || audience.isNotEmpty()) {
                    DetailDivider()
                    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("팝업 소개", style = detailText(20, FontWeight.Bold))
                        if (popup.captionSummary.isNotBlank()) {
                            Text(popup.captionSummary, color = Color(0xFF333333), style = detailText(15, line = 26))
                        }
                        if (audience.isNotEmpty()) {
                            Column(Modifier.fillMaxWidth().border(1.dp, Color(0xFFE6E6E6), RoundedCornerShape(14.dp))
                                .padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("이런 분께 추천해요", color = Color(0xFF8A8A8A), style = detailText(13, FontWeight.Bold))
                                Text(audience, color = Color(0xFF555555), style = detailText(14, line = 22))
                            }
                        }
                    }
                }
                popupSourceLink(popup.instaPostUrl, popup.instaPostId)?.let { source ->
                    DetailDivider()
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 40.dp, top = 16.dp, bottom = 25.dp),
                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("SNS · 홈페이지", style = detailText(20, FontWeight.Bold))
                        PopupSourceButton(source)
                    }
                }
                if (related.isNotEmpty() || nearby.isNotEmpty()) DetailDivider()
                relatedPopupListSection(related, onSelect, onShowAll = { onCollection(DetailCollection.RELATED) })
                relatedPopupListSection(nearby, onSelect, title = DetailCollection.NEARBY.title,
                    onShowAll = { onCollection(DetailCollection.NEARBY) })
            }
            Box(Modifier.padding(start = 16.dp, top = 24.dp).size(44.dp).shadow(3.dp, CircleShape)
                .background(Color.White, CircleShape).clip(CircleShape).clickable(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.detail_v2_back), "뒤로가기", Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFEEEEEE)))
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(1f).heightIn(min = 60.dp).clip(RoundedCornerShape(14.dp)).background(detailOrange)
                .clickable(role = Role.Button, onClick = onShare).padding(8.dp), contentAlignment = Alignment.Center) {
                Text("친구에게 공유하기", color = Color.White, style = detailText(18, FontWeight.Bold))
            }
            Column(Modifier.widthIn(min = 32.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
                .toggleable(value = liked, role = Role.Checkbox, onValueChange = { onFavorite() }),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                Image(painterResource(R.drawable.detail_v2_heart), "좋아요",
                    Modifier.size(30.dp), colorFilter = if (liked) ColorFilter.tint(detailOrange) else null)
                Text(favorites.toString(), color = Color(0xFF333333), style = detailText(14, FontWeight.Medium))
            }
        }
    }
}

@Composable
private fun DetailDivider() = Spacer(Modifier.fillMaxWidth().height(8.dp).background(sectionDivider))

@Composable
internal fun PopupDetailHero(name: String, images: List<String>, views: Long, onDeactivate: (() -> Unit)?) {
    val pager = rememberPagerState { images.size }
    Box(Modifier.fillMaxWidth().height(340.dp).background(posterBackground)) {
        Image(painterResource(R.drawable.detail_v2_image), null, Modifier.size(40.dp).align(Alignment.Center))
        if (images.isNotEmpty()) {
            var openedPhoto by rememberSaveable { mutableStateOf<Int?>(null) }
            HorizontalPager(pager, Modifier.fillMaxSize()) { i ->
                AsyncImage(
                    model = images[i],
                    contentDescription = "$name 사진 ${i + 1}",
                    modifier = Modifier.fillMaxSize().clickable(role = Role.Button, onClickLabel = "전체 화면으로 보기") {
                        openedPhoto = i
                    },
                    contentScale = ContentScale.Crop,
                )
            }
            openedPhoto?.let { index ->
                PopupPhotoViewer(name, images, index.coerceIn(images.indices)) { lastPhoto ->
                    pager.requestScrollToPage(lastPhoto.coerceIn(images.indices))
                    openedPhoto = null
                }
            }
        }
        val pill = Modifier.background(Color(0xD93A3A3A), CircleShape).padding(horizontal = 12.dp, vertical = 7.dp)
        Row(Modifier.align(Alignment.BottomStart).padding(16.dp).then(pill),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.detail_v2_eye), null, Modifier.size(16.dp))
            Text("${views}명이 봤어요", color = Color.White, style = detailText(13, FontWeight.Medium))
        }
        if (images.isNotEmpty()) {
            Text("${pager.currentPage + 1} / ${images.size}", Modifier.align(Alignment.BottomEnd).padding(16.dp).then(pill),
                color = Color.White, style = detailText(13, FontWeight.Medium))
        }
        if (onDeactivate != null) {
            Text("팝업 비활성화", Modifier.align(Alignment.TopEnd).padding(16.dp).clip(CircleShape)
                .background(Color(0xCC9B3434)).clickable(role = Role.Button, onClick = onDeactivate).padding(10.dp),
                color = Color.White, style = detailText(12, FontWeight.Medium))
        }
    }
}

@Composable
internal fun relatedPopupListSection(
    popuprelatedList: List<PopupEvent>, onPopupClick: (PopupEvent) -> Unit, modifier: Modifier = Modifier,
    title: String = DetailCollection.RELATED.title, onShowAll: (() -> Unit)? = null,
) {
    if (popuprelatedList.isEmpty()) return
    Column(modifier.fillMaxWidth().padding(vertical = 28.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = detailText(if (title == DetailCollection.NEARBY.title) 21 else 20, FontWeight.Bold))
            if (onShowAll != null) {
                Row(Modifier.clickable(role = Role.Button, onClickLabel = "$title 전체 보기", onClick = onShowAll),
                    horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("더보기", color = Color(0xFF888888), style = detailText(14, FontWeight.Medium))
                    Image(painterResource(R.drawable.detail_v2_chev), null, Modifier.size(16.dp))
                }
            }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(popuprelatedList) { popup ->
                Column(Modifier.width(150.dp).clickable(role = Role.Button) { onPopupClick(popup) }) {
                    AsyncImage(popup.fullImageUrlList.firstOrNull(), null,
                        Modifier.size(150.dp, 200.dp).clip(RoundedCornerShape(8.dp)).background(posterBackground)
                            .border(1.dp, Color.Black.copy(alpha = .04f), RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                    Spacer(Modifier.height(12.dp))
                    popup.recommendList.firstOrNull()?.let {
                        Text(it, Modifier.background(sectionDivider, RoundedCornerShape(5.dp)).padding(horizontal = 7.dp, vertical = 3.dp),
                            color = Color(0xFF6B7280), maxLines = 1, overflow = TextOverflow.Ellipsis, style = detailText(12, FontWeight.Medium))
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(popup.name, color = Color(0xFF222222), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = detailText(17, FontWeight.Medium, 24))
                    Spacer(Modifier.height(4.dp))
                    val dates = listOf(popup.startDateFormatted, popup.endDateFormatted).filter { it.isNotBlank() }
                    Text(dates.joinToString(" ~ ") { it.substringAfter('.') }, color = Color(0xFF888888), style = detailText(14, line = 20))
                }
            }
        }
    }
}
