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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val ES: Locale = Locale.forLanguageTag("es-ES")

val Chakra = FontFamily(
    Font(R.font.chakra_regular, FontWeight.Normal),
    Font(R.font.chakra_medium, FontWeight.Medium),
    Font(R.font.chakra_semibold, FontWeight.SemiBold),
    Font(R.font.chakra_bold, FontWeight.Bold)
)

object Col {
    val fondo = Color(0xFF0B0710)
    val panel = Color(0xFF150D1D)
    val panel2 = Color(0xFF120A18)
    val barra = Color(0xFF0F0915)
    val borde = Color(0xFF2A1A33)
    val bordeMedio = Color(0xFF3A2A45)
    val texto = Color(0xFFF2E9F7)
    val texto2 = Color(0xFFB9A8C6)
    val texto3 = Color(0xFF8E7C9C)
    val rosa = Color(0xFFFF3EA5)
    val rosaClaro = Color(0xFFFF7AC2)
    val naranja = Color(0xFFFF7A1A)
    val naranjaClaro = Color(0xFFFFA766)
    val violeta = Color(0xFFA24BFF)
    val violetaClaro = Color(0xFFC79BFF)
    val cian = Color(0xFF22D3EE)
    val cianClaro = Color(0xFF7DE8F7)
    val verde = Color(0xFF3DFFA2)
    val rojo = Color(0xFFFF6B6B)
    val crema = Color(0xFFFFD68C)
}

data class Estilo(val color: Color, val claro: Color, val dibujo: String)

fun estiloTipo(t: Tipo): Estilo = when (t) {
    Tipo.DIARIO -> Estilo(Col.rosa, Col.rosaClaro, "diario")
    Tipo.FIJO -> Estilo(Col.violeta, Col.violetaClaro, "fijo")
    Tipo.PUNTUAL -> Estilo(Col.naranja, Col.naranjaClaro, "puntual")
}

fun nombreTipo(t: Tipo) = when (t) {
    Tipo.DIARIO -> "Diario"
    Tipo.FIJO -> "Fijo"
    Tipo.PUNTUAL -> "Puntual"
}

data class Categoria(val nombre: String, val color: Color)

val CATEGORIAS: List<Categoria> = listOf(
    Categoria("Casa", Col.verde),
    Categoria("Salud", Col.rosa),
    Categoria("Coche", Col.naranja),
    Categoria("Pagos", Col.violeta),
    Categoria("Otra", Col.rosaClaro)
)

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

fun fechaCorta(fecha: String?): String = runCatching {
    LocalDate.parse(fecha).format(DateTimeFormatter.ofPattern("d MMM yyyy", ES))
}.getOrDefault("?")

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

fun textoIntervalo(min: Int): String = when {
    min % 60 == 0 -> "${min / 60} h"
    min > 60 -> "${min / 60} h ${min % 60} min"
    else -> "$min min"
}

fun extrasDe(r: Recordatorio): String {
    val partes = mutableListOf<String>()
    if (r.intervalo > 0) partes.add("cada " + textoIntervalo(r.intervalo))
    if (r.categoria != "Otra") partes.add(r.categoria)
    if (r.adjuntos.isNotEmpty()) partes.add(if (r.adjuntos.size == 1) "1 adjunto" else "${r.adjuntos.size} adjuntos")
    if (r.voz != null) partes.add("voz")
    return partes.joinToString(" · ")
}

// ======================= PIEZAS =======================

fun cortado(c: Dp = 14.dp) = CutCornerShape(topStart = c, bottomEnd = c)

fun brillo(color: Color, radio: Float = 18f) = Shadow(color = color.copy(alpha = 0.8f), offset = Offset.Zero, blurRadius = radio)

/** Texto en mayúsculas separado, como las etiquetas del boceto. */
@Composable
fun Etiqueta(texto: String, modifier: Modifier = Modifier, color: Color = Col.texto2) {
    Text(
        texto.uppercase(ES), color = color, fontSize = 12.sp, letterSpacing = 2.sp,
        fontWeight = FontWeight.Medium, modifier = modifier
    )
}

@Composable
fun TextoBrillo(texto: String, color: Color, tam: TextUnit, modifier: Modifier = Modifier, peso: FontWeight = FontWeight.Bold) {
    Text(
        texto, color = color, fontSize = tam, fontWeight = peso, modifier = modifier,
        style = TextStyle(shadow = brillo(color))
    )
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    borde: Color = Col.rosa,
    corte: Dp = 14.dp,
    relleno: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val forma = cortado(corte)
    val base = modifier
        .clip(forma)
        .background(Col.panel)
        .border(1.dp, borde.copy(alpha = 0.4f), forma)
    Column(
        (if (onClick != null) base.clickable(onClick = onClick) else base).padding(relleno),
        content = content
    )
}

