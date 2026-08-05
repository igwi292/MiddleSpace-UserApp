package com.middlespace.admin.data.network

import com.middlespace.admin.data.model.PaginatedResponse
import com.middlespace.admin.data.model.Report
import com.middlespace.admin.data.model.UpdateReportRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Report endpoints (spec §4.9). Memory hide/delete used from the same screen
 * live on [RecordsApi] — this interface only covers report-level operations.
 */
interface ReportsApi {

    @GET("v1/owner/reports/")
    suspend fun list(
        @Query("status") status: String? = null,
        @Query("page") page: Int? = null,
    ): PaginatedResponse<Report>

    @PATCH("v1/owner/reports/{id}/")
    suspend fun update(
        @Path("id") id: Int,
        @Body body: UpdateReportRequest,
    )
}
