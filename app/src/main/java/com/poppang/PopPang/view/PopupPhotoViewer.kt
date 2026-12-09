package com.poppang.PopPang.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import coil.size.Scale
import com.poppang.PopPang.R

// Keep fine print readable when zoomed without decoding unbounded poster dimensions.
private const val MAX_POSTER_EDGE_PX = 4096

@Composable
internal fun PopupPhotoViewer(name: String, images: List<String>, initialPage: Int, onClose: (Int) -> Unit) {
    val pager = rememberPagerState(initialPage = initialPage) { images.size }
    val close = { onClose(pager.currentPage) }
    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        LaunchedEffect(view) {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
            WindowCompat.getInsetsController(window, view).apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        val cutout = WindowInsets.displayCutout.asPaddingValues()
        val direction = LocalLayoutDirection.current
        val sideInset = maxOf(cutout.calculateLeftPadding(direction), cutout.calculateRightPadding(direction))
        val verticalInset = maxOf(cutout.calculateTopPadding(), cutout.calculateBottomPadding())
        val counterStyle = detailText(15, FontWeight.Medium)
        val controlsHeight = maxOf(52.dp, with(LocalDensity.current) { counterStyle.lineHeight.toDp() })

        Column(
            Modifier.fillMaxSize().background(Color.Black).padding(horizontal = sideInset, vertical = verticalInset)
                .semantics { paneTitle = "사진 전체 보기" },
        ) {
            Box(Modifier.fillMaxWidth().height(controlsHeight), contentAlignment = Alignment.Center) {
                Text("${pager.currentPage + 1} / ${images.size}", color = Color.White, style = counterStyle)
                IconButton(onClick = close, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)) {
                    Icon(painterResource(R.drawable.close_icon), "사진 닫기", Modifier.size(24.dp), tint = Color.White)
                }
            }
            HorizontalPager(pager, Modifier.fillMaxWidth().weight(1f)) { page ->
                val context = LocalContext.current
                val url = images[page]
                val request = remember(context, url) {
                    ImageRequest.Builder(context).data(url)
                        .size(MAX_POSTER_EDGE_PX, MAX_POSTER_EDGE_PX).scale(Scale.FIT).build()
                }
                SubcomposeAsyncImage(
                    model = request,
                    contentDescription = "$name 전체 사진 ${page + 1}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    success = {
                        ZoomablePoster(painter.intrinsicSize) { imageModifier ->
                            SubcomposeAsyncImageContent(modifier = imageModifier)
                        }
                    },
                    loading = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(28.dp), color = Color.White, strokeWidth = 2.dp)
                        }
                    },
                    error = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("사진을 불러오지 못했어요.", color = Color.White, style = detailText(15))
                        }
                    },
                )
            }
            // Mirror the toolbar so a fitted poster stays centered without the controls covering it.
            Spacer(Modifier.height(controlsHeight))
        }
    }
}
