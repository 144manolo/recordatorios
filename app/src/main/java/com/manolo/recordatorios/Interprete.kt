package com.manolo.recordatorios

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Convierte una frase en español en un recordatorio.
 * Ejemplos: «recuérdame mañana a las diez llevar el coche a la ITV»,
 * «tomar la pastilla todos los días a las 9 y a las 21»,
 * «sacar la basura los lunes, miércoles y viernes a las nueve de la noche»,
 * «beber agua cada hora desde las 9 hasta las 8 de la tarde».
 */
object Interprete {

    private val NUMEROS = mapOf(
        "cero" to 0, "una" to 1, "uno" to 1, "un" to 1, "dos" to 2, "tres" to 3, "cuatro" to 4, "cinco" to 5,
        "seis" to 6, "siete" to 7, "ocho" to 8, "nueve" to 9, "diez" to 10, "once" to 11, "doce" to 12,
        "trece" to 13, "catorce" to 14, "quince" to 15, "dieciseis" to 16, "diecisiete" to 17,
        "dieciocho" to 18, "diecinueve" to 19, "veinte" to 20, "veintiuna" to 21, "veintiuno" to 21,
        "veintidos" to 22, "veintitres" to 23, "veinticuatro" to 24, "treinta" to 30, "cuarenta" to 40,
        "cuarenta y cinco" to 45, "cincuenta" to 50
    )
    private const val NUM = "(\\d{1,2}|cero|una|uno|un|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez|once|doce|trece|catorce|quince|dieciseis|diecisiete|dieciocho|diecinueve|veinte|veintiuna|veintiuno|veintidos|veintitres|veinticuatro)"
    private const val MIN = "(\\d{1,2}|media|cuarto|cinco|diez|quince|veinte|veinticinco|treinta|cuarenta y cinco|cuarenta|cincuenta)"
    private const val PERIODO = "(?:\\s+(?:de|por)\\s+la\\s+(manana|tarde|noche|madrugada))?"
    private val DIAS_SEMANA = listOf("lunes", "martes", "miercoles", "jueves", "viernes", "sabado", "domingo")
    private const val DIA = "(lunes|martes|miercoles|jueves|viernes|sabados?|domingos?)"
    private val MESES = listOf(
        "enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto",
        "septiembre", "octubre", "noviembre", "diciembre"
    )

    data class Resultado(val rec: Recordatorio, val entendido: List<Pair<String, String>>)

    /** Quita acentos sin cambiar la longitud, para poder cortar el texto original por las mismas posiciones. */
    private fun normalizar(s: String): String = buildString {
        for (ch in s.lowercase(Locale.forLanguageTag("es-ES"))) {
            append(
                when (ch) {
                    'á', 'à' -> 'a'
                    'é', 'è' -> 'e'
                    'í', 'ì' -> 'i'
                    'ó', 'ò' -> 'o'
                    'ú', 'ù', 'ü' -> 'u'
                    'ñ' -> 'n'
                    else -> ch
                }
            )
        }
    }

    private fun numero(t: String?): Int? = if (t == null) null else t.trim().toIntOrNull() ?: NUMEROS[t.trim()]

    private fun minutos(t: String?): Int = when (t?.trim()) {
        null -> 0
        "media" -> 30
        "cuarto" -> 15
        else -> numero(t) ?: NUMEROS[t.trim()] ?: 0
    }

    /** Ajusta la hora según «de la tarde», «de la noche»… o, si no se dice, supone horas razonables. */
    private fun ajustar(h: Int, periodo: String?): Int = when (periodo) {
        "tarde" -> if (h in 1..11) h + 12 else h
        "noche" -> if (h in 6..11) h + 12 else if (h == 12) 0 else h
        "manana", "madrugada" -> if (h == 12) 0 else h
        else -> if (h in 1..6) h + 12 else h % 24
    }

    private fun fmt(h: Int, m: Int) = String.format(Locale.US, "%02d:%02d", ((h % 24) + 24) % 24, m)

