package com.middlespace.admin.data.repository

import com.middlespace.admin.data.model.ChangePasswordRequest
import com.middlespace.admin.data.network.AccountApi

class AccountRepository(
    private val accountApi: AccountApi,
) {
    suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
    ): Result<Unit> = runCatching {
        accountApi.changePassword(
            ChangePasswordRequest(
                currentPassword = currentPassword,
                newPassword = newPassword,
            )
        )
    }

    suspend fun deleteAccount(): Result<Unit> = runCatching {
        accountApi.deleteAccount()
    }
}
