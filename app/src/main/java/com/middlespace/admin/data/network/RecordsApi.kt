package com.middlespace.admin.data.network

import com.middlespace.admin.data.model.ItemsResponse
import com.middlespace.admin.data.model.StoreRecord
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Record (memory) endpoints (spec §4.8).
 *
 * State transitions do NOT go through a single PATCH — the backend exposes
 * dedicated action endpoints and treats them as commands (spec §10.3):
 *   approve → POST  /approve/
 *   hide    → POST  /hide/
 *   reject  → POST  /reject/
 *   delete  → DELETE
 * Sending a generic PATCH would be rejected. Callers should route through
 * [com.middlespace.admin.data.repository.RecordsRepository] which enforces
 * this mapping in one place.
 */
interface RecordsApi {

    // reports/anchors와 동일 컨벤션으로 `{"items": [...]}` 형태를 우선하되,
    // 페이지네이션이 켜지면 자동으로 흡수하도록 [ItemsResponse]로 받는다.
    // StoreRecord 필드 셋이 서버와 어긋나면 파싱 실패 시 DEBUG 빌드에 원문
    // 메시지가 노출된다 — 그때 모델을 실제 페이로드에 맞춰 조정할 것.
    @GET("v1/owner/memories/")
    suspend fun list(
        @Query("status") status: String? = null,
        @Query("page") page: Int? = null,
    ): ItemsResponse<StoreRecord>

    @POST("v1/owner/memories/{uuid}/approve/")
    suspend fun approve(@Path("uuid") uuid: String)

    @POST("v1/owner/memories/{uuid}/hide/")
    suspend fun hide(@Path("uuid") uuid: String)

    @POST("v1/owner/memories/{uuid}/reject/")
    suspend fun reject(@Path("uuid") uuid: String)

    @DELETE("v1/owner/memories/{uuid}/")
    suspend fun delete(@Path("uuid") uuid: String)
}
