package com.manolo.recordatorios

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Iconos de trazo, los mismos del boceto. */
private fun icono(nombre: String, vararg trazos: String, relleno: Boolean = false): ImageVector {
    val b = ImageVector.Builder(
        name = nombre,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    )
    for (t in trazos) {
        b.addPath(
            pathData = addPathNodes(t),
            fill = if (relleno) SolidColor(Color.Black) else null,
            stroke = if (relleno) null else SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }
    return b.build()
}

private const val CIRCULO4 = "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0"

object Ico {
    val sol by lazy {
        icono("sol", CIRCULO4, "M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4")
    }
    val repetir by lazy { icono("repetir", "M17 2l4 4-4 4M3 11v-1a4 4 0 0 1 4-4h14M7 22l-4-4 4-4M21 13v1a4 4 0 0 1-4 4H3") }
    val calendario by lazy {
        icono("calendario", "M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M16 2v4M8 2v4M3 10h18")
    }
    val fuego by lazy { icono("fuego", "M12 3c2 3 5 5 5 9a5 5 0 0 1-10 0c0-2 1-3 2-4 0 2 1 3 2 3 0-3-1-5 1-8z") }
    val planta by lazy { icono("planta", "M12 22V12M12 12c0-4 3-7 7-7 0 4-3 7-7 7zM12 14c0-3-2-5-5-5 0 3 2 5 5 5z") }
    val corazon by lazy {
        icono("corazon", "M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8z")
    }
    val coche by lazy {
        icono(
            "coche", "M5 17h14l-1.5-6h-11zM7 11l2-4h6l2 4",
            "M6 17.5a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0M15 17.5a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0"
        )
    }
    val tarjeta by lazy { icono("tarjeta", "M4 6h16a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2zM2 10h20") }
    val mas by lazy { icono("mas", "M12 5v14M5 12h14") }
    val campana by lazy { icono("campana", "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9", "M10.3 21a1.94 1.94 0 0 0 3.4 0") }
    val inicio by lazy { icono("inicio", "M3 10.5L12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z") }
    val hoy by lazy { icono("hoy", "M9 11l3 3 8-8", "M20 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11") }
    val ajustes by lazy {
        icono("ajustes", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1M4.9 19.1L7 17M17 7l2.1-2.1")
    }
    val atras by lazy { icono("atras", "M15 18l-6-6 6-6") }
    val adelante by lazy { icono("adelante", "M9 18l6-6-6-6") }
    val cerrar by lazy { icono("cerrar", "M6 6l12 12M18 6L6 18") }
    val check by lazy { icono("check", "M5 12l5 5 9-10") }
    val mic by lazy { icono("mic", "M12 2a3 3 0 0 1 3 3v6a3 3 0 0 1-6 0V5a3 3 0 0 1 3-3z", "M5 10a7 7 0 0 0 14 0M12 17v4") }
    val musica by lazy {
        icono("musica", "M9 18V5l12-2v13", "M3 18a3 3 0 1 0 6 0a3 3 0 1 0 -6 0M15 16a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
    }
    val camara by lazy {
        icono(
            "camara", "M14.5 4h-5L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-3z",
            "M9 13a3 3 0 1 0 6 0a3 3 0 1 0 -6 0"
        )
    }
    val clip by lazy {
        icono("clip", "M21.4 11.1l-9.2 9.2a6 6 0 0 1-8.5-8.5l9.2-9.2a4 4 0 0 1 5.7 5.7l-9.2 9.2a2 2 0 0 1-2.8-2.8l8.5-8.5")
    }
    val papelera by lazy { icono("papelera", "M3 6h18M8 6V4h8v2M6 6l1 15h10l1-15") }
    val play by lazy { icono("play", "M7 4v16l13-8z", relleno = true) }
    val stop by lazy { icono("stop", "M6 6h12v12H6z", relleno = true) }
    val altavoz by lazy { icono("altavoz", "M11 5L6 9H2v6h4l5 4z", "M15.5 8.5a5 5 0 0 1 0 7M19 5a10 10 0 0 1 0 14") }
    val vibrar by lazy { icono("vibrar", "M9 3h6a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z", "M3 8v8M21 8v8") }
    val nube by lazy { icono("nube", "M17.5 19H8a6 6 0 1 1 5.7-8h1.8a4.5 4.5 0 0 1 0 9z", "M12 12v6M9.5 15.5L12 18l2.5-2.5") }
    val subir by lazy { icono("subir", "M12 19V5M5 12l7-7 7 7") }
    val bajar by lazy { icono("bajar", "M12 5v14M5 12l7 7 7-7") }
    val reloj by lazy { icono("reloj", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", "M12 7v5l3 3") }
    val gota by lazy { icono("gota", "M12 2.7c-3.2 4-6 7.4-6 10.8a6 6 0 0 0 12 0c0-3.4-2.8-6.8-6-10.8z") }
    val tarro by lazy { icono("tarro", "M8 3h8v3H8z", "M7 6h10a1 1 0 0 1 1 1v12a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2V7a1 1 0 0 1 1-1z", "M6 11h12") }
    val lapiz by lazy { icono("lapiz", "M4 20h4L19 9l-4-4L4 16z", "M13.5 6.5l4 4") }
    val abajo by lazy { icono("abajo", "M6 9l6 6 6-6") }
    val archivo by lazy { icono("archivo", "M14 3H6a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V9z", "M14 3v6h6") }
}
