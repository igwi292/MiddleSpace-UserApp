package com.middlespace.admin.data.repository

import com.middlespace.admin.data.model.Report
import com.middlespace.admin.data.model.ReportAction
import com.middlespace.admin.data.model.ReportStatus
import com.middlespace.admin.data.model.UpdateReportRequest
import com.middlespace.admin.data.network.ReportsApi

enum class ReportFilter(val label: String, val serverStatus: String?) {
    All(label = "전체", serverStatus = null),
    Pending(label = "대기", serverStatus = "pending"),
    Resolved(label = "처리완료", serverStatus = "resolved"),
    Dismissed(label = "반려", serverStatus = "dismissed"),
}

class ReportsRepository(
    private val reportsApi: ReportsApi,
) {

    suspend fun fetchReports(
        filter: ReportFilter,
        page: Int? = null,
    ): Result<List<Report>> = runCatching {
        reportsApi.list(status = filter.serverStatus, page = page).results
    }

    suspend fun updateReport(
        id: Int,
        status: ReportStatus,
        action: ReportAction? = null,
    ): Result<Unit> = runCatching {
        reportsApi.update(id, UpdateReportRequest(status = status, action = action))
    }
}
