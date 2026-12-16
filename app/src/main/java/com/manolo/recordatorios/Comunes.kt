package com.manolo.recordatorios

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val ES: Locale = Locale.forLanguageTag("es-ES")

object Col {
    val inicio = Color(0xFFBCAD0B)
    val hoy = Color(0xFF172554)
    val nuevo = Color(0xFFFE0F0F)
    val calendario = Color(0xFF5B34D6)
    val ajustes = Color(0xFF0F766E)
    val tinta = Color(0xFF18223A)
    val gris = Color(0xFF5B6478)
    val azul = Color(0xFF2F5BEA)
    val azulOscuro = Color(0xFF1E3A8A)
    val verde = Color(0xFF1E9461)
    val menta = Color(0xFF7EE2B8)
    val borde = Color(0xFFC5CBD8)
    val rojo = Color(0xFFD92D20)
    val ambar = Color(0xFFFFC24B)
}

data class Estilo(val fondo: Color, val fuerte: Color, val texto: Color)

fun estiloTipo(t: Tipo): Estilo = when (t) {
    Tipo.DIARIO -> Estilo(Color(0xFFE4ECFF), Color(0xFF2F5BEA), Color(0xFF1B3A9E))
    Tipo.FIJO -> Estilo(Color(0xFFEEE7FF), Color(0xFF6D45E0), Color(0xFF4A2AB0))
    Tipo.PUNTUAL -> Estilo(Color(0xFFFFEBDC), Color(0xFFE8650F), Color(0xFF9A420A))
}

fun nombreTipo(t: Tipo) = when (t) {
    Tipo.DIARIO -> "Diario"
    Tipo.FIJO -> "Fijo"
    Tipo.PUNTUAL -> "Puntual"
}

fun iconoTipo(t: Tipo): ImageVector = when (t) {
    Tipo.DIARIO -> Ico.sol
    Tipo.FIJO -> Ico.repetir
    Tipo.PUNTUAL -> Ico.calendario
}

data class Categoria(val nombre: String, val icono: ImageVector, val fondo: Color, val color: Color)

val CATEGORIAS: List<Categoria> by lazy {
    listOf(
        Categoria("Casa", Ico.planta, Color(0xFFDDF4E8), Color(0xFF1E9461)),
        Categoria("Salud", Ico.corazon, Color(0xFFFFE4E6), Color(0xFFC81E4A)),
        Categoria("Coche", Ico.coche, Color(0xFFFFEBDC), Color(0xFFE8650F)),
        Categoria("Pagos", Ico.tarjeta, Color(0xFFEEE7FF), Color(0xFF6D45E0)),
        Categoria("Otra", Ico.campana, Color(0xFFE4ECFF), Color(0xFF2F5BEA))
    )
}

fun categoria(nombre: String): Categoria =
    CATEGORIAS.find { it.nombre.equals(nombre, ignoreCase = true) } ?: CATEGORIAS.last()

fun etiquetaDia(d: LocalDate): String {
    val hoy = LocalDate.now()
    return when (d) {
        hoy -> "Hoy"
        hoy.plusDays(1) -> "Mañana"
        hoy.minusDays(1) -> "Ayer"
        else -> d.format(DateTimeFormatter.ofPattern("EEEE d", ES)).replaceFirstChar { it.uppercase() }
    }
}

fun fechaLarga(d: LocalDate): String =
    d.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", ES)).replaceFirstChar { it.uppercase() }

fun nombreArchivo(ctx: Context, uriTexto: String): String {
    return try {
        ctx.contentResolver.query(Uri.parse(uriTexto), arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            ?: "Archivo"
    } catch (e: Exception) {
        "Archivo (ya no disponible)"
    }
}

fun abrirAdjunto(ctx: Context, uriTexto: String) {
    try {
        val uri = Uri.parse(uriTexto)
        val tipo = ctx.contentResolver.getType(uri) ?: "*/*"
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, tipo)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (e: Exception) {
        // No hay app para abrirlo o el archivo ya no existe.
    }
}

fun extrasDe(r: Recordatorio): String {
    val partes = mutableListOf<String>()
    if (r.categoria != "Otra") partes.add(r.categoria)
    if (r.adjuntos.isNotEmpty()) partes.add(if (r.adjuntos.size == 1) "1 adjunto" else "${r.adjuntos.size} adjuntos")
    if (r.voz != null) partes.add("voz")
    return partes.joinToString(" · ")
}

// ---------- Piezas de la interfaz ----------

@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    val base = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(Color.White)
    Row(
        modifier = (if (onClick != null) base.clickable(onClick = onClick) else base)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
fun CuadroIcono(icono: ImageVector, fondo: Color, color: Color, tam: Dp = 36.dp, redondeo: Dp = 10.dp) {
    Box(
        Modifier
            .size(tam)
            .clip(RoundedCornerShape(redondeo))
            .background(fondo),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(tam * 0.5f))
    }
}

@Composable
fun CirculoCheck(hecho: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (hecho) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Col.verde),
                contentAlignment = Alignment.Center
            ) {
                Icon(Ico.check, contentDescription = "Hecho", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        } else {
            Box(
                Modifier
                    .size(28.dp)
                    .border(2.dp, Col.borde, CircleShape)
            )
        }
    }
}

