package com.manolo.recordatorios

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object Notif {
    private const val CANAL_VIB = "avisos_vibracion"
    private const val CANAL_SIN = "avisos_sin_vibracion"
    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    /** Los canales no suenan: el sonido o la voz los pone el servicio de aviso. */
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

    private fun canal() = if (Repo.ajustes.vibracion) CANAL_VIB else CANAL_SIN

    private fun abrirApp(ctx: Context, codigo: Int) = PendingIntent.getActivity(
        ctx, codigo,
        Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        FLAGS
    )

    /** Crea la notificación de un recordatorio. Devuelve su número y la notificación. */
    fun construir(ctx: Context, r: Recordatorio, fecha: String, hora: String): Pair<Int, Notification> {
        crearCanales(ctx)
        val clave = clave(r.id, fecha, hora)
        val nid = clave.hashCode()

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
        if (r.dosis.isNotBlank()) extras.add(r.dosis)
        if (r.lugar.isNotBlank()) extras.add(r.lugar)
        if (r.categoria.isNotBlank() && r.categoria != "Otra" && r.salud == null) extras.add(r.categoria)
        if (r.adjuntos.isNotEmpty()) extras.add(if (r.adjuntos.size == 1) "1 adjunto" else "${r.adjuntos.size} adjuntos")
        if (r.notas.isNotBlank()) extras.add(r.notas)
        val texto = extras.joinToString(" · ")

        val builder = NotificationCompat.Builder(ctx, canal())
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(r.titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setColor(0xFF2F5BEA.toInt())
            .setContentIntent(abrirApp(ctx, nid))
            .setAutoCancel(true)
        if (r.id > 0) {
            builder.addAction(0, "✔ Hecho", hecho)
            builder.addAction(0, "Posponer ${Repo.ajustes.posponerMin} min", posponer)
        }
        return nid to builder.build()
    }

    fun textoAntelacion(min: Int): String = when {
        min >= 1440 && min % 1440 == 0 -> if (min == 1440) "mañana" else "dentro de ${min / 1440} días"
        min >= 60 && min % 60 == 0 -> if (min == 60) "dentro de 1 hora" else "dentro de ${min / 60} horas"
        else -> "dentro de $min minutos"
    }

    /** Aviso antes de una cita médica. */
    fun previo(ctx: Context, r: Recordatorio, min: Int): Pair<Int, Notification> {
        crearCanales(ctx)
        val nid = 500000 + r.id * 8 + r.previos.indexOf(min).coerceAtLeast(0)
        val hora = r.horas.minOrNull() ?: ""
        val texto = listOf("A las $hora", r.lugar).filter { it.isNotBlank() }.joinToString(" · ")
        val n = NotificationCompat.Builder(ctx, canal())
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("Cita " + textoAntelacion(min) + ": " + r.titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto + (if (r.adjuntos.isNotEmpty()) "\nTienes ${r.adjuntos.size} documento(s) en la app." else "")))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setColor(0xFF3DFFA2.toInt())
            .setContentIntent(abrirApp(ctx, nid))
            .setAutoCancel(true)
            .build()
        return nid to n
    }

    fun kefir(ctx: Context, hecho: LocalDateTime?): Pair<Int, Notification> {
        crearCanales(ctx)
        val nid = 777001
        val texto = if (hecho == null) "Tu kéfir ya lleva 24 horas."
        else "Lo hiciste " + etiquetaDia(hecho.toLocalDate()).lowercase(ES) +
            " a las " + hecho.format(DateTimeFormatter.ofPattern("HH:mm")) + ". Ya han pasado 24 horas."
        val n = NotificationCompat.Builder(ctx, canal())
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("El kéfir está listo")
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setColor(0xFF8B6B3D.toInt())
            .setContentIntent(abrirApp(ctx, nid))
            .setAutoCancel(true)
            .build()
        return nid to n
    }

    fun cancelar(ctx: Context, clave: String) {
        NotificationManagerCompat.from(ctx).cancel(clave.hashCode())
    }

    /** Aviso de prueba inmediato, con sonido, por el mismo camino que los de verdad. */
    fun prueba(ctx: Context) {
        val (nid, n) = construirPrueba(ctx)
        Aviso.lanzar(ctx, nid, n, null, null)
    }

    fun construirPrueba(ctx: Context): Pair<Int, Notification> {
        val ahora = LocalTime.now()
        return construir(
            ctx,
            Recordatorio(id = -1, titulo = "Prueba de aviso", notas = "Así sonarán tus recordatorios."),
            LocalDate.now().toString(),
            String.format(Locale.US, "%02d:%02d", ahora.hour, ahora.minute)
        )
    }
}
