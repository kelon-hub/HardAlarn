package com.example.hardalarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == "android.intent.action.QUICKBOOT_POWERON") {
            AlarmScheduler.rescheduleAllEnabled(context)

            val prefs = context.getSharedPreferences("hard_alarm", Context.MODE_PRIVATE)
            val unresolvedId = prefs.getInt("unresolved_alarm_id", -1)
            val unresolvedPhase = prefs.getInt("unresolved_phase", 1)

            if (unresolvedId != -1) {
                val relaunch = Intent(context, AlarmReceiver::class.java)
                    .setAction(if (unresolvedPhase == 2) AlarmScheduler.ACTION_PHASE_2 else AlarmScheduler.ACTION_PHASE_1)
                    .putExtra("alarm_id", unresolvedId)
                context.sendBroadcast(relaunch)
            }
        }
    }
}
