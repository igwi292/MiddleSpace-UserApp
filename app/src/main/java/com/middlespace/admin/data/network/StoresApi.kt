package com.middlespace.admin.data.network

import com.middlespace.admin.data.model.CreateStoreRequest
import com.middlespace.admin.data.model.StoreDto
import com.middlespace.admin.data.model.StoreListResponse
import com.middlespace.admin.data.model.StoreQr
import com.middlespace.admin.data.model.UpdateStoreRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Store endpoints (spec §4.7).
 *
 * Backend lookup_field is `slug`, so [detail] / [update] use `{slug}` — passing
 * a uuid(=place_id) would produce a 404 (spec §10.2). The list endpoint does
 * NOT accept a filter; consumers grab the first result themselves.
 *
 * 목록 응답은 상세와 스키마가 다르다 — 경량 [StoreListResponse]로 받고, 상세만
 * 전체 필드 [StoreDto]로 받는다. 리스트가 배열/페이지네이션 어느 쪽으로 와도
 * [StoreListResponse]가 흡수한다.
 */
interface StoresApi {

    @GET("v1/owner/stores/")
    suspend fun list(): StoreListResponse

    @GET("v1/owner/stores/{slug}/")
    suspend fun detail(@Path("slug") slug: String): StoreDto

    @POST("v1/owner/stores/")
    suspend fun create(@Body body: CreateStoreRequest): StoreDto

    @PATCH("v1/owner/stores/{slug}/")
    suspend fun update(
        @Path("slug") slug: String,
        @Body body: UpdateStoreRequest,
    ): StoreDto

    @GET("v1/owner/stores/{slug}/qr/")
    suspend fun qr(@Path("slug") slug: String): StoreQr
}