@Composable
fun BotonBlanco(icono: ImageVector, descripcion: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, contentDescription = descripcion, tint = Col.tinta, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun Cabecera(titulo: String, onAtras: (() -> Unit)?, iconoAtras: ImageVector = Ico.atras, extra: @Composable () -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onAtras != null) BotonBlanco(iconoAtras, "Volver", onAtras)
        Text(
            titulo, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        extra()
    }
}

@Composable
fun Etiqueta(texto: String, color: Color = Color.White) {
    Text(
        texto.uppercase(ES), color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp)
    )
}

@Composable
fun Insignia(texto: String, fondo: Color, color: Color) {
    Text(
        texto, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(fondo)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

/** Una fila con un aviso: icono de su categoría, título, detalle y el check. */
@Composable
fun FilaOcurrencia(o: Ocurrencia, detalle: String, onClick: () -> Unit, onCheck: (() -> Unit)?) {
    val hecho = Repo.estaHecho(o.clave)
    val cat = categoria(o.rec.categoria)
    Tarjeta(modifier = Modifier.alpha(if (hecho) 0.72f else 1f), onClick = onClick) {
        CuadroIcono(cat.icono, cat.fondo, cat.color)
        Column(Modifier.weight(1f)) {
            Text(
                o.rec.titulo, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Col.tinta,
                textDecoration = if (hecho) TextDecoration.LineThrough else null,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text(detalle, fontSize = 13.sp, color = Col.gris, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (o.rec.tipo == Tipo.PUNTUAL) {
            val e = estiloTipo(Tipo.PUNTUAL)
            Insignia("Puntual", e.fondo, e.texto)
        }
        if (onCheck != null) CirculoCheck(hecho, onCheck)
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
                true -> Col.verde
                false -> if (i == 0) Col.ambar else Col.rojo
            }
            Box(
                Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text("  últimos 7 días", fontSize = 12.sp, color = Col.gris)
    }
}

enum class Pantalla { INICIO, HOY, CALENDARIO, AJUSTES, LISTA, AGUA }

@Composable
fun BarraNav(actual: Pantalla, ir: (Pantalla) -> Unit, nuevo: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(Color.White)
                .navigationBarsPadding()
                .height(68.dp)
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.Top
        ) {
            ItemNav(Ico.inicio, "Inicio", actual == Pantalla.INICIO) { ir(Pantalla.INICIO) }
            ItemNav(Ico.hoy, "Hoy", actual == Pantalla.HOY) { ir(Pantalla.HOY) }
            Box(Modifier.width(64.dp))
            ItemNav(Ico.calendario, "Calendario", actual == Pantalla.CALENDARIO) { ir(Pantalla.CALENDARIO) }
            ItemNav(Ico.ajustes, "Ajustes", actual == Pantalla.AJUSTES) { ir(Pantalla.AJUSTES) }
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-24).dp)
                .size(60.dp)
                .shadow(8.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(Col.azul)
                .clickable(onClick = nuevo),
            contentAlignment = Alignment.Center
        ) {
            Icon(Ico.mas, contentDescription = "Nuevo recordatorio", tint = Color.White, modifier = Modifier.size(30.dp))
        }
    }
}

@Composable
private fun ItemNav(icono: ImageVector, texto: String, activo: Boolean, onClick: () -> Unit) {
    val color = if (activo) Col.azulOscuro else Col.gris
    Column(
        Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        Text(texto, fontSize = 12.sp, color = color, fontWeight = if (activo) FontWeight.Bold else FontWeight.SemiBold)
    }
}

/** Botón blanco grande con icono y texto. */
@Composable
fun BotonGrande(
    texto: String,
    icono: ImageVector?,
    colorIcono: Color,
    modifier: Modifier = Modifier,
    colorTexto: Color = Col.tinta,
    fondo: Color = Color.White,
    onClick: () -> Unit
) {
    Row(
        modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(fondo)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icono != null) {
            Icon(icono, contentDescription = null, tint = colorIcono, modifier = Modifier.size(20.dp))
            Box(Modifier.width(8.dp))
        }
        Text(texto, color = colorTexto, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
