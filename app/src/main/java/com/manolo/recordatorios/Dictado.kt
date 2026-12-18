package com.manolo.recordatorios

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlin.math.sin

private enum class Estado { PREPARADO, ESCUCHANDO, LISTO, ERROR }

/** Crear un recordatorio hablando. */
@Composable
fun PantallaDictado(onCerrar: () -> Unit, onEditar: (Recordatorio) -> Unit) {
    val ctx = LocalContext.current
    var estado by remember { mutableStateOf(Estado.PREPARADO) }
    var texto by remember { mutableStateOf("") }
    var nivel by remember { mutableFloatStateOf(0f) }
    var mensaje by remember { mutableStateOf("") }
    val reconocedor = remember {
        if (SpeechRecognizer.isRecognitionAvailable(ctx)) SpeechRecognizer.createSpeechRecognizer(ctx) else null
    }
    DisposableEffect(Unit) { onDispose { reconocedor?.destroy() } }

    val peticion = remember {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "Di tu recordatorio")
    }

    // Si el móvil no tiene reconocedor integrado, se usa la ventana de Google.
    val ventanaGoogle = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val r = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (res.resultCode == Activity.RESULT_OK && r != null) {
            texto = r
            estado = Estado.LISTO
        } else {
            estado = Estado.ERROR
            mensaje = "No te he oído. Vuelve a intentarlo o escríbelo."
        }
    }

    fun escuchar() {
        texto = ""
        mensaje = ""
        if (reconocedor == null) {
            try {
                ventanaGoogle.launch(peticion)
                estado = Estado.ESCUCHANDO
            } catch (e: Exception) {
                estado = Estado.ERROR
                mensaje = "Este móvil no tiene reconocimiento de voz. Escribe la frase abajo."
            }
            return
        }
        reconocedor.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                estado = Estado.ESCUCHANDO
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                nivel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                nivel = 0f
            }

            override fun onError(error: Int) {
                nivel = 0f
                estado = if (texto.isNotBlank()) Estado.LISTO else Estado.ERROR
                if (texto.isBlank()) {
                    mensaje = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No te he entendido. Pulsa el micrófono y vuelve a probar."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Hace falta conexión para entenderte. Prueba otra vez."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Falta el permiso del micrófono."
                        else -> "No se pudo escuchar. Pulsa el micrófono para repetir."
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { texto = it }
                nivel = 0f
                estado = if (texto.isNotBlank()) Estado.LISTO else Estado.ERROR
                if (texto.isBlank()) mensaje = "No te he entendido. Pulsa el micrófono y vuelve a probar."
            }

            override fun onPartialResults(partialResults: Bundle?) {
                partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    ?.takeIf { it.isNotBlank() }?.let { texto = it }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        try {
            reconocedor.cancel()
            reconocedor.startListening(peticion)
            estado = Estado.ESCUCHANDO
        } catch (e: Exception) {
            estado = Estado.ERROR
            mensaje = "No se pudo empezar a escuchar."
        }
    }

    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) escuchar() else {
            estado = Estado.ERROR
            mensaje = "Sin permiso de micrófono no puedo escucharte. Puedes escribir la frase abajo."
        }
    }

    fun empezar() {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) escuchar()
        else permiso.launch(Manifest.permission.RECORD_AUDIO)
    }

    LaunchedEffect(Unit) { empezar() }

    val resultado = remember(texto) { if (texto.isBlank()) null else Interprete.interpretar(texto) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
    ) {
        Cabecera("Crear por voz", onAtras = {
            reconocedor?.cancel()
            onCerrar()
        }, iconoAtras = Ico.cerrar)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .padding(top = 20.dp)
                    .size(210.dp)
                    .clickable {
                        if (estado == Estado.ESCUCHANDO) reconocedor?.stopListening() else empezar()
                    },
                contentAlignment = Alignment.Center
            ) {
                OndaVoz(estado == Estado.ESCUCHANDO, nivel)
            }
            Etiqueta(
                when (estado) {
                    Estado.PREPARADO -> "Preparando…"
                    Estado.ESCUCHANDO -> "Escuchando… toca para terminar"
                    Estado.LISTO -> "Toca el círculo para repetir"
                    Estado.ERROR -> "Toca el círculo para repetir"
                },
                Modifier.padding(top = 6.dp), Col.rosaClaro
            )
            if (mensaje.isNotEmpty()) {
                Text(mensaje, color = Col.naranjaClaro, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
            }

            Etiqueta("Lo que has dicho · puedes corregirlo", Modifier
                .fillMaxWidth()
                .padding(top = 18.dp, bottom = 6.dp))
            CampoTexto(
                texto, { texto = it; if (estado != Estado.ESCUCHANDO) estado = Estado.LISTO },
                Modifier.fillMaxWidth(), pista = "«Recuérdame mañana a las diez llevar el coche a la ITV»",
                unaLinea = false
            )

            if (resultado != null) {
                Etiqueta("Lo que he entendido", Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 6.dp))
                Panel(Modifier.fillMaxWidth(), borde = Col.violeta, relleno = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                    for ((i, par) in resultado.entendido.withIndex()) {
                        Row(Modifier.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Etiqueta(par.first, Modifier.width(90.dp))
                            Text(
                                par.second, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                color = when (par.first) {
                                    "Hora" -> Col.naranja
                                    "Tipo" -> estiloTipo(resultado.rec.tipo).claro
                                    else -> Col.texto
                                }
                            )
                        }
                        if (i < resultado.entendido.size - 1) Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .border(1.dp, Col.borde)
                        )
                    }
                }
            }
            Text(
                "Ejemplos: «todos los días a las nueve tomar la pastilla», «los lunes y jueves a las ocho de la tarde sacar la basura», «beber agua cada hora desde las 9 hasta las 8 de la tarde», «el 24 de diciembre a las 21 cena de Nochebuena».",
                fontSize = 12.sp, color = Col.texto3, modifier = Modifier.padding(top = 12.dp)
            )
            Spacer(Modifier.height(16.dp))
        }
        Row(
            Modifier
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BotonNeon("Editar", Col.rosa, Modifier.weight(1f), alto = 54.dp, activo = resultado != null) {
                resultado?.let {
                    reconocedor?.cancel()
                    onEditar(it.rec)
                }
            }
            BotonNeon("Guardar", Col.rosa, Modifier.weight(1.4f), relleno = true, alto = 54.dp, activo = resultado != null) {
                resultado?.let {
                    reconocedor?.cancel()
                    Repo.guardar(ctx, it.rec)
                    Toast.makeText(ctx, "Guardado: ${it.rec.titulo}", Toast.LENGTH_SHORT).show()
                    onCerrar()
                }
            }
        }
    }
}

