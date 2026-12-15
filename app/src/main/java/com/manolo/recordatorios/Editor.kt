package com.manolo.recordatorios

import android.Manifest
import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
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
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Editor(inicial: Recordatorio, onCerrar: () -> Unit) {
    val ctx = LocalContext.current
    var titulo by remember { mutableStateOf(inicial.titulo) }
    var notas by remember { mutableStateOf(inicial.notas) }
    var categoria by remember { mutableStateOf(categoria(inicial.categoria).nombre) }
    var tipo by remember { mutableStateOf(inicial.tipo) }
    val horas = remember { mutableStateListOf<String>().apply { addAll(inicial.horas) } }
    val dias = remember { mutableStateListOf<Int>().apply { addAll(inicial.dias) } }
    var fecha by remember { mutableStateOf(inicial.fecha ?: LocalDate.now().toString()) }
    var activo by remember { mutableStateOf(inicial.activo) }
    var insistir by remember { mutableStateOf(inicial.insistir) }
    var voz by remember { mutableStateOf(inicial.voz) }
    var sonido by remember { mutableStateOf(inicial.sonido) }
    val adjuntos = remember { mutableStateListOf<String>().apply { addAll(inicial.adjuntos) } }
    var error by remember { mutableStateOf("") }
    var confirmarBorrar by remember { mutableStateOf(false) }
    var grabar by remember { mutableStateOf(false) }

    val permisoMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) grabar = true else error = "Sin permiso de micrófono no se puede grabar la voz."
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

    val campo = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        focusedBorderColor = Col.azul,
        unfocusedBorderColor = Color.White,
        focusedTextColor = Col.tinta,
        unfocusedTextColor = Col.tinta
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(Col.nuevo)
            .statusBarsPadding()
            .imePadding()
    ) {
        Cabecera(
            if (inicial.id == 0) "Nuevo recordatorio" else "Editar recordatorio",
            onAtras = onCerrar, iconoAtras = Ico.cerrar
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Etiqueta("¿Qué tengo que recordar?")
            OutlinedTextField(
                value = titulo, onValueChange = { titulo = it; error = "" },
                placeholder = { Text("Ej.: Regar las plantas") },
                singleLine = true, shape = RoundedCornerShape(14.dp), colors = campo,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
            )

            Etiqueta("Tipo")
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (t in Tipo.values()) {
                    val e = estiloTipo(t)
                    val sel = tipo == t
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (sel) e.fondo else Color.White)
                            .border(2.dp, if (sel) e.fuerte else Color.White, RoundedCornerShape(16.dp))
                            .clickable { tipo = t }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(iconoTipo(t), contentDescription = null, tint = e.fuerte, modifier = Modifier.size(22.dp))
                        Text(nombreTipo(t), color = e.texto, fontSize = 14.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold)
                    }
                }
            }

            if (tipo == Tipo.FIJO) {
                Etiqueta("¿Qué días?")
                Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NOMBRES_DIAS.forEachIndexed { i, n ->
                        val d = i + 1
                        val sel = d in dias
                        Box(
                            Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(CircleShape)
                                .background(if (sel) Col.tinta else Color.White)
                                .clickable { if (sel) dias.remove(d) else dias.add(d) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(n, color = if (sel) Color.White else Col.tinta, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
            if (tipo == Tipo.PUNTUAL) {
                Etiqueta("¿Qué día?")
                val f = runCatching { LocalDate.parse(fecha) }.getOrDefault(LocalDate.now())
                BotonGrande(
                    f.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES)).replaceFirstChar { it.uppercase() },
                    Ico.calendario, Color(0xFFE8650F),
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    DatePickerDialog(
                        ctx,
                        { _, y, m, d -> fecha = LocalDate.of(y, m + 1, d).toString() },
                        f.year, f.monthValue - 1, f.dayOfMonth
                    ).show()
                }
            }

            Etiqueta("Horas de aviso (toca una para quitarla)")
            FlowRow(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (h in horas.sorted()) {
                    Text(
                        "$h  ✕", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Col.tinta)
                            .clickable { horas.remove(h) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
                Text(
                    "+ Hora", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .border(2.dp, Color.White, RoundedCornerShape(12.dp))
                        .clickable {
                            TimePickerDialog(
                                ctx,
                                { _, hh, mm ->
                                    val s = String.format(Locale.US, "%02d:%02d", hh, mm)
                                    if (s !in horas) horas.add(s)
                                    error = ""
                                },
                                9, 0, true
                            ).show()
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            Etiqueta("Categoría")
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (c in CATEGORIAS) {
                    val sel = categoria == c.nombre
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { categoria = c.nombre },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.fondo)
                                .border(if (sel) 3.dp else 0.dp, if (sel) Col.tinta else c.fondo, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(c.icono, contentDescription = null, tint = c.color, modifier = Modifier.size(24.dp))
                        }
                        Text(c.nombre, color = Color.White, fontSize = 12.sp, fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold)
                    }
                }
            }

            Etiqueta("Adjuntos")
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonGrande("Foto", Ico.camara, Col.azul, Modifier.weight(1f)) { elegirAdjunto.launch(arrayOf("image/*")) }
                BotonGrande("Archivo", Ico.clip, Color(0xFF6D45E0), Modifier.weight(1f)) { elegirAdjunto.launch(arrayOf("*/*")) }
            }
            for (adj in adjuntos.toList()) {
                val nombre = remember(adj) { nombreArchivo(ctx, adj) }
                Tarjeta(
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
                    onClick = { abrirAdjunto(ctx, adj) }
                ) {
                    CuadroIcono(Ico.archivo, Color(0xFFE4ECFF), Col.azul, tam = 32.dp)
                    Text(nombre, color = Col.tinta, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Icon(
                        Ico.papelera, contentDescription = "Quitar adjunto", tint = Col.rojo,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { adjuntos.remove(adj) }
                            .padding(8.dp)
                    )
                }
            }

            Etiqueta("Aviso con")
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonGrande("Grabar voz", Ico.mic, Color(0xFFC81E4A), Modifier.weight(1f), colorTexto = Color(0xFFC81E4A)) {
                    if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        grabar = true
                    } else {
                        permisoMic.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
                BotonGrande("Sonido del móvil", Ico.musica, Col.ajustes, Modifier.weight(1f)) {
                    elegirSonido.launch(intentElegirSonido(sonido, "Sonido de este recordatorio"))
                }
            }
            val vozActual = voz
            if (vozActual != null) {
                Tarjeta(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp)) {
                    CuadroIcono(Ico.mic, Color(0xFFFFE4E6), Color(0xFFC81E4A), tam = 32.dp)
                    Text("Tu mensaje de voz", color = Col.tinta, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(
                        Ico.play, contentDescription = "Escuchar", tint = Col.verde,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { Sonido.escucharArchivo(vozActual) }
                            .padding(10.dp)
                    )
                    Icon(
                        Ico.papelera, contentDescription = "Quitar voz", tint = Col.rojo,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable {
                                Sonido.parar()
                                if (vozActual != inicial.voz) File(vozActual).delete()
                                voz = null
                            }
                            .padding(8.dp)
                    )
                }
            }
            val sonidoActual = sonido
            if (sonidoActual != null) {
                Tarjeta(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp)) {
                    CuadroIcono(Ico.musica, Color(0xFFCCFBF1), Col.ajustes, tam = 32.dp)
                    val nombreSonido = remember(sonidoActual) { Sonido.nombre(ctx, sonidoActual) }
                    Text(nombreSonido, color = Col.tinta, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Icon(
                        Ico.play, contentDescription = "Escuchar", tint = Col.verde,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { Sonido.escucharUri(ctx, sonidoActual) }
                            .padding(10.dp)
                    )
                    Icon(
                        Ico.papelera, contentDescription = "Quitar sonido", tint = Col.rojo,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { sonido = null }
                            .padding(8.dp)
                    )
                }
            }
            if (vozActual != null && sonidoActual != null) {
                Text(
                    "Si hay voz grabada, suena la voz.",
                    color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(start = 24.dp, top = 6.dp)
                )
            }

            Etiqueta("Notas (opcional)")
            OutlinedTextField(
                value = notas, onValueChange = { notas = it },
                shape = RoundedCornerShape(14.dp), colors = campo,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))
            Tarjeta(modifier = Modifier.padding(horizontal = 20.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Insistir hasta marcarlo", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Col.tinta)
                    Text("Repite el aviso cada 10 min (hasta 6 veces)", fontSize = 13.sp, color = Col.gris)
                }
                Switch(
                    checked = insistir, onCheckedChange = { insistir = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = Col.verde, checkedThumbColor = Color.White)
                )
            }
            Spacer(Modifier.height(8.dp))
            Tarjeta(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text("Activo", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Col.tinta, modifier = Modifier.weight(1f))
                Switch(
                    checked = activo, onCheckedChange = { activo = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = Col.verde, checkedThumbColor = Color.White)
                )
            }

            if (error.isNotEmpty()) {
                Text(
                    error, color = Col.tinta, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFFF4D6))
                        .padding(12.dp)
                )
            }

            if (inicial.id != 0) {
                Text(
                    "Eliminar recordatorio", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(2.dp, Color.White, RoundedCornerShape(14.dp))
                        .clickable { confirmarBorrar = true }
                        .padding(vertical = 14.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        Box(
            Modifier
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Col.azul)
                .clickable {
                    when {
                        titulo.isBlank() -> error = "Ponle un título."
                        horas.isEmpty() -> error = "Añade al menos una hora."
                        tipo == Tipo.FIJO && dias.isEmpty() -> error = "Elige al menos un día (o cámbialo a Diario)."
                        else -> {
                            Sonido.parar()
                            Repo.guardar(
                                ctx,
                                inicial.copy(
                                    titulo = titulo.trim(),
                                    notas = notas.trim(),
                                    categoria = categoria,
                                    tipo = tipo,
                                    horas = horas.sorted(),
                                    dias = if (tipo == Tipo.FIJO) dias.toSet() else emptySet(),
                                    fecha = if (tipo == Tipo.PUNTUAL) fecha else null,
                                    activo = activo,
                                    insistir = insistir,
                                    voz = voz,
                                    sonido = sonido,
                                    adjuntos = adjuntos.toList()
                                )
                            )
                            onCerrar()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text("Guardar recordatorio", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }

    if (confirmarBorrar) {
        AlertDialog(
            onDismissRequest = { confirmarBorrar = false },
            title = { Text("¿Eliminar recordatorio?") },
            text = { Text("Se borrará \"${inicial.titulo}\" y su historial.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarBorrar = false
                    Repo.borrar(ctx, inicial.id)
                    onCerrar()
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmarBorrar = false }) { Text("Cancelar") } }
        )
    }

    if (grabar) {
        DialogoGrabar(
            onListo = { ruta ->
                val anterior = voz
                if (anterior != null && anterior != inicial.voz) File(anterior).delete()
                voz = ruta
                grabar = false
            },
            onCancelar = { grabar = false }
        )
    }
}

@Composable
private fun DialogoGrabar(onListo: (String) -> Unit, onCancelar: () -> Unit) {
    val ctx = LocalContext.current
    val grabadora = remember { Grabadora(ctx) }
    var grabando by remember { mutableStateOf(false) }
    var archivo by remember { mutableStateOf<String?>(null) }
    var segundos by remember { mutableIntStateOf(0) }
    var aviso by remember { mutableStateOf("") }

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
        title = { Text("Mensaje de voz") },
        text = {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    when {
                        grabando -> "Grabando… $segundos s (máximo 10)"
                        archivo != null -> "Grabado. Escúchalo o vuelve a grabar."
                        else -> "Pulsa el botón y di tu mensaje. Por ejemplo: «Manolo, saca la basura»."
                    },
                    textAlign = TextAlign.Center
                )
                Box(
                    Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFC81E4A))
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
                        tint = Color.White, modifier = Modifier.size(36.dp)
                    )
                }
                val a = archivo
                if (a != null && !grabando) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFDDF4E8))
                            .clickable { Sonido.escucharArchivo(a) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Ico.play, contentDescription = null, tint = Col.verde, modifier = Modifier.size(16.dp))
                        Text("Escuchar", color = Col.verde, fontWeight = FontWeight.Bold)
                    }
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
                        onListo(a)
                    }
                }
            ) { Text("Usar esta grabación") }
        },
        dismissButton = {
            TextButton(onClick = {
                grabadora.parar()
                grabando = false
                archivo?.let { File(it).delete() }
                archivo = null
                onCancelar()
            }) { Text("Cancelar") }
        }
    )
}
