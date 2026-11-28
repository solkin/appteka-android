package com.tomclaw.appsend.screen.upload

import com.tomclaw.appsend.core.Origin
import com.tomclaw.appsend.core.permissions.Capability
import com.tomclaw.appsend.screen.details.api.AppVersion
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
    fun `binds selected origin and forwards clicks`() {
        var selected: String? = null
        val view = FakeOriginItemView()
        val presenter = OriginItemPresenter(listener { selected = it })

        presenter.bindView(view, OriginItem(id = 1, value = Origin.MIRROR, errorRequiredField = false), 0)

        assertEquals(Origin.MIRROR, view.boundOrigin)
        assertEquals(Origin.MIRROR, view.describedOrigin)
        assertFalse(view.requiredErrorShown)

        view.clickListener?.invoke(Origin.MOD)
        assertEquals(Origin.MOD, selected)
    }

    @Test
    fun `shows required field error when validation fails`() {
        val view = FakeOriginItemView()
        val presenter = OriginItemPresenter(listener {})

        presenter.bindView(view, OriginItem(id = 1, value = null, errorRequiredField = true), 0)

        assertNull(view.boundOrigin)
        assertTrue(view.requiredErrorShown)
        assertFalse(view.descriptionShown)
    }

    @Test
    fun `converter shows origin picker for unbound package and hides it when fixed to own`() {
        val converter = UploadConverterImpl(fakeResourceProvider(), DescriptionValidatorImpl())

        val unboundItems = converter.convert(
            pkg = null,
            apk = null,
            checkExist = checkExist(originFixed = null, ownDenied = "Developer application pending"),
            screenshots = emptyList(),
            category = null,
            whatsNew = "",
            description = "",
            exclusive = false,
            origin = Origin.MIRROR,
            openSource = false,
            sourceUrl = "",
            highlightErrors = false,
            selectedPrefillVersion = null,
            bypassModerationCapability = null,
        )
        val originItem = unboundItems.filterIsInstance<OriginItem>().single()
        assertEquals(Origin.MIRROR, originItem.value)

        val fixedOwnItems = converter.convert(
            pkg = null,
            apk = null,
            checkExist = checkExist(originFixed = Origin.OWN, ownDenied = null),
            screenshots = emptyList(),
            category = null,
            whatsNew = "",
            description = "",
            exclusive = false,
            origin = Origin.OWN,
            openSource = false,
            sourceUrl = "",
            highlightErrors = false,
            selectedPrefillVersion = null,
            bypassModerationCapability = null,
        )
        assertTrue(fixedOwnItems.filterIsInstance<OriginItem>().isEmpty())
    }

    private fun checkExist(originFixed: String?, ownDenied: String?) = CheckExistResponse(
        info = null,
        warning = null,
        error = null,
        file = null,
        meta = null,
        versions = null,
        maxFileSize = null,
        originFixed = originFixed,
        ownDenied = ownDenied,
    )

    private fun fakeResourceProvider() = object : UploadResourceProvider {
        override fun shareTitle() = ""
        override fun formatShareText(url: String, defaultLabel: String?, labels: Map<String, String>?, size: Long) = ""
        override fun formatVersion(version: AppVersion) = ""
        override fun createTopicError() = ""
        override fun moderationNotice(bypassModerationCapability: Capability?): String? = null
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
        var boundOrigin: String? = null
        var describedOrigin: String? = null
        var descriptionShown: Boolean = false
        var requiredErrorShown: Boolean = false
        var clickListener: ((String) -> Unit)? = null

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
