package com.manolo.recordatorios

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

enum class Tipo { FIJO, PUNTUAL }

data class Recordatorio(
    val id: Int,
    val titulo: String,
    val notas: String = "",
    val categoria: String = "",
    val tipo: Tipo = Tipo.FIJO,
    val horas: List<String> = listOf("09:00"),
    /** 1 = lunes ... 7 = domingo. Vacío = todos los días. */
    val dias: Set<Int> = emptySet(),
    /** Fecha (aaaa-mm-dd) para los puntuales. */
    val fecha: String? = null,
    val activo: Boolean = true,
    val creado: String = LocalDate.now().toString()
)

data class Ocurrencia(val rec: Recordatorio, val fecha: LocalDate, val hora: String) {
    val clave: String get() = clave(rec.id, fecha.toString(), hora)
}

fun clave(id: Int, fecha: String, hora: String) = "$id|$fecha|$hora"

val NOMBRES_DIAS = listOf("L", "M", "X", "J", "V", "S", "D")

object Repo {
    private const val ARCHIVO = "datos.json"

    var recordatorios: List<Recordatorio> = emptyList()
        private set
    private var hechos: MutableSet<String> = mutableSetOf()
    private var cargado = false

    /** Cambia cada vez que se guarda algo, para refrescar la pantalla. */
    var version by mutableIntStateOf(0)
        private set

    fun cargar(ctx: Context) {
        if (cargado) return
        cargado = true
        val f = File(ctx.filesDir, ARCHIVO)
        if (!f.exists()) return
        try {
            val o = JSONObject(f.readText())
            val arr = o.optJSONArray("recordatorios") ?: JSONArray()
            recordatorios = (0 until arr.length()).map { desdeJson(arr.getJSONObject(it)) }
            val h = o.optJSONArray("hechos") ?: JSONArray()
            hechos = (0 until h.length()).map { h.getString(it) }.toMutableSet()
        } catch (e: Exception) {
            // Archivo dañado: se empieza de cero sin cerrar la app.
        }
    }

    private fun escribir(ctx: Context) {
        val limite = LocalDate.now().minusDays(400).toString()
        hechos.removeAll { (it.split("|").getOrNull(1) ?: "9999") < limite }
        val o = JSONObject()
        o.put("recordatorios", JSONArray().apply { recordatorios.forEach { put(aJson(it)) } })
        o.put("hechos", JSONArray().apply { hechos.forEach { put(it) } })
        val tmp = File(ctx.filesDir, "$ARCHIVO.tmp")
        tmp.writeText(o.toString())
        tmp.renameTo(File(ctx.filesDir, ARCHIVO))
        version++
    }

    fun guardar(ctx: Context, r: Recordatorio) {
        val nuevo = if (r.id == 0) r.copy(id = (recordatorios.maxOfOrNull { it.id } ?: 0) + 1) else r
        recordatorios = if (recordatorios.any { it.id == nuevo.id })
            recordatorios.map { if (it.id == nuevo.id) nuevo else it }
        else recordatorios + nuevo
        escribir(ctx)
        Alarmas.programarTodo(ctx)
    }

    fun borrar(ctx: Context, id: Int) {
        recordatorios = recordatorios.filter { it.id != id }
        hechos.removeAll { it.startsWith("$id|") }
        Alarmas.cancelar(ctx, id)
        escribir(ctx)
    }

    fun estaHecho(clave: String) = clave in hechos

    fun marcar(ctx: Context, clave: String, hecho: Boolean) {
        if (hecho) {
            hechos.add(clave)
            Notif.cancelar(ctx, clave)
        } else {
            hechos.remove(clave)
        }
        escribir(ctx)
    }

    fun tocaEnFecha(r: Recordatorio, d: LocalDate): Boolean = when (r.tipo) {
        Tipo.FIJO -> r.dias.isEmpty() || d.dayOfWeek.value in r.dias
        Tipo.PUNTUAL -> r.fecha == d.toString()
    }

    fun ocurrenciasDe(d: LocalDate): List<Ocurrencia> =
        recordatorios
            .filter { it.activo && tocaEnFecha(it, d) }
            .flatMap { r -> r.horas.map { Ocurrencia(r, d, it) } }
            .sortedBy { it.hora }

    /** null = ese día no tocaba; true = todo hecho; false = falta algo. */
    fun estadoDia(r: Recordatorio, d: LocalDate): Boolean? {
        if (d.toString() < r.creado || !tocaEnFecha(r, d)) return null
        return r.horas.all { estaHecho(clave(r.id, d.toString(), it)) }
    }

    /** Próximo momento en que debe sonar este recordatorio. */
    fun siguiente(r: Recordatorio, desde: LocalDateTime): LocalDateTime? {
        if (!r.activo || r.horas.isEmpty()) return null
        val horas = r.horas.sorted().mapNotNull { runCatching { LocalTime.parse(it) }.getOrNull() }
        if (r.tipo == Tipo.PUNTUAL) {
            val d = runCatching { LocalDate.parse(r.fecha) }.getOrNull() ?: return null
            return horas.map { LocalDateTime.of(d, it) }.firstOrNull { it.isAfter(desde) }
        }
        for (dia in 0..7) {
            val d = desde.toLocalDate().plusDays(dia.toLong())
            if (!tocaEnFecha(r, d)) continue
            for (h in horas) {
                val momento = LocalDateTime.of(d, h)
                if (momento.isAfter(desde)) return momento
            }
        }
        return null
    }

    fun describir(r: Recordatorio): String {
        val horas = r.horas.sorted().joinToString(", ")
        return if (r.tipo == Tipo.FIJO) {
            val dias = if (r.dias.isEmpty() || r.dias.size == 7) "Todos los días"
            else r.dias.sorted().joinToString(" ") { NOMBRES_DIAS[it - 1] }
            "Fijo · $dias · $horas"
        } else {
            val f = runCatching {
                LocalDate.parse(r.fecha).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
            }.getOrDefault("?")
            "Puntual · $f · $horas"
        }
    }

    private fun aJson(r: Recordatorio) = JSONObject().apply {
        put("id", r.id)
        put("titulo", r.titulo)
        put("notas", r.notas)
        put("categoria", r.categoria)
        put("tipo", r.tipo.name)
        put("horas", JSONArray().apply { r.horas.forEach { put(it) } })
        put("dias", JSONArray().apply { r.dias.forEach { put(it) } })
        put("fecha", r.fecha ?: JSONObject.NULL)
        put("activo", r.activo)
        put("creado", r.creado)
    }

    private fun desdeJson(o: JSONObject): Recordatorio {
        val horas = o.optJSONArray("horas") ?: JSONArray()
        val dias = o.optJSONArray("dias") ?: JSONArray()
        return Recordatorio(
            id = o.getInt("id"),
            titulo = o.optString("titulo"),
            notas = o.optString("notas"),
            categoria = o.optString("categoria"),
            tipo = runCatching { Tipo.valueOf(o.optString("tipo")) }.getOrDefault(Tipo.FIJO),
            horas = (0 until horas.length()).map { horas.getString(it) },
            dias = (0 until dias.length()).map { dias.getInt(it) }.toSet(),
            fecha = if (o.isNull("fecha")) null else o.optString("fecha"),
            activo = o.optBoolean("activo", true),
            creado = o.optString("creado", "2000-01-01")
        )
    }
}
