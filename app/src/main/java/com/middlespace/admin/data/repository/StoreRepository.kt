package com.middlespace.admin.data.repository

import com.middlespace.admin.data.model.CreateStoreRequest
import com.middlespace.admin.data.model.Store
import com.middlespace.admin.data.model.StoreQr
import com.middlespace.admin.data.model.UpdateStoreRequest
import com.middlespace.admin.data.model.toStore
import com.middlespace.admin.data.network.StoresApi

class StoreRepository(
    private val storesApi: StoresApi,
) {

    /**
     * Two-step fetch (spec §10.1). 목록은 경량 스키마(place_id·slug·name 등)만
     * 오므로, 목록에서 owner의 slug만 뽑아 상세를 다시 호출해 전체 필드를 얻는다.
     * 상세 조회 키는 `slug` — place_id를 쓰면 404가 난다.
     *
     * Returns `Result.success(null)` if the user has no store yet. That is a
     * valid state, not an error, and the screen distinguishes it from a
     * failed request (spec §10.9).
     */
    suspend fun fetchMyStore(): Result<Store?> = runCatching {
        val firstSlug = storesApi.list().results.firstOrNull()?.slug
            ?: return@runCatching null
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

    /**
     * QR 카드용. 상세 응답의 qr_url과는 별개 소스 — 시연 시 관람객이 스캔하는
     * 최신 이미지/랜딩 URL과 누적 스캔 수를 함께 돌려준다.
     */
    suspend fun fetchQr(slug: String): Result<StoreQr> = runCatching {
        storesApi.qr(slug)
    }
}
