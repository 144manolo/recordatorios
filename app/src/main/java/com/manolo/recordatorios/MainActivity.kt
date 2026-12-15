package com.manolo.recordatorios

import android.Manifest
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ES = Locale.forLanguageTag("es-ES")
private val AZUL = Color(0xFF1565C0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Repo.cargar(this)
        Notif.crearCanal(this)
        Alarmas.programarTodo(this)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = AZUL)) {
                App()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    var pestana by remember { mutableIntStateOf(0) }
    var editando by remember { mutableStateOf<Recordatorio?>(null) }
    val permisoNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) permisoNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val actual = editando
    if (actual != null) {
        BackHandler { editando = null }
        Editor(actual, onCerrar = { editando = null })
    } else {
        Scaffold(
            topBar = {
                TopAppBar(title = {
                    Text(
                        when (pestana) {
                            0 -> "Hoy"
                            1 -> "Mis recordatorios"
                            else -> "Ajustes"
                        }
                    )
                })
            },
            floatingActionButton = {
                if (pestana != 2) {
                    FloatingActionButton(onClick = { editando = Recordatorio(id = 0, titulo = "") }) {
                        Icon(Icons.Filled.Add, contentDescription = "Nuevo recordatorio")
                    }
                }
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = pestana == 0, onClick = { pestana = 0 },
                        icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        label = { Text("Hoy") }
                    )
                    NavigationBarItem(
                        selected = pestana == 1, onClick = { pestana = 1 },
                        icon = { Icon(Icons.Filled.List, contentDescription = null) },
                        label = { Text("Recordatorios") }
                    )
                    NavigationBarItem(
                        selected = pestana == 2, onClick = { pestana = 2 },
                        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        label = { Text("Ajustes") }
                    )
                }
            }
        ) { pad ->
            Box(Modifier.padding(pad)) {
                when (pestana) {
                    0 -> PantallaHoy()
                    1 -> PantallaTodos(onEditar = { editando = it })
                    else -> PantallaAjustes()
                }
            }
        }
    }
}

