package com.tomclaw.appsend.util

import com.tomclaw.appsend.core.HostProvider
import com.tomclaw.imageloader.core.Loader
import java.io.File

/**
 * Rewrites store-host image URLs (e.g. cached or BDUI-supplied appteka.store
 * links) to the active mirror host before delegating to [delegate]. Non-store
 * hosts pass through unchanged.
 */
class MirrorUrlLoader(
    private val hostProvider: HostProvider,
    private val delegate: Loader,
) : Loader {

    override val schemes: List<String>
        get() = delegate.schemes

    override fun load(uriString: String, file: File): Boolean {
        return delegate.load(hostProvider.rewriteUrl(uriString), file)
    }

}
