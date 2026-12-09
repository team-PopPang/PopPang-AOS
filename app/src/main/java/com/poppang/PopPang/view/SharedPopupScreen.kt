package com.poppang.PopPang.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.poppang.PopPang.model.PopupEvent
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

@Composable
internal fun SharedPopupScreen(
    popupUuid: String,
    loadPopup: suspend (String) -> PopupEvent,
    onClose: () -> Unit,
    detail: @Composable (PopupEvent) -> Unit,
) {
    var attempt by remember(popupUuid) { mutableIntStateOf(0) }
    var popup by remember(popupUuid) { mutableStateOf<PopupEvent?>(null) }
    var error by remember(popupUuid, attempt) { mutableStateOf<Exception?>(null) }
    LaunchedEffect(popupUuid, attempt) {
        try {
            popup = loadPopup(popupUuid)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = failure
        }
    }

    val loaded = popup
    if (loaded != null) {
        detail(loaded)
        return
    }
    Surface(Modifier.fillMaxSize(), color = Color.White) {
        Column {
            ContentTopBar(onClose = onClose, text = "팝업 상세")
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val failure = error
                if (failure == null) {
                    CircularProgressIndicator(color = detailOrange)
                } else {
                    val unavailable = failure is HttpException && failure.code() in listOf(404, 410)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (unavailable) "이 팝업을 찾을 수 없어요." else "팝업 정보를 불러오지 못했어요.")
                        if (!unavailable) TextButton(onClick = { attempt++ }) { Text("다시 시도") }
                    }
                }
            }
        }
    }
}
