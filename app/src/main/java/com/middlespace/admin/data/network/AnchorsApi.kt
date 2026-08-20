package com.middlespace.admin.data.network

import com.middlespace.admin.data.model.Anchor
import com.middlespace.admin.data.model.AnchorListResponse
import com.middlespace.admin.data.model.AnchorRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * StoreAnchor endpoints.
 *
 * 리스트는 매장 slug 하위 경로, 상세/수정/삭제는 앵커 uuid 단독 경로다
 * (backend api_owner_urls.py). uuid를 slug 경로에 넣으면 404가 난다.
 * 응답은 페이지네이션 없이 `{"items": [...]}` 이므로 [AnchorListResponse]
 * 로 받는다.
 */
interface AnchorsApi {

    @GET("v1/owner/stores/{slug}/anchors/")
    suspend fun list(@Path("slug") slug: String): AnchorListResponse

    @POST("v1/owner/stores/{slug}/anchors/")
    suspend fun create(
        @Path("slug") slug: String,
        @Body body: AnchorRequest,
    ): Anchor

    @GET("v1/owner/anchors/{id}/")
    suspend fun detail(@Path("id") id: String): Anchor

    @PATCH("v1/owner/anchors/{id}/")
    suspend fun update(
        @Path("id") id: String,
        @Body body: AnchorRequest,
    ): Anchor

    @DELETE("v1/owner/anchors/{id}/")
    suspend fun delete(@Path("id") id: String)
}