@Composable
fun PantallaHoy() {
    val ctx = LocalContext.current
    val v = Repo.version
    val hoy = LocalDate.now()
    val lista = remember(v, hoy) { Repo.ocurrenciasDe(hoy) }
    val hechas = lista.count { Repo.estaHecho(it.clave) }
    val fmt = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", ES)

    Column(Modifier.fillMaxSize()) {
        Text(
            hoy.format(fmt).replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)
        )
        Text(
            if (lista.isEmpty()) "No tienes recordatorios para hoy."
            else "Hechos: $hechas de ${lista.size}",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
            items(lista, key = { it.clave }) { o ->
                val hecho = Repo.estaHecho(o.clave)
                ListItem(
                    headlineContent = {
                        Text(
                            o.rec.titulo,
                            textDecoration = if (hecho) TextDecoration.LineThrough else null,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    supportingContent = {
                        Text(listOf(o.hora, o.rec.categoria, o.rec.notas).filter { it.isNotBlank() }.joinToString(" · "))
                    },
                    leadingContent = {
                        Checkbox(checked = hecho, onCheckedChange = { Repo.marcar(ctx, o.clave, it) })
                    },
                    modifier = Modifier.clickable { Repo.marcar(ctx, o.clave, !hecho) }
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun PantallaTodos(onEditar: (Recordatorio) -> Unit) {
    val ctx = LocalContext.current
    val v = Repo.version
    val lista = remember(v) {
        Repo.recordatorios.sortedWith(compareBy<Recordatorio>({ it.tipo }, { it.titulo.lowercase() }))
    }
    if (lista.isEmpty()) {
        Text("Pulsa + para crear tu primer recordatorio.", Modifier.padding(16.dp))
    } else {
        LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
            items(lista, key = { it.id }) { r ->
                ListItem(
                    headlineContent = { Text(r.titulo, fontWeight = FontWeight.SemiBold) },
                    supportingContent = {
                        Column {
                            Text(Repo.describir(r))
                            if (r.categoria.isNotBlank()) Text(r.categoria, color = AZUL)
                            if (r.tipo == Tipo.FIJO) UltimosDias(r)
                        }
                    },
                    trailingContent = {
                        Switch(checked = r.activo, onCheckedChange = { Repo.guardar(ctx, r.copy(activo = it)) })
                    },
                    modifier = Modifier.clickable { onEditar(r) }
                )
                HorizontalDivider()
            }
        }
    }
}

/** Siete puntos: verde hecho, rojo no hecho, gris no tocaba. El último es hoy. */
@Composable
fun UltimosDias(r: Recordatorio) {
    val hoy = LocalDate.now()
    Row(
        Modifier.padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 6 downTo 0) {
            val d = hoy.minusDays(i.toLong())
            val color = when (Repo.estadoDia(r, d)) {
                null -> Color(0xFFE0E0E0)
                true -> Color(0xFF43A047)
                false -> if (i == 0) Color(0xFFFFB300) else Color(0xFFE53935)
            }
            Box(Modifier.size(14.dp).clip(CircleShape).background(color))
        }
        Text("  últimos 7 días", style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun Editor(inicial: Recordatorio, onCerrar: () -> Unit) {
    val ctx = LocalContext.current
    var titulo by remember { mutableStateOf(inicial.titulo) }
    var notas by remember { mutableStateOf(inicial.notas) }
    var categoria by remember { mutableStateOf(inicial.categoria) }
    var tipo by remember { mutableStateOf(inicial.tipo) }
    val horas = remember { mutableStateListOf<String>().apply { addAll(inicial.horas) } }
    val dias = remember { mutableStateListOf<Int>().apply { addAll(inicial.dias) } }
    var fecha by remember { mutableStateOf(inicial.fecha ?: LocalDate.now().toString()) }
    var activo by remember { mutableStateOf(inicial.activo) }
    var error by remember { mutableStateOf("") }
    var confirmarBorrar by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (inicial.id == 0) "Nuevo recordatorio" else "Editar recordatorio") },
                navigationIcon = {
                    IconButton(onClick = onCerrar) { Icon(Icons.Filled.Close, contentDescription = "Cerrar") }
                }
            )
        }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = titulo, onValueChange = { titulo = it },
                label = { Text("Título") }, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notas, onValueChange = { notas = it },
                label = { Text("Notas (opcional)") }, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = categoria, onValueChange = { categoria = it },
                label = { Text("Categoría (opcional): Salud, Casa, Coche...") },
                modifier = Modifier.fillMaxWidth()
            )

            Text("Tipo", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tipo == Tipo.FIJO, onClick = { tipo = Tipo.FIJO },
                    label = { Text("Fijo (se repite)") }
                )
                FilterChip(
                    selected = tipo == Tipo.PUNTUAL, onClick = { tipo = Tipo.PUNTUAL },
                    label = { Text("Puntual (una vez)") }
                )
            }

            if (tipo == Tipo.FIJO) {
                Text("Días (si no marcas ninguno: todos los días)", fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NOMBRES_DIAS.forEachIndexed { i, nombre ->
                        val d = i + 1
                        FilterChip(
                            selected = d in dias,
                            onClick = { if (d in dias) dias.remove(d) else dias.add(d) },
                            label = { Text(nombre) }
                        )
                    }
                }
            } else {
                Text("Fecha", fontWeight = FontWeight.Bold)
                val f = runCatching { LocalDate.parse(fecha) }.getOrDefault(LocalDate.now())
                OutlinedButton(onClick = {
                    DatePickerDialog(
                        ctx,
                        { _, y, m, d -> fecha = LocalDate.of(y, m + 1, d).toString() },
                        f.year, f.monthValue - 1, f.dayOfMonth
                    ).show()
                }) {
                    Text(f.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES)))
                }
            }

            Text("Horas de aviso (toca una para quitarla)", fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                horas.sorted().forEach { h ->
                    InputChip(
                        selected = false,
                        onClick = { horas.remove(h) },
                        label = { Text(h) },
                        trailingIcon = { Icon(Icons.Filled.Close, contentDescription = "Quitar", modifier = Modifier.size(16.dp)) }
                    )
                }
            }
            OutlinedButton(onClick = {
                TimePickerDialog(
                    ctx,
                    { _, hh, mm ->
                        val s = String.format(Locale.US, "%02d:%02d", hh, mm)
                        if (s !in horas) horas.add(s)
                    },
                    9, 0, true
                ).show()
            }) { Text("+ Añadir hora") }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Activo", Modifier.weight(1f))
                Switch(checked = activo, onCheckedChange = { activo = it })
            }

            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)

            Button(
                onClick = {
                    when {
                        titulo.isBlank() -> error = "Ponle un título."
                        horas.isEmpty() -> error = "Añade al menos una hora."
                        else -> {
                            Repo.guardar(
                                ctx,
                                inicial.copy(
                                    titulo = titulo.trim(),
                                    notas = notas.trim(),
                                    categoria = categoria.trim(),
                                    tipo = tipo,
                                    horas = horas.sorted(),
                                    dias = if (tipo == Tipo.FIJO) dias.toSet() else emptySet(),
                                    fecha = if (tipo == Tipo.PUNTUAL) fecha else null,
                                    activo = activo
                                )
                            )
                            onCerrar()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Guardar") }

            if (inicial.id != 0) {
                OutlinedButton(
                    onClick = { confirmarBorrar = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Eliminar") }
            }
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
}

@Composable
fun PantallaAjustes() {
    val ctx = LocalContext.current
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

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Para que los avisos lleguen siempre a su hora, deja estas tres opciones en verde.")
        FilaPermiso("Notificaciones", notifOk) {
            abrir(ctx, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
        }
        FilaPermiso("Alarmas exactas", exactasOk) {
            if (Build.VERSION.SDK_INT >= 31) {
                abrir(ctx, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
            }
        }
        FilaPermiso("Sin ahorro de batería", bateriaOk) {
            abrir(ctx, Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
        }
        OutlinedButton(
            onClick = { abrir(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Abrir ajustes de la app (inicio automático, etc.)") }
        Button(onClick = { Notif.prueba(ctx) }, modifier = Modifier.fillMaxWidth()) {
            Text("Probar una notificación")
        }
        Text(
            "Versión ${runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrDefault("?")}",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
fun FilaPermiso(nombre: String, ok: Boolean, onArreglar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(if (ok) Color(0xFF43A047) else Color(0xFFE53935))
        )
        Text("  $nombre", Modifier.weight(1f))
        if (!ok) TextButton(onClick = onArreglar) { Text("Activar") }
    }
}

private fun abrir(ctx: Context, intent: Intent) {
    try {
        ctx.startActivity(intent)
    } catch (e: Exception) {
        ctx.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
        )
    }
}
