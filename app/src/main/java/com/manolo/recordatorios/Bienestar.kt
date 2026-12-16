package com.manolo.recordatorios

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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

private val AGUA_FONDO = Color(0xFF0369A1)
private val AGUA_FUERTE = Color(0xFF0284C7)
private val AGUA_CLARO = Color(0xFFE0F2FE)
private val AGUA_TEXTO = Color(0xFF075985)
private val KEFIR_FONDO = Color(0xFFF3EDE2)
private val KEFIR_FUERTE = Color(0xFF8B6B3D)
private val KEFIR_TEXTO = Color(0xFF5B4524)

/** 1250 → "1,25"; 2000 → "2,0" */
fun litros(ml: Int): String {
    val l = ml / 1000f
    return if (ml % 100 == 0) String.format(ES, "%.1f", l) else String.format(ES, "%.2f", l)
}

private val HORA = DateTimeFormatter.ofPattern("HH:mm")

// ======================= MOSAICOS DE INICIO =======================

@Composable
fun MosaicoAgua(modifier: Modifier, onClick: () -> Unit) {
    val v = Repo.version
    val hoy = LocalDate.now()
    val ml = remember(v) { Repo.aguaDe(hoy) }
    val objetivo = remember(v) { Repo.objetivoAgua(hoy) }
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(AGUA_CLARO)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AGUA_FUERTE),
            contentAlignment = Alignment.Center
        ) {
            Icon(Ico.gota, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Text("Agua", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AGUA_TEXTO)
        Text("${litros(ml)} de ${litros(objetivo)} L", fontSize = 13.sp, color = AGUA_TEXTO)
        BarraProgreso(ml.toFloat() / objetivo, AGUA_FUERTE, Color.White)
    }
}

@Composable
fun MosaicoKefir(modifier: Modifier, onClick: () -> Unit) {
    val v = Repo.version
    val ultimo = remember(v) { Repo.ultimoKefir() }
    val texto = when {
        ultimo == null -> "Toca para apuntarlo"
        ultimo.toLocalDate() == LocalDate.now() -> "Hecho hoy a las " + ultimo.format(HORA)
        else -> "Último: " + etiquetaDia(ultimo.toLocalDate()).lowercase(ES) + " " + ultimo.format(HORA)
    }
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(KEFIR_FONDO)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ImagenKefir(Repo.kefirFoto, 40.dp)
        Text("Kéfir", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = KEFIR_TEXTO)
        Text(texto, fontSize = 13.sp, color = KEFIR_TEXTO)
    }
}

@Composable
private fun BarraProgreso(fraccion: Float, color: Color, fondo: Color) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(fondo)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraccion.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
    }
}

// ======================= PANTALLA AGUA =======================

