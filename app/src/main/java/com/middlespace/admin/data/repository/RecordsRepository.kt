package com.middlespace.admin.data.repository

import com.middlespace.admin.data.model.StoreRecord
import com.middlespace.admin.data.network.RecordsApi

/**
 * UI-level filter for the Records screen (spec §8.10).
 *
 * The "Reported" option is NOT a real backend status — it fetches everything
 * with no status filter and the repository trims to `report_count > 0` on the
 * client. All other filters map 1:1 to the server's `status` query param.
 */
enum class RecordFilter(val label: String, val serverStatus: String?) {
    Reported(label = "신고됨", serverStatus = null),
    Pending(label = "대기", serverStatus = "pending"),
    Approved(label = "승인", serverStatus = "approved"),
    Hidden(label = "숨김", serverStatus = "hidden"),
    Rejected(label = "거절", serverStatus = "rejected"),
    Deleted(label = "삭제", serverStatus = "deleted"),
}

class RecordsRepository(
    private val recordsApi: RecordsApi,
) {

    suspend fun fetchRecords(
        filter: RecordFilter,
        page: Int? = null,
    ): Result<List<StoreRecord>> = runCatching {
        val response = recordsApi.list(status = filter.serverStatus, page = page)
        if (filter == RecordFilter.Reported) {
            // spec §8.10: "신고됨" 선택 시 status 파라미터 없이 fetch 후 필터
            response.results.filter { (it.reportCount ?: 0) > 0 }
        } else {
            response.results
        }
    }

    /**
     * Fetches every record with no server-side status filter. Used by the
     * "My Records" (사장님이 자기 매장 기록을 훑어보는) screen where the
     * only filter is client-side date range.
     */
    suspend fun fetchAll(page: Int? = null): Result<List<StoreRecord>> = runCatching {
        recordsApi.list(status = null, page = page).results
    }

    suspend fun approve(uuid: String): Result<Unit> = runCatching { recordsApi.approve(uuid) }
    suspend fun hide(uuid: String): Result<Unit> = runCatching { recordsApi.hide(uuid) }
    suspend fun reject(uuid: String): Result<Unit> = runCatching { recordsApi.reject(uuid) }
    suspend fun delete(uuid: String): Result<Unit> = runCatching { recordsApi.delete(uuid) }
}
