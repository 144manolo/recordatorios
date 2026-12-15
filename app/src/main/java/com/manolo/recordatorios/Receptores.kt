package com.manolo.recordatorios

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate

/** Salta cuando llega la hora de un recordatorio. */
class AlarmaReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Repo.cargar(ctx)
        val id = intent.getIntExtra("id", -1)
        val fecha = intent.getStringExtra("fecha") ?: LocalDate.now().toString()
        val hora = intent.getStringExtra("hora") ?: ""
        val r = Repo.recordatorios.find { it.id == id }
        if (r != null && r.activo && !Repo.estaHecho(clave(id, fecha, hora))) {
            Notif.mostrar(ctx, r, fecha, hora)
        }
        if (!intent.getBooleanExtra("pospuesto", false)) {
            Alarmas.programarTodo(ctx)
        }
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
            HECHO -> Repo.marcar(ctx, clave, true)
            POSPONER -> {
                Notif.cancelar(ctx, clave)
                Alarmas.posponer(
                    ctx,
                    intent.getIntExtra("id", -1),
                    intent.getStringExtra("fecha") ?: LocalDate.now().toString(),
                    intent.getStringExtra("hora") ?: "",
                    10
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
