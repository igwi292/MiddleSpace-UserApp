package com.middlespace.admin.data.network

import com.middlespace.admin.data.model.CreateStoreRequest
import com.middlespace.admin.data.model.PaginatedResponse
import com.middlespace.admin.data.model.StoreDto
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
 * a uuid would produce a 404 (spec §10.2). The list endpoint does NOT accept
 * a filter; consumers grab the first result themselves.
 */
interface StoresApi {

    @GET("v1/owner/stores/")
    suspend fun list(): PaginatedResponse<StoreDto>

    @GET("v1/owner/stores/{slug}/")
    suspend fun detail(@Path("slug") slug: String): StoreDto

    @POST("v1/owner/stores/")
    suspend fun create(@Body body: CreateStoreRequest): StoreDto

    @PATCH("v1/owner/stores/{slug}/")
    suspend fun update(
        @Path("slug") slug: String,
        @Body body: UpdateStoreRequest,
    ): StoreDto
}
