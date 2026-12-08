package com.poppang.PopPang.view

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.naver.maps.geometry.LatLng
import com.naver.maps.map.CameraPosition
import com.naver.maps.map.compose.*
import com.poppang.PopPang.R
import com.poppang.PopPang.model.PopupEvent
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@Composable
internal fun PopupVisitInfo(popup: PopupEvent) {
    val context = LocalContext.current
    val address = popup.address.orEmpty().trim()
    val road = popup.roadAddress.orEmpty().trim()
    val dates = listOf(popup.startDateFormatted, popup.endDateFormatted).filter(String::isNotBlank)
    val lat = popup.latitude
    val lng = popup.longitude
    Spacer(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFEEEEEE)))
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (address.isNotBlank() || road.isNotBlank()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoIcon(R.drawable.detail_v2_pin, "운영 장소")
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(address.ifBlank { road }, style = detailText(16, FontWeight.Medium, 23))
                        if (road.isNotBlank() && address.isNotBlank() && road != address) {
                            Text(road, color = Color(0xFF7A7A7A), style = detailText(14, line = 20))
                        }
                    }
                    Box(Modifier.size(34.dp).border(1.dp, Color(0xFFDDDDDD), RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("주소", road.ifBlank { address }))
                        }, contentAlignment = Alignment.Center) {
                        Image(painterResource(R.drawable.detail_v2_copy), "주소 복사", Modifier.size(16.dp))
                    }
                }
            }
            if (dates.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoIcon(R.drawable.detail_v2_cal, "운영 날짜")
                    Text(dates.joinToString(" ~ "), style = detailText(16, FontWeight.Medium, 23))
                }
            }
            if (popup.openTime.isNotBlank() && popup.closeTime.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoIcon(R.drawable.detail_v2_clock, "운영 시간")
                    Text("${popup.openTime.take(5)} – ${popup.closeTime.take(5)}", Modifier.weight(1f),
                        style = detailText(16, FontWeight.Medium, 23))
                    val open by produceState(false, popup.startDate, popup.endDate, popup.openTime, popup.closeTime) {
                        while (true) {
                            val now = LocalDateTime.now(ZoneId.of("Asia/Seoul"))
                            value = isPopupOpenAt(popup.startDate, popup.endDate, popup.openTime, popup.closeTime, now)
                            delay((60 - now.second) * 1000L)
                        }
                    }
                    if (open) {
                        Text("운영 중", Modifier.background(Color(0xFFE3F4EA), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp), color = Color(0xFF1E8A4C),
                            style = detailText(11, FontWeight.Bold))
                    }
                }
            }
        }
        if (validDestination(lat, lng)) {
            key(lat, lng) { PopupMapPreview(LatLng(requireNotNull(lat), requireNotNull(lng))) }
        }
        NaverDirectionsButton(lat, lng, popup.name, road.ifBlank { address })
    }
}

@Composable
private fun InfoIcon(icon: Int, label: String) {
    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
        Image(painterResource(icon), label, Modifier.size(20.dp))
    }
}

internal fun isPopupOpenAt(start: String, end: String, from: String, until: String, now: LocalDateTime): Boolean {
    return try {
        val first = LocalDate.parse(start.take(10))
        val last = LocalDate.parse(end.take(10))
        val opens = LocalTime.parse(from.take(5))
        val closes = if (until.startsWith("24:00")) LocalTime.MIDNIGHT else LocalTime.parse(until.take(5))
        if (opens == closes && !until.startsWith("24:00")) return false
        val time = now.toLocalTime()
        val overnight = closes <= opens
        val day = if (overnight && time < closes) now.toLocalDate().minusDays(1) else now.toLocalDate()
        day in first..last && if (overnight) time >= opens || time < closes else time >= opens && time < closes
    } catch (_: java.time.format.DateTimeParseException) {
        false
    }
}

@OptIn(ExperimentalNaverMapApi::class)
@Composable
private fun PopupMapPreview(point: LatLng) {
    val camera = rememberCameraPositionState { position = CameraPosition(point, 15.0) }
    val settings = remember { MapUiSettings(isZoomControlEnabled = false, isCompassEnabled = false,
        isScaleBarEnabled = false, isScrollGesturesEnabled = false, isZoomGesturesEnabled = false,
        isTiltGesturesEnabled = false, isRotateGesturesEnabled = false, isStopGesturesEnabled = false) }
    Box(Modifier.fillMaxWidth().height(118.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFE8E5E0))) {
        NaverMap(Modifier.fillMaxSize(), cameraPositionState = camera, uiSettings = settings,
            properties = MapProperties(isLiteModeEnabled = true)) {
            Marker(state = rememberUpdatedMarkerState(position = point))
        }
    }
}
