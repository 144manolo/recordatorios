package com.manolo.recordatorios

import android.Manifest
import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val TEMA_DIALOGO = android.R.style.Theme_Material_Dialog_Alert

fun elegirHora(ctx: Context, actual: String, alElegir: (String) -> Unit) {
    val t = runCatching { LocalTime.parse(actual) }.getOrDefault(LocalTime.of(9, 0))
    TimePickerDialog(ctx, TEMA_DIALOGO, { _, h, m -> alElegir(String.format(Locale.US, "%02d:%02d", h, m)) }, t.hour, t.minute, true).show()
}

fun elegirFecha(ctx: Context, actual: String?, alElegir: (String) -> Unit) {
    val f = runCatching { LocalDate.parse(actual) }.getOrDefault(LocalDate.now())
    DatePickerDialog(ctx, TEMA_DIALOGO, { _, y, m, d -> alElegir(LocalDate.of(y, m + 1, d).toString()) }, f.year, f.monthValue - 1, f.dayOfMonth).show()
}

private val INTERVALOS = listOf(15, 30, 60, 90, 120, 180, 240, 360, 480, 720)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Editor(inicial: Recordatorio, onCerrar: () -> Unit) {
    val ctx = LocalContext.current
    var titulo by remember { mutableStateOf(inicial.titulo) }
    var notas by remember { mutableStateOf(inicial.notas) }
    var categoria by remember { mutableStateOf(categoria(inicial.categoria).nombre) }
    var tipo by remember { mutableStateOf(inicial.tipo) }
    val horas = remember { mutableStateListOf<String>().apply { addAll(if (inicial.intervalo > 0) emptyList() else inicial.horas) } }
    val dias = remember { mutableStateListOf<Int>().apply { addAll(inicial.dias) } }
    var fecha by remember { mutableStateOf(inicial.fecha ?: LocalDate.now().toString()) }
    var activo by remember { mutableStateOf(inicial.activo) }
    var insistir by remember { mutableStateOf(inicial.insistir) }
    var voz by remember { mutableStateOf(inicial.voz) }
    var sonido by remember { mutableStateOf(inicial.sonido) }
    val adjuntos = remember { mutableStateListOf<String>().apply { addAll(inicial.adjuntos) } }
    var porIntervalo by remember { mutableStateOf(inicial.intervalo > 0) }
    var intervalo by remember { mutableIntStateOf(if (inicial.intervalo > 0) inicial.intervalo else 60) }
    var desde by remember { mutableStateOf(inicial.desde) }
    var hasta by remember { mutableStateOf(inicial.hasta) }
    var fin by remember { mutableStateOf(inicial.fin) }
    var masOpciones by remember {
        mutableStateOf(inicial.adjuntos.isNotEmpty() || inicial.insistir || inicial.notas.isNotBlank() || inicial.categoria != "Otra" || inicial.salud != null)
    }
    var error by remember { mutableStateOf("") }
    var confirmarBorrar by remember { mutableStateOf(false) }
    var menuVoces by remember { mutableStateOf(false) }
    val salud = inicial.salud
    var dosis by remember { mutableStateOf(inicial.dosis) }
    var lugar by remember { mutableStateOf(inicial.lugar) }
    val previos = remember { mutableStateListOf<Int>().apply { addAll(inicial.previos) } }
    var fotoPendiente by remember { mutableStateOf<String?>(null) }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = fotoPendiente
        if (ok && u != null && u !in adjuntos) adjuntos.add(u)
    }

    val elegirSonido = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) sonido = uriSonidoElegido(res.data)?.toString()
    }
    val elegirAdjunto = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) {
                // Algunos gestores no permiten guardar el permiso; se intenta igualmente.
            }
            val s = uri.toString()
            if (s !in adjuntos) adjuntos.add(s)
        }
    }
    DisposableEffect(Unit) { onDispose { Sonido.parar() } }

    val e = estiloTipo(tipo)
    val horasIntervalo = horasDeIntervalo(intervalo, desde, hasta)

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
    ) {
        Cabecera(if (inicial.id == 0) "Nuevo" else "Editar", onAtras = onCerrar, iconoAtras = Ico.cerrar, color = e.color) {
            Dibujo(e.dibujo, 36.dp)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Etiqueta(
                when (salud) {
                    "med" -> "Medicamento"
                    "cita" -> "Médico o especialidad"
                    else -> "Qué tengo que recordar"
                }, Modifier.padding(top = 14.dp)
            )
            CampoTexto(
                titulo, { titulo = it; error = "" }, Modifier.fillMaxWidth(),
                pista = when (salud) {
                    "med" -> "Ej.: Omeprazol 20 mg"
                    "cita" -> "Ej.: Cardiología"
                    else -> "Ej.: Beber agua"
                }, color = e.color
            )
            if (salud == "med") {
                Etiqueta("Dosis", Modifier.padding(top = 8.dp))
                CampoTexto(dosis, { dosis = it }, Modifier.fillMaxWidth(), pista = "Ej.: 1 comprimido", color = e.color)
            }
            if (salud == "cita") {
                Etiqueta("Lugar", Modifier.padding(top = 8.dp))
                CampoTexto(lugar, { lugar = it }, Modifier.fillMaxWidth(), pista = "Ej.: Hospital, planta 2, consulta 5", color = e.color, unaLinea = false)
            }

            if (salud != "cita") {
            // --- Tipo ---
            Etiqueta("Tipo · puedes cambiarlo cuando quieras", Modifier.padding(top = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (t in Tipo.values()) {
                    val et = estiloTipo(t)
                    val sel = tipo == t
                    Column(
                        Modifier
                            .weight(1f)
                            .then(if (sel) Modifier.shadow(10.dp, RectangleShape, ambientColor = et.color, spotColor = et.color) else Modifier)
                            .background(if (sel) et.color.copy(alpha = 0.16f) else Col.panel)
                            .border(1.dp, if (sel) et.color else Col.bordeMedio, RectangleShape)
                            .clickable { tipo = t }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Dibujo(et.dibujo, 30.dp)
                        Text(
                            nombreTipo(t).uppercase(ES), color = if (sel) et.claro else Col.texto2, fontSize = 13.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, letterSpacing = 1.sp
                        )
                    }
                }
            }
            }

            if (tipo == Tipo.FIJO) {
                Etiqueta("Qué días", Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NOMBRES_DIAS.forEachIndexed { i, n ->
                        val d = i + 1
                        Opcion(n, d in dias, e.color, Modifier.weight(1f)) { if (d in dias) dias.remove(d) else dias.add(d) }
                    }
                }
            }
            if (tipo == Tipo.PUNTUAL) {
                Etiqueta(if (salud == "cita") "Día de la cita" else "Qué día", Modifier.padding(top = 8.dp))
                val f = runCatching { LocalDate.parse(fecha) }.getOrDefault(LocalDate.now())
                BotonNeon(
                    f.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM yyyy", ES)), e.color, Modifier.fillMaxWidth(), icono = Ico.calendario
                ) { elegirFecha(ctx, fecha) { fecha = it } }
            }

            // --- Horario ---
            Etiqueta(if (salud == "cita") "Hora de la cita" else "Horario", Modifier.padding(top = 8.dp))
            if (salud != "cita") Row {
                Opcion("HORAS SUELTAS", !porIntervalo, e.color, Modifier.weight(1f)) { porIntervalo = false }
                Opcion("INTERVALO", porIntervalo, e.color, Modifier.weight(1f)) { porIntervalo = true }
            }
            if (!porIntervalo) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (h in horas.sorted()) {
                        Text(
                            "$h  ✕", color = e.claro, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .border(1.dp, e.color, RectangleShape)
                                .clickable { horas.remove(h) }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                    Text(
                        "+ HORA", color = Col.texto2, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp,
                        modifier = Modifier
                            .border(1.dp, Col.bordeMedio, RectangleShape)
                            .clickable {
                                elegirHora(ctx, horas.maxOrNull() ?: "09:00") { s ->
                                    if (s !in horas) horas.add(s)
                                    error = ""
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            } else {
                Panel(Modifier.fillMaxWidth(), borde = Col.naranja, relleno = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                    Etiqueta("Cada")
                    FlowRow(
                        Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (m in INTERVALOS) {
                            Opcion(textoIntervalo(m), intervalo == m, Col.naranja) { intervalo = m }
                        }
                    }
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Etiqueta("Desde")
                            BotonNeon(desde, Col.texto, Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)) { elegirHora(ctx, desde) { desde = it } }
                        }
                        Column(Modifier.weight(1f)) {
                            Etiqueta("Hasta")
                            BotonNeon(hasta, Col.texto, Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)) { elegirHora(ctx, hasta) { hasta = it } }
                        }
                    }
                    Text(
                        if (horasIntervalo.isEmpty()) "La hora de inicio tiene que ser antes que la de fin."
                        else "${horasIntervalo.size} avisos al día: " +
                            (if (horasIntervalo.size <= 4) horasIntervalo.joinToString(", ")
                            else horasIntervalo.take(3).joinToString(", ") + " … " + horasIntervalo.last()),
                        fontSize = 13.sp, color = Col.naranjaClaro, modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            if (tipo != Tipo.PUNTUAL) {
                Etiqueta("Termina", Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Opcion("Nunca", fin == null, e.color, Modifier.weight(1f)) { fin = null }
                    Opcion(
                        if (fin == null) "En una fecha" else "El " + fechaCorta(fin), fin != null, e.color, Modifier.weight(1.4f)
                    ) { elegirFecha(ctx, fin ?: LocalDate.now().plusMonths(1).toString()) { fin = it } }
                }
            }

            if (salud == "cita") {
                Etiqueta("Avisarme antes", Modifier.padding(top = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (m in PREVIOS_POSIBLES) {
                        Opcion(textoPrevio(m), m in previos, Col.verde) { if (m in previos) previos.remove(m) else previos.add(m) }
                    }
                }
                Text("Además te aviso a la hora de la cita.", fontSize = 12.sp, color = Col.texto3)
            }

            // --- Voz y sonido ---
            Etiqueta("Voz del aviso", Modifier.padding(top = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    val elegida = Repo.vozDeRuta(voz)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .background(Col.panel)
                            .border(1.dp, Col.violeta.copy(alpha = 0.6f), RectangleShape)
                            .clickable { menuVoces = true }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Dibujo("voz", 24.dp)
                        Text(
                            elegida?.let { "«${it.nombre}»" } ?: if (voz != null) "Voz grabada" else "Sin voz · elegir de mis voces",
                            fontSize = 14.sp, color = if (voz != null) Col.texto else Col.texto2,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                        )
                        Icon(Ico.abajo, contentDescription = null, tint = Col.texto2, modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(expanded = menuVoces, onDismissRequest = { menuVoces = false }) {
                        DropdownMenuItem(text = { Text("Sin voz (sonido)") }, onClick = { voz = null; menuVoces = false })
                        for (vg in Repo.voces) {
                            DropdownMenuItem(
                                text = { Text("«${vg.nombre}» · ${(vg.ms + 500) / 1000} s") },
                                onClick = {
                                    voz = vg.ruta
                                    menuVoces = false
                                    Sonido.escucharArchivo(vg.ruta)
                                }
                            )
                        }
                    }
                }
                BotonGrabarVoz(titulo.ifBlank { "Mi voz" }, alGuardar = { voz = it.ruta }) { abrir ->
                    Box(
                        Modifier
                            .size(48.dp)
                            .border(1.dp, Col.rosa, RectangleShape)
                            .clickable(onClick = abrir),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Ico.mic, contentDescription = "Grabar voz nueva", tint = Col.rosa, modifier = Modifier.size(22.dp))
                    }
                }
            }
            val vozActual = voz
            if (vozActual != null) {
                Text(
                    "▶ Escuchar", color = Col.violetaClaro, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { Sonido.escucharArchivo(vozActual) }
                        .padding(vertical = 4.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Sonido: " + if (sonido == null) "el general" else Sonido.nombre(ctx, sonido),
                    fontSize = 13.sp, color = Col.texto2, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    "CAMBIAR", color = Col.naranjaClaro, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
                    modifier = Modifier
                        .clickable { elegirSonido.launch(intentElegirSonido(sonido, "Sonido de este recordatorio")) }
                        .padding(8.dp)
                )
                if (sonido != null) {
                    Text(
                        "QUITAR", color = Col.texto3, fontSize = 12.sp, letterSpacing = 1.sp,
                        modifier = Modifier
                            .clickable { sonido = null }
                            .padding(8.dp)
                    )
                }
            }

            // --- Más opciones ---
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { masOpciones = !masOpciones }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Categoría · Adjuntos · Notas · Insistir", fontSize = 14.sp, color = Col.texto2, modifier = Modifier.weight(1f))
                Text(
                    if (masOpciones) "MENOS ▴" else "MÁS OPCIONES ▾", fontSize = 13.sp, color = Col.rosaClaro,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                )
            }
            if (masOpciones) {
                if (salud == null) Etiqueta("Categoría")
                if (salud == null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in CATEGORIAS) {
                        val sel = categoria == c.nombre
                        Column(
                            Modifier
                                .weight(1f)
                                .clickable { categoria = c.nombre },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(54.dp)
                                    .then(if (sel) Modifier.shadow(10.dp, RectangleShape, ambientColor = c.color, spotColor = c.color) else Modifier)
                                    .background(if (sel) c.color.copy(alpha = 0.18f) else Col.panel)
                                    .border(if (sel) 2.dp else 1.dp, if (sel) c.color else Col.bordeMedio, RectangleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Dibujo(c.nombre, 36.dp)
                            }
                            Text(
                                c.nombre, color = if (sel) c.color else Col.texto2, fontSize = 12.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                Etiqueta(
                    when (salud) {
                        "med" -> "Receta y documentos"
                        "cita" -> "Citación y documentos"
                        else -> "Adjuntos"
                    }, Modifier.padding(top = 8.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotonNeon("Cámara", Col.cian, Modifier.weight(1f), icono = Ico.camara) {
                        val u = Lector.nuevaFoto(ctx)
                        fotoPendiente = u.toString()
                        try {
                            camara.launch(u)
                        } catch (ex: Exception) {
                            Toast.makeText(ctx, "No se pudo abrir la cámara.", Toast.LENGTH_SHORT).show()
                        }
                    }
                    BotonNeon("Galería", Col.cian, Modifier.weight(1f), icono = Ico.camara) { elegirAdjunto.launch(arrayOf("image/*")) }
                    BotonNeon("Archivo", Col.violeta, Modifier.weight(1f), icono = Ico.clip) { elegirAdjunto.launch(arrayOf("*/*")) }
                }
                for (adj in adjuntos.toList()) {
                    val nombre = remember(adj) { nombreArchivo(ctx, adj) }
                    FilaPanel(onClick = { abrirAdjunto(ctx, adj) }) {
                        Icon(Ico.archivo, contentDescription = null, tint = Col.cian, modifier = Modifier.size(20.dp))
                        Text(nombre, color = Col.texto, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Icon(
                            Ico.papelera, contentDescription = "Quitar adjunto", tint = Col.rojo,
                            modifier = Modifier
                                .size(34.dp)
                                .clickable { adjuntos.remove(adj) }
                                .padding(7.dp)
                        )
                    }
                }

                Etiqueta("Notas", Modifier.padding(top = 8.dp))
                CampoTexto(notas, { notas = it }, Modifier.fillMaxWidth(), pista = "Opcional", unaLinea = false, color = e.color)

                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Insistir hasta marcarlo", fontSize = 15.sp, color = Col.texto)
                        Text("Repite el aviso cada 10 min (hasta 6 veces)", fontSize = 12.sp, color = Col.texto2)
                    }
                    Interruptor(insistir, e.color) { insistir = it }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Activo", fontSize = 15.sp, color = Col.texto, modifier = Modifier.weight(1f))
                    Interruptor(activo, e.color) { activo = it }
                }
            }

            if (error.isNotEmpty()) {
                Text(
                    error, color = Col.fondo, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .background(Col.naranja)
                        .padding(12.dp)
                )
            }
            if (inicial.id != 0) {
                BotonNeon(
                    "Eliminar recordatorio", Col.rojo,
                    Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth()
                ) { confirmarBorrar = true }
            }
            Spacer(Modifier.height(16.dp))
        }

        BotonNeon(
            "Guardar", e.color,
            Modifier
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)
                .fillMaxWidth(),
            relleno = true, alto = 54.dp
        ) {
            val horasFinal = if (porIntervalo) horasIntervalo else horas.sorted()
            when {
                titulo.isBlank() -> error = "Ponle un título."
                horasFinal.isEmpty() -> error = if (porIntervalo) "Revisa las horas del intervalo." else "Añade al menos una hora."
                tipo == Tipo.FIJO && dias.isEmpty() -> error = "Elige al menos un día (o cámbialo a Diario)."
                else -> {
                    Sonido.parar()
                    Repo.guardar(
                        ctx,
                        inicial.copy(
                            titulo = titulo.trim(),
                            notas = notas.trim(),
                            categoria = if (salud != null) "Salud" else categoria,
                            dosis = dosis.trim(),
                            lugar = lugar.trim(),
                            previos = previos.toList().sortedDescending(),
                            tipo = tipo,
                            horas = horasFinal,
                            dias = if (tipo == Tipo.FIJO) dias.toSet() else emptySet(),
                            fecha = if (tipo == Tipo.PUNTUAL) fecha else null,
                            activo = activo,
                            insistir = insistir,
                            voz = voz,
                            sonido = sonido,
                            adjuntos = adjuntos.toList(),
                            intervalo = if (porIntervalo) intervalo else 0,
                            desde = desde,
                            hasta = hasta,
                            fin = if (tipo == Tipo.PUNTUAL) null else fin
                        )
                    )
                    onCerrar()
                }
            }
        }
    }

    if (confirmarBorrar) {
        AlertDialog(
            onDismissRequest = { confirmarBorrar = false },
            shape = cortado(16.dp),
            title = { Text("¿ELIMINAR?", letterSpacing = 2.sp) },
            text = { Text("Se borrará «${inicial.titulo}» y su historial. Las voces se quedan en Mis voces.", color = Col.texto) },
            confirmButton = {
                TextButton(onClick = {
                    confirmarBorrar = false
                    Repo.borrar(ctx, inicial.id)
                    onCerrar()
                }) { Text("ELIMINAR", color = Col.rojo, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmarBorrar = false }) { Text("CANCELAR", color = Col.texto2) } }
        )
    }
}

/** Pide el micrófono si hace falta y abre el diálogo de grabar; la voz queda en Mis voces. */
@Composable
fun BotonGrabarVoz(
    nombreInicial: String,
    alGuardar: (VozGuardada) -> Unit,
    contenido: @Composable (abrir: () -> Unit) -> Unit
) {
    val ctx = LocalContext.current
    var mostrar by remember { mutableStateOf(false) }
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) mostrar = true
        else Toast.makeText(ctx, "Sin permiso de micrófono no se puede grabar.", Toast.LENGTH_LONG).show()
    }
    contenido {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            mostrar = true
        } else {
            permiso.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    if (mostrar) {
        DialogoGrabar(
            nombreInicial,
            onListo = { v ->
                mostrar = false
                alGuardar(v)
            },
            onCancelar = { mostrar = false }
        )
    }
}

@Composable
private fun DialogoGrabar(nombreInicial: String, onListo: (VozGuardada) -> Unit, onCancelar: () -> Unit) {
    val ctx = LocalContext.current
    val grabadora = remember { Grabadora(ctx) }
    var grabando by remember { mutableStateOf(false) }
    var archivo by remember { mutableStateOf<String?>(null) }
    var segundos by remember { mutableIntStateOf(0) }
    var aviso by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf(nombreInicial) }

    LaunchedEffect(grabando) {
        segundos = 0
        while (grabando) {
            delay(1000)
            segundos++
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            grabadora.parar()
            Sonido.parar()
        }
    }

    fun parar() {
        grabadora.parar()
        grabando = false
        archivo = grabadora.archivo?.absolutePath
    }

    AlertDialog(
        onDismissRequest = {},
        shape = cortado(16.dp),
        title = { Text("GRABAR VOZ", letterSpacing = 3.sp, color = Col.rosaClaro) },
        text = {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    when {
                        grabando -> "Grabando… $segundos s (máximo 10)"
                        archivo != null -> "Grabado. Escúchalo, ponle nombre y guárdalo."
                        else -> "Pulsa el botón y di tu mensaje. Por ejemplo: «Manolo, saca la basura»."
                    },
                    textAlign = TextAlign.Center, color = Col.texto
                )
                Box(
                    Modifier
                        .size(88.dp)
                        .shadow(16.dp, CircleShape, ambientColor = Col.rosa, spotColor = Col.rosa)
                        .clip(CircleShape)
                        .background(if (grabando) Col.rosa else Col.fondo)
                        .border(2.dp, Col.rosa, CircleShape)
                        .clickable {
                            if (grabando) {
                                parar()
                            } else {
                                Sonido.parar()
                                archivo?.let { File(it).delete() }
                                archivo = null
                                aviso = ""
                                grabando = grabadora.empezar { parar() }
                                if (!grabando) aviso = "No se pudo empezar a grabar."
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (grabando) Ico.stop else Ico.mic,
                        contentDescription = if (grabando) "Parar" else "Grabar",
                        tint = if (grabando) Col.fondo else Col.rosa, modifier = Modifier.size(38.dp)
                    )
                }
                val a = archivo
                if (a != null && !grabando) {
                    BotonNeon("Escuchar", Col.violeta, Modifier.fillMaxWidth(), icono = Ico.play) { Sonido.escucharArchivo(a) }
                    CampoTexto(nombre, { nombre = it }, Modifier.fillMaxWidth(), pista = "Nombre de la voz", color = Col.violeta)
                }
                if (aviso.isNotEmpty()) Text(aviso, color = Col.rojo)
            }
        },
        confirmButton = {
            TextButton(
                enabled = archivo != null && !grabando,
                onClick = {
                    val a = archivo
                    if (a != null) {
                        archivo = null
                        onListo(Repo.agregarVoz(ctx, nombre, a))
                    }
                }
            ) { Text("GUARDAR", color = if (archivo != null && !grabando) Col.rosa else Col.texto3, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = {
                grabadora.parar()
                grabando = false
                archivo?.let { File(it).delete() }
                archivo = null
                onCancelar()
            }) { Text("CANCELAR", color = Col.texto2) }
        }
    )
}