    private fun proximoDia(desde: LocalDate, dia: DayOfWeek): LocalDate =
        desde.with(TemporalAdjusters.next(dia))

    private fun indiceDia(palabra: String): Int = DIAS_SEMANA.indexOfFirst { palabra.startsWith(it.dropLast(1)) } + 1

    fun interpretar(texto: String, hoy: LocalDate = LocalDate.now(), ahora: LocalTime = LocalTime.now()): Resultado {
        val original = texto.trim()
        val s = normalizar(original)
        val quitar = mutableListOf<IntRange>()
        fun marca(m: MatchResult) = quitar.add(m.range)

        // --- Frases de inicio ---
        Regex("^\\s*(recuerdame|recuerda(me)?|recordarme|recordar|avisame|apuntame|apunta|ponme|pon)(\\s+un)?(\\s+recordatorio)?(\\s+(de|para))?(\\s+que)?\\b")
            .find(s)?.let { marca(it) }

        // --- Intervalo: «cada hora», «cada 2 horas», «cada media hora», «cada 30 minutos» ---
        var intervalo = 0
        Regex("\\bcada\\s+(media\\s+hora|hora|$NUM\\s+horas?(\\s+y\\s+media)?|$NUM\\s+minutos?)\\b").find(s)?.let { m ->
            val t = m.groupValues[1]
            intervalo = when {
                t.startsWith("media") -> 30
                t == "hora" -> 60
                t.contains("minuto") -> numero(t.substringBefore(" ")) ?: 0
                else -> (numero(t.substringBefore(" ")) ?: 1) * 60 + if (t.contains("y media")) 30 else 0
            }
            marca(m)
        }
        var desde: String? = null
        var hasta: String? = null
        Regex("\\b(desde|a partir de)\\s+las?\\s+$NUM(?::(\\d{2})|\\s+y\\s+$MIN)?$PERIODO").find(s)?.let { m ->
            val h = numero(m.groupValues[2]) ?: 9
            val min = if (m.groupValues[3].isNotEmpty()) m.groupValues[3].toInt() else minutos(m.groupValues[4].ifEmpty { null })
            desde = fmt(ajustarDesde(h, m.groupValues[5].ifEmpty { null }), min)
            marca(m)
        }
        Regex("\\bhasta\\s+las?\\s+$NUM(?::(\\d{2})|\\s+y\\s+$MIN)?$PERIODO").find(s)?.let { m ->
            val h = numero(m.groupValues[1]) ?: 21
            val min = if (m.groupValues[2].isNotEmpty()) m.groupValues[2].toInt() else minutos(m.groupValues[3].ifEmpty { null })
            hasta = fmt(ajustar(h, m.groupValues[4].ifEmpty { null }), min)
            marca(m)
        }

        // --- Repetición ---
        var tipo: Tipo? = null
        val dias = mutableSetOf<Int>()
        Regex("\\b(todos los dias|cada dia|diariamente|a diario)\\b").find(s)?.let { tipo = Tipo.DIARIO; marca(it) }
        Regex("\\bde lunes a viernes\\b|\\bentre semana\\b|\\blos dias laborables\\b").find(s)?.let {
            tipo = Tipo.FIJO; dias.addAll(1..5); marca(it)
        }
        Regex("\\b(los|el)\\s+fines?\\s+de\\s+semana\\b").find(s)?.let { tipo = Tipo.FIJO; dias.addAll(listOf(6, 7)); marca(it) }
        Regex("\\b(los|cada|todos los)\\s+$DIA((\\s*,\\s*|\\s+y\\s+|\\s+)$DIA)*\\b").find(s)?.let { m ->
            Regex(DIA).findAll(m.value).forEach { d -> indiceDia(d.value).takeIf { it > 0 }?.let { dias.add(it) } }
            if (dias.isNotEmpty()) {
                tipo = Tipo.FIJO
                marca(m)
            }
        }

        // --- Fecha concreta ---
        var fecha: LocalDate? = null
        Regex("\\bpasado\\s+manana\\b").find(s)?.let { fecha = hoy.plusDays(2); marca(it) }
        if (fecha == null) Regex("(?<!la )\\bmanana\\b").find(s)?.let { fecha = hoy.plusDays(1); marca(it) }
        if (fecha == null) Regex("\\bhoy\\b").find(s)?.let { fecha = hoy; marca(it) }
        if (fecha == null) {
            Regex("\\b(?:el\\s+)?(?:dia\\s+)?(\\d{1,2})\\s+de\\s+(${MESES.joinToString("|")})(?:\\s+de\\s+(\\d{4}))?\\b").find(s)?.let { m ->
                val d = m.groupValues[1].toInt()
                val mes = MESES.indexOf(m.groupValues[2]) + 1
                val anio = m.groupValues[3].toIntOrNull() ?: hoy.year
                runCatching { LocalDate.of(anio, mes, d) }.getOrNull()?.let { f ->
                    fecha = if (m.groupValues[3].isEmpty() && f.isBefore(hoy)) f.plusYears(1) else f
                    marca(m)
                }
            }
        }
        if (fecha == null && tipo != Tipo.FIJO) {
            Regex("(?<!los )(?<!cada )\\b(?:el|este|el proximo|el siguiente)\\s+(lunes|martes|miercoles|jueves|viernes|sabado|domingo)\\b").find(s)?.let { m ->
                val idx = indiceDia(m.groupValues[1])
                if (idx > 0) {
                    fecha = proximoDia(hoy, DayOfWeek.of(idx))
                    marca(m)
                }
            }
        }
        if (fecha == null) {
            Regex("\\bel\\s+(?:dia\\s+)?(\\d{1,2})\\b(?!\\s*(:|h|y|horas))").find(s)?.let { m ->
                val d = m.groupValues[1].toInt()
                if (d in 1..31) {
                    var f = runCatching { hoy.withDayOfMonth(d) }.getOrNull()
                    if (f == null || f.isBefore(hoy)) f = runCatching { hoy.plusMonths(1).withDayOfMonth(d) }.getOrNull()
                    if (f != null) {
                        fecha = f
                        marca(m)
                    }
                }
            }
        }

        // --- Horas ---
        val horas = mutableListOf<String>()
        Regex("\\ba\\s+mediodia\\b").find(s)?.let { horas.add("12:00"); marca(it) }
        Regex("\\ba\\s+medianoche\\b").find(s)?.let { horas.add("00:00"); marca(it) }
        val reHora = Regex(
            "\\b(?:a|sobre|para)\\s+las?\\s+$NUM(?::(\\d{2})|\\.(\\d{2})|\\s+y\\s+$MIN|\\s+menos\\s+(cuarto|\\d{1,2}|cinco|diez|veinte))?(?:\\s+en\\s+punto)?$PERIODO"
        )
        for (m in reHora.findAll(s)) {
            if (quitar.any { it.first <= m.range.first && m.range.last <= it.last }) continue
            var h = numero(m.groupValues[1]) ?: continue
            var min = when {
                m.groupValues[2].isNotEmpty() -> m.groupValues[2].toInt()
                m.groupValues[3].isNotEmpty() -> m.groupValues[3].toInt()
                m.groupValues[4].isNotEmpty() -> minutos(m.groupValues[4])
                else -> 0
            }
            if (m.groupValues[5].isNotEmpty()) {
                h -= 1
                min = 60 - minutos(m.groupValues[5])
            }
            h = ajustar(h, m.groupValues[6].ifEmpty { null })
            if (min in 0..59) horas.add(fmt(h, min))
            marca(m)
        }
        // «por la mañana / tarde / noche» sin hora
        if (horas.isEmpty() && intervalo == 0) {
            Regex("\\b(por|de)\\s+la\\s+(manana|tarde|noche)\\b").find(s)?.let { m ->
                horas.add(
                    when (m.groupValues[2]) {
                        "manana" -> "09:00"
                        "tarde" -> "17:00"
                        else -> "21:00"
                    }
                )
                marca(m)
            }
        }

        // --- Título: lo que queda ---
        val sb = StringBuilder()
        for (i in original.indices) if (quitar.none { i in it }) sb.append(original[i])
        var titulo = sb.toString()
            .replace(Regex("\\s+"), " ")
            .replace(Regex("\\s+([,.])"), "$1")
            .trim(' ', ',', '.', ';')
        val sobra = Regex("^(que|de|para|y|a)\\s+", RegexOption.IGNORE_CASE)
        repeat(3) { titulo = titulo.replace(sobra, "") }
        titulo = titulo.replace(Regex("\\s+(y|a|de|para|el|la)$", RegexOption.IGNORE_CASE), "").trim()
        titulo = titulo.replaceFirstChar { it.uppercase() }.ifBlank { "Recordatorio" }

        // --- Montar el recordatorio ---
        val tipoFinal = tipo ?: if (intervalo > 0 && fecha == null) Tipo.DIARIO else Tipo.PUNTUAL
        var horasFinal: List<String> = horas.distinct().sorted()
        var desdeFinal = desde ?: horasFinal.firstOrNull() ?: "09:00"
        var hastaFinal = hasta ?: "21:00"
        // «desde las 9 hasta las 8» → hasta las 20:00
        val hd = runCatching { LocalTime.parse(desdeFinal) }.getOrNull()
        val hh = runCatching { LocalTime.parse(hastaFinal) }.getOrNull()
        if (hd != null && hh != null && !hh.isAfter(hd) && hh.hour < 12) hastaFinal = fmt(hh.hour + 12, hh.minute)
        if (intervalo > 0) {
            if (desde == null && horasFinal.isEmpty()) desdeFinal = "09:00"
            horasFinal = horasDeIntervalo(intervalo, desdeFinal, hastaFinal)
        }
        if (horasFinal.isEmpty()) horasFinal = listOf("09:00")
        var fechaFinal = fecha
        if (tipoFinal == Tipo.PUNTUAL && fechaFinal == null) {
            // Sin día: hoy si la hora aún no ha pasado, si no mañana.
            val primera = runCatching { LocalTime.parse(horasFinal.first()) }.getOrDefault(LocalTime.of(9, 0))
            fechaFinal = if (primera.isAfter(ahora)) hoy else hoy.plusDays(1)
        }

        val rec = Recordatorio(
            id = 0,
            titulo = titulo,
            tipo = tipoFinal,
            horas = horasFinal,
            dias = if (tipoFinal == Tipo.FIJO) dias else emptySet(),
            fecha = if (tipoFinal == Tipo.PUNTUAL) fechaFinal.toString() else null,
            intervalo = intervalo,
            desde = desdeFinal,
            hasta = hastaFinal
        )

        val entendido = mutableListOf("Qué" to titulo)
        entendido.add(
            "Cuándo" to when (tipoFinal) {
                Tipo.PUNTUAL -> fechaLarga(fechaFinal ?: hoy)
                Tipo.DIARIO -> "Todos los días"
                Tipo.FIJO -> dias.sorted().joinToString(", ") { DIAS_LARGOS[it - 1] }
            }
        )
        entendido.add(
            "Hora" to if (intervalo > 0) "Cada ${textoIntervalo(intervalo)}, de $desdeFinal a $hastaFinal"
            else horasFinal.joinToString(" y ")
        )
        entendido.add("Tipo" to nombreTipo(tipoFinal))
        return Resultado(rec, entendido)
    }

    /** «desde las 9» sin más se entiende de la mañana. */
    private fun ajustarDesde(h: Int, periodo: String?): Int = if (periodo == null) h % 24 else ajustar(h, periodo)

    private val DIAS_LARGOS = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")
}