@Composable
fun PantallaAgua(volver: () -> Unit) {
    val ctx = LocalContext.current
    val v = Repo.version
    val hoy = LocalDate.now()
    val guardado = remember(v) { Repo.aguaDe(hoy) }
    var ml by remember(guardado) { mutableFloatStateOf(guardado.toFloat()) }
    val objetivo = remember(v) { Repo.objetivoAgua(hoy) }
    var pesoTexto by remember { mutableStateOf(if (Repo.peso > 0) Repo.peso.toString() else "") }
    val mlEntero = ml.roundToInt()

    fun guardar(nuevo: Int) {
        val n = nuevo.coerceIn(0, 5000)
        ml = n.toFloat()
        Repo.ponerAgua(ctx, hoy, n)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(AGUA_FONDO)
            .statusBarsPadding()
    ) {
        Cabecera("Agua", onAtras = volver)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            // --- Lo de hoy ---
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White)
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Vaso(mlEntero.toFloat() / objetivo)
                    Column {
                        Text("Hoy llevas", fontSize = 14.sp, color = Col.gris)
                        Text("${litros(mlEntero)} L", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = AGUA_FONDO)
                        Text("de ${litros(objetivo)} L recomendados", fontSize = 14.sp, color = Col.gris)
                        val falta = objetivo - mlEntero
                        Text(
                            if (falta <= 0) "¡Objetivo cumplido!" else "Te faltan ${litros(falta)} L",
                            fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            color = if (falta <= 0) Col.verde else AGUA_TEXTO
                        )
                    }
                }
                Slider(
                    value = ml,
                    onValueChange = { ml = ((it / 50f).roundToInt() * 50).toFloat() },
                    onValueChangeFinished = { Repo.ponerAgua(ctx, hoy, ml.roundToInt()) },
                    valueRange = 0f..5000f,
                    colors = SliderDefaults.colors(
                        thumbColor = AGUA_FUERTE,
                        activeTrackColor = AGUA_FUERTE,
                        inactiveTrackColor = AGUA_CLARO
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth()) {
                    for (t in listOf("0", "1", "2", "3", "4", "5 L")) {
                        Text(t, fontSize = 12.sp, color = Col.gris, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotonGrande("+ Vaso", Ico.gota, AGUA_FUERTE, Modifier.weight(1f), colorTexto = AGUA_TEXTO, fondo = AGUA_CLARO) {
                        guardar(mlEntero + 250)
                    }
                    BotonGrande("+ Botella", Ico.gota, AGUA_FUERTE, Modifier.weight(1f), colorTexto = AGUA_TEXTO, fondo = AGUA_CLARO) {
                        guardar(mlEntero + 500)
                    }
                    BotonGrande("− 250", null, AGUA_FUERTE, Modifier.weight(0.7f), colorTexto = AGUA_TEXTO, fondo = Color(0xFFF1F4F8)) {
                        guardar(mlEntero - 250)
                    }
                }
                Text("Vaso = 250 ml · Botella = 500 ml", fontSize = 12.sp, color = Col.gris)
            }

            // --- Cantidad saludable ---
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("TU CANTIDAD SALUDABLE", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = AGUA_FONDO, letterSpacing = 0.4.sp)
                Text(
                    "Se calcula con unos 35 ml por kilo de peso (entre 1,5 y 4 L). Sin peso se toman 2 L. " +
                        "Los días de deporte o calor se suma medio litro.",
                    fontSize = 13.sp, color = Col.gris
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Tu peso", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Col.tinta, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = pesoTexto,
                        onValueChange = { t ->
                            pesoTexto = t.filter { it.isDigit() }.take(3)
                            val kg = pesoTexto.toIntOrNull()
                            if (kg == null) Repo.ponerPeso(ctx, 0) else if (kg in 30..250) Repo.ponerPeso(ctx, kg)
                        },
                        suffix = { Text("kg") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AGUA_FUERTE),
                        modifier = Modifier.width(120.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Hoy hago deporte o hace calor", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Col.tinta)
                        Text("+0,5 L al objetivo de hoy", fontSize = 13.sp, color = Col.gris)
                    }
                    Switch(
                        checked = Repo.hayDeporte(hoy),
                        onCheckedChange = { Repo.ponerDeporte(ctx, hoy, it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = AGUA_FUERTE, checkedThumbColor = Color.White)
                    )
                }
                Text(
                    "Es una cifra orientativa. Si tu médico te ha indicado otra cantidad, sigue la suya.",
                    fontSize = 12.sp, color = Col.gris
                )
            }

            // --- Medias ---
            val media7 = remember(v) { Repo.mediaAgua(hoy, 7) }
            val media30 = remember(v) { Repo.mediaAgua(hoy, 30) }
            val cumplidos = remember(v) { Repo.diasCumplidos(hoy, 7) }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("TUS MEDIAS", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = AGUA_FONDO, letterSpacing = 0.4.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Dato("${litros(media7)} L", "media 7 días", Modifier.weight(1f))
                    Dato("${litros(media30)} L", "media 30 días", Modifier.weight(1f))
                    Dato("$cumplidos de 7", "días cumplidos", Modifier.weight(1f))
                }
                Grafica7Dias(hoy, v)
                Text("Las medias cuentan solo los días en que apuntaste agua.", fontSize = 12.sp, color = Col.gris)
            }
            Spacer(Modifier.height(16.dp))
        }
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun Dato(valor: String, texto: String, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AGUA_CLARO)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(valor, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = AGUA_TEXTO)
        Text(texto, fontSize = 12.sp, color = AGUA_TEXTO)
    }
}

