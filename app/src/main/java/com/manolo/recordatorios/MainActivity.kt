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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE)
        )
        super.onCreate(savedInstanceState)
        Repo.cargar(this)
        Notif.crearCanales(this)
        Alarmas.programarTodo(this)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Col.azul)) {
                App()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        Sonido.parar()
    }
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
    val racha = remember(v, hoy) { Repo.racha(hoy) }
    val todos = Repo.recordatorios
    val nDiarios = todos.count { it.tipo == Tipo.DIARIO }
    val nFijos = todos.count { it.tipo == Tipo.FIJO }
    val nPuntuales = todos.count { it.tipo == Tipo.PUNTUAL && (it.fecha ?: "") >= hoy.toString() }
    val hora = LocalTime.now().hour
    val saludo = when {
        hora < 6 -> "Buenas noches"
        hora < 14 -> "Buenos días"
        hora < 21 -> "Buenas tardes"
        else -> "Buenas noches"
    }
    val mensaje = when {
        deHoy.isEmpty() -> "Hoy no tienes nada"
        hechas == deHoy.size -> "¡Todo hecho hoy!"
        hechas * 2 >= deHoy.size -> "¡Vas muy bien hoy!"
        else -> "¡Vamos allá!"
    }
    val siguiente = proximos.firstOrNull()
    var verKefir by remember { mutableStateOf(false) }
    if (verKefir) DialogoKefir { verKefir = false }

    Column(
        Modifier
            .fillMaxSize()
            .background(Col.inicio)
            .statusBarsPadding()
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(fechaLarga(hoy), fontSize = 14.sp, color = Col.tinta.copy(alpha = 0.8f), fontWeight = FontWeight.Medium)
                    Text("$saludo, Manolo", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Col.tinta)
                }
                BotonBlanco(Ico.campana, "Ajustes de avisos") { ir(Pantalla.AJUSTES) }
            }

            Row(
                Modifier
                    .padding(top = 20.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Col.azulOscuro)
                    .clickable { ir(Pantalla.HOY) }
                    .padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Anillo(hechas, deHoy.size)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(mensaje, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Siguiente aviso", color = Color(0xFFD6DEF5), fontSize = 13.sp)
                    Text(
                        if (siguiente == null) "Nada pendiente"
                        else "${siguiente.rec.titulo} · " +
                            (if (siguiente.fecha == hoy) "" else etiquetaDia(siguiente.fecha) + " ") + siguiente.hora,
                        color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Mosaico("Diarios", "$nDiarios recordatorios", estiloTipo(Tipo.DIARIO), Ico.sol, Modifier.weight(1f)) {
                    abrirLista(Tipo.DIARIO)
                }
                Mosaico("Fijos", "$nFijos · algunos días", estiloTipo(Tipo.FIJO), Ico.repetir, Modifier.weight(1f)) {
                    abrirLista(Tipo.FIJO)
                }
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Mosaico("Puntuales", "$nPuntuales próximos", estiloTipo(Tipo.PUNTUAL), Ico.calendario, Modifier.weight(1f)) {
                    abrirLista(Tipo.PUNTUAL)
                }
                Mosaico(
                    "Racha", if (racha == 1) "1 día seguido" else "$racha días seguidos",
                    Estilo(Color(0xFFDDF4E8), Col.verde, Color(0xFF146B45)), Ico.fuego, Modifier.weight(1f)
                ) { ir(Pantalla.CALENDARIO) }
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MosaicoAgua(Modifier.weight(1f)) { ir(Pantalla.AGUA) }
                MosaicoKefir(Modifier.weight(1f)) { verKefir = true }
            }

            Row(
                Modifier.padding(top = 22.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Próximos", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Col.tinta, modifier = Modifier.weight(1f))
                Text(
                    "Ver todo", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Col.tinta,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { ir(Pantalla.HOY) }
                        .padding(8.dp)
                )
            }
            if (proximos.isEmpty()) {
                Tarjeta { Text("No hay avisos pendientes. Pulsa + para crear uno.", color = Col.gris, fontSize = 14.sp) }
            }
            for (o in proximos) {
                val extra = extrasDe(o.rec)
                FilaOcurrencia(
                    o,
                    etiquetaDia(o.fecha) + " · " + o.hora + (if (extra.isNotEmpty()) " · $extra" else ""),
                    onClick = { editar(o.rec) },
                    onCheck = null
                )
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(40.dp))
        }
        BarraNav(Pantalla.INICIO, ir, nuevo)
    }
}

@Composable
fun Anillo(hechas: Int, total: Int) {
    val fraccion = if (total == 0) 0f else hechas.toFloat() / total
    Box(Modifier.size(88.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(88.dp)) {
            val w = 10.dp.toPx()
            val tl = Offset(w / 2, w / 2)
            val tam = Size(size.width - w, size.height - w)
            drawArc(Color.White.copy(alpha = 0.18f), 0f, 360f, false, topLeft = tl, size = tam, style = Stroke(w))
            if (fraccion > 0f) {
                drawArc(
                    Col.menta, -90f, 360f * fraccion, false, topLeft = tl, size = tam,
                    style = Stroke(w, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$hechas/$total", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text("hechos", color = Color.White, fontSize = 11.sp)
        }
    }
}

@Composable
fun Mosaico(titulo: String, sub: String, e: Estilo, icono: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(e.fondo)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(e.fuerte),
            contentAlignment = Alignment.Center
        ) {
            Icon(icono, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Text(titulo, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = e.texto)
        Text(sub, fontSize = 13.sp, color = e.texto)
    }
}
