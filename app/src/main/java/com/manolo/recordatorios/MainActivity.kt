package com.manolo.recordatorios

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(0xFF0F0915.toInt())
        )
        super.onCreate(savedInstanceState)
        Repo.cargar(this)
        Notif.crearCanales(this)
        Alarmas.programarTodo(this)
        setContent { TemaNeon { App() } }
    }

    override fun onPause() {
        super.onPause()
        Sonido.parar()
    }
}

@Composable
fun TemaNeon(contenido: @Composable () -> Unit) {
    val b = Typography()
    val f = Chakra
    val tipografia = Typography(
        displayLarge = b.displayLarge.copy(fontFamily = f), displayMedium = b.displayMedium.copy(fontFamily = f),
        displaySmall = b.displaySmall.copy(fontFamily = f), headlineLarge = b.headlineLarge.copy(fontFamily = f),
        headlineMedium = b.headlineMedium.copy(fontFamily = f), headlineSmall = b.headlineSmall.copy(fontFamily = f),
        titleLarge = b.titleLarge.copy(fontFamily = f, fontWeight = FontWeight.Bold), titleMedium = b.titleMedium.copy(fontFamily = f),
        titleSmall = b.titleSmall.copy(fontFamily = f), bodyLarge = b.bodyLarge.copy(fontFamily = f),
        bodyMedium = b.bodyMedium.copy(fontFamily = f), bodySmall = b.bodySmall.copy(fontFamily = f),
        labelLarge = b.labelLarge.copy(fontFamily = f), labelMedium = b.labelMedium.copy(fontFamily = f),
        labelSmall = b.labelSmall.copy(fontFamily = f)
    )
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Col.rosa, onPrimary = Col.fondo,
            secondary = Col.violeta, background = Col.fondo, onBackground = Col.texto,
            surface = Col.panel, onSurface = Col.texto, onSurfaceVariant = Col.texto2,
            surfaceContainerHigh = Col.panel, surfaceContainer = Col.panel, surfaceContainerHighest = Col.panel2,
            outline = Col.bordeMedio
        ),
        typography = tipografia,
        content = contenido
    )
}

@Composable
fun App() {
    var pantalla by remember { mutableStateOf(Pantalla.INICIO) }
    var tipoLista by remember { mutableStateOf(Tipo.DIARIO) }
    var editando by remember { mutableStateOf<Recordatorio?>(null) }
    val permisoNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) permisoNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val ir: (Pantalla) -> Unit = { pantalla = it }
    val nuevo: (Tipo) -> Unit = { t -> editando = Recordatorio(id = 0, titulo = "", tipo = t) }
    val editar: (Recordatorio) -> Unit = { editando = it }

    Box(
        Modifier
            .fillMaxSize()
            .background(Col.fondo)
    ) {
        val actual = editando
        if (actual != null) {
            BackHandler { editando = null }
            Editor(actual, onCerrar = { editando = null })
        } else {
            BackHandler(enabled = pantalla != Pantalla.INICIO) { pantalla = Pantalla.INICIO }
            when (pantalla) {
                Pantalla.INICIO -> PantallaInicio(ir, { t -> tipoLista = t; pantalla = Pantalla.LISTA }, editar) { nuevo(Tipo.DIARIO) }
                Pantalla.HOY -> PantallaHoy(ir, editar) { nuevo(Tipo.DIARIO) }
                Pantalla.CALENDARIO -> PantallaCalendario(ir, editar) { nuevo(Tipo.PUNTUAL) }
                Pantalla.AJUSTES -> PantallaAjustes(ir) { nuevo(Tipo.DIARIO) }
                Pantalla.LISTA -> PantallaLista(tipoLista, { pantalla = Pantalla.INICIO }, editar) { nuevo(tipoLista) }
                Pantalla.AGUA -> PantallaAgua { pantalla = Pantalla.INICIO }
                Pantalla.SALUD -> PantallaSalud({ pantalla = Pantalla.INICIO }, editar)
                Pantalla.VOZ -> PantallaDictado(
                    onCerrar = { pantalla = Pantalla.INICIO },
                    onEditar = { r -> pantalla = Pantalla.INICIO; editando = r }
                )
            }
        }
    }
}

