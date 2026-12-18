package com.manolo.recordatorios

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp

/** Un trazo de un dibujo: relleno suave o línea de neón. Coordenadas en un cuadro de 24×24. */
class Trazo(val d: String, val color: Color, val relleno: Boolean = false, val ancho: Float = 1.6f, val alfa: Float = 0.25f)

private fun c(x: Float, y: Float, r: Float) = "M${x - r} ${y}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"

private val ROSA = Color(0xFFFF3EA5)
private val NARANJA = Color(0xFFFF7A1A)
private val VIOLETA = Color(0xFFA24BFF)
private val CIAN = Color(0xFF22D3EE)
private val VERDE = Color(0xFF3DFFA2)
private val CREMA = Color(0xFFFFD68C)
private val BLANCO = Color(0xFFF2E9F7)
private val ROJO = Color(0xFFFF4D6D)

private val CALENDARIO = "M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z"

val DIBUJOS: Map<String, List<Trazo>> = mapOf(
    "diario" to listOf(
        Trazo(c(12f, 12f, 5f), NARANJA, relleno = true, alfa = 0.35f),
        Trazo(c(12f, 12f, 5f), NARANJA),
        Trazo("M12 2v2.5M12 19.5V22M2 12h2.5M19.5 12H22M4.9 4.9l1.8 1.8M17.3 17.3l1.8 1.8M4.9 19.1l1.8-1.8M17.3 6.7l1.8-1.8", ROSA)
    ),
    "fijo" to listOf(
        Trazo(CALENDARIO, VIOLETA, relleno = true),
        Trazo(CALENDARIO, VIOLETA),
        Trazo("M3 10h18M8 3v4M16 3v4", VIOLETA),
        Trazo("M15.2 16.2a3.2 3.2 0 1 1-0.6-3.4M14.9 11.2v1.9h-1.9", ROSA)
    ),
    "puntual" to listOf(
        Trazo(CALENDARIO, NARANJA, relleno = true),
        Trazo(CALENDARIO, NARANJA),
        Trazo("M3 10h18M8 3v4M16 3v4", NARANJA),
        Trazo(c(12f, 15.5f, 2.3f), ROSA, relleno = true, alfa = 0.8f),
        Trazo(c(12f, 15.5f, 2.3f), ROSA)
    ),
    "agua" to listOf(
        Trazo("M6.7 11.5h10.6l-0.9 8.6a1 1 0 0 1-1 0.9H8.6a1 1 0 0 1-1-0.9z", CIAN, relleno = true, alfa = 0.45f),
        Trazo("M5.5 3.5h13l-1.6 16.6a1 1 0 0 1-1 0.9H8.1a1 1 0 0 1-1-0.9z", CIAN),
        Trazo("M6.7 11.5c1.8 1 3.5-1 5.3 0s3.5 1 5.3 0", BLANCO, ancho = 1.2f),
        Trazo(c(10f, 15f, 0.8f), BLANCO, relleno = true, alfa = 0.9f),
        Trazo(c(13.5f, 17.5f, 0.6f), BLANCO, relleno = true, alfa = 0.9f)
    ),
    "kefir" to listOf(
        Trazo("M8 2.5h8v3H8z", CREMA, relleno = true, alfa = 0.7f),
        Trazo("M8 2.5h8v3H8z", CREMA),
        Trazo("M7.2 9h9.6v9.5a2 2 0 0 1-2 2H9.2a2 2 0 0 1-2-2z", BLANCO, relleno = true, alfa = 0.55f),
        Trazo("M7 5.5h10a1.5 1.5 0 0 1 1.5 1.5v11.5a2.5 2.5 0 0 1-2.5 2.5H8a2.5 2.5 0 0 1-2.5-2.5V7A1.5 1.5 0 0 1 7 5.5z", CREMA),
        Trazo(c(10f, 13f, 1f), CREMA, relleno = true, alfa = 0.9f),
        Trazo(c(14f, 16f, 0.9f), CREMA, relleno = true, alfa = 0.9f),
        Trazo(c(11f, 17.5f, 0.7f), CREMA, relleno = true, alfa = 0.9f)
    ),
    "Casa" to listOf(
        Trazo("M5 10.5V20h14v-9.5", VERDE, relleno = true),
        Trazo("M3 11.5L12 4l9 7.5", VERDE),
        Trazo("M5 10V20h14V10", VERDE),
        Trazo("M10 20v-5h4v5", NARANJA)
    ),
    "Salud" to listOf(
        Trazo("M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8z", ROJO, relleno = true),
        Trazo("M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8z", ROSA),
        Trazo("M5 11.5h3l1.5-3 2.5 6 2-4.5h5", BLANCO, ancho = 1.3f)
    ),
    "Coche" to listOf(
        Trazo("M3 16.5v-3.5l2-5h14l2 5v3.5z", NARANJA, relleno = true),
        Trazo("M3 16.5v-3.5l2-5h14l2 5v3.5z", NARANJA),
        Trazo("M6.5 12.5h11", NARANJA),
        Trazo(c(7f, 17f, 2f), CIAN, relleno = true, alfa = 0.6f),
        Trazo(c(17f, 17f, 2f), CIAN, relleno = true, alfa = 0.6f),
        Trazo(c(7f, 17f, 2f), CIAN),
        Trazo(c(17f, 17f, 2f), CIAN)
    ),
    "Pagos" to listOf(
        Trazo("M4 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z", VIOLETA, relleno = true),
        Trazo("M4 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z", VIOLETA),
        Trazo("M2 9h18M5 13.5h4", VIOLETA),
        Trazo(c(18f, 17f, 3.5f), NARANJA, relleno = true, alfa = 0.5f),
        Trazo(c(18f, 17f, 3.5f), NARANJA),
        Trazo("M18 15.3v3.4", NARANJA, ancho = 1.2f)
    ),
    "Otra" to listOf(
        Trazo("M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9", ROSA, relleno = true),
        Trazo("M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9", ROSA),
        Trazo("M10.3 21a1.94 1.94 0 0 0 3.4 0", NARANJA)
    ),
    "voz" to listOf(
        Trazo("M12 2.5a3 3 0 0 1 3 3v6a3 3 0 0 1-6 0v-6a3 3 0 0 1 3-3z", ROSA, relleno = true, alfa = 0.45f),
        Trazo("M12 2.5a3 3 0 0 1 3 3v6a3 3 0 0 1-6 0v-6a3 3 0 0 1 3-3z", ROSA),
        Trazo("M5.5 10.5a6.5 6.5 0 0 0 13 0M12 17v4M9 21h6", ROSA),
        Trazo("M2.5 8v5M21.5 8v5", VIOLETA)
    ),
    "hoy" to listOf(
        Trazo("M6 4h12a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", ROSA, relleno = true),
        Trazo("M6 4h12a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", ROSA),
        Trazo("M7.5 9.5l1.5 1.5 2.5-3M7.5 15.5l1.5 1.5 2.5-3", VERDE),
        Trazo("M14 9.5h3M14 15.5h3", BLANCO, ancho = 1.3f)
    ),
    "calendario" to listOf(
        Trazo(CALENDARIO, VIOLETA, relleno = true),
        Trazo(CALENDARIO, VIOLETA),
        Trazo("M3 10h18M8 3v4M16 3v4", VIOLETA),
        Trazo(c(8f, 14.5f, 1f), ROSA, relleno = true, alfa = 0.9f),
        Trazo(c(12f, 14.5f, 1f), NARANJA, relleno = true, alfa = 0.9f),
        Trazo(c(16f, 14.5f, 1f), CIAN, relleno = true, alfa = 0.9f)
    ),
    "ajustes" to listOf(
        Trazo(c(12f, 12f, 6f), VIOLETA, relleno = true),
        Trazo(c(12f, 12f, 6f), VIOLETA),
        Trazo(c(12f, 12f, 2.5f), ROSA),
        Trazo("M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1M4.9 19.1L7 17M17 7l2.1-2.1", VIOLETA)
    ),
    "sonido" to listOf(
        Trazo("M11 5L6 9H2v6h4l5 4z", NARANJA, relleno = true),
        Trazo("M11 5L6 9H2v6h4l5 4z", NARANJA),
        Trazo("M15.5 8.5a5 5 0 0 1 0 7M19 5a10 10 0 0 1 0 14", ROSA)
    ),
    "copia" to listOf(
        Trazo("M17.5 19H8a6 6 0 1 1 5.7-8h1.8a4.5 4.5 0 0 1 0 9z", CIAN, relleno = true),
        Trazo("M17.5 19H8a6 6 0 1 1 5.7-8h1.8a4.5 4.5 0 0 1 0 9z", CIAN),
        Trazo("M12 17v-6M9.5 13.5L12 11l2.5 2.5", BLANCO, ancho = 1.3f)
    ),
    "pastilla" to listOf(
        Trazo("M14.5 3.5a4.95 4.95 0 0 1 7 7l-5.5 5.5-7-7z", ROSA, relleno = true, alfa = 0.55f),
        Trazo("M9 9l-5.5 5.5a4.95 4.95 0 0 0 7 7l5.5-5.5z", BLANCO, relleno = true, alfa = 0.3f),
        Trazo("M14.5 3.5a4.95 4.95 0 0 1 7 7l-11 11a4.95 4.95 0 0 1-7-7z", ROSA),
        Trazo("M9 9l7 7", ROSA),
        Trazo(c(5.5f, 5.5f, 2.3f), CIAN, relleno = true, alfa = 0.45f),
        Trazo(c(5.5f, 5.5f, 2.3f), CIAN)
    ),
    "cita" to listOf(
        Trazo("M5 3v5a4 4 0 0 0 8 0V3", VERDE),
        Trazo("M9 12v3a5 5 0 0 0 10 0v-2", VERDE),
        Trazo(c(19f, 11f, 2f), CIAN, relleno = true, alfa = 0.6f),
        Trazo(c(19f, 11f, 2f), CIAN),
        Trazo("M4 3h2M12 3h2", BLANCO, ancho = 1.3f)
    ),
    "salud" to listOf(
        Trazo("M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8z", VERDE, relleno = true),
        Trazo("M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8z", VERDE),
        Trazo("M12 8.5v6M9 11.5h6", BLANCO, ancho = 1.6f)
    ),
    "foto" to listOf(
        Trazo("M14.5 4h-5L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-3z", CIAN, relleno = true),
        Trazo("M14.5 4h-5L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-3z", CIAN),
        Trazo(c(12f, 13f, 3.3f), ROSA)
    ),
    "documento" to listOf(
        Trazo("M14 2.5H6.5a2 2 0 0 0-2 2v15a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2V8z", VIOLETA, relleno = true),
        Trazo("M14 2.5H6.5a2 2 0 0 0-2 2v15a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2V8z", VIOLETA),
        Trazo("M14 2.5V8h5.5", VIOLETA),
        Trazo("M8 13h8M8 16.5h6", BLANCO, ancho = 1.2f)
    ),
    "usuario" to listOf(
        Trazo(c(12f, 8f, 4f), ROSA, relleno = true),
        Trazo(c(12f, 8f, 4f), ROSA),
        Trazo("M4 21a8 8 0 0 1 16 0", VIOLETA)
    )
)

private val cacheCaminos = HashMap<String, Path>()

private fun camino(d: String): Path = cacheCaminos.getOrPut(d) { PathParser().parsePathString(d).toPath() }

/** Dibujo de neón: rellenos suaves y líneas con brillo. */
@Composable
fun Dibujo(nombre: String, tam: Dp, modifier: Modifier = Modifier) {
    val trazos = remember(nombre) { (DIBUJOS[nombre] ?: DIBUJOS.getValue("Otra")).map { it to camino(it.d) } }
    Canvas(modifier.size(tam)) {
        val s = size.minDimension / 24f
        scale(s, s, pivot = Offset.Zero) {
            for ((t, p) in trazos) {
                if (t.relleno) {
                    drawPath(p, t.color.copy(alpha = t.alfa))
                } else {
                    drawPath(p, t.color.copy(alpha = 0.10f), style = Stroke(t.ancho * 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(p, t.color.copy(alpha = 0.22f), style = Stroke(t.ancho * 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(p, t.color, style = Stroke(t.ancho, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}
