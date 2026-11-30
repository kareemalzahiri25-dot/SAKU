package com.saku.app.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.saku.app.R
import com.saku.app.data.PocketDetailItem
import com.saku.app.data.preference.AppPreferences

object BudgetNotificationHelper {

    private const val CHANNEL_ID = "saku_budget_alerts"

    fun notifyIfBudgetThresholdReached(
        context: Context,
        pocket: PocketDetailItem?,
        isEn: Boolean
    ) {
        if (pocket == null || pocket.limit <= 0L || !pocket.alertEnabled) return
        val prefs = AppPreferences.getInstance(context)
        if (!prefs.isNotificationEnabled.value) return

        val ratio = pocket.spent.toFloat() / pocket.limit.toFloat()
        if (ratio < 0.8f) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context, isEn)

        val percent = (ratio * 100).toInt().coerceAtLeast(0)
        val isOver = ratio >= 1.0f
        val title = when {
            isOver && isEn -> "Overbudget Alert: ${pocket.name}"
            isOver -> "Batas Anggaran Terlewati: ${pocket.name}"
            isEn -> "Budget Warning ($percent%): ${pocket.name}"
            else -> "Peringatan Kuota ($percent%): ${pocket.name}"
        }
        val body = when {
            isOver && isEn -> "Spending reached $percent% of your monthly pocket limit."
            isOver -> "Pengeluaran kantong ini sudah mencapai $percent% dari batas bulanan."
            isEn -> "Your pocket budget has reached $percent% usage."
            else -> "Penggunaan anggaran kantong ini sudah mencapai $percent%."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_saku_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(pocket.id.hashCode(), notification)
        }
    }

    private fun ensureChannel(context: Context, isEn: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val name = if (isEn) "Budget Alerts" else "Peringatan Anggaran"
            val desc = if (isEn) {
                "Alerts when pocket spending reaches 80% or exceeds limit"
            } else {
                "Notifikasi saat pemakaian kantong mencapai 80% atau melebihi batas"
            }
            val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = desc
            }
            manager.createNotificationChannel(channel)
        }
    }
}
