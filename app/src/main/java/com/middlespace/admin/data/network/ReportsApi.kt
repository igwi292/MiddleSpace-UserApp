package com.middlespace.admin.data.network

import com.middlespace.admin.data.model.ItemsResponse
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
 *
 * 목록 응답 형태는 `{"items": [...]}` 이지만, 서버가 DRF 페이지네이션을
 * 켜도 안전하도록 [ItemsResponse]로 흡수한다. `id`는 백엔드에서 정수(Int)이며
 * PATCH URL의 {id} 도 정수 그대로 붙는다.
 */
interface ReportsApi {

    @GET("v1/owner/reports/")
    suspend fun list(
        @Query("status") status: String? = null,
        @Query("page") page: Int? = null,
    ): ItemsResponse<Report>

    @PATCH("v1/owner/reports/{id}/")
    suspend fun update(
        @Path("id") id: Int,
        @Body body: UpdateReportRequest,
    )
}
