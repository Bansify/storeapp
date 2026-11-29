package com.bansify.store

import android.app.Application
import com.bansify.store.core.AppGraph
import com.bansify.store.service.DownloadNotifications

class BansifyStoreApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.ensure(this)
        DownloadNotifications.ensureChannels(this)
    }
}