@Composable
fun PantallaInicio(
    ir: (Pantalla) -> Unit,
    abrirLista: (Tipo) -> Unit,
    editar: (Recordatorio) -> Unit,
    nuevo: () -> Unit
) {
    val v = Repo.version
    val hoy = LocalDate.now()
    val deHoy = remember(v, hoy) { Repo.ocurrenciasDe(hoy) }
    val hechas = deHoy.count { Repo.estaHecho(it.clave) }
    val proximos = remember(v) { Repo.proximas(LocalDateTime.now(), 3) }
    val todos = Repo.recordatorios
    val nDiarios = todos.count { it.tipo == Tipo.DIARIO && it.activo && it.salud == null }
    val nFijos = todos.count { it.tipo == Tipo.FIJO && it.activo && it.salud == null }
    val nPuntuales = todos.count { it.tipo == Tipo.PUNTUAL && it.salud == null && (it.fecha ?: "") >= hoy.toString() }
    val hora = LocalTime.now().hour
    val saludo = when {
        hora < 6 -> "Buenas noches"
        hora < 14 -> "Buenos días"
        hora < 21 -> "Buenas tardes"
        else -> "Buenas noches"
    }
    val siguiente = proximos.firstOrNull()
    var verKefir by remember { mutableStateOf(false) }
    if (verKefir) DialogoKefir { verKefir = false }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // --- Saludo y micrófono ---
            Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier
                        .weight(1f)
                        .clickable { ir(Pantalla.AJUSTES) }
                ) {
                    Etiqueta(hoy.format(DateTimeFormatter.ofPattern("EEEE d MMM", ES)) + " · " + saludo)
                    TextoBrillo(
                        Repo.usuario.ifBlank { "Hola" }.uppercase(ES), Col.texto, 30.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Box(
                    Modifier
                        .size(54.dp)
                        .shadow(14.dp, CircleShape, ambientColor = Col.rosa, spotColor = Col.rosa)
                        .clip(CircleShape)
                        .background(Col.fondo)
                        .border(2.dp, Col.rosa, CircleShape)
                        .clickable { ir(Pantalla.VOZ) },
                    contentAlignment = Alignment.Center
                ) {
                    Dibujo("voz", 32.dp)
                }
            }

            // --- Anillo del día ---
            Panel(
                Modifier
                    .padding(top = 18.dp)
                    .fillMaxWidth(), corte = 16.dp, onClick = { ir(Pantalla.HOY) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    AnilloNeon(
                        if (deHoy.isEmpty()) 0f else hechas.toFloat() / deHoy.size, 128.dp,
                        listOf(Col.rosa, Col.naranja), Color(0xFF2A1A33)
                    ) {
                        Text("$hechas/${deHoy.size}", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Col.texto)
                        Etiqueta("hechos")
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Etiqueta("Siguiente aviso")
                        if (siguiente == null) {
                            Text("Nada pendiente", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Col.texto)
                        } else {
                            Text(
                                siguiente.rec.titulo, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Col.texto,
                                maxLines = 2, overflow = TextOverflow.Ellipsis
                            )
                            TextoBrillo(siguiente.hora, Col.naranja, 34.sp)
                            Text(cuantoFalta(siguiente.momento), fontSize = 13.sp, color = Col.texto2)
                        }
                    }
                }
            }

            // --- Mosaicos ---
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Mosaico("Diarios", nDiarios.toString(), "todos los días", estiloTipo(Tipo.DIARIO), Modifier.weight(1f)) {
                    abrirLista(Tipo.DIARIO)
                }
                Mosaico("Fijos", nFijos.toString(), "algunos días", estiloTipo(Tipo.FIJO), Modifier.weight(1f)) {
                    abrirLista(Tipo.FIJO)
                }
            }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Mosaico("Puntuales", nPuntuales.toString(), "próximos", estiloTipo(Tipo.PUNTUAL), Modifier.weight(1f)) {
                    abrirLista(Tipo.PUNTUAL)
                }
                MosaicoAgua(Modifier.weight(1f)) { ir(Pantalla.AGUA) }
            }
            MosaicoSalud(Modifier.padding(top = 10.dp)) { ir(Pantalla.SALUD) }
            FranjaKefir(Modifier.padding(top = 10.dp)) { verKefir = true }

            // --- Próximos ---
            Etiqueta("Próximos", Modifier.padding(top = 18.dp, bottom = 8.dp))
            if (proximos.isEmpty()) {
                Text("No hay avisos pendientes. Pulsa + o el micrófono para crear uno.", color = Col.texto2, fontSize = 14.sp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (o in proximos) {
                    FilaOcurrencia(
                        o, (if (o.fecha == hoy) "" else etiquetaDia(o.fecha) + " · ") + extrasDe(o.rec),
                        onClick = { editar(o.rec) }, onCheck = null
                    )
                }
            }
            Spacer(Modifier.height(44.dp))
        }
        BarraNav(Pantalla.INICIO, ir, nuevo)
    }
}

fun cuantoFalta(momento: LocalDateTime): String {
    val min = Duration.between(LocalDateTime.now(), momento).toMinutes().coerceAtLeast(0)
    return when {
        min < 1 -> "ahora mismo"
        min < 60 -> "dentro de $min min"
        min < 24 * 60 -> "dentro de ${min / 60} h ${min % 60} min"
        else -> "dentro de ${min / (24 * 60)} días"
    }
}

/** Anillo de progreso de neón con contenido en el centro. */
@Composable
fun AnilloNeon(
    fraccion: Float,
    tam: Dp,
    colores: List<Color>,
    pista: Color,
    grosor: Dp = 11.dp,
    contenido: @Composable () -> Unit
) {
    val f = fraccion.coerceIn(0f, 1f)
    Box(Modifier.size(tam), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(tam)) {
            val w = grosor.toPx()
            val margen = w * 1.4f
            val tl = Offset(margen, margen)
            val sz = Size(size.width - 2 * margen, size.height - 2 * margen)
            drawCircle(
                colores.first().copy(alpha = 0.35f), radius = size.minDimension / 2 - 1.dp.toPx(),
                style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 7.dp.toPx())))
            )
            drawArc(pista, 0f, 360f, false, topLeft = tl, size = sz, style = Stroke(w))
            if (f > 0f) {
                val pincel = Brush.sweepGradient(colores + colores.first())
                drawArc(colores.first().copy(alpha = 0.25f), -90f, 360f * f, false, topLeft = tl, size = sz, style = Stroke(w * 2.2f, cap = StrokeCap.Round))
                drawArc(pincel, -90f, 360f * f, false, topLeft = tl, size = sz, style = Stroke(w, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) { contenido() }
    }
}

@Composable
fun Mosaico(titulo: String, numero: String, sub: String, e: Estilo, modifier: Modifier, onClick: () -> Unit) {
    Panel(modifier, borde = e.color, corte = 12.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Etiqueta(titulo, color = e.claro)
                Text(
                    numero, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Col.texto,
                    style = TextStyle(shadow = brillo(e.color))
                )
                Text(sub, fontSize = 12.sp, color = Col.texto2)
            }
            Dibujo(e.dibujo, 46.dp)
        }
    }
}
