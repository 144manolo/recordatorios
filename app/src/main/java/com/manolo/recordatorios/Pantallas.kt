package com.manolo.recordatorios

import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as EstiloFecha

// ======================= HOY =======================

@Composable
fun PantallaHoy(ir: (Pantalla) -> Unit, editar: (Recordatorio) -> Unit, nuevo: () -> Unit) {
    val ctx = LocalContext.current
    val v = Repo.version
    val hoy = LocalDate.now()
    var dia by remember { mutableStateOf(hoy) }
    val lunes = hoy.with(DayOfWeek.MONDAY)
    val ocs = remember(v, dia) { Repo.ocurrenciasDe(dia) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Cabecera(if (dia == hoy) "Hoy" else etiquetaDia(dia), onAtras = { ir(Pantalla.INICIO) }) {
            Dibujo("hoy", 36.dp)
        }

        Row(
            Modifier
                .padding(start = 20.dp, end = 20.dp, top = 16.dp)
                .fillMaxWidth()
                .background(Col.panel)
                .border(1.dp, Col.rosa.copy(alpha = 0.35f), RectangleShape)
                .padding(horizontal = 4.dp, vertical = 8.dp)
        ) {
            for (i in 0..6) {
                val d = lunes.plusDays(i.toLong())
                val sel = d == dia
                val delDia = Repo.ocurrenciasDe(d)
                val punto = when {
                    delDia.isEmpty() -> Color.Transparent
                    delDia.all { Repo.estaHecho(it.clave) } -> Col.verde
                    d.isBefore(hoy) -> Col.rojo
                    d == hoy -> Col.naranja
                    else -> Col.bordeMedio
                }
                Column(
                    Modifier
                        .weight(1f)
                        .background(if (sel) Col.rosa.copy(alpha = 0.16f) else Color.Transparent)
                        .border(1.dp, if (sel) Col.rosa else Color.Transparent, RectangleShape)
                        .clickable { dia = d }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(NOMBRES_DIAS[i], fontSize = 11.sp, color = if (sel) Col.rosaClaro else Col.texto3, letterSpacing = 1.sp)
                    Text(
                        d.dayOfMonth.toString(), fontSize = 16.sp, fontWeight = FontWeight.Bold,
                        color = Col.texto, style = if (sel) TextStyle(shadow = brillo(Col.rosa, 12f)) else TextStyle.Default
                    )
                    Box(
                        Modifier
                            .size(7.dp)
                            .rotate(45f)
                            .background(punto)
                    )
                }
            }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            if (ocs.isEmpty()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Dibujo("diario", 80.dp)
                    Text(
                        "Nada este día.\nPulsa + para crear un recordatorio.", color = Col.texto2, fontSize = 15.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
            val grupos = listOf(
                Triple("Mañana", "diario", ocs.filter { it.hora < "14:00" }),
                Triple("Tarde", "puntual", ocs.filter { it.hora >= "14:00" && it.hora < "20:00" }),
                Triple("Noche", "fijo", ocs.filter { it.hora >= "20:00" })
            )
            for ((nombre, dibujo, lista) in grupos) {
                if (lista.isEmpty()) continue
                Row(Modifier.padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Dibujo(dibujo, 20.dp)
                    Etiqueta(nombre, Modifier.padding(start = 8.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (o in lista) {
                        val hecho = Repo.estaHecho(o.clave)
                        val extra = if (hecho) "hecho" else listOf(Repo.describirDias(o.rec), extrasDe(o.rec))
                            .filter { it.isNotBlank() }.joinToString(" · ")
                        FilaOcurrencia(
                            o, extra,
                            onClick = { editar(o.rec) },
                            onCheck = if (!dia.isAfter(hoy)) ({ Repo.marcar(ctx, o.clave, !hecho) }) else null
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        if (dia == hoy && ocs.isNotEmpty()) {
            val pendientes = ocs.count { !Repo.estaHecho(it.clave) }
            Row(
                Modifier
                    .padding(start = 20.dp, end = 20.dp, bottom = 32.dp)
                    .fillMaxWidth()
                    .background(Col.panel)
                    .border(1.dp, (if (pendientes == 0) Col.verde else Col.naranja).copy(alpha = 0.6f), RectangleShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnilloNeon(
                    (ocs.size - pendientes).toFloat() / ocs.size, 40.dp,
                    listOf(Col.verde, Col.cian), Col.borde, grosor = 4.dp
                ) {}
                Text(
                    if (pendientes == 0) "¡Día completado! Todo hecho."
                    else if (pendientes == 1) "Te queda 1 aviso para completar el día."
                    else "Te quedan $pendientes avisos para completar el día.",
                    color = Col.texto, fontSize = 14.sp
                )
            }
        }
        BarraNav(Pantalla.HOY, ir, nuevo)
    }
}

// ======================= CALENDARIO =======================

@Composable
fun PantallaCalendario(ir: (Pantalla) -> Unit, editar: (Recordatorio) -> Unit, nuevo: () -> Unit) {
    val ctx = LocalContext.current
    val v = Repo.version
    val hoy = LocalDate.now()
    var mes by remember { mutableStateOf(YearMonth.now()) }
    var sel by remember { mutableStateOf(hoy) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Cabecera("Calendario", onAtras = { ir(Pantalla.INICIO) }, color = Col.violeta) {
            Text(
                "HOY", color = Col.violetaClaro, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
                modifier = Modifier
                    .border(1.dp, Col.violeta, RectangleShape)
                    .clickable {
                        mes = YearMonth.now()
                        sel = hoy
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Panel(
                Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth(), borde = Col.violeta, relleno = androidx.compose.foundation.layout.PaddingValues(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
                    BotonCuadro(Ico.atras, "Mes anterior", Col.violeta) { mes = mes.minusMonths(1) }
                    Text(
                        mes.month.getDisplayName(EstiloFecha.FULL_STANDALONE, ES).uppercase(ES) + " " + mes.year,
                        fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Col.texto, letterSpacing = 2.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                        style = TextStyle(shadow = brillo(Col.violeta, 12f))
                    )
                    BotonCuadro(Ico.adelante, "Mes siguiente", Col.violeta) { mes = mes.plusMonths(1) }
                }
                Row(Modifier.padding(bottom = 6.dp)) {
                    for (n in NOMBRES_DIAS) {
                        Text(n, fontSize = 12.sp, color = Col.texto3, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                val vacios = mes.atDay(1).dayOfWeek.value - 1
                val totalDias = mes.lengthOfMonth()
                val filas = (vacios + totalDias + 6) / 7
                for (f in 0 until filas) {
                    Row {
                        for (c in 0..6) {
                            val n = f * 7 + c - vacios + 1
                            if (n in 1..totalDias) {
                                val d = mes.atDay(n)
                                CeldaDia(d, d == sel, d == hoy, v) { sel = d }
                            } else {
                                Spacer(
                                    Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                )
                            }
                        }
                    }
                }
            }

            Etiqueta(fechaLarga(sel), Modifier.padding(top = 18.dp, bottom = 10.dp), Col.violetaClaro)
            val ocs = remember(v, sel) { Repo.ocurrenciasDe(sel) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (ocs.isEmpty()) Text("Nada este día.", color = Col.texto2, fontSize = 14.sp)
                for (o in ocs) {
                    val hecho = Repo.estaHecho(o.clave)
                    FilaOcurrencia(
                        o, listOf(Repo.describirDias(o.rec), extrasDe(o.rec)).filter { it.isNotBlank() }.joinToString(" · "),
                        onClick = { editar(o.rec) },
                        onCheck = if (!sel.isAfter(hoy)) ({ Repo.marcar(ctx, o.clave, !hecho) }) else null
                    )
                }
            }
            Spacer(Modifier.height(44.dp))
        }
        BarraNav(Pantalla.CALENDARIO, ir, nuevo)
    }
}

@Composable
private fun RowScope.CeldaDia(d: LocalDate, seleccionado: Boolean, esHoy: Boolean, version: Int, onClick: () -> Unit) {
    val colores = remember(version, d) {
        Repo.ocurrenciasDe(d).map { estiloTipo(it.rec.tipo).color }.distinct().take(3)
    }
    Column(
        Modifier
            .weight(1f)
            .height(46.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .size(width = 34.dp, height = 26.dp)
                .background(
                    when {
                        seleccionado -> Col.violeta.copy(alpha = 0.3f)
                        else -> Color.Transparent
                    }
                )
                .border(1.dp, if (seleccionado) Col.violeta else if (esHoy) Col.rosa else Color.Transparent, RectangleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                d.dayOfMonth.toString(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                color = if (esHoy) Col.rosaClaro else Col.texto
            )
        }
        Row(
            Modifier
                .padding(top = 4.dp)
                .height(6.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            for (c in colores) {
                Box(
                    Modifier
                        .size(5.dp)
                        .rotate(45f)
                        .background(c)
                )
            }
        }
    }
}

// ======================= LISTA POR TIPO =======================

@Composable
fun PantallaLista(tipo: Tipo, volver: () -> Unit, editar: (Recordatorio) -> Unit, nuevo: () -> Unit) {
    val ctx = LocalContext.current
    val v = Repo.version
    val e = estiloTipo(tipo)
    val lista = remember(v, tipo) {
        Repo.recordatorios.filter { it.tipo == tipo && it.salud == null }
            .sortedWith(compareBy<Recordatorio>({ !it.activo }, { it.fecha ?: "" }, { it.horas.minOrNull() ?: "" }))
    }
    val titulo = when (tipo) {
        Tipo.DIARIO -> "Diarios"
        Tipo.FIJO -> "Fijos"
        Tipo.PUNTUAL -> "Puntuales"
    }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Cabecera(titulo, onAtras = volver, color = e.color) { Dibujo(e.dibujo, 38.dp) }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            if (lista.isEmpty()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Dibujo(e.dibujo, 90.dp)
                    Text(
                        "Todavía no tienes recordatorios de este tipo.", color = Col.texto2, fontSize = 15.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
            for (r in lista) {
                val cat = categoria(r.categoria)
                Panel(Modifier.fillMaxWidth(), borde = if (r.activo) e.color else Col.bordeMedio, corte = 12.dp, onClick = { editar(r) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CuadroDibujo(cat.nombre, cat.color, 46.dp)
                        Column(Modifier.weight(1f)) {
                            Text(
                                r.titulo, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                                color = if (r.activo) Col.texto else Col.texto3, maxLines = 2, overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (r.intervalo > 0) Repo.describirDias(r) + " · cada " + textoIntervalo(r.intervalo) + " de " + r.desde + " a " + r.hasta
                                else Repo.describir(r),
                                fontSize = 13.sp, color = e.claro
                            )
                            val extra = listOfNotNull(
                                r.fin?.let { "hasta el " + fechaCorta(it) },
                                extrasDe(r).takeIf { it.isNotBlank() && r.intervalo == 0 }
                            ).joinToString(" · ")
                            if (extra.isNotEmpty()) Text(extra, fontSize = 12.sp, color = Col.texto2)
                            if (tipo != Tipo.PUNTUAL) UltimosDias(r)
                        }
                        Interruptor(r.activo, e.color) { Repo.guardar(ctx, r.copy(activo = it)) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        BotonNeon(
            "Nuevo " + nombreTipo(tipo).lowercase(ES), e.color,
            Modifier
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
                .fillMaxWidth(),
            relleno = true, icono = Ico.mas, alto = 54.dp, onClick = nuevo
        )
    }
}

// ======================= AJUSTES =======================

@Suppress("DEPRECATION")
fun uriSonidoElegido(datos: Intent?): Uri? = datos?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)

fun intentElegirSonido(actual: String?, titulo: String): Intent =
    Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, titulo)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, actual?.let { Uri.parse(it) })

@Composable
fun PantallaAjustes(ir: (Pantalla) -> Unit, nuevo: () -> Unit) {
    val ctx = LocalContext.current
    val v = Repo.version
    val a = Repo.ajustes
    var nombre by remember { mutableStateOf(Repo.usuario) }
    var refresco by remember { mutableIntStateOf(0) }
    var renombrando by remember { mutableStateOf<VozGuardada?>(null) }
    var borrando by remember { mutableStateOf<VozGuardada?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1500)
            refresco++
        }
    }
    val notifOk = remember(refresco) { NotificationManagerCompat.from(ctx).areNotificationsEnabled() }
    val exactasOk = remember(refresco) {
        Build.VERSION.SDK_INT < 31 ||
            (ctx.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ?: false)
    }
    val bateriaOk = remember(refresco) {
        ctx.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(ctx.packageName) ?: false
    }
    val nombreSonido = remember(v, a.sonido) { Sonido.nombre(ctx, a.sonido) }

    val elegirSonido = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            Repo.guardarAjustes(ctx, Repo.ajustes.copy(sonido = uriSonidoElegido(res.data)?.toString()))
        }
    }
    val exportar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(Repo.exportar().toByteArray()) }
            }.isSuccess
            Toast.makeText(ctx, if (ok) "Copia guardada" else "No se pudo guardar la copia", Toast.LENGTH_SHORT).show()
        }
    }
    val importar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val texto = runCatching {
                ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            }.getOrNull()
            val ok = texto != null && Repo.importar(ctx, texto)
            Toast.makeText(ctx, if (ok) "Copia recuperada" else "Ese archivo no es una copia válida", Toast.LENGTH_LONG).show()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Cabecera("Ajustes", onAtras = { ir(Pantalla.INICIO) }) { Dibujo("ajustes", 36.dp) }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // --- Nombre ---
            Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Dibujo("usuario", 22.dp)
                Etiqueta("Tu nombre · sale en el saludo", Modifier.padding(start = 8.dp))
            }
            CampoTexto(
                nombre, { nombre = it.take(30); Repo.ponerUsuario(ctx, nombre) },
                Modifier.fillMaxWidth(), pista = "Escribe tu nombre"
            )

            // --- Mis voces ---
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Dibujo("voz", 22.dp)
                Etiqueta("Mis voces", Modifier
                    .padding(start = 8.dp)
                    .weight(1f))
                BotonGrabarVoz("Mi voz", alGuardar = {}) { abrir ->
                    Text(
                        "+ GRABAR NUEVA", color = Col.rosaClaro, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
                        modifier = Modifier
                            .clickable(onClick = abrir)
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    )
                }
            }
            Panel(Modifier.fillMaxWidth(), borde = Col.violeta, relleno = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                if (Repo.voces.isEmpty()) {
                    Text(
                        "Aún no tienes voces. Graba una aquí o desde un recordatorio y podrás usarla en varios.",
                        color = Col.texto2, fontSize = 13.sp, modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
                for ((i, voz) in Repo.voces.withIndex()) {
                    val usos = Repo.usosDeVoz(voz.ruta)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            Modifier
                                .size(38.dp)
                                .border(1.dp, Col.violeta, RectangleShape)
                                .clickable { Sonido.escucharArchivo(voz.ruta) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Ico.play, contentDescription = "Escuchar", tint = Col.violeta, modifier = Modifier.size(14.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(voz.nombre, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Col.texto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${(voz.ms + 500) / 1000} s · " + when (usos) {
                                    0 -> "sin usar"
                                    1 -> "en 1 recordatorio"
                                    else -> "en $usos recordatorios"
                                },
                                fontSize = 12.sp, color = Col.texto2
                            )
                        }
                        Icon(
                            Ico.lapiz, contentDescription = "Renombrar", tint = Col.texto2,
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { renombrando = voz }
                                .padding(8.dp)
                        )
                        Icon(
                            Ico.papelera, contentDescription = "Borrar", tint = Col.rojo,
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { borrando = voz }
                                .padding(8.dp)
                        )
                    }
                    if (i < Repo.voces.size - 1) Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Col.borde)
                    )
                }
            }

            // --- Avisos ---
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Dibujo("Otra", 22.dp)
                Etiqueta("Que los avisos lleguen", Modifier.padding(start = 8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Semaforo("Notific.", notifOk, Modifier.weight(1f)) {
                    abrirAjuste(ctx, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                }
                Semaforo("Alarmas", exactasOk, Modifier.weight(1f)) {
                    if (Build.VERSION.SDK_INT >= 31) {
                        abrirAjuste(ctx, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
                    }
                }
                Semaforo("Batería", bateriaOk, Modifier.weight(1f)) {
                    abrirAjuste(ctx, Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
                }
            }
            Text(
                "Toca el que esté en rojo para activarlo. En Xiaomi/Redmi activa también el inicio automático →",
                fontSize = 12.sp, color = Col.texto2,
                modifier = Modifier.clickable {
                    abrirAjuste(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                }
            )

            Panel(Modifier.fillMaxWidth(), borde = Col.rosa, relleno = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                FilaAjuste("sonido", "Sonido general", nombreSonido, onClick = {
                    elegirSonido.launch(intentElegirSonido(a.sonido, "Sonido de los avisos"))
                }) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .border(1.dp, Col.naranja, RectangleShape)
                            .clickable { Sonido.escucharUri(ctx, a.sonido) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Ico.play, contentDescription = "Escuchar", tint = Col.naranja, modifier = Modifier.size(14.dp))
                    }
                }
                Linea()
                FilaAjuste("Otra", "Sonar como alarma", "Aunque el móvil esté en silencio") {
                    Interruptor(a.alarma) { Repo.guardarAjustes(ctx, a.copy(alarma = it)) }
                }
                Linea()
                FilaAjuste("voz", "Mensajes de voz", "Suena tu voz si la tiene") {
                    Interruptor(a.voces) { Repo.guardarAjustes(ctx, a.copy(voces = it)) }
                }
                Linea()
                FilaAjuste("hoy", "Vibración", null) {
                    Interruptor(a.vibracion) { Repo.guardarAjustes(ctx, a.copy(vibracion = it)) }
                }
            }

            Etiqueta("Posponer", Modifier.padding(top = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (m in listOf(5, 10, 15, 30)) {
                    Opcion("$m min", a.posponerMin == m, Col.rosa, Modifier.weight(1f)) {
                        Repo.guardarAjustes(ctx, a.copy(posponerMin = m))
                    }
                }
            }

            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Dibujo("copia", 22.dp)
                Etiqueta("Copia de seguridad", Modifier.padding(start = 8.dp))
            }
            Text(
                "Guarda tus recordatorios en un archivo (por ejemplo en Google Drive). Las voces grabadas no van en la copia.",
                fontSize = 12.sp, color = Col.texto2
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonNeon("Guardar", Col.cian, Modifier.weight(1f), icono = Ico.nube) {
                    exportar.launch("recordatorios-${LocalDate.now()}.json")
                }
                BotonNeon("Recuperar", Col.cian, Modifier.weight(1f), icono = Ico.bajar) {
                    importar.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*"))
                }
            }

            Etiqueta("Pruebas", Modifier.padding(top = 8.dp))
            BotonNeon("Probar aviso ahora", Col.rosa, Modifier.fillMaxWidth(), icono = Ico.campana) { Notif.prueba(ctx) }
            BotonNeon("Probar con el móvil bloqueado", Col.rosa, Modifier.fillMaxWidth(), icono = Ico.reloj) {
                Alarmas.probar(ctx, 30)
                Toast.makeText(ctx, "Bloquea el móvil y espera 30 segundos", Toast.LENGTH_LONG).show()
            }
            Text(
                "Versión ${runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrDefault("?")}",
                fontSize = 12.sp, color = Col.texto3
            )
            Spacer(Modifier.height(44.dp))
        }
        BarraNav(Pantalla.AJUSTES, ir, nuevo)
    }

    renombrando?.let { voz ->
        var texto by remember(voz.id) { mutableStateOf(voz.nombre) }
        AlertDialog(
            onDismissRequest = { renombrando = null },
            shape = cortado(16.dp),
            title = { Text("RENOMBRAR VOZ", letterSpacing = 2.sp) },
            text = { CampoTexto(texto, { texto = it }, Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton(onClick = {
                    Repo.renombrarVoz(ctx, voz.id, texto)
                    renombrando = null
                }) { Text("GUARDAR", color = Col.rosa, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { renombrando = null }) { Text("CANCELAR", color = Col.texto2) } }
        )
    }
    borrando?.let { voz ->
        val usos = Repo.usosDeVoz(voz.ruta)
        AlertDialog(
            onDismissRequest = { borrando = null },
            shape = cortado(16.dp),
            title = { Text("¿BORRAR VOZ?", letterSpacing = 2.sp) },
            text = {
                Text(
                    "Se borrará «${voz.nombre}»." + if (usos > 0) " La usan $usos recordatorio(s), que pasarán a sonar con el sonido normal." else "",
                    color = Col.texto
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    Sonido.parar()
                    Repo.borrarVoz(ctx, voz.id)
                    borrando = null
                }) { Text("BORRAR", color = Col.rojo, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { borrando = null }) { Text("CANCELAR", color = Col.texto2) } }
        )
    }
}

@Composable
private fun Linea() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Col.borde)
    )
}

@Composable
private fun Semaforo(texto: String, ok: Boolean, modifier: Modifier, onActivar: () -> Unit) {
    val c = if (ok) Col.verde else Col.rojo
    Row(
        modifier
            .border(1.dp, c, RectangleShape)
            .clickable(enabled = !ok, onClick = onActivar)
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(8.dp)
                .rotate(45f)
                .background(c)
        )
        Text(" " + texto.uppercase(ES), color = c, fontSize = 12.sp, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun FilaAjuste(
    dibujo: String, titulo: String, sub: String?,
    onClick: (() -> Unit)? = null,
    derecha: @Composable () -> Unit
) {
    val base = Modifier.fillMaxWidth()
    Row(
        (if (onClick != null) base.clickable(onClick = onClick) else base).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Dibujo(dibujo, 28.dp)
        Column(Modifier.weight(1f)) {
            Text(titulo, fontSize = 15.sp, color = Col.texto)
            if (sub != null) Text(sub, fontSize = 12.sp, color = Col.texto2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        derecha()
        Spacer(Modifier.width(2.dp))
    }
}

private fun abrirAjuste(ctx: Context, intent: Intent) {
    try {
        ctx.startActivity(intent)
    } catch (e: Exception) {
        try {
            ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
        } catch (e2: Exception) {
            // Nada más que hacer.
        }
    }
}
