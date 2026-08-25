package com.example.middlespace

import com.example.middlespace.core.network.ApiClient
import com.example.middlespace.core.network.ApiException
import org.junit.Assert.assertEquals
import org.junit.Test

class QrResolverTest {
    private val api = ApiClient("http://127.0.0.1:8000/api")

    @Test
    fun directStoreLinkExtractsSlug() {
        assertEquals(
            "seongsu-store",
            api.resolveQrSlug("https://bokbuk.app/s/seongsu-store"),
        )
    }

    @Test(expected = ApiException::class)
    fun legacyXrPathIsRejected() {
        api.resolveQrSlug("https://bokbuk.app/s/seongsu-store/xr")
    }

    @Test(expected = ApiException::class)
    fun unapprovedStoreHostIsRejected() {
        api.resolveQrSlug("https://example.com/s/seongsu-store")
    }

    @Test(expected = ApiException::class)
    fun unrelatedQrIsRejected() {
        api.resolveQrSlug("https://example.com/unrelated")
    }
}