@Composable
fun FilaPanel(
    modifier: Modifier = Modifier,
    borde: Color = Col.borde,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    val base = modifier
        .fillMaxWidth()
        .background(Col.panel2)
        .border(1.dp, borde, RectangleShape)
    Row(
        (if (onClick != null) base.clickable(onClick = onClick) else base).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

/** Cuadro oscuro con un dibujo dentro. */
@Composable
fun CuadroDibujo(dibujo: String, color: Color, tam: Dp = 40.dp) {
    Box(
        Modifier
            .size(tam)
            .clip(cortado(tam / 5))
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.45f), cortado(tam / 5)),
        contentAlignment = Alignment.Center
    ) {
        Dibujo(dibujo, tam * 0.72f)
    }
}

@Composable
fun BotonCuadro(icono: ImageVector, descripcion: String, color: Color = Col.rosa, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .border(1.dp, color.copy(alpha = 0.55f), RectangleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, contentDescription = descripcion, tint = Col.texto, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun Cabecera(
    titulo: String,
    onAtras: (() -> Unit)?,
    iconoAtras: ImageVector = Ico.atras,
    color: Color = Col.rosa,
    extra: @Composable () -> Unit = {}
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onAtras != null) BotonCuadro(iconoAtras, "Volver", color, onAtras)
        Text(
            titulo.uppercase(ES), color = Col.texto, fontSize = 20.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = TextStyle(shadow = brillo(color, 14f)),
            modifier = Modifier.weight(1f)
        )
        extra()
    }
}

/** Botón de neón: relleno (principal) o solo con borde. */
@Composable
fun BotonNeon(
    texto: String,
    color: Color,
    modifier: Modifier = Modifier,
    relleno: Boolean = false,
    icono: ImageVector? = null,
    alto: Dp = 48.dp,
    activo: Boolean = true,
    onClick: () -> Unit
) {
    val c = if (activo) color else Col.texto3
    val base = modifier
        .height(alto)
        .then(if (relleno && activo) Modifier.shadow(12.dp, RectangleShape, ambientColor = c, spotColor = c) else Modifier)
        .background(if (relleno) c else c.copy(alpha = 0.08f))
        .border(1.dp, c, RectangleShape)
    Row(
        (if (activo) base.clickable(onClick = onClick) else base).padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icono != null) {
            Icon(icono, contentDescription = null, tint = if (relleno) Col.fondo else c, modifier = Modifier.size(18.dp))
            Box(Modifier.width(8.dp))
        }
        Text(
            texto.uppercase(ES), color = if (relleno) Col.fondo else c, fontSize = 14.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

/** Opción seleccionable (chip). */
@Composable
fun Opcion(texto: String, seleccionada: Boolean, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        texto, color = if (seleccionada) color else Col.texto2, fontSize = 14.sp,
        fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Medium,
        textAlign = TextAlign.Center, maxLines = 1,
        modifier = modifier
            .background(if (seleccionada) color.copy(alpha = 0.15f) else Color.Transparent)
            .border(1.dp, if (seleccionada) color else Col.bordeMedio, RectangleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    )
}

@Composable
fun Interruptor(activo: Boolean, color: Color = Col.rosa, onCambio: (Boolean) -> Unit) {
    Switch(
        checked = activo, onCheckedChange = onCambio,
        colors = SwitchDefaults.colors(
            checkedThumbColor = color,
            checkedTrackColor = color.copy(alpha = 0.3f),
            checkedBorderColor = color,
            uncheckedThumbColor = Col.texto3,
            uncheckedTrackColor = Col.panel,
            uncheckedBorderColor = Col.bordeMedio
        )
    )
}

@Composable
fun CampoTexto(
    valor: String,
    onCambio: (String) -> Unit,
    modifier: Modifier = Modifier,
    pista: String = "",
    color: Color = Col.rosa,
    numerico: Boolean = false,
    unaLinea: Boolean = true,
    sufijo: String? = null
) {
    OutlinedTextField(
        value = valor, onValueChange = onCambio,
        placeholder = if (pista.isNotEmpty()) ({ Text(pista, color = Col.texto3) }) else null,
        suffix = if (sufijo != null) ({ Text(sufijo, color = Col.texto2) }) else null,
        singleLine = unaLinea,
        shape = RectangleShape,
        keyboardOptions = if (numerico) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        textStyle = TextStyle(fontFamily = Chakra, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Col.texto),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Col.panel,
            unfocusedContainerColor = Col.panel,
            focusedBorderColor = color,
            unfocusedBorderColor = color.copy(alpha = 0.5f),
            cursorColor = color,
            focusedTextColor = Col.texto,
            unfocusedTextColor = Col.texto
        ),
        modifier = modifier
    )
}

/** Rombo para marcar hecho / no hecho. */
@Composable
fun CirculoCheck(hecho: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(20.dp)
                .rotate(45f)
                .then(if (hecho) Modifier.shadow(8.dp, RectangleShape, ambientColor = Col.verde, spotColor = Col.verde) else Modifier)
                .background(if (hecho) Col.verde else Color.Transparent)
                .border(2.dp, if (hecho) Col.verde else Color(0xFF5A4566), RectangleShape)
        )
        if (hecho) Icon(Ico.check, contentDescription = "Hecho", tint = Col.fondo, modifier = Modifier.size(13.dp))
    }
}

