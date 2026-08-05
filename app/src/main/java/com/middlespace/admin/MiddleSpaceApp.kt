package com.middlespace.admin

import android.app.Application
import com.middlespace.admin.data.network.ApiClient

class MiddleSpaceApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ApiClient.init(applicationContext)
    }
}
