package com.middlespace.admin.data.repository

import com.middlespace.admin.data.model.Anchor
import com.middlespace.admin.data.model.AnchorRequest
import com.middlespace.admin.data.network.AnchorsApi

class AnchorRepository(
    private val anchorsApi: AnchorsApi,
) {
    suspend fun list(slug: String): Result<List<Anchor>> = runCatching {
        anchorsApi.list(slug).items
    }

    suspend fun create(slug: String, body: AnchorRequest): Result<Anchor> = runCatching {
        anchorsApi.create(slug, body)
    }

    suspend fun update(id: String, body: AnchorRequest): Result<Anchor> = runCatching {
        anchorsApi.update(id, body)
    }

    suspend fun delete(id: String): Result<Unit> = runCatching {
        anchorsApi.delete(id)
    }
}
