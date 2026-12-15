package com.manolo.recordatorios

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

object Alarmas {
    private const val DESFASE_POSPONER = 100000
    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun intent(ctx: Context, id: Int, fecha: String, hora: String, pospuesto: Boolean) =
        Intent(ctx, AlarmaReceiver::class.java)
            .putExtra("id", id)
            .putExtra("fecha", fecha)
            .putExtra("hora", hora)
            .putExtra("pospuesto", pospuesto)

    /** Programa la próxima alarma de cada recordatorio. */
    fun programarTodo(ctx: Context) {
        Repo.cargar(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val ahora = LocalDateTime.now()
        for (r in Repo.recordatorios) {
            val sig = Repo.siguiente(r, ahora)
            if (sig == null) {
                cancelar(ctx, r.id)
                continue
            }
            val hora = String.format(Locale.US, "%02d:%02d", sig.hour, sig.minute)
            val pi = PendingIntent.getBroadcast(
                ctx, r.id, intent(ctx, r.id, sig.toLocalDate().toString(), hora, false), FLAGS
            )
            poner(am, sig.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pi)
        }
    }

    fun cancelar(ctx: Context, id: Int) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        for (codigo in listOf(id, id + DESFASE_POSPONER)) {
            val pi = PendingIntent.getBroadcast(
                ctx, codigo, Intent(ctx, AlarmaReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }
    }

    fun posponer(ctx: Context, id: Int, fecha: String, hora: String, minutos: Int) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(
            ctx, id + DESFASE_POSPONER, intent(ctx, id, fecha, hora, true), FLAGS
        )
        poner(am, System.currentTimeMillis() + minutos * 60_000L, pi)
    }

    private fun poner(am: AlarmManager, ms: Long, pi: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        }
    }
}
