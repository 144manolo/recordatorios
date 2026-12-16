package com.manolo.recordatorios

import android.app.AlarmManager
import android.app.Activity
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle

private val verdeSwitch: SwitchColors
    @Composable get() = SwitchDefaults.colors(checkedTrackColor = Col.verde, checkedThumbColor = Color.White)

// ======================= HOY =======================

@Composable
fun PantallaHoy(ir: (Pantalla) -> Unit, editar: (Recordatorio) -> Unit, nuevo: () -> Unit) {
    val ctx = LocalContext.current
    val v = Repo.version
    val hoy = LocalDate.now()
    var dia by remember { mutableStateOf(hoy) }
    val lunes = hoy.with(DayOfWeek.MONDAY)
    val ocs = remember(v, dia) { Repo.ocurrenciasDe(dia) }
    val racha = remember(v, hoy) { Repo.racha(hoy) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Col.hoy)
            .statusBarsPadding()
    ) {
        Cabecera(if (dia == hoy) "Hoy" else etiquetaDia(dia), onAtras = { ir(Pantalla.INICIO) })

        Row(
            Modifier
                .padding(start = 20.dp, end = 20.dp, top = 18.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .padding(horizontal = 6.dp, vertical = 10.dp)
        ) {
            for (i in 0..6) {
                val d = lunes.plusDays(i.toLong())
                val sel = d == dia
                val delDia = Repo.ocurrenciasDe(d)
                val punto = when {
                    delDia.isEmpty() -> Color.Transparent
                    delDia.all { Repo.estaHecho(it.clave) } -> Col.verde
                    d.isBefore(hoy) -> Col.rojo
                    d == hoy -> Col.ambar
                    else -> Color(0xFFC5CBD8)
                }
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) Col.azulOscuro else Color.Transparent)
                        .clickable { dia = d }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(NOMBRES_DIAS[i], fontSize = 12.sp, color = if (sel) Color.White else Col.gris)
                    Text(
                        d.dayOfMonth.toString(), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        color = if (sel) Color.White else Col.tinta
                    )
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(punto)
                    )
                }
            }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            if (ocs.isEmpty()) {
                Text(
                    "No hay recordatorios este día.\nPulsa + para crear uno.",
                    color = Color.White, fontSize = 15.sp,
                    modifier = Modifier.padding(20.dp)
                )
            }
            val grupos = listOf(
                "Mañana" to ocs.filter { it.hora < "14:00" },
                "Tarde" to ocs.filter { it.hora >= "14:00" && it.hora < "20:00" },
                "Noche" to ocs.filter { it.hora >= "20:00" }
            )
            for ((nombre, lista) in grupos) {
                if (lista.isEmpty()) continue
                Etiqueta(nombre)
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (o in lista) {
                        val hecho = Repo.estaHecho(o.clave)
                        val extra = if (hecho) "hecho" else listOf(Repo.describirDias(o.rec), extrasDe(o.rec))
                            .filter { it.isNotBlank() }.joinToString(" · ")
                        FilaOcurrencia(
                            o, o.hora + " · " + extra,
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
                    .padding(start = 20.dp, end = 20.dp, bottom = 34.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Col.tinta)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Ico.fuego, contentDescription = null, tint = Col.menta, modifier = Modifier.size(22.dp))
                Text(
                    if (pendientes == 0) "¡Día completado! Llevas $racha días seguidos."
                    else "Te quedan $pendientes para completar el día y mantener tu racha de $racha días.",
                    color = Color.White, fontSize = 14.sp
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
            .background(Col.calendario)
            .statusBarsPadding()
    ) {
        Cabecera("Calendario", onAtras = { ir(Pantalla.INICIO) }) {
            Text(
                "Hoy", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.18f))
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
        ) {
            Column(
                Modifier
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White)
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
                    BotonMes(Ico.atras, "Mes anterior") { mes = mes.minusMonths(1) }
                    Text(
                        mes.month.getDisplayName(TextStyle.FULL_STANDALONE, ES).replaceFirstChar { it.uppercase() } + " " + mes.year,
                        fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Col.tinta,
                        textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
                    )
                    BotonMes(Ico.adelante, "Mes siguiente") { mes = mes.plusMonths(1) }
                }
                Row(Modifier.padding(bottom = 6.dp)) {
                    for (n in NOMBRES_DIAS) {
                        Text(
                            n, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Col.gris,
                            textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
                        )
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

            Text(
                fechaLarga(sel), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp)
            )
            val ocs = remember(v, sel) { Repo.ocurrenciasDe(sel) }
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (ocs.isEmpty()) Text("Nada este día.", color = Color.White, fontSize = 14.sp)
                for (o in ocs) {
                    val hecho = Repo.estaHecho(o.clave)
                    val extra = extrasDe(o.rec)
                    FilaOcurrencia(
                        o, o.hora + " · " + Repo.describirDias(o.rec) + (if (extra.isNotEmpty()) " · $extra" else ""),
                        onClick = { editar(o.rec) },
                        onCheck = if (!sel.isAfter(hoy)) ({ Repo.marcar(ctx, o.clave, !hecho) }) else null
                    )
                }
            }
            Spacer(Modifier.height(40.dp))
        }
        BarraNav(Pantalla.CALENDARIO, ir, nuevo)
    }
}

