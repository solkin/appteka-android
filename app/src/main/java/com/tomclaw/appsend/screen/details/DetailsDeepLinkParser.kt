package com.tomclaw.appsend.screen.details

import android.net.Uri
import com.tomclaw.appsend.core.HostProvider
import com.tomclaw.appsend.core.PRIMARY_HOST

sealed class DetailsDeepLink {
    data class ByAppId(val appId: String, val openReview: Boolean = false) : DetailsDeepLink()
    data class ByPackageName(val packageName: String) : DetailsDeepLink()
    data object Invalid : DetailsDeepLink()
}

interface DetailsDeepLinkParser {
    fun parse(uri: Uri?): DetailsDeepLink
}

class DetailsDeepLinkParserImpl(
    private val hostProvider: HostProvider? = null,
) : DetailsDeepLinkParser {

    override fun parse(uri: Uri?): DetailsDeepLink {
        if (uri == null) return DetailsDeepLink.Invalid
        return parse(
            host = uri.host,
            pathSegments = uri.pathSegments,
            fragment = uri.fragment,
            isAllowedHost = { h -> hostProvider?.isStoreHost(h) ?: (h == PRIMARY_HOST) },
        )
    }

    companion object {
        private const val PATH_APP = "app"
        private const val PATH_APPS = "apps"
        private const val PATH_PACKAGE = "package"
        private const val FRAGMENT_REVIEW = "review"

        fun parse(
            host: String?,
            pathSegments: List<String>?,
            fragment: String? = null,
            isAllowedHost: (String?) -> Boolean = { it == PRIMARY_HOST },
        ): DetailsDeepLink {
            if (!isAllowedHost(host)) return DetailsDeepLink.Invalid

            if (pathSegments == null || pathSegments.size != 2) return DetailsDeepLink.Invalid

            val type = pathSegments[0]
            val value = pathSegments[1]

            if (value.isBlank()) return DetailsDeepLink.Invalid

            return when (type) {
                PATH_APP, PATH_APPS -> DetailsDeepLink.ByAppId(
                    appId = value,
                    openReview = fragment == FRAGMENT_REVIEW
                )
                PATH_PACKAGE -> DetailsDeepLink.ByPackageName(value)
                else -> DetailsDeepLink.Invalid
            }
        }
    }
}
