package com.manolo.recordatorios

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

object Notif {
    private const val CANAL = "recordatorios"
    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    fun crearCanal(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val canal = NotificationChannel(CANAL, "Recordatorios", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Avisos de tus recordatorios"
            enableVibration(true)
        }
        nm.createNotificationChannel(canal)
    }

    fun mostrar(ctx: Context, r: Recordatorio, fecha: String, hora: String) {
        crearCanal(ctx)
        val clave = clave(r.id, fecha, hora)
        val nid = clave.hashCode()

        val abrir = PendingIntent.getActivity(
            ctx, nid,
            Intent(ctx, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            FLAGS
        )
        val hecho = PendingIntent.getBroadcast(
            ctx, nid,
            Intent(ctx, AccionReceiver::class.java)
                .setAction(AccionReceiver.HECHO)
                .putExtra("clave", clave),
            FLAGS
        )
        val posponer = PendingIntent.getBroadcast(
            ctx, nid + 1,
            Intent(ctx, AccionReceiver::class.java)
                .setAction(AccionReceiver.POSPONER)
                .putExtra("clave", clave)
                .putExtra("id", r.id)
                .putExtra("fecha", fecha)
                .putExtra("hora", hora),
            FLAGS
        )

        val texto = listOf(hora, r.categoria, r.notas).filter { it.isNotBlank() }.joinToString(" · ")
        val builder = NotificationCompat.Builder(ctx, CANAL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(r.titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(abrir)
            .setAutoCancel(true)
        if (r.id > 0) {
            builder.addAction(0, "✔ Hecho", hecho)
            builder.addAction(0, "Posponer 10 min", posponer)
        }
        try {
            NotificationManagerCompat.from(ctx).notify(nid, builder.build())
        } catch (e: SecurityException) {
            // Sin permiso de notificaciones.
        }
    }

    fun cancelar(ctx: Context, clave: String) {
        NotificationManagerCompat.from(ctx).cancel(clave.hashCode())
    }

    fun prueba(ctx: Context) {
        val ahora = LocalTime.now()
        mostrar(
            ctx,
            Recordatorio(id = -1, titulo = "Prueba de aviso", notas = "Si ves esto, las notificaciones funcionan."),
            LocalDate.now().toString(),
            String.format(Locale.US, "%02d:%02d", ahora.hour, ahora.minute)
        )
    }
}