@Composable
private fun BotonMes(icono: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF1ECFF))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, contentDescription = desc, tint = Color(0xFF4A2AB0), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun RowScope.CeldaDia(d: LocalDate, seleccionado: Boolean, esHoy: Boolean, version: Int, onClick: () -> Unit) {
    val colores = remember(version, d) {
        Repo.ocurrenciasDe(d).map { categoria(it.rec.categoria).color }.distinct().take(3)
    }
    Column(
        Modifier
            .weight(1f)
            .height(46.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .size(width = 32.dp, height = 26.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(
                    when {
                        seleccionado -> Col.calendario
                        esHoy -> Color(0xFFF1ECFF)
                        else -> Color.Transparent
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                d.dayOfMonth.toString(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                color = when {
                    seleccionado -> Color.White
                    esHoy -> Color(0xFF4A2AB0)
                    else -> Col.tinta
                }
            )
        }
        Row(Modifier.padding(top = 3.dp).height(5.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (c in colores) {
                Box(
                    Modifier
                        .size(5.dp)
                        .clip(CircleShape)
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
        Repo.recordatorios.filter { it.tipo == tipo }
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
            .background(e.fuerte)
            .statusBarsPadding()
    ) {
        Cabecera(titulo, onAtras = volver)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            if (lista.isEmpty()) {
                Text("Todavía no tienes recordatorios de este tipo.", color = Color.White, fontSize = 15.sp)
            }
            for (r in lista) {
                val cat = categoria(r.categoria)
                Tarjeta(onClick = { editar(r) }) {
                    CuadroIcono(cat.icono, cat.fondo, cat.color)
                    Column(Modifier.weight(1f)) {
                        Text(r.titulo, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (r.activo) Col.tinta else Col.gris)
                        Text(Repo.describir(r), fontSize = 13.sp, color = Col.gris)
                        val extra = extrasDe(r)
                        if (extra.isNotEmpty()) Text(extra, fontSize = 12.sp, color = cat.color, fontWeight = FontWeight.SemiBold)
                        if (tipo != Tipo.PUNTUAL) UltimosDias(r)
                    }
                    Switch(
                        checked = r.activo,
                        onCheckedChange = { Repo.guardar(ctx, r.copy(activo = it)) },
                        colors = verdeSwitch
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        BotonGrande(
            "Nuevo recordatorio ${nombreTipo(tipo).lowercase(ES)}", Ico.mas, e.fuerte,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
                .fillMaxWidth(),
            colorTexto = e.texto,
            onClick = nuevo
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
    var refresco by remember { mutableIntStateOf(0) }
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
            .background(Col.ajustes)
            .statusBarsPadding()
    ) {
        Cabecera("Ajustes", onAtras = { ir(Pantalla.INICIO) })
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            Bloque("Que los avisos lleguen") {
                FilaPermiso("Notificaciones", notifOk) {
                    abrirAjuste(ctx, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                }
                FilaPermiso("Alarmas exactas", exactasOk) {
                    if (Build.VERSION.SDK_INT >= 31) {
                        abrirAjuste(ctx, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
                    }
                }
                FilaPermiso("Sin ahorro de batería", bateriaOk) {
                    abrirAjuste(ctx, Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
                }
                Text(
                    "En Xiaomi/Redmi activa también el inicio automático →",
                    fontSize = 13.sp, color = Col.ajustes, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            abrirAjuste(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                        }
                        .padding(vertical = 6.dp)
                )
            }

            Bloque("Sonido y voz") {
                FilaAjuste(Ico.altavoz, Color(0xFFCCFBF1), Col.ajustes, "Sonido de aviso", nombreSonido,
                    onClick = { elegirSonido.launch(intentElegirSonido(a.sonido, "Sonido de los avisos")) }) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Col.ajustes)
                            .clickable { Sonido.escucharUri(ctx, a.sonido) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Ico.play, contentDescription = "Escuchar", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
                FilaAjuste(Ico.mic, Color(0xFFFFE4E6), Color(0xFFC81E4A), "Mensajes de voz", "Suena tu voz si la grabaste") {
                    Switch(checked = a.voces, onCheckedChange = { Repo.guardarAjustes(ctx, a.copy(voces = it)) }, colors = verdeSwitch)
                }
                FilaAjuste(Ico.campana, Color(0xFFFFEBDC), Color(0xFFE8650F), "Sonar como alarma", "Suena aunque el móvil esté en silencio") {
                    Switch(checked = a.alarma, onCheckedChange = { Repo.guardarAjustes(ctx, a.copy(alarma = it)) }, colors = verdeSwitch)
                }
                FilaAjuste(Ico.vibrar, Color(0xFFEEE7FF), Color(0xFF6D45E0), "Vibración", null) {
                    Switch(checked = a.vibracion, onCheckedChange = { Repo.guardarAjustes(ctx, a.copy(vibracion = it)) }, colors = verdeSwitch)
                }
            }

            Bloque("Posponer") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (m in listOf(5, 10, 15, 30)) {
                        val sel = a.posponerMin == m
                        Text(
                            "$m min", fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                            color = if (sel) Color.White else Col.tinta,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) Col.ajustes else Color(0xFFF1F4F8))
                                .clickable { Repo.guardarAjustes(ctx, a.copy(posponerMin = m)) }
                                .padding(vertical = 10.dp)
                        )
                    }
                }
            }

            Bloque("Copia de seguridad") {
                Text(
                    "Guarda tus recordatorios en un archivo (por ejemplo en Google Drive) para no perderlos si cambias de móvil.",
                    fontSize = 13.sp, color = Col.gris
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotonGrande("Guardar copia", Ico.nube, Color(0xFF2F5BEA), Modifier.weight(1f), fondo = Color(0xFFF1F4F8)) {
                        exportar.launch("recordatorios-${LocalDate.now()}.json")
                    }
                    BotonGrande("Recuperar", Ico.bajar, Col.ajustes, Modifier.weight(1f), fondo = Color(0xFFF1F4F8)) {
                        importar.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*"))
                    }
                }
            }

            BotonGrande("Probar aviso ahora", Ico.campana, Col.ajustes, Modifier.fillMaxWidth(), colorTexto = Col.ajustes) {
                Notif.prueba(ctx)
            }
            BotonGrande("Probar con el móvil bloqueado", Ico.reloj, Col.ajustes, Modifier.fillMaxWidth(), colorTexto = Col.ajustes) {
                Alarmas.probar(ctx, 30)
                Toast.makeText(ctx, "Bloquea el móvil y espera 30 segundos", Toast.LENGTH_LONG).show()
            }
            Text(
                "Versión ${runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrDefault("?")}",
                fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(Modifier.height(40.dp))
        }
        BarraNav(Pantalla.AJUSTES, ir, nuevo)
    }
}

@Composable
private fun Bloque(titulo: String, contenido: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(titulo.uppercase(ES), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Col.ajustes, letterSpacing = 0.4.sp)
        contenido()
    }
}

@Composable
private fun FilaPermiso(nombre: String, ok: Boolean, onActivar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (ok) Col.verde else Col.rojo),
            contentAlignment = Alignment.Center
        ) {
            if (ok) Icon(Ico.check, contentDescription = "Correcto", tint = Color.White, modifier = Modifier.size(13.dp))
            else Text("!", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text(nombre, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Col.tinta, modifier = Modifier.weight(1f))
        if (!ok) {
            Text(
                "Activar", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Col.ajustes)
                    .clickable(onClick = onActivar)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun FilaAjuste(
    icono: ImageVector, fondo: Color, color: Color, titulo: String, sub: String?,
    onClick: (() -> Unit)? = null,
    derecha: @Composable () -> Unit
) {
    val base = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
    Row(
        if (onClick != null) base.clickable(onClick = onClick) else base,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CuadroIcono(icono, fondo, color, tam = 38.dp, redondeo = 12.dp)
        Column(Modifier.weight(1f)) {
            Text(titulo, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Col.tinta)
            if (sub != null) Text(sub, fontSize = 13.sp, color = Col.gris)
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
