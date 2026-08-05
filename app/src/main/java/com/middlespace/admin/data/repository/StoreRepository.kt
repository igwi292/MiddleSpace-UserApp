package com.middlespace.admin.data.repository

import com.middlespace.admin.data.model.CreateStoreRequest
import com.middlespace.admin.data.model.Store
import com.middlespace.admin.data.model.UpdateStoreRequest
import com.middlespace.admin.data.model.toStore
import com.middlespace.admin.data.network.StoresApi

class StoreRepository(
    private val storesApi: StoresApi,
) {

    /**
     * Two-step fetch (spec §10.1). The list endpoint is lightweight — it
     * omits `qr_url`, `business_number`, and other fields the screen needs.
     * We call list first to discover the owner's slug, then hit the detail
     * endpoint to get the full record.
     *
     * Returns `Result.success(null)` if the user has no store yet. That is a
     * valid state, not an error, and the screen distinguishes it from a
     * failed request (spec §10.9).
     */
    suspend fun fetchMyStore(): Result<Store?> = runCatching {
        val list = storesApi.list()
        val firstSlug = list.results.firstOrNull()?.slug ?: return@runCatching null
        storesApi.detail(firstSlug).toStore()
    }

    suspend fun create(request: CreateStoreRequest): Result<Store> = runCatching {
        storesApi.create(request).toStore()
    }

    /**
     * PATCH the store identified by [slug]. Callers MUST pass the slug, not
     * the uuid — the backend's lookup_field is slug (spec §10.2).
     */
    suspend fun update(slug: String, request: UpdateStoreRequest): Result<Store> = runCatching {
        storesApi.update(slug, request).toStore()
    }
}
