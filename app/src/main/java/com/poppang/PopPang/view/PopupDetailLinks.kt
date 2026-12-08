package com.poppang.PopPang.view

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material3.Text
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.poppang.PopPang.R
import com.poppang.PopPang.model.PopupSource
import com.poppang.PopPang.model.PopupSourceLink

private const val NAVER_MAP_PACKAGE = "com.nhn.android.nmap"

internal fun validDestination(latitude: Double?, longitude: Double?) =
    latitude != null && longitude != null && latitude in -90.0..90.0 && longitude in -180.0..180.0 &&
        (latitude != 0.0 || longitude != 0.0)

internal fun naverMapUri(latitude: Double?, longitude: Double?, name: String, address: String, appId: String): Uri? {
    val uri = Uri.Builder().scheme("nmap")
    if (validDestination(latitude, longitude)) {
        uri.authority("route").appendPath("public")
            .appendQueryParameter("dlat", latitude.toString()).appendQueryParameter("dlng", longitude.toString())
            .appendQueryParameter("dname", name)
    } else {
        if (address.isBlank()) return null
        uri.authority("search").appendQueryParameter("query", address)
    }
    return uri.appendQueryParameter("appname", appId).build()
}

private fun Context.openLink(uri: Uri, packageName: String? = null): Boolean =
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage(packageName))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

@Composable
internal fun NaverDirectionsButton(latitude: Double?, longitude: Double?, name: String, address: String) {
    val context = LocalContext.current
    val uri = naverMapUri(latitude, longitude, name, address, context.packageName) ?: return
    Row(Modifier.fillMaxWidth().heightIn(min = 46.dp).clip(RoundedCornerShape(12.dp))
        .border(1.dp, Color(0xFFDDDDDD), RoundedCornerShape(12.dp)).clickable(role = Role.Button) {
        if (!context.openLink(uri, NAVER_MAP_PACKAGE) &&
            !context.openLink(Uri.parse("market://details?id=$NAVER_MAP_PACKAGE")) &&
            !context.openLink(Uri.parse("https://play.google.com/store/apps/details?id=$NAVER_MAP_PACKAGE"))
        ) {
            Toast.makeText(context, "네이버지도를 열 수 없어요.", Toast.LENGTH_SHORT).show()
        }
    }.padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.detail_v2_nav), null, Modifier.size(18.dp))
        Text(if (uri.host == "route") "지도 앱으로 길찾기" else "지도 앱에서 주소 검색",
            style = detailText(15, FontWeight.Bold), color = Color(0xFF333333))
    }
}

@Composable
internal fun PopupSourceButton(link: PopupSourceLink) {
    val context = LocalContext.current
    val open = {
        if (!context.openLink(Uri.parse(link.url))) {
            Toast.makeText(context, "링크를 열 수 없어요.", Toast.LENGTH_SHORT).show()
        }
    }
    val (label, icon) = when (link.source) {
        PopupSource.INSTAGRAM -> "인스타그램" to R.drawable.detail_v2_insta
        PopupSource.WEBSITE -> "홈페이지" to R.drawable.detail_v2_globe
        PopupSource.X -> "X에서 보기" to null
    }
    Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF2F2F2))
        .semantics { contentDescription = label }.clickable(role = Role.Button, onClick = open),
        contentAlignment = Alignment.Center) {
        if (icon != null) Image(painterResource(icon), null, Modifier.size(20.dp))
        else Text("X", style = detailText(20, FontWeight.Medium))
    }
}
