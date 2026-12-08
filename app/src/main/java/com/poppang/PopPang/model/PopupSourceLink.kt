package com.poppang.PopPang.model

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal enum class PopupSource { INSTAGRAM, X, WEBSITE }

internal data class PopupSourceLink(val source: PopupSource, val url: String)

private val xStatusId = Regex("[0-9]+")

internal fun popupSourceLink(postUrl: String?, postId: String?): PopupSourceLink? {
    val raw = postUrl?.trim().orEmpty()
    val value = raw.removePrefix("x_")
    val url = value.toHttpUrlOrNull()
    val markedId = listOf(raw, postId.orEmpty()).firstNotNullOfOrNull { marker ->
        marker.takeIf { it.startsWith("x_") }?.removePrefix("x_")?.takeIf(xStatusId::matches)
    }
    val host = url?.host.orEmpty()
    fun matches(domain: String) = host == domain || host.endsWith(".$domain")

    return when {
        url != null && (url.username.isNotEmpty() || url.password.isNotEmpty()) -> null
        matches("x.com") || matches("twitter.com") -> PopupSourceLink(PopupSource.X, url.toString())
        markedId != null -> PopupSourceLink(PopupSource.X, "https://x.com/i/web/status/$markedId")
        url == null -> null
        raw.startsWith("x_") -> null
        matches("instagram.com") -> PopupSourceLink(PopupSource.INSTAGRAM, url.toString())
        else -> PopupSourceLink(PopupSource.WEBSITE, url.toString())
    }
}
