package com.maxigimenez.nodes.app

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.maxigimenez.nodes.core.platform.NotificationHelper
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class NodesApplication : Application(), DefaultLifecycleObserver {

    companion object {
        @Volatile
        var isAppInForeground = false
            private set
    }

    override fun onCreate() {
        super<Application>.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        NotificationHelper.createNotificationChannels(this)
    }

    override fun onStart(owner: LifecycleOwner) {
        super.onStart(owner)
        isAppInForeground = true
    }

    override fun onStop(owner: LifecycleOwner) {
        super.onStop(owner)
        isAppInForeground = false
    }
}
