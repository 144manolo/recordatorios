package com.manolo.recordatorios

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** 1250 → "1,25"; 2000 → "2,0" */
fun litros(ml: Int): String {
    val l = ml / 1000f
    return if (ml % 100 == 0) String.format(ES, "%.1f", l) else String.format(ES, "%.2f", l)
}

private val HORA = DateTimeFormatter.ofPattern("HH:mm")

// ======================= INICIO =======================

@Composable
fun MosaicoAgua(modifier: Modifier, onClick: () -> Unit) {
    val v = Repo.version
    val hoy = LocalDate.now()
    val ml = remember(v) { Repo.aguaDe(hoy) }
    val objetivo = remember(v) { Repo.objetivoAgua(hoy) }
    Panel(modifier, borde = Col.cian, corte = 12.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AnilloNeon(ml.toFloat() / objetivo, 58.dp, listOf(Col.cian, Col.cianClaro), Color(0xFF11303A), grosor = 6.dp) {
                Dibujo("agua", 24.dp)
            }
            Column {
                Etiqueta("Agua", color = Col.cianClaro)
                Text(
                    "${litros(ml)} L", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Col.texto,
                    style = androidx.compose.ui.text.TextStyle(shadow = brillo(Col.cian))
                )
                Text("de ${litros(objetivo)} L", fontSize = 12.sp, color = Col.texto2)
            }
        }
    }
}

