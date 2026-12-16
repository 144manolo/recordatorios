package com.manolo.recordatorios

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat

/** Muestra el aviso y hace sonar el sonido o la voz. */
object Aviso {
    fun lanzar(ctx: Context, nid: Int, n: Notification, voz: String?, sonido: String?) {
        val i = Intent(ctx, AvisoService::class.java)
            .putExtra("nid", nid)
            .putExtra("notif", n)
            .putExtra("voz", voz)
            .putExtra("sonido", sonido)
        try {
            ContextCompat.startForegroundService(ctx, i)
        } catch (e: Exception) {
            // Si el sistema no deja arrancar el servicio, al menos se muestra y se intenta sonar.
            try {
                NotificationManagerCompat.from(ctx).notify(nid, n)
            } catch (e2: SecurityException) {
                // Sin permiso de notificaciones.
            }
            Sonido.reproducirAviso(ctx, voz, sonido) {}
        }
    }

    fun parar(ctx: Context) {
        Sonido.parar()
        ctx.stopService(Intent(ctx, AvisoService::class.java))
    }
}

/**
 * Servicio corto en primer plano: así Android deja sonar el aviso
 * aunque la app esté cerrada y la pantalla apagada.
 */
class AvisoService : Service() {
    private val manejador = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val i = intent ?: run {
            stopSelf()
            return START_NOT_STICKY
        }
        Repo.cargar(this)
        val nid = i.getIntExtra("nid", 1)
        val n = IntentCompat.getParcelableExtra(i, "notif", Notification::class.java)
        if (n == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(nid, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(nid, n)
            }
        } catch (e: Exception) {
            try {
                NotificationManagerCompat.from(this).notify(nid, n)
            } catch (e2: SecurityException) {
                // Sin permiso de notificaciones.
            }
        }
        manejador.removeCallbacksAndMessages(null)
        Sonido.reproducirAviso(this, i.getStringExtra("voz"), i.getStringExtra("sonido")) {
            manejador.post { terminar() }
        }
        // Como mucho 30 segundos sonando.
        manejador.postDelayed({ terminar() }, 30_000)
        return START_NOT_STICKY
    }

    private fun terminar() {
        manejador.removeCallbacksAndMessages(null)
        Sonido.parar()
        // La notificación se queda en la barra con sus botones.
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    override fun onDestroy() {
        manejador.removeCallbacksAndMessages(null)
        Sonido.parar()
        super.onDestroy()
    }
}
