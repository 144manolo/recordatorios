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
    private const val COD_KEFIR = 900001
    private const val COD_PRUEBA = 900002
    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun intent(ctx: Context, id: Int, fecha: String, hora: String, pospuesto: Boolean, repeticion: Int) =
        Intent(ctx, AlarmaReceiver::class.java)
            .putExtra("id", id)
            .putExtra("fecha", fecha)
            .putExtra("hora", hora)
            .putExtra("pospuesto", pospuesto)
            .putExtra("repeticion", repeticion)

    /** Programa la próxima alarma de cada recordatorio. */
    fun programarTodo(ctx: Context) {
        Repo.cargar(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val ahora = LocalDateTime.now()
        for (r in Repo.recordatorios) {
            val sig = Repo.siguiente(r, ahora)
            if (sig == null) {
                cancelarPrincipal(ctx, r.id)
                continue
            }
            val hora = String.format(Locale.US, "%02d:%02d", sig.hour, sig.minute)
            val pi = PendingIntent.getBroadcast(
                ctx, r.id, intent(ctx, r.id, sig.toLocalDate().toString(), hora, false, 0), FLAGS
            )
            poner(am, sig.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pi)
        }
        programarKefir(ctx)
        programarPrevios(ctx)
    }

    private fun codigoPrevio(id: Int, i: Int) = 300000 + id * 8 + i

    /** Avisos antes de las citas médicas (por ejemplo, un día antes y dos horas antes). */
    fun programarPrevios(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val ahora = LocalDateTime.now()
        for (r in Repo.recordatorios) {
            val momento = if (r.salud == "cita" && r.activo) Repo.momentoCita(r) else null
            for (i in 0 until 8) {
                val min = r.previos.getOrNull(i)
                val t = if (momento != null && min != null) momento.minusMinutes(min.toLong()) else null
                if (t == null || !t.isAfter(ahora)) {
                    cancelarCodigo(ctx, codigoPrevio(r.id, i))
                    continue
                }
                val pi = PendingIntent.getBroadcast(
                    ctx, codigoPrevio(r.id, i),
                    Intent(ctx, AlarmaReceiver::class.java)
                        .putExtra("especial", "previo")
                        .putExtra("id", r.id)
                        .putExtra("minutos", min ?: 0),
                    FLAGS
                )
                poner(am, t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pi)
            }
        }
    }

    /** Aviso de kéfir listo, 24 h después de hacerlo. */
    fun programarKefir(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val listo = Repo.ultimoKefir()?.plusHours(24)
        if (!Repo.kefirAviso || listo == null || !listo.isAfter(LocalDateTime.now())) {
            cancelarCodigo(ctx, COD_KEFIR)
            return
        }
        val pi = PendingIntent.getBroadcast(
            ctx, COD_KEFIR, Intent(ctx, AlarmaReceiver::class.java).putExtra("especial", "kefir"), FLAGS
        )
        poner(am, listo.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pi)
    }

    /** Aviso de prueba por el camino real, dentro de unos segundos. */
    fun probar(ctx: Context, segundos: Int) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(
            ctx, COD_PRUEBA, Intent(ctx, AlarmaReceiver::class.java).putExtra("especial", "prueba"), FLAGS
        )
        poner(am, System.currentTimeMillis() + segundos * 1000L, pi)
    }

    private fun cancelarCodigo(ctx: Context, codigo: Int) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(
            ctx, codigo, Intent(ctx, AlarmaReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    private fun cancelarPrincipal(ctx: Context, id: Int) = cancelarCodigo(ctx, id)

    fun cancelarInsistir(ctx: Context, id: Int) = cancelarCodigo(ctx, id + DESFASE_POSPONER)

    fun cancelar(ctx: Context, id: Int) {
        cancelarPrincipal(ctx, id)
        cancelarInsistir(ctx, id)
        for (i in 0 until 8) cancelarCodigo(ctx, codigoPrevio(id, i))
    }

    /** Vuelve a avisar dentro de unos minutos (posponer o insistir). */
    fun posponer(ctx: Context, id: Int, fecha: String, hora: String, minutos: Int, repeticion: Int = 0) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(
            ctx, id + DESFASE_POSPONER, intent(ctx, id, fecha, hora, true, repeticion), FLAGS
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