@Composable
fun FranjaKefir(modifier: Modifier, onClick: () -> Unit) {
    val v = Repo.version
    val ultimo = remember(v) { Repo.ultimoKefir() }
    val texto = when {
        ultimo == null -> "Toca para apuntar cuándo lo haces"
        else -> "Hecho " + etiquetaDia(ultimo.toLocalDate()).lowercase(ES) + " " + ultimo.format(HORA) +
            " · listo " + etiquetaDia(ultimo.plusHours(24).toLocalDate()).lowercase(ES) + " " + ultimo.format(HORA)
    }
    Panel(modifier.fillMaxWidth(), borde = Col.crema, corte = 12.dp, onClick = onClick, relleno = androidx.compose.foundation.layout.PaddingValues(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ImagenKefir(Repo.kefirFoto, 44.dp)
            Column(Modifier.weight(1f)) {
                Etiqueta("Kéfir", color = Col.crema)
                Text(texto, fontSize = 14.sp, color = Col.texto)
            }
            Text(
                "APUNTAR", color = Col.crema, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
                modifier = Modifier
                    .border(1.dp, Col.crema, RectangleShape)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}

// ======================= AGUA =======================

@Composable
fun PantallaAgua(volver: () -> Unit) {
    val ctx = LocalContext.current
    val v = Repo.version
    val hoy = LocalDate.now()
    var dia by remember { mutableStateOf(hoy) }
    val guardado = remember(v, dia) { Repo.aguaDe(dia) }
    var ml by remember(guardado, dia) { mutableFloatStateOf(guardado.toFloat()) }
    val objetivo = remember(v, dia) { Repo.objetivoAgua(dia) }
    var pesoTexto by remember { mutableStateOf(if (Repo.peso > 0) Repo.peso.toString() else "") }
    val mlEntero = ml.roundToInt()

    fun guardar(nuevo: Int) {
        val n = nuevo.coerceIn(0, 5000)
        ml = n.toFloat()
        Repo.ponerAgua(ctx, dia, n)
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Cabecera("Agua", onAtras = volver, color = Col.cian)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // --- Día ---
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                BotonCuadro(Ico.atras, "Día anterior", Col.cian) { dia = dia.minusDays(1) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Etiqueta(if (dia == hoy) "Hoy" else "Apuntando otro día", color = if (dia == hoy) Col.cianClaro else Col.naranjaClaro)
                    Text(fechaLarga(dia), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Col.texto)
                }
                if (dia.isBefore(hoy)) BotonCuadro(Ico.adelante, "Día siguiente", Col.cian) { dia = dia.plusDays(1) }
                else Spacer(Modifier.width(44.dp))
            }

            // --- Anillo ---
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AnilloNeon(mlEntero.toFloat() / objetivo, 200.dp, listOf(Col.cian, Col.cianClaro), Color(0xFF11303A), grosor = 14.dp) {
                    Dibujo("agua", 34.dp)
                    TextoBrillo("${litros(mlEntero)} L", Col.texto, 38.sp)
                    Text("de ${litros(objetivo)} L", fontSize = 13.sp, color = Col.texto2)
                    val falta = objetivo - mlEntero
                    Text(
                        if (falta <= 0) "¡objetivo cumplido!" else (if (dia == hoy) "faltan " else "faltaron ") + litros(falta) + " L",
                        fontSize = 13.sp, color = if (falta <= 0) Col.verde else Col.cianClaro
                    )
                }
            }

            Slider(
                value = ml,
                onValueChange = { ml = ((it / 50f).roundToInt() * 50).toFloat() },
                onValueChangeFinished = { Repo.ponerAgua(ctx, dia, ml.roundToInt()) },
                valueRange = 0f..5000f,
                colors = SliderDefaults.colors(
                    thumbColor = Col.cian, activeTrackColor = Col.cian, inactiveTrackColor = Color(0xFF1B2C33)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth()) {
                for (t in listOf("0", "1", "2", "3", "4", "5 L")) {
                    Text(t, fontSize = 12.sp, color = Col.texto2, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonNeon("+ Vaso", Col.cian, Modifier.weight(1f)) { guardar(mlEntero + 250) }
                BotonNeon("+ Botella", Col.cian, Modifier.weight(1f)) { guardar(mlEntero + 500) }
                BotonNeon("− 250", Col.texto2, Modifier.weight(0.8f)) { guardar(mlEntero - 250) }
            }
            Text("Vaso = 250 ml · Botella = 500 ml", fontSize = 12.sp, color = Col.texto3)

            // --- Medias y gráfica ---
            val media7 = remember(v) { Repo.mediaAgua(hoy, 7) }
            val media30 = remember(v) { Repo.mediaAgua(hoy, 30) }
            val cumplidos = remember(v) { Repo.diasCumplidos(hoy, 7) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Dato("${litros(media7)} L", "media 7 días", Col.cian, Modifier.weight(1f))
                Dato("${litros(media30)} L", "media 30 días", Col.cian, Modifier.weight(1f))
                Dato("$cumplidos/7", "cumplidos", Col.verde, Modifier.weight(1f))
            }
            Grafica7Dias(hoy, dia, v) { dia = it }
            Text("Toca una barra para corregir ese día. Verde: objetivo cumplido.", fontSize = 12.sp, color = Col.texto3)

            // --- Cantidad saludable ---
            Panel(Modifier.fillMaxWidth(), borde = Col.cian) {
                Etiqueta("Tu cantidad saludable", color = Col.cianClaro)
                Text(
                    "Unos 35 ml por kilo de peso (entre 1,5 y 4 L). Sin peso se toman 2 L. Los días de deporte o calor, medio litro más.",
                    fontSize = 13.sp, color = Col.texto2, modifier = Modifier.padding(top = 6.dp)
                )
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Tu peso", fontSize = 15.sp, color = Col.texto, modifier = Modifier.weight(1f))
                    CampoTexto(
                        pesoTexto,
                        { t ->
                            pesoTexto = t.filter { it.isDigit() }.take(3)
                            val kg = pesoTexto.toIntOrNull()
                            if (kg == null) Repo.ponerPeso(ctx, 0) else if (kg in 30..250) Repo.ponerPeso(ctx, kg)
                        },
                        Modifier.width(120.dp), color = Col.cian, numerico = true, sufijo = "kg"
                    )
                }
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Deporte o calor ese día", fontSize = 15.sp, color = Col.texto)
                        Text("+0,5 L al objetivo", fontSize = 12.sp, color = Col.texto2)
                    }
                    Interruptor(Repo.hayDeporte(dia), Col.cian) { Repo.ponerDeporte(ctx, dia, it) }
                }
                Text(
                    "Cifra orientativa. Si tu médico te ha indicado otra cantidad, sigue la suya.",
                    fontSize = 12.sp, color = Col.texto3, modifier = Modifier.padding(top = 6.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
        }
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun Dato(valor: String, texto: String, color: Color, modifier: Modifier) {
    Column(
        modifier
            .background(Col.panel)
            .border(1.dp, Col.borde, RectangleShape)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(valor, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = color)
        Etiqueta(texto)
    }
}

@Composable
private fun Grafica7Dias(hoy: LocalDate, elegido: LocalDate, version: Int, onElegir: (LocalDate) -> Unit) {
    val dias = remember(version) {
        (6 downTo 0).map { i ->
            val d = hoy.minusDays(i.toLong())
            Triple(d, Repo.aguaDe(d), Repo.objetivoAgua(d))
        }
    }
    val maximo = maxOf(dias.maxOf { it.second }, dias.maxOf { it.third }, 1)
    Row(
        Modifier
            .fillMaxWidth()
            .height(130.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        for ((d, cantidad, objetivo) in dias) {
            val cumplido = cantidad > 0 && cantidad >= objetivo
            val color = if (cumplido) Col.verde else Col.cian
            Column(
                Modifier
                    .weight(1f)
                    .clickable { onElegir(d) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(if (cantidad > 0) litros(cantidad) else "", fontSize = 10.sp, color = Col.texto2)
                Box(
                    Modifier
                        .padding(top = 2.dp)
                        .fillMaxWidth()
                        .height((90f * cantidad / maximo).dp.coerceAtLeast(3.dp))
                        .shadow(6.dp, RectangleShape, ambientColor = color, spotColor = color)
                        .background(color)
                        .then(if (d == elegido) Modifier.border(2.dp, Col.naranjaClaro, RectangleShape) else Modifier)
                )
                Text(
                    NOMBRES_DIAS[d.dayOfWeek.value - 1], fontSize = 12.sp,
                    fontWeight = if (d == elegido) FontWeight.Bold else FontWeight.Normal,
                    color = if (d == elegido) Col.naranjaClaro else Col.texto2,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

// ======================= KÉFIR =======================

fun cargarImagen(ctx: Context, uriTexto: String, max: Int = 400): ImageBitmap? = try {
    val uri = Uri.parse(uriTexto)
    val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, medidas) }
    var escala = 1
    while (medidas.outWidth / escala > max * 2 || medidas.outHeight / escala > max * 2) escala *= 2
    val opciones = BitmapFactory.Options().apply { inSampleSize = escala }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }?.asImageBitmap()
} catch (e: Exception) {
    null
}

/** La foto del kéfir si la hay; si no, el tarro dibujado. */
@Composable
fun ImagenKefir(foto: String?, tam: Dp) {
    val ctx = LocalContext.current
    val imagen = remember(foto) { foto?.let { cargarImagen(ctx, it) } }
    if (imagen != null) {
        Image(
            bitmap = imagen, contentDescription = "Foto del kéfir", contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(tam)
                .clip(cortado(tam / 5))
                .border(1.dp, Col.crema, cortado(tam / 5))
        )
    } else {
        CuadroDibujo("kefir", Col.crema, tam)
    }
}

@Composable
fun DialogoKefir(onCerrar: () -> Unit) {
    val ctx = LocalContext.current
    val v = Repo.version
    val ahora = LocalTime.now().withSecond(0).withNano(0)
    var hora by remember { mutableStateOf(ahora) }
    var diaElegido by remember { mutableStateOf(LocalDate.now()) }
    val historial = remember(v) { Repo.historialKefir().take(5) }
    val ultimo = historial.firstOrNull()

    val elegirFoto = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) {
                // Se intenta igualmente.
            }
            Repo.ponerKefirFoto(ctx, uri.toString())
        }
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        shape = cortado(16.dp),
        title = { Text("KÉFIR", letterSpacing = 3.sp, color = Col.crema) },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ImagenKefir(Repo.kefirFoto, 110.dp)
                Text(
                    if (Repo.kefirFoto == null) "Poner mi foto" else "Cambiar foto",
                    color = Col.crema, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier
                        .clickable { elegirFoto.launch(arrayOf("image/*")) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                if (ultimo != null) {
                    val listo = ultimo.plusHours(24)
                    Text(
                        "Último: " + etiquetaDia(ultimo.toLocalDate()).lowercase(ES) + " a las " + ultimo.format(HORA) +
                            "\nListo " + etiquetaDia(listo.toLocalDate()).lowercase(ES) + " a las " + listo.format(HORA),
                        textAlign = TextAlign.Center, fontSize = 14.sp, color = Col.texto
                    )
                }
                Etiqueta("¿Qué día lo hiciste?", color = Col.crema)
                val hoyK = LocalDate.now()
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Opcion("Hoy", diaElegido == hoyK, Col.crema, Modifier.weight(1f)) { diaElegido = hoyK }
                    Opcion("Ayer", diaElegido == hoyK.minusDays(1), Col.crema, Modifier.weight(1f)) { diaElegido = hoyK.minusDays(1) }
                    val otro = diaElegido.isBefore(hoyK.minusDays(1))
                    Opcion(
                        if (otro) diaElegido.format(DateTimeFormatter.ofPattern("d MMM", ES)) else "Otro día",
                        otro, Col.crema, Modifier.weight(1.2f)
                    ) {
                        elegirFecha(ctx, diaElegido.toString()) { f ->
                            val d = LocalDate.parse(f)
                            diaElegido = if (d.isAfter(hoyK)) hoyK else d
                        }
                    }
                }
                Etiqueta("¿A qué hora?", color = Col.crema)
                BotonNeon(hora.format(HORA), Col.crema, Modifier.fillMaxWidth(), icono = Ico.reloj) {
                    TimePickerDialog(ctx, android.R.style.Theme_Material_Dialog_Alert, { _, h, m -> hora = LocalTime.of(h, m) }, hora.hour, hora.minute, true).show()
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Avisarme a las 24 horas", fontSize = 14.sp, color = Col.texto, modifier = Modifier.weight(1f))
                    Interruptor(Repo.kefirAviso, Col.crema) { Repo.ponerKefirAviso(ctx, it) }
                }
                if (historial.isNotEmpty()) {
                    Etiqueta("Últimas veces")
                    for (h in historial) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                etiquetaDia(h.toLocalDate()) + " · " + h.format(HORA),
                                fontSize = 14.sp, color = Col.texto, modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Ico.papelera, contentDescription = "Borrar", tint = Col.rojo,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable { Repo.borrarKefir(ctx, h) }
                                    .padding(7.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val dia = diaElegido
                val momento = LocalDateTime.of(dia, hora)
                Repo.apuntarKefir(ctx, momento)
                val aviso = if (Repo.kefirAviso && momento.plusHours(24).isAfter(LocalDateTime.now())) " Te aviso " + etiquetaDia(momento.plusHours(24).toLocalDate()).lowercase(ES) +
                    " a las " + hora.format(HORA) + "." else ""
                Toast.makeText(ctx, "Apuntado: kéfir " + etiquetaDia(dia).lowercase(ES) + " a las ${hora.format(HORA)}.$aviso", Toast.LENGTH_LONG).show()
                onCerrar()
            }) { Text("APUNTAR", fontWeight = FontWeight.Bold, color = Col.crema, letterSpacing = 1.sp) }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("CERRAR", color = Col.texto2, letterSpacing = 1.sp) } }
    )
}
