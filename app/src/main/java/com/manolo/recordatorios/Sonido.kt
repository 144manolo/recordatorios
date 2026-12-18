package com.manolo.recordatorios

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import java.io.File

/** Reproduce el sonido o la nota de voz de un aviso. */
object Sonido {
    private var player: MediaPlayer? = null

    /** Sonido de un aviso: la voz grabada si la hay; si no, el sonido elegido o el normal. */
    fun reproducirAviso(ctx: Context, voz: String?, sonido: String?, alTerminar: () -> Unit) {
        val uso = if (Repo.ajustes.alarma) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION
        val v = voz?.takeIf { Repo.ajustes.voces && File(it).exists() }
        if (v != null) {
            iniciar(uso, AudioAttributes.CONTENT_TYPE_SPEECH, alTerminar) { it.setDataSource(v) }
            return
        }
        val elegido = (sonido ?: Repo.ajustes.sonido)?.let { runCatching { Uri.parse(it) }.getOrNull() }
        val uri = elegido ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        if (uri == null) {
            alTerminar()
            return
        }
        iniciar(uso, AudioAttributes.CONTENT_TYPE_SONIFICATION, alTerminar) { it.setDataSource(ctx, uri) }
    }

    /** Para escuchar en la app. */
    fun escucharArchivo(ruta: String, alTerminar: () -> Unit = {}) =
        iniciar(AudioAttributes.USAGE_MEDIA, AudioAttributes.CONTENT_TYPE_SPEECH, alTerminar) { it.setDataSource(ruta) }

    fun escucharUri(ctx: Context, uriTexto: String?, alTerminar: () -> Unit = {}) {
        val uri = uriTexto?.let { runCatching { Uri.parse(it) }.getOrNull() }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        if (uri == null) {
            alTerminar()
            return
        }
        iniciar(AudioAttributes.USAGE_MEDIA, AudioAttributes.CONTENT_TYPE_SONIFICATION, alTerminar) { it.setDataSource(ctx, uri) }
    }

    private fun iniciar(uso: Int, contenido: Int, alTerminar: () -> Unit, fuente: (MediaPlayer) -> Unit) {
        parar()
        val mp = MediaPlayer()
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(uso)
                    .setContentType(contenido)
                    .build()
            )
            fuente(mp)
            mp.setOnCompletionListener { m ->
                m.release()
                if (player === m) player = null
                alTerminar()
            }
            mp.prepare()
            mp.start()
            player = mp
        } catch (e: Exception) {
            mp.release()
            alTerminar()
        }
    }

    fun parar() {
        val p = player ?: return
        player = null
        try {
            p.stop()
        } catch (e: Exception) {
            // Ya estaba parado.
        }
        p.release()
    }

    fun duracionMs(ruta: String): Int {
        val m = MediaMetadataRetriever()
        return try {
            m.setDataSource(ruta)
            m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toIntOrNull() ?: 0
        } catch (e: Exception) {
            0
        } finally {
            try {
                m.release()
            } catch (e: Exception) {
                // Nada.
            }
        }
    }

    fun nombre(ctx: Context, uriTexto: String?): String {
        if (uriTexto == null) return "Sonido normal del móvil"
        return runCatching {
            RingtoneManager.getRingtone(ctx, Uri.parse(uriTexto))?.getTitle(ctx)
        }.getOrNull() ?: "Sonido elegido"
    }
}

/** Graba notas de voz cortas (máximo 10 segundos). */
class Grabadora(private val ctx: Context) {
    private var rec: MediaRecorder? = null
    var archivo: File? = null
        private set

    @Suppress("DEPRECATION")
    private fun nuevo(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else MediaRecorder()

    fun empezar(alLlegarAlMaximo: () -> Unit): Boolean {
        parar()
        val dir = File(ctx.filesDir, "voces").apply { mkdirs() }
        val f = File(dir, "voz_${System.currentTimeMillis()}.m4a")
        val r = nuevo()
        return try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44100)
            r.setAudioEncodingBitRate(96000)
            r.setMaxDuration(10_000)
            r.setOutputFile(f.absolutePath)
            r.setOnInfoListener { _, que, _ ->
                if (que == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) alLlegarAlMaximo()
            }
            r.prepare()
            r.start()
            rec = r
            archivo = f
            true
        } catch (e: Exception) {
            r.release()
            f.delete()
            false
        }
    }

    fun parar() {
        val r = rec ?: return
        rec = null
        try {
            r.stop()
        } catch (e: Exception) {
            archivo?.delete()
            archivo = null
        }
        r.release()
    }

    val grabando: Boolean get() = rec != null
}
