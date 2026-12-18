package com.manolo.recordatorios

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.io.File
import java.time.LocalDate

/** Salta cuando llega la hora de un recordatorio (o del kéfir, o de una prueba). */
class AlarmaReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Repo.cargar(ctx)

        when (intent.getStringExtra("especial")) {
            "kefir" -> {
                val (nid, n) = Notif.kefir(ctx, Repo.ultimoKefir())
                Aviso.lanzar(ctx, nid, n, null, null)
                return
            }
            "previo" -> {
                val r = Repo.recordatorios.find { it.id == intent.getIntExtra("id", -1) } ?: return
                if (!r.activo) return
                val (nid, n) = Notif.previo(ctx, r, intent.getIntExtra("minutos", 0))
                Aviso.lanzar(ctx, nid, n, r.voz?.takeIf { File(it).exists() }, r.sonido)
                return
            }
            "prueba" -> {
                val (nid, n) = Notif.construirPrueba(ctx)
                Aviso.lanzar(ctx, nid, n, null, null)
                return
            }
        }

        val id = intent.getIntExtra("id", -1)
        val fecha = intent.getStringExtra("fecha") ?: LocalDate.now().toString()
        val hora = intent.getStringExtra("hora") ?: ""
        val pospuesto = intent.getBooleanExtra("pospuesto", false)
        val repeticion = intent.getIntExtra("repeticion", 0)

        if (!pospuesto) Alarmas.programarTodo(ctx)

        val r = Repo.recordatorios.find { it.id == id } ?: return
        if (!r.activo || Repo.estaHecho(clave(id, fecha, hora))) return

        if (r.insistir && repeticion < 6) {
            Alarmas.posponer(ctx, id, fecha, hora, 10, repeticion + 1)
        }
        val (nid, n) = Notif.construir(ctx, r, fecha, hora)
        val voz = r.voz?.takeIf { File(it).exists() }
        Aviso.lanzar(ctx, nid, n, voz, r.sonido)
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
        Aviso.parar(ctx)
        when (intent.action) {
            HECHO -> Repo.marcar(ctx, clave, true)
            POSPONER -> {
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