/** Círculo de neón con barras que se mueven con la voz. */
@Composable
private fun OndaVoz(escuchando: Boolean, nivel: Float) {
    val anim = rememberInfiniteTransition(label = "onda")
    val fase by anim.animateFloat(
        0f, 6.2832f,
        infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart), label = "fase"
    )
    Canvas(Modifier.size(210.dp)) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension / 2
        drawCircle(
            Col.rosa.copy(alpha = 0.3f), r - 2.dp.toPx(), c,
            style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 8.dp.toPx())))
        )
        drawCircle(Col.rosa.copy(alpha = 0.15f), r * 0.82f, c, style = Stroke(10.dp.toPx()))
        drawCircle(Col.rosa, r * 0.82f, c, style = Stroke(3.dp.toPx()))
        drawCircle(Col.panel, r * 0.66f, c)
        drawCircle(Col.naranja.copy(alpha = 0.5f), r * 0.66f, c, style = Stroke(1.dp.toPx()))
        val barras = 7
        val paso = 12.dp.toPx()
        for (i in 0 until barras) {
            val x = c.x + (i - barras / 2) * paso
            val base = if (escuchando) 0.25f + 0.75f * nivel else 0.15f
            val mov = if (escuchando) (0.55f + 0.45f * sin(fase + i * 0.9f)) else 1f
            val alto = r * 0.62f * base * mov + 6.dp.toPx()
            drawLine(
                Col.naranja.copy(alpha = 0.3f), Offset(x, c.y - alto / 2), Offset(x, c.y + alto / 2),
                strokeWidth = 9.dp.toPx(), cap = StrokeCap.Round
            )
            drawLine(
                Col.naranja, Offset(x, c.y - alto / 2), Offset(x, c.y + alto / 2),
                strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round
            )
        }
    }
}