@Composable
fun Insignia(texto: String, color: Color) {
    Text(
        texto.uppercase(ES), color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
        modifier = Modifier
            .border(1.dp, color.copy(alpha = 0.6f), RectangleShape)
            .padding(horizontal = 6.dp, vertical = 3.dp)
    )
}

/** Fila de un aviso: hora, dibujo de la categoría, título, detalle y rombo. */
@Composable
fun FilaOcurrencia(o: Ocurrencia, detalle: String, onClick: () -> Unit, onCheck: (() -> Unit)?) {
    val hecho = Repo.estaHecho(o.clave)
    val e = estiloTipo(o.rec.tipo)
    val cat = categoria(o.rec.categoria)
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (hecho) 0.6f else 1f)
            .background(Col.panel2)
            .drawBehind { drawRect(e.color, size = Size(3.dp.toPx(), size.height)) }
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            o.hora, color = e.claro, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            style = TextStyle(shadow = brillo(e.color, 10f)), modifier = Modifier.width(54.dp)
        )
        CuadroDibujo(cat.nombre, cat.color, 34.dp)
        Column(Modifier.weight(1f)) {
            Text(
                o.rec.titulo, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Col.texto,
                textDecoration = if (hecho) TextDecoration.LineThrough else null,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            if (detalle.isNotBlank()) Text(detalle, fontSize = 12.sp, color = Col.texto2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onCheck != null) CirculoCheck(hecho, onCheck) else Box(Modifier.width(8.dp))
    }
}

/** Siete rombos: verde hecho, rojo no hecho, gris no tocaba. El último es hoy. */
@Composable
fun UltimosDias(r: Recordatorio) {
    val hoy = LocalDate.now()
    Row(
        Modifier.padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 6 downTo 0) {
            val d = hoy.minusDays(i.toLong())
            val color = when (Repo.estadoDia(r, d)) {
                null -> Col.bordeMedio
                true -> Col.verde
                false -> if (i == 0) Col.naranja else Col.rojo
            }
            Box(
                Modifier
                    .size(9.dp)
                    .rotate(45f)
                    .background(color)
            )
        }
        Text("  7 días", fontSize = 11.sp, color = Col.texto3)
    }
}

enum class Pantalla { INICIO, HOY, CALENDARIO, AJUSTES, LISTA, AGUA, VOZ, SALUD }

@Composable
fun BarraNav(actual: Pantalla, ir: (Pantalla) -> Unit, nuevo: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(Col.barra)
                .drawBehind { drawRect(Col.rosa.copy(alpha = 0.45f), size = Size(size.width, 1.dp.toPx())) }
                .navigationBarsPadding()
                .height(66.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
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
                .offset(y = (-22).dp)
                .size(58.dp)
                .clickable(onClick = nuevo),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(42.dp)
                    .rotate(45f)
                    .shadow(14.dp, RectangleShape, ambientColor = Col.rosa, spotColor = Col.rosa)
                    .background(Col.rosa)
            )
            Icon(Ico.mas, contentDescription = "Nuevo recordatorio", tint = Col.fondo, modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun ItemNav(icono: ImageVector, texto: String, activo: Boolean, onClick: () -> Unit) {
    val color = if (activo) Col.rosa else Col.texto3
    Column(
        Modifier
            .width(76.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Text(
            texto.uppercase(ES), fontSize = 10.sp, color = color, letterSpacing = 1.sp,
            fontWeight = if (activo) FontWeight.Bold else FontWeight.Medium
        )
    }
}