@Composable
private fun Grafica7Dias(hoy: LocalDate, version: Int) {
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
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        for ((d, cantidad, objetivo) in dias) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (cantidad > 0) litros(cantidad) else "", fontSize = 10.sp, color = Col.gris)
                Box(
                    Modifier
                        .padding(top = 2.dp)
                        .fillMaxWidth()
                        .height((90f * cantidad / maximo).dp.coerceAtLeast(3.dp))
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(if (cantidad >= objetivo && cantidad > 0) Col.verde else Color(0xFF7DD3FC))
                )
                Text(
                    NOMBRES_DIAS[d.dayOfWeek.value - 1], fontSize = 12.sp,
                    fontWeight = if (d == hoy) FontWeight.ExtraBold else FontWeight.Normal,
                    color = if (d == hoy) AGUA_FONDO else Col.gris,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun Vaso(fraccion: Float) {
    val f = fraccion.coerceIn(0f, 1f)
    Canvas(Modifier.size(width = 84.dp, height = 110.dp)) {
        val w = size.width
        val h = size.height
        val borde = 4.dp.toPx()
        val arriba = 0.08f
        val abajo = 0.18f
        val vaso = Path().apply {
            moveTo(w * arriba * 0.3f, 0f)
            lineTo(w * (1 - arriba * 0.3f), 0f)
            lineTo(w * (1 - abajo), h)
            lineTo(w * abajo, h)
            close()
        }
        // Agua
        val nivel = h * (1 - f)
        val izq = w * arriba * 0.3f + (w * abajo - w * arriba * 0.3f) * (nivel / h)
        val der = w * (1 - arriba * 0.3f) - (w * (1 - arriba * 0.3f) - w * (1 - abajo)) * (nivel / h)
        if (f > 0f) {
            val agua = Path().apply {
                moveTo(izq, nivel)
                lineTo(der, nivel)
                lineTo(w * (1 - abajo), h)
                lineTo(w * abajo, h)
                close()
            }
            drawPath(agua, Color(0xFF7DD3FC))
        }
        drawPath(vaso, AGUA_FUERTE, style = Stroke(borde))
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

/** La foto del kéfir si la hay; si no, un tarro dibujado. */
@Composable
fun ImagenKefir(foto: String?, tam: Dp) {
    val ctx = LocalContext.current
    val imagen = remember(foto) { foto?.let { cargarImagen(ctx, it) } }
    if (imagen != null) {
        Image(
            bitmap = imagen, contentDescription = "Foto del kéfir", contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(tam)
                .clip(RoundedCornerShape(tam / 3.5f))
        )
    } else {
        Box(
            Modifier
                .size(tam)
                .clip(RoundedCornerShape(tam / 3.5f))
                .background(KEFIR_FUERTE),
            contentAlignment = Alignment.Center
        ) {
            DibujoTarro(tam * 0.7f)
        }
    }
}

@Composable
private fun DibujoTarro(tam: Dp) {
    Canvas(Modifier.size(tam)) {
        val w = size.width
        val h = size.height
        // Tapa
        drawRoundRect(Color(0xFF3F2E17), Offset(w * 0.28f, h * 0.02f), Size(w * 0.44f, h * 0.14f), CornerRadius(w * 0.04f))
        // Cristal
        drawRoundRect(Color(0xFFDCEFF5), Offset(w * 0.18f, h * 0.15f), Size(w * 0.64f, h * 0.83f), CornerRadius(w * 0.12f))
        // Kéfir
        drawRoundRect(Color(0xFFFFFBF0), Offset(w * 0.22f, h * 0.36f), Size(w * 0.56f, h * 0.58f), CornerRadius(w * 0.09f))
        // Granos
        val grano = Color(0xFFE9D9B5)
        drawCircle(grano, w * 0.06f, Offset(w * 0.38f, h * 0.55f))
        drawCircle(grano, w * 0.05f, Offset(w * 0.6f, h * 0.68f))
        drawCircle(grano, w * 0.045f, Offset(w * 0.45f, h * 0.8f))
        drawCircle(grano, w * 0.04f, Offset(w * 0.64f, h * 0.48f))
    }
}

@Composable
fun DialogoKefir(onCerrar: () -> Unit) {
    val ctx = LocalContext.current
    val v = Repo.version
    val ahora = LocalTime.now().withSecond(0).withNano(0)
    var hora by remember { mutableStateOf(ahora) }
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
        title = { Text("Kéfir") },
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
                    color = KEFIR_FUERTE, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { elegirFoto.launch(arrayOf("image/*")) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                if (ultimo != null) {
                    val listo = ultimo.plusHours(24)
                    Text(
                        "Último: " + etiquetaDia(ultimo.toLocalDate()).lowercase(ES) + " a las " + ultimo.format(HORA) +
                            "\nListo " + etiquetaDia(listo.toLocalDate()).lowercase(ES) + " a las " + listo.format(HORA),
                        textAlign = TextAlign.Center, fontSize = 14.sp, color = Col.tinta
                    )
                }
                Text("¿A qué hora lo has hecho?", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Col.tinta)
                BotonGrande(
                    hora.format(HORA), Ico.reloj, KEFIR_FUERTE, Modifier.fillMaxWidth(),
                    colorTexto = KEFIR_TEXTO, fondo = KEFIR_FONDO
                ) {
                    TimePickerDialog(ctx, { _, h, m -> hora = LocalTime.of(h, m) }, hora.hour, hora.minute, true).show()
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Avisarme a las 24 horas", fontSize = 14.sp, color = Col.tinta,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = Repo.kefirAviso,
                        onCheckedChange = { Repo.ponerKefirAviso(ctx, it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = KEFIR_FUERTE, checkedThumbColor = Color.White)
                    )
                }
                if (historial.isNotEmpty()) {
                    Text("Últimas veces", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Col.gris)
                    for (h in historial) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                etiquetaDia(h.toLocalDate()) + " · " + h.format(HORA),
                                fontSize = 14.sp, color = Col.tinta, modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Ico.papelera, contentDescription = "Borrar", tint = Col.rojo,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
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
                // Si la hora elegida es más tarde que ahora, se entiende que fue ayer.
                val hoy = LocalDate.now()
                val dia = if (hora.isAfter(LocalTime.now().plusMinutes(5))) hoy.minusDays(1) else hoy
                val momento = LocalDateTime.of(dia, hora)
                Repo.apuntarKefir(ctx, momento)
                val aviso = if (Repo.kefirAviso) " Te aviso " + etiquetaDia(momento.plusHours(24).toLocalDate()).lowercase(ES) +
                    " a las " + hora.format(HORA) + "." else ""
                Toast.makeText(ctx, "Apuntado: kéfir a las ${hora.format(HORA)}.$aviso", Toast.LENGTH_LONG).show()
                onCerrar()
            }) { Text("Apuntar", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cerrar") } }
    )
}
