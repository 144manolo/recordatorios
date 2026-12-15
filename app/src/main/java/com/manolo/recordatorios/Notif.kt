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
    private const val CANAL_VIB = "avisos_vibracion"
    private const val CANAL_SIN = "avisos_sin_vibracion"
    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    /** Los canales no suenan: el sonido o la voz los pone la app, así cada recordatorio puede tener el suyo. */
    fun crearCanales(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        nm.deleteNotificationChannel("recordatorios")
        val vib = NotificationChannel(CANAL_VIB, "Avisos con vibración", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Avisos de tus recordatorios"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 400, 200, 400)
        }
        val sin = NotificationChannel(CANAL_SIN, "Avisos sin vibración", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Avisos de tus recordatorios"
            setSound(null, null)
            enableVibration(false)
        }
        nm.createNotificationChannels(listOf(vib, sin))
    }

    fun mostrar(ctx: Context, r: Recordatorio, fecha: String, hora: String) {
        crearCanales(ctx)
        val clave = clave(r.id, fecha, hora)
        val nid = clave.hashCode()
        val canal = if (Repo.ajustes.vibracion) CANAL_VIB else CANAL_SIN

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

        val extras = mutableListOf(hora)
        if (r.categoria.isNotBlank() && r.categoria != "Otra") extras.add(r.categoria)
        if (r.adjuntos.isNotEmpty()) extras.add(if (r.adjuntos.size == 1) "1 adjunto" else "${r.adjuntos.size} adjuntos")
        if (r.notas.isNotBlank()) extras.add(r.notas)
        val texto = extras.joinToString(" · ")

        val builder = NotificationCompat.Builder(ctx, canal)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(r.titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setColor(0xFF2F5BEA.toInt())
            .setContentIntent(abrir)
            .setAutoCancel(true)
        if (r.id > 0) {
            builder.addAction(0, "✔ Hecho", hecho)
            builder.addAction(0, "Posponer ${Repo.ajustes.posponerMin} min", posponer)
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
        Sonido.reproducir(ctx, null)
    }
}
