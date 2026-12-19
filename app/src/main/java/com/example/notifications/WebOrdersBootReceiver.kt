package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.repository.TallerRepository

class WebOrdersBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val repository = TallerRepository(context.applicationContext)
            if (repository.esCatalogoWebActivo()) {
                WebOrdersSyncScheduler.syncSchedule(context.applicationContext, true)
                WebOrdersSyncScheduler.scheduleQuickCheck(context.applicationContext, 30_000L)
            }
        }
    }
}
