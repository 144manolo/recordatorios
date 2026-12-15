package com.manolo.recordatorios

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import java.time.LocalDate

/** Salta cuando llega la hora de un recordatorio. */
class AlarmaReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Repo.cargar(ctx)
        val id = intent.getIntExtra("id", -1)
        val fecha = intent.getStringExtra("fecha") ?: LocalDate.now().toString()
        val hora = intent.getStringExtra("hora") ?: ""
        val pospuesto = intent.getBooleanExtra("pospuesto", false)
        val repeticion = intent.getIntExtra("repeticion", 0)

        if (!pospuesto) Alarmas.programarTodo(ctx)

        val r = Repo.recordatorios.find { it.id == id } ?: return
        if (!r.activo || Repo.estaHecho(clave(id, fecha, hora))) return

        Notif.mostrar(ctx, r, fecha, hora)
        if (r.insistir && repeticion < 6) {
            Alarmas.posponer(ctx, id, fecha, hora, 10, repeticion + 1)
        }

        // Sonido o voz: se deja como mucho 9 segundos.
        val pendiente = goAsync()
        val manejador = Handler(Looper.getMainLooper())
        var terminado = false
        val fin: () -> Unit = {
            if (!terminado) {
                terminado = true
                Sonido.parar()
                pendiente.finish()
            }
        }
        manejador.postDelayed({ fin() }, 9000)
        Sonido.reproducir(ctx, r) { manejador.post { fin() } }
    }
}

/** Botones de la notificación: Hecho y Posponer. */
class AccionReceiver : BroadcastReceiver() {
    companion object {
        const val HECHO = "com.manolo.recordatorios.HECHO"
        const val POSPONER = "com.manolo.recordatorios.POSPONER"
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        Repo.cargar(ctx)
        val clave = intent.getStringExtra("clave") ?: return
        when (intent.action) {
            HECHO -> {
                Sonido.parar()
                Repo.marcar(ctx, clave, true)
            }
            POSPONER -> {
                Sonido.parar()
                Notif.cancelar(ctx, clave)
                Alarmas.posponer(
                    ctx,
                    intent.getIntExtra("id", -1),
                    intent.getStringExtra("fecha") ?: LocalDate.now().toString(),
                    intent.getStringExtra("hora") ?: "",
                    Repo.ajustes.posponerMin
                )
            }
        }
    }
}

/** Al encender el móvil, actualizar la app o cambiar la hora, se reprograman las alarmas. */
class ArranqueReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Repo.cargar(ctx)
        Alarmas.programarTodo(ctx)
    }
}
