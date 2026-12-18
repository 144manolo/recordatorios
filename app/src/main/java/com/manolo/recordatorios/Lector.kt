package com.manolo.recordatorios

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as ColorAndroid
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

/**
 * Lee el texto de una foto o un PDF (receta, informe, carta de cita) sin internet
 * y lo convierte en un recordatorio de medicación o de cita médica.
 */
object Lector {

    /** Uri nueva para hacer una foto con la cámara (se guarda dentro de la app). */
    fun nuevaFoto(ctx: Context): Uri {
        val dir = File(ctx.filesDir, "fotos").apply { mkdirs() }
        val f = File(dir, "foto_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(ctx, ctx.packageName + ".archivos", f)
    }

    fun leer(ctx: Context, uri: Uri, alTerminar: (String?) -> Unit) {
        try {
            val tipo = ctx.contentResolver.getType(uri) ?: ""
            val imagen = if (tipo == "application/pdf" || uri.toString().lowercase(Locale.ROOT).endsWith(".pdf")) {
                val bmp = primeraPaginaPdf(ctx, uri)
                if (bmp == null) {
                    alTerminar(null)
                    return
                }
                InputImage.fromBitmap(bmp, 0)
            } else {
                InputImage.fromFilePath(ctx, uri)
            }
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                .process(imagen)
                .addOnSuccessListener { alTerminar(it.text) }
                .addOnFailureListener { alTerminar(null) }
        } catch (e: Exception) {
            alTerminar(null)
        }
    }

    private fun primeraPaginaPdf(ctx: Context, uri: Uri): Bitmap? {
        try {
            val pfd = ctx.contentResolver.openFileDescriptor(uri, "r") ?: return null
            pfd.use {
                val pdf = PdfRenderer(it)
                try {
                    if (pdf.pageCount == 0) return null
                    val p = pdf.openPage(0)
                    try {
                        val escala = 2.5f
                        val bmp = Bitmap.createBitmap((p.width * escala).toInt(), (p.height * escala).toInt(), Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(ColorAndroid.WHITE)
                        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return bmp
                    } finally {
                        p.close()
                    }
                } finally {
                    pdf.close()
                }
            }
        } catch (e: Exception) {
            return null
        }
    }

    private fun normal(s: String): String = buildString {
        for (ch in s.lowercase(Locale.ROOT)) append(
            when (ch) {
                'á' -> 'a'
                'é' -> 'e'
                'í' -> 'i'
                'ó' -> 'o'
                'ú', 'ü' -> 'u'
                'ñ' -> 'n'
                else -> ch
            }
        )
    }

    private val NUM_PALABRA = mapOf("una" to 1, "un" to 1, "uno" to 1, "dos" to 2, "tres" to 3, "cuatro" to 4, "cinco" to 5, "seis" to 6)

    private fun num(t: String): Int? = t.toIntOrNull() ?: NUM_PALABRA[t]

    private fun hhmm(h: Int, m: Int = 0) = String.format(Locale.US, "%02d:%02d", ((h % 24) + 24) % 24, m)

    // ======================= MEDICACIÓN =======================

    fun medicacion(texto: String, adjunto: String): Recordatorio {
        val lineas = texto.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val n = normal(texto)

        // Nombre: la línea con concentración (20 mg, 500 mg/5 ml, 100 UI…)
        val reConc = Regex("\\b\\d+([.,]\\d+)?\\s*(mg|mcg|µg|microgramos|g|ml|ui|%)\\b", RegexOption.IGNORE_CASE)
        val lineaMed = lineas.firstOrNull { reConc.containsMatchIn(it) && it.length in 4..90 && !normal(it).contains("posolog") }
        val nombre = (lineaMed ?: lineas.firstOrNull { it.length in 4..40 && it.any { c -> c.isLetter() } } ?: "Medicación")
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.forLanguageTag("es-ES"))
            .replaceFirstChar { it.uppercase() }
            .take(60)

        // Dosis: «1 comprimido», «media pastilla», «2 inhalaciones»…
        val reDosis = Regex(
            "\\b(\\d+([.,]\\d+)?|1/2|medio|media|una?|uno|dos|tres)\\s+(comprimidos?|capsulas?|sobres?|gotas?|pastillas?|inhalacion(es)?|pulsacion(es)?|ml|mililitros|cucharadas?|ampollas?|parches?|unidades?|aplicacion(es)?)\\b"
        )
        val dosis = reDosis.find(n)?.value ?: ""

        // Frecuencia
        var horas: List<String> = emptyList()
        var tipo = Tipo.DIARIO
        var dias: Set<Int> = emptySet()
        Regex("\\bcada\\s+(\\d{1,2}|una|dos|tres|cuatro|seis)\\s+horas?\\b").find(n)?.let { m ->
            val c = num(m.groupValues[1]) ?: 24
            horas = if (c >= 24) listOf("09:00") else (0 until 24 / c).map { hhmm(8 + it * c) }.sorted()
        }
        if (horas.isEmpty()) Regex("\\b(\\d|una|dos|tres|cuatro|cinco|seis)\\s+(veces|tomas)\\s+(al|cada|por)\\s+dia\\b").find(n)?.let { m ->
            horas = when (num(m.groupValues[1]) ?: 1) {
                1 -> listOf("09:00")
                2 -> listOf("09:00", "21:00")
                3 -> listOf("08:00", "14:00", "21:00")
                4 -> listOf("08:00", "12:00", "16:00", "20:00")
                else -> listOf("08:00", "11:00", "14:00", "17:00", "20:00", "23:00")
            }
        }
        if (horas.isEmpty()) {
            val comidas = mutableListOf<String>()
            if (Regex("\\b(desayuno|manana|ayunas)\\b").containsMatchIn(n)) comidas.add("08:30")
            if (Regex("\\b(comida|almuerzo|mediodia)\\b").containsMatchIn(n)) comidas.add("14:00")
            if (Regex("\\b(cena|noche|acostarse|dormir)\\b").containsMatchIn(n)) comidas.add("21:30")
            if (comidas.isNotEmpty()) horas = comidas
        }
        if (Regex("\\b(cada semana|semanal|una vez a la semana|cada 7 dias)\\b").containsMatchIn(n)) {
            tipo = Tipo.FIJO
            dias = setOf(LocalDate.now().dayOfWeek.value)
        }
        if (horas.isEmpty()) horas = listOf("09:00")

        // Duración
        var fin: String? = null
        Regex("\\bdurante\\s+(\\d{1,3}|una|dos|tres|cuatro|cinco|seis)\\s+(dias?|semanas?|mes(es)?)\\b").find(n)?.let { m ->
            val c = num(m.groupValues[1]) ?: 1
            val diasTotal = when {
                m.groupValues[2].startsWith("dia") -> c
                m.groupValues[2].startsWith("semana") -> c * 7
                else -> c * 30
            }
            fin = LocalDate.now().plusDays((diasTotal - 1).toLong().coerceAtLeast(0)).toString()
        }

        // Notas: la línea de posología si la hay
        val notas = lineas.firstOrNull { val x = normal(it); x.contains("posolog") || x.contains("cada ") || reDosis.containsMatchIn(x) }
            ?.take(140) ?: ""

        return Recordatorio(
            id = 0, titulo = nombre, notas = notas, categoria = "Salud", tipo = tipo,
            horas = horas, dias = dias, fin = fin, adjuntos = listOf(adjunto),
            salud = "med", dosis = dosis.replaceFirstChar { it.uppercase() }
        )
    }

    // ======================= CITAS =======================

    private val MESES = listOf(
        "enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto",
        "septiembre", "octubre", "noviembre", "diciembre"
    )
    private val ESPECIALIDADES = listOf(
        "medicina de familia", "medico de familia", "atencion primaria", "enfermeria", "analitica", "analisis",
        "extraccion", "dentista", "odontologia", "fisioterapia", "rehabilitacion", "radiografia", "ecografia",
        "resonancia", "mamografia", "vacuna", "vacunacion", "pediatria", "urgencias", "revision"
    )

    fun cita(texto: String, adjunto: String): Recordatorio {
        val lineas = texto.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val n = normal(texto)
        val hoy = LocalDate.now()

        // Fechas posibles
        val fechas = mutableListOf<LocalDate>()
        Regex("\\b(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{2,4})\\b").findAll(n).forEach { m ->
            var a = m.groupValues[3].toInt()
            if (a < 100) a += 2000
            runCatching { LocalDate.of(a, m.groupValues[2].toInt(), m.groupValues[1].toInt()) }.getOrNull()?.let { fechas.add(it) }
        }
        Regex("\\b(\\d{1,2})\\s+de\\s+(${MESES.joinToString("|")})(\\s+de\\s+(\\d{4}))?").findAll(n).forEach { m ->
            val mes = MESES.indexOf(m.groupValues[2]) + 1
            val a = m.groupValues[4].toIntOrNull() ?: hoy.year
            runCatching { LocalDate.of(a, mes, m.groupValues[1].toInt()) }.getOrNull()?.let {
                fechas.add(if (m.groupValues[4].isEmpty() && it.isBefore(hoy)) it.plusYears(1) else it)
            }
        }
        val fecha = fechas.filter { !it.isBefore(hoy) }.minOrNull() ?: fechas.firstOrNull() ?: hoy.plusDays(1)

        // Hora: preferimos la que va tras «hora»
        val reHora = Regex("\\b([01]?\\d|2[0-3])\\s*[:h]\\s*([0-5]\\d)\\b")
        val trasHora = Regex("\\bhora[s]?\\b[^0-9]{0,15}([01]?\\d|2[0-3])\\s*[:h.]\\s*([0-5]\\d)\\b").find(n)
        val m = trasHora ?: reHora.find(n)
        val hora = if (m != null) hhmm(m.groupValues[1].toInt(), m.groupValues[2].toInt()) else "10:00"

        // Especialidad y médico
        val esp = Regex("\\b[a-z]+log(i|y)a\\b").find(n)?.value
            ?: ESPECIALIDADES.firstOrNull { n.contains(it) }
        val reMedico = Regex("\\b(Dra?\\.?|Doctora?)\\s+[A-ZÁÉÍÓÚÑ][\\wáéíóúñ]+(\\s+[A-ZÁÉÍÓÚÑ][\\wáéíóúñ]+)?")
        val medico = reMedico.find(texto)?.value
        val titulo = listOfNotNull(esp?.replaceFirstChar { it.uppercase() }, medico)
            .joinToString(" · ").ifBlank { "Cita médica" }

        // Lugar
        val reLugar = Regex("\\b(hospital|centro de salud|c\\.\\s?s\\.|clinica|consulta|consultorio|planta|sala|ambulatorio|centro de especialidades|box)\\b")
        val lugar = lineas.filter { reLugar.containsMatchIn(normal(it)) }.take(2).joinToString(", ").take(90)

        return Recordatorio(
            id = 0, titulo = titulo, categoria = "Salud", tipo = Tipo.PUNTUAL,
            horas = listOf(hora), fecha = fecha.toString(), adjuntos = listOf(adjunto),
            salud = "cita", lugar = lugar, previos = listOf(1440, 120)
        )
    }

    fun vacio(salud: String): Recordatorio = if (salud == "cita")
        Recordatorio(
            id = 0, titulo = "", categoria = "Salud", tipo = Tipo.PUNTUAL, horas = listOf("10:00"),
            fecha = LocalDate.now().plusDays(1).toString(), salud = "cita", previos = listOf(1440, 120)
        )
    else Recordatorio(id = 0, titulo = "", categoria = "Salud", tipo = Tipo.DIARIO, horas = listOf("09:00"), salud = "med")

    @Suppress("unused")
    private fun ahora() = LocalTime.now()
}
