package com.manolo.recordatorios

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val DIA_CORTO = DateTimeFormatter.ofPattern("EEE d MMM", ES)
private val FECHA_CITA = DateTimeFormatter.ofPattern("dd/MM/yy - HH:mm")

/** Mosaico de Salud en Inicio. */
@Composable
fun MosaicoSalud(modifier: Modifier, onClick: () -> Unit) {
    val v = Repo.version
    val hoy = LocalDate.now()
    val meds = remember(v) { Repo.medicacion().filter { it.activo } }
    val tomasHoy = remember(v) { Repo.ocurrenciasDe(hoy).filter { it.rec.salud == "med" } }
    val hechas = tomasHoy.count { Repo.estaHecho(it.clave) }
    val citas = remember(v) { Repo.proximasCitas(2) }
    Panel(modifier.fillMaxWidth(), borde = Col.verde, corte = 12.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Dibujo("salud", 46.dp)
            Column(Modifier.weight(1f)) {
                Etiqueta("Salud", color = Col.verde)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Dibujo("pastilla", 16.dp)
                    Text(
                        " " + when {
                            meds.isEmpty() -> "Sin medicación"
                            tomasHoy.isEmpty() -> "${meds.size} medicamento(s)"
                            else -> "Hoy $hechas de ${tomasHoy.size} tomas"
                        },
                        fontSize = 14.sp, color = Col.texto
                    )
                }
                if (citas.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Dibujo("cita", 16.dp)
                        Text(" Sin citas próximas", fontSize = 14.sp, color = Col.texto)
                    }
                }
                for (c in citas) {
                    val m = Repo.momentoCita(c)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Dibujo("cita", 16.dp)
                        Text(
                            " " + (m?.format(FECHA_CITA) ?: "") + " · " + c.titulo,
                            fontSize = 14.sp, color = Col.texto, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PantallaSalud(volver: () -> Unit, editar: (Recordatorio) -> Unit) {
    val ctx = LocalContext.current
    val v = Repo.version
    var pestana by rememberSaveable { mutableStateOf("med") }
    var leyendo by remember { mutableStateOf(false) }
    var fotoPendiente by rememberSaveable { mutableStateOf<String?>(null) }

    fun procesar(uri: Uri, guardarPermiso: Boolean) {
        if (guardarPermiso) {
            try {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) {
                // Se intenta igualmente.
            }
        }
        leyendo = true
        val tipo = pestana
        Lector.leer(ctx, uri) { texto ->
            leyendo = false
            val adj = uri.toString()
            val rec = when {
                texto.isNullOrBlank() -> {
                    Toast.makeText(ctx, "No he podido leer texto. Rellena los datos tú; el documento queda guardado.", Toast.LENGTH_LONG).show()
                    Lector.vacio(tipo).copy(adjuntos = listOf(adj))
                }
                tipo == "cita" -> Lector.cita(texto, adj)
                else -> Lector.medicacion(texto, adj)
            }
            if (!texto.isNullOrBlank()) Toast.makeText(ctx, "Revisa lo que he leído antes de guardar.", Toast.LENGTH_LONG).show()
            editar(rec)
        }
    }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = fotoPendiente
        if (ok && u != null) procesar(Uri.parse(u), false)
    }
    val archivo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) procesar(uri, true)
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Cabecera("Salud", onAtras = volver, color = Col.verde) { Dibujo("salud", 36.dp) }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.padding(top = 14.dp)) {
                Opcion("MEDICACIÓN", pestana == "med", Col.rosa, Modifier.weight(1f)) { pestana = "med" }
                Opcion("CITAS MÉDICAS", pestana == "cita", Col.verde, Modifier.weight(1f)) { pestana = "cita" }
            }

            // --- Añadir ---
            val color = if (pestana == "cita") Col.verde else Col.rosa
            Panel(Modifier.fillMaxWidth(), borde = color, relleno = PaddingValues(12.dp)) {
                Etiqueta(if (pestana == "cita") "Añadir cita" else "Añadir medicamento", color = color)
                Text(
                    if (pestana == "cita") "Haz una foto a la carta o al papel de la cita, o elige el PDF. Leo la fecha, la hora, la especialidad y el lugar."
                    else "Haz una foto a la receta o a la caja, o elige el PDF. Leo el nombre, la dosis, cada cuánto y durante cuántos días.",
                    fontSize = 13.sp, color = Col.texto2, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotonDibujo("Hacer foto", "foto", Col.cian, Modifier.weight(1f)) {
                        val u = Lector.nuevaFoto(ctx)
                        fotoPendiente = u.toString()
                        try {
                            camara.launch(u)
                        } catch (e: Exception) {
                            Toast.makeText(ctx, "No se pudo abrir la cámara.", Toast.LENGTH_SHORT).show()
                        }
                    }
                    BotonDibujo("Foto o PDF", "documento", Col.violeta, Modifier.weight(1f)) {
                        archivo.launch(arrayOf("image/*", "application/pdf"))
                    }
                    BotonDibujo("A mano", if (pestana == "cita") "cita" else "pastilla", color, Modifier.weight(1f)) {
                        editar(Lector.vacio(pestana))
                    }
                }
                if (leyendo) {
                    Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = color, strokeWidth = 3.dp, modifier = Modifier.size(22.dp))
                        Text("  Leyendo el documento…", color = Col.texto, fontSize = 14.sp)
                    }
                }
            }

            if (pestana == "med") ListaMedicacion(v, editar) else ListaCitas(v, editar)
            Spacer(Modifier.height(24.dp))
        }
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun BotonDibujo(texto: String, dibujo: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .background(color.copy(alpha = 0.08f))
            .border(1.dp, color.copy(alpha = 0.7f), RectangleShape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Dibujo(dibujo, 36.dp)
        Text(texto.uppercase(ES), color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ListaMedicacion(v: Int, editar: (Recordatorio) -> Unit) {
    val ctx = LocalContext.current
    val meds = remember(v) { Repo.medicacion().sortedBy { !it.activo } }
    val hoy = LocalDate.now()
    Etiqueta("Mi medicación", Modifier.padding(top = 6.dp))
    if (meds.isEmpty()) {
        Text("Todavía no has añadido ningún medicamento.", color = Col.texto2, fontSize = 14.sp)
    }
    for (r in meds) {
        val tomas = Repo.ocurrenciasDe(hoy).filter { it.rec.id == r.id }
        Panel(Modifier.fillMaxWidth(), borde = if (r.activo) Col.rosa else Col.bordeMedio, corte = 12.dp, onClick = { editar(r) }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CuadroDibujo("pastilla", Col.rosa, 46.dp)
                Column(Modifier.weight(1f)) {
                    Text(r.titulo, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = if (r.activo) Col.texto else Col.texto3, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (r.dosis.isNotBlank()) Text(r.dosis, fontSize = 13.sp, color = Col.rosaClaro)
                    Text(
                        Repo.describir(r) + (r.fin?.let { " · hasta el " + fechaCorta(it) } ?: ""),
                        fontSize = 12.sp, color = Col.texto2
                    )
                    if (r.adjuntos.isNotEmpty()) {
                        Text(
                            "▸ Ver receta (${r.adjuntos.size})", fontSize = 12.sp, color = Col.cianClaro, fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { abrirAdjunto(ctx, r.adjuntos.first()) }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
                Interruptor(r.activo, Col.rosa) { Repo.guardar(ctx, r.copy(activo = it)) }
            }
            if (r.activo && tomas.isNotEmpty()) {
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Etiqueta("Hoy")
                    for (o in tomas) {
                        val hecho = Repo.estaHecho(o.clave)
                        Text(
                            o.hora, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            color = if (hecho) Col.fondo else Col.rosaClaro,
                            modifier = Modifier
                                .background(if (hecho) Col.verde else Color.Transparent)
                                .border(1.dp, if (hecho) Col.verde else Col.rosa, RectangleShape)
                                .clickable { Repo.marcar(ctx, o.clave, !hecho) }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ListaCitas(v: Int, editar: (Recordatorio) -> Unit) {
    val ctx = LocalContext.current
    val ahora = LocalDateTime.now()
    val citas = remember(v) { Repo.citas() }
    val proximas = citas.filter { Repo.momentoCita(it)?.isAfter(ahora.minusHours(2)) ?: true }
    val pasadas = citas.filter { !(Repo.momentoCita(it)?.isAfter(ahora.minusHours(2)) ?: true) }.reversed().take(5)

    Etiqueta("Próximas citas", Modifier.padding(top = 6.dp))
    if (proximas.isEmpty()) Text("No tienes citas próximas.", color = Col.texto2, fontSize = 14.sp)
    for (r in proximas) FichaCita(r, true, editar) { abrirAdjunto(ctx, it) }
    if (pasadas.isNotEmpty()) {
        Etiqueta("Pasadas", Modifier.padding(top = 10.dp))
        for (r in pasadas) FichaCita(r, false, editar) { abrirAdjunto(ctx, it) }
    }
}

@Composable
private fun FichaCita(r: Recordatorio, proxima: Boolean, editar: (Recordatorio) -> Unit, abrir: (String) -> Unit) {
    val m = Repo.momentoCita(r)
    Panel(
        Modifier
            .fillMaxWidth()
            .alpha(if (proxima) 1f else 0.55f), borde = Col.verde, corte = 12.dp, onClick = { editar(r) }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier
                    .width(62.dp)
                    .border(1.dp, Col.verde, RectangleShape)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    m?.dayOfMonth?.toString() ?: "?", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Col.texto,
                    style = TextStyle(shadow = brillo(Col.verde, 12f))
                )
                Text(
                    m?.format(DateTimeFormatter.ofPattern("MMM", ES))?.uppercase(ES) ?: "", fontSize = 11.sp,
                    color = Col.verde, letterSpacing = 1.sp
                )
            }
            Column(Modifier.weight(1f)) {
                Text(r.titulo, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Col.texto, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    (m?.toLocalDate()?.let { etiquetaDia(it) + " · " } ?: "") + (r.horas.minOrNull() ?: ""),
                    fontSize = 14.sp, color = Col.naranja, fontWeight = FontWeight.Bold
                )
                if (r.lugar.isNotBlank()) Text(r.lugar, fontSize = 12.sp, color = Col.texto2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (r.previos.isNotEmpty() && proxima) {
                    Text(
                        "Aviso: " + r.previos.sortedDescending().joinToString(" y ") { textoPrevio(it) } + " antes",
                        fontSize = 12.sp, color = Col.texto3
                    )
                }
                if (r.adjuntos.isNotEmpty()) {
                    Text(
                        "▸ Ver documento (${r.adjuntos.size})", fontSize = 12.sp, color = Col.cianClaro, fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { abrir(r.adjuntos.first()) }
                            .padding(vertical = 4.dp)
                    )
                }
            }
            Dibujo("cita", 34.dp)
        }
    }
}

fun textoPrevio(min: Int): String = when {
    min % 1440 == 0 -> if (min == 1440) "1 día" else "${min / 1440} días"
    min % 60 == 0 -> "${min / 60} h"
    else -> "$min min"
}

/** Para el editor: avisos previos disponibles. */
val PREVIOS_POSIBLES = listOf(2880, 1440, 180, 120, 60, 30)
