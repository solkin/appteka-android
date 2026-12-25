package com.tomclaw.appsend.screen.upload

import com.tomclaw.appsend.core.Origin
import com.tomclaw.appsend.core.permissions.Capability
import com.tomclaw.appsend.dto.AppEntity
import com.tomclaw.appsend.screen.details.api.AppVersion
import com.tomclaw.appsend.screen.details.api.Meta
import com.tomclaw.appsend.screen.upload.adapter.ItemListener
import com.tomclaw.appsend.screen.upload.adapter.origin.OriginItem
import com.tomclaw.appsend.screen.upload.adapter.origin.OriginItemPresenter
import com.tomclaw.appsend.screen.upload.adapter.origin.OriginItemView
import com.tomclaw.appsend.screen.upload.api.CheckExistResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class OriginItemPresenterTest {

    @Test
    fun `binds visibility, selected origin and forwards clicks`() {
        var selected: String? = null
        val view = FakeOriginItemView()
        val presenter = OriginItemPresenter(listener { selected = it })

        presenter.bindView(
            view,
            OriginItem(id = 1, value = Origin.MIRROR, showOwn = false, errorRequiredField = false),
            0,
        )

        assertEquals(false, view.ownVisible)
        assertEquals(Origin.MIRROR, view.boundOrigin)
        assertEquals(Origin.MIRROR, view.describedOrigin)
        assertFalse(view.requiredErrorShown)

        presenter.bindView(
            view,
            OriginItem(id = 1, value = Origin.OWN, showOwn = true, errorRequiredField = false),
            0,
        )

        assertEquals(true, view.ownVisible)
        assertEquals(Origin.OWN, view.boundOrigin)
        assertEquals(Origin.OWN, view.describedOrigin)

        view.clickListener?.invoke(Origin.MOD)
        assertEquals(Origin.MOD, selected)
    }

    @Test
    fun `shows required field error when validation fails`() {
        val view = FakeOriginItemView()
        val presenter = OriginItemPresenter(listener {})

        presenter.bindView(
            view,
            OriginItem(id = 1, value = null, showOwn = false, errorRequiredField = true),
            0,
        )

        assertEquals(false, view.ownVisible)
        assertNull(view.boundOrigin)
        assertTrue(view.requiredErrorShown)
        assertFalse(view.descriptionShown)
    }

    @Test
    fun `new upload hides own option even when server allows it`() {
        val converter = UploadConverterImpl(fakeResourceProvider(), DescriptionValidatorImpl())
        val response = checkExist(file = null, meta = null, originFixed = null, ownDenied = null)

        val originItem = convert(converter, response, origin = null)
            .filterIsInstance<OriginItem>()
            .single()

        assertFalse(originItem.showOwn)
        assertNull(response.resolveOrigin(Origin.OWN))
        assertEquals(Origin.MIRROR, response.resolveOrigin(Origin.MIRROR))
    }

    @Test
    fun `edit of own build shows and keeps own when server allows it`() {
        val converter = UploadConverterImpl(fakeResourceProvider(), DescriptionValidatorImpl())
        val response = checkExist(
            file = existingFile(),
            meta = existingMeta(Origin.OWN),
            originFixed = null,
            ownDenied = null,
        )

        val originItem = convert(converter, response, origin = Origin.OWN)
            .filterIsInstance<OriginItem>()
            .single()

        assertTrue(originItem.showOwn)
        assertEquals(Origin.OWN, originItem.value)
        assertEquals(Origin.OWN, response.resolveOrigin(Origin.OWN))
    }

    @Test
    fun `edit of own build hides and resets own when server denies it`() {
        val converter = UploadConverterImpl(fakeResourceProvider(), DescriptionValidatorImpl())
        val response = checkExist(
            file = existingFile(),
            meta = existingMeta(Origin.OWN),
            originFixed = null,
            ownDenied = "Developer application pending",
        )

        val originItem = convert(converter, response, origin = null)
            .filterIsInstance<OriginItem>()
            .single()

        assertFalse(originItem.showOwn)
        assertNull(response.resolveOrigin(Origin.OWN))
    }

    @Test
    fun `edit of mirror or mod build hides own option`() {
        val converter = UploadConverterImpl(fakeResourceProvider(), DescriptionValidatorImpl())
        val response = checkExist(
            file = existingFile(),
            meta = existingMeta(Origin.MIRROR),
            originFixed = null,
            ownDenied = null,
        )

        val originItem = convert(converter, response, origin = Origin.MIRROR)
            .filterIsInstance<OriginItem>()
            .single()

        assertFalse(originItem.showOwn)
        assertEquals(Origin.MIRROR, response.resolveOrigin(Origin.MIRROR))
    }

    @Test
    fun `bound package hides origin picker and fixes origin to own`() {
        val converter = UploadConverterImpl(fakeResourceProvider(), DescriptionValidatorImpl())
        val response = checkExist(file = null, meta = null, originFixed = Origin.OWN, ownDenied = null)

        val originItems = convert(converter, response, origin = Origin.OWN)
            .filterIsInstance<OriginItem>()

        assertTrue(originItems.isEmpty())
        assertEquals(Origin.OWN, response.resolveOrigin(null))
    }

    private fun convert(
        converter: UploadConverterImpl,
        checkExist: CheckExistResponse?,
        origin: String?,
    ) = converter.convert(
        pkg = null,
        apk = null,
        checkExist = checkExist,
        screenshots = emptyList(),
        category = null,
        whatsNew = "",
        description = "",
        exclusive = false,
        origin = origin,
        openSource = false,
        sourceUrl = "",
        highlightErrors = false,
        selectedPrefillVersion = null,
        bypassModerationCapability = null,
    )

    private fun checkExist(
        file: AppEntity?,
        meta: Meta?,
        originFixed: String?,
        ownDenied: String?,
    ) = CheckExistResponse(
        info = null,
        warning = null,
        error = null,
        file = file,
        meta = meta,
        versions = null,
        maxFileSize = null,
        originFixed = originFixed,
        ownDenied = ownDenied,
    )

    private fun existingFile() = AppEntity(
        appId = "app-1",
        packageName = "com.example.app",
        icon = null,
        title = "Example",
        verName = "1.0",
        verCode = 1,
        time = 0L,
        size = 1024L,
        rating = 0f,
        downloads = 0,
        status = 0,
        category = null,
        exclusive = false,
        sourceUrl = null,
        abi = null,
    )

    private fun existingMeta(origin: String?) = Meta(
        category = null,
        whatsNew = null,
        description = "Description",
        exclusive = false,
        openSource = false,
        sourceUrl = null,
        screenshots = null,
        time = 0L,
        rateCount = 0,
        rating = 0f,
        scores = null,
        origin = origin,
    )

    private fun fakeResourceProvider() = object : UploadResourceProvider {
        override fun shareTitle() = ""
        override fun formatShareText(url: String, defaultLabel: String?, labels: Map<String, String>?, size: Long) = ""
        override fun formatVersion(version: AppVersion) = ""
        override fun createTopicError() = ""
        override fun moderationNotice(bypassModerationCapability: Capability?): String? = null
        override fun formatUpdateBanner(label: String, version: String) = ""
        override fun formatListingSummary(version: String?, categoryTitle: String?, screenshotsCount: Int) = ""
        override fun formatWrongPackage(actualPackage: String, expectedPackage: String) = ""
        override fun formatDifferentSigningKey(baseVersion: String) = ""
        override fun formatVersionNotHigher(newCode: Int, baseVersion: String, baseCode: Int) = ""
    }

    private fun listener(onOriginChanged: (String) -> Unit): ItemListener = requireNotNull(
        ItemListener::class.java.cast(
            Proxy.newProxyInstance(
                ItemListener::class.java.classLoader,
                arrayOf(ItemListener::class.java),
            ) { _, method, args ->
                if (method.name == "onOriginChanged") {
                    onOriginChanged(args[0] as String)
                }
                null
            }
        )
    )

    private class FakeOriginItemView : OriginItemView {
        var ownVisible: Boolean? = null
        var boundOrigin: String? = null
        var describedOrigin: String? = null
        var descriptionShown: Boolean = false
        var requiredErrorShown: Boolean = false
        var clickListener: ((String) -> Unit)? = null

        override fun setOwnVisible(visible: Boolean) {
            ownVisible = visible
        }

        override fun setOrigin(value: String?) {
            boundOrigin = value
        }

        override fun showDescription(origin: String?) {
            descriptionShown = true
            describedOrigin = origin
        }

        override fun showRequiredFieldError() {
            requiredErrorShown = true
        }

        override fun setOnOriginClickListener(listener: ((String) -> Unit)?) {
            clickListener = listener
        }
    }
}
