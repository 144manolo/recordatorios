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

enum class Tipo { DIARIO, FIJO, PUNTUAL }

data class Recordatorio(
    val id: Int,
    val titulo: String,
    val notas: String = "",
    val categoria: String = "Otra",
    val tipo: Tipo = Tipo.DIARIO,
    val horas: List<String> = listOf("09:00"),
    /** 1 = lunes ... 7 = domingo (solo para los fijos). */
    val dias: Set<Int> = emptySet(),
    /** Fecha (aaaa-mm-dd) para los puntuales. */
    val fecha: String? = null,
    val activo: Boolean = true,
    val creado: String = LocalDate.now().toString(),
    val insistir: Boolean = false,
    /** Ruta de la nota de voz grabada. */
    val voz: String? = null,
    /** Sonido del móvil elegido (uri). */
    val sonido: String? = null,
    /** Fotos y archivos adjuntos (uris). */
    val adjuntos: List<String> = emptyList(),
    /** Minutos entre avisos (0 = horas sueltas). Las horas se generan entre desde y hasta. */
    val intervalo: Int = 0,
    val desde: String = "09:00",
    val hasta: String = "21:00",
    /** Último día en que avisa (aaaa-mm-dd); null = nunca termina. */
    val fin: String? = null,
    /** Salud: "med" (medicación), "cita" (cita médica) o null. */
    val salud: String? = null,
    val dosis: String = "",
    val lugar: String = "",
    /** Avisos antes de la cita, en minutos (1440 = un día antes). */
    val previos: List<Int> = emptyList()
)

data class VozGuardada(val id: String, val nombre: String, val ruta: String, val ms: Int)

/** Horas de un intervalo: cada [minutos] desde [desde] hasta [hasta], ambas incluidas. */
fun horasDeIntervalo(minutos: Int, desde: String, hasta: String): List<String> {
    if (minutos <= 0) return emptyList()
    val a = runCatching { LocalTime.parse(desde) }.getOrNull() ?: return emptyList()
    val b = runCatching { LocalTime.parse(hasta) }.getOrNull() ?: return emptyList()
    val inicio = a.hour * 60 + a.minute
    val ultimo = b.hour * 60 + b.minute
    val res = mutableListOf<String>()
    var m = inicio
    while (m <= ultimo && res.size < 96) {
        res.add(String.format(java.util.Locale.US, "%02d:%02d", m / 60, m % 60))
        m += minutos
    }
    return res
}

data class Ajustes(
    val posponerMin: Int = 10,
    val vibracion: Boolean = true,
    val voces: Boolean = true,
    val sonido: String? = null,
    /** Sonar como alarma (aunque el móvil esté en silencio). */
    val alarma: Boolean = true
)

data class Ocurrencia(val rec: Recordatorio, val fecha: LocalDate, val hora: String) {
    val clave: String get() = clave(rec.id, fecha.toString(), hora)
    val momento: LocalDateTime
        get() = LocalDateTime.of(fecha, runCatching { LocalTime.parse(hora) }.getOrDefault(LocalTime.MIDNIGHT))
}

fun clave(id: Int, fecha: String, hora: String) = "$id|$fecha|$hora"

val NOMBRES_DIAS = listOf("L", "M", "X", "J", "V", "S", "D")

object Repo {
    private const val ARCHIVO = "datos.json"

    var recordatorios: List<Recordatorio> = emptyList()
        private set
    var ajustes: Ajustes = Ajustes()
        private set
    private var hechos: MutableSet<String> = mutableSetOf()
    private var cargado = false

    // Agua (ml por día), peso para calcular lo saludable y días de deporte/calor.
    private var agua: MutableMap<String, Int> = mutableMapOf()
    var peso: Int = 0
        private set
    private var deporte: MutableSet<String> = mutableSetOf()

    // Kéfir: momentos en que se hizo, foto y aviso a las 24 h.
    private var kefir: MutableList<String> = mutableListOf()
    var kefirFoto: String? = null
        private set
    var kefirAviso: Boolean = true
        private set

    var usuario: String = ""
        private set
    var voces: List<VozGuardada> = emptyList()
        private set

    /** Cambia cada vez que se guarda algo, para refrescar la pantalla. */
    var version by mutableIntStateOf(0)
        private set

    fun cargar(ctx: Context) {
        if (cargado) return
        cargado = true
        val f = File(ctx.filesDir, ARCHIVO)
        if (!f.exists()) return
        try {
            leer(f.readText())
        } catch (e: Exception) {
            // Archivo dañado: se empieza de cero sin cerrar la app.
        }
        // Las voces grabadas antes de la biblioteca pasan a "Mis voces".
        val rutas = voces.map { it.ruta }.toSet()
        val nuevas = recordatorios
            .mapNotNull { r -> r.voz?.takeIf { it !in rutas && File(it).exists() }?.let { r.titulo to it } }
            .distinctBy { it.second }
            .map { (nombre, ruta) -> VozGuardada(java.util.UUID.randomUUID().toString(), nombre, ruta, Sonido.duracionMs(ruta)) }
        if (nuevas.isNotEmpty()) {
            voces = voces + nuevas
            try {
                escribir(ctx)
            } catch (e: Exception) {
                // Se guardará la próxima vez.
            }
        }
    }

    private fun leer(texto: String) {
        val o = JSONObject(texto)
        val arr = o.optJSONArray("recordatorios") ?: JSONArray()
        val lista = (0 until arr.length()).map { desdeJson(arr.getJSONObject(it)) }
        val h = o.optJSONArray("hechos") ?: JSONArray()
        val listaHechos = (0 until h.length()).map { h.getString(it) }.toMutableSet()
        val a = o.optJSONObject("ajustes")
        recordatorios = lista
        hechos = listaHechos
        ajustes = if (a == null) Ajustes() else Ajustes(
            posponerMin = a.optInt("posponerMin", 10),
            vibracion = a.optBoolean("vibracion", true),
            voces = a.optBoolean("voces", true),
            sonido = texto(a, "sonido"),
            alarma = a.optBoolean("alarma", true)
        )
        val ag = o.optJSONObject("agua")
        val mapa = mutableMapOf<String, Int>()
        if (ag != null) for (k in ag.keys()) mapa[k] = ag.optInt(k)
        agua = mapa
        peso = o.optInt("peso", 0)
        val dep = o.optJSONArray("deporte") ?: JSONArray()
        deporte = (0 until dep.length()).map { dep.getString(it) }.toMutableSet()
        val kf = o.optJSONArray("kefir") ?: JSONArray()
        kefir = (0 until kf.length()).map { kf.getString(it) }.toMutableList()
        kefirFoto = texto(o, "kefirFoto")
        kefirAviso = o.optBoolean("kefirAviso", true)
        usuario = if (o.has("usuario")) o.optString("usuario") else "Manolo"
        val vs = o.optJSONArray("voces") ?: JSONArray()
        voces = (0 until vs.length()).map {
            val x = vs.getJSONObject(it)
            VozGuardada(x.optString("id"), x.optString("nombre"), x.optString("ruta"), x.optInt("ms"))
        }
    }

    private fun json(): String {
        val o = JSONObject()
        o.put("recordatorios", JSONArray().apply { recordatorios.forEach { put(aJson(it)) } })
        o.put("hechos", JSONArray().apply { hechos.forEach { put(it) } })
        o.put("ajustes", JSONObject().apply {
            put("posponerMin", ajustes.posponerMin)
            put("vibracion", ajustes.vibracion)
            put("voces", ajustes.voces)
            put("sonido", ajustes.sonido ?: JSONObject.NULL)
            put("alarma", ajustes.alarma)
        })
        o.put("agua", JSONObject().apply { agua.forEach { (k, v) -> put(k, v) } })
        o.put("peso", peso)
        o.put("deporte", JSONArray().apply { deporte.forEach { put(it) } })
        o.put("kefir", JSONArray().apply { kefir.forEach { put(it) } })
        o.put("kefirFoto", kefirFoto ?: JSONObject.NULL)
        o.put("kefirAviso", kefirAviso)
        o.put("usuario", usuario)
        o.put("voces", JSONArray().apply {
            voces.forEach { v ->
                put(JSONObject().apply {
                    put("id", v.id)
                    put("nombre", v.nombre)
                    put("ruta", v.ruta)
                    put("ms", v.ms)
                })
            }
        })
        return o.toString()
    }

    private fun escribir(ctx: Context) {
        val limite = LocalDate.now().minusDays(400).toString()
        hechos.removeAll { (it.split("|").getOrNull(1) ?: "9999") < limite }
        val tmp = File(ctx.filesDir, "$ARCHIVO.tmp")
        tmp.writeText(json())
        tmp.renameTo(File(ctx.filesDir, ARCHIVO))
        version++
    }

    fun exportar(): String = json()

    fun importar(ctx: Context, texto: String): Boolean {
        return try {
            leer(texto)
            escribir(ctx)
            Alarmas.programarTodo(ctx)
            true
        } catch (e: Exception) {
            false
        }
    }

    // ---------- Usuario y voces ----------

    fun ponerUsuario(ctx: Context, nombre: String) {
        usuario = nombre.take(30)
        escribir(ctx)
    }

    fun agregarVoz(ctx: Context, nombre: String, ruta: String): VozGuardada {
        val v = VozGuardada(java.util.UUID.randomUUID().toString(), nombre.ifBlank { "Mi voz" }.take(40), ruta, Sonido.duracionMs(ruta))
        voces = voces + v
        escribir(ctx)
        return v
    }

    fun renombrarVoz(ctx: Context, id: String, nombre: String) {
        voces = voces.map { if (it.id == id) it.copy(nombre = nombre.ifBlank { it.nombre }.take(40)) else it }
        escribir(ctx)
    }

    /** Borra la grabación y la quita de los recordatorios que la usaban. */
    fun borrarVoz(ctx: Context, id: String) {
        val v = voces.find { it.id == id } ?: return
        File(v.ruta).delete()
        voces = voces.filter { it.id != id }
        recordatorios = recordatorios.map { if (it.voz == v.ruta) it.copy(voz = null) else it }
        escribir(ctx)
    }

    fun vozDeRuta(ruta: String?): VozGuardada? = if (ruta == null) null else voces.find { it.ruta == ruta }

    fun usosDeVoz(ruta: String): Int = recordatorios.count { it.voz == ruta }

    // ---------- Salud ----------

    fun medicacion(): List<Recordatorio> = recordatorios.filter { it.salud == "med" }

    fun citas(): List<Recordatorio> = recordatorios.filter { it.salud == "cita" }
        .sortedBy { (it.fecha ?: "") + (it.horas.minOrNull() ?: "") }

    fun momentoCita(r: Recordatorio): LocalDateTime? {
        val d = runCatching { LocalDate.parse(r.fecha) }.getOrNull() ?: return null
        val h = runCatching { LocalTime.parse(r.horas.minOrNull()) }.getOrNull() ?: return null
        return LocalDateTime.of(d, h)
    }

    fun proximasCitas(cuantas: Int): List<Recordatorio> {
        val ahora = LocalDateTime.now()
        return citas().filter { it.activo && (momentoCita(it)?.isAfter(ahora) ?: false) }.take(cuantas)
    }

    fun proximaCita(): Recordatorio? {
        val ahora = LocalDateTime.now()
        return citas().firstOrNull { it.activo && (momentoCita(it)?.isAfter(ahora) ?: false) }
    }

    // ---------- Agua ----------

    fun aguaDe(d: LocalDate): Int = agua[d.toString()] ?: 0

    fun ponerAgua(ctx: Context, d: LocalDate, ml: Int) {
        agua[d.toString()] = ml.coerceIn(0, 5000)
        escribir(ctx)
    }

    /** Cantidad orientativa: 35 ml por kilo (entre 1,5 y 4 L), 2 L sin peso, +0,5 L con deporte o calor. */
    fun objetivoAgua(d: LocalDate): Int {
        val base = if (peso > 0) (peso * 35).coerceIn(1500, 4000) else 2000
        val extra = if (d.toString() in deporte) 500 else 0
        return ((base + extra + 50) / 100) * 100
    }

    fun ponerPeso(ctx: Context, kg: Int) {
        peso = kg
        escribir(ctx)
    }

    fun hayDeporte(d: LocalDate) = d.toString() in deporte

    fun ponerDeporte(ctx: Context, d: LocalDate, si: Boolean) {
        if (si) deporte.add(d.toString()) else deporte.remove(d.toString())
        escribir(ctx)
    }

    /** Media de los días con algo apuntado, en ml. */
    fun mediaAgua(hasta: LocalDate, dias: Int): Int {
        val valores = (0 until dias).map { aguaDe(hasta.minusDays(it.toLong())) }.filter { it > 0 }
        return if (valores.isEmpty()) 0 else valores.sum() / valores.size
    }

    fun diasCumplidos(hasta: LocalDate, dias: Int): Int =
        (0 until dias).count {
            val d = hasta.minusDays(it.toLong())
            aguaDe(d) > 0 && aguaDe(d) >= objetivoAgua(d)
        }

    // ---------- Kéfir ----------

    fun historialKefir(): List<LocalDateTime> =
        kefir.mapNotNull { runCatching { LocalDateTime.parse(it) }.getOrNull() }.sortedDescending()

    fun ultimoKefir(): LocalDateTime? = historialKefir().firstOrNull()

    fun apuntarKefir(ctx: Context, momento: LocalDateTime) {
        kefir.add(momento.withSecond(0).withNano(0).toString())
        kefir = historialKefir().take(60).map { it.toString() }.toMutableList()
        escribir(ctx)
        Alarmas.programarKefir(ctx)
    }

    fun borrarKefir(ctx: Context, momento: LocalDateTime) {
        kefir.removeAll { runCatching { LocalDateTime.parse(it) }.getOrNull() == momento }
        escribir(ctx)
        Alarmas.programarKefir(ctx)
    }

    fun ponerKefirFoto(ctx: Context, uri: String?) {
        kefirFoto = uri
        escribir(ctx)
    }

    fun ponerKefirAviso(ctx: Context, si: Boolean) {
        kefirAviso = si
        escribir(ctx)
        Alarmas.programarKefir(ctx)
    }

    fun guardarAjustes(ctx: Context, a: Ajustes) {
        ajustes = a
        escribir(ctx)
    }

    fun guardar(ctx: Context, r: Recordatorio) {
        val nuevo = if (r.id == 0) r.copy(id = (recordatorios.maxOfOrNull { it.id } ?: 0) + 1) else r
        val anterior = recordatorios.find { it.id == nuevo.id }
        recordatorios = if (anterior != null)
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
            clave.substringBefore("|").toIntOrNull()?.let { Alarmas.cancelarInsistir(ctx, it) }
        } else {
            hechos.remove(clave)
        }
        escribir(ctx)
    }

    fun tocaEnFecha(r: Recordatorio, d: LocalDate): Boolean {
        val fin = r.fin
        if (fin != null && r.tipo != Tipo.PUNTUAL && d.toString() > fin) return false
        return tocaSinFin(r, d)
    }

    private fun tocaSinFin(r: Recordatorio, d: LocalDate): Boolean = when (r.tipo) {
        Tipo.DIARIO -> d.toString() >= r.creado
        Tipo.FIJO -> d.toString() >= r.creado && (r.dias.isEmpty() || d.dayOfWeek.value in r.dias)
        Tipo.PUNTUAL -> r.fecha == d.toString()
    }

    fun ocurrenciasDe(d: LocalDate): List<Ocurrencia> =
        recordatorios
            .filter { it.activo && tocaEnFecha(it, d) }
            .flatMap { r -> r.horas.map { Ocurrencia(r, d, it) } }
            .sortedBy { it.hora }

    /** Próximos avisos sin hacer a partir de ahora. */
    fun proximas(desde: LocalDateTime, cuantas: Int): List<Ocurrencia> {
        val res = mutableListOf<Ocurrencia>()
        for (i in 0..30) {
            for (o in ocurrenciasDe(desde.toLocalDate().plusDays(i.toLong()))) {
                if (o.momento.isAfter(desde) && !estaHecho(o.clave)) {
                    res.add(o)
                    if (res.size >= cuantas) return res
                }
            }
        }
        return res
    }

    /** null = ese día no tocaba; true = todo hecho; false = falta algo. */
    fun estadoDia(r: Recordatorio, d: LocalDate): Boolean? {
        if (!tocaEnFecha(r, d)) return null
        return r.horas.all { estaHecho(clave(r.id, d.toString(), it)) }
    }

    /** Días seguidos con todo hecho. */
    fun racha(hoy: LocalDate): Int {
        if (recordatorios.isEmpty()) return 0
        val inicio = runCatching { LocalDate.parse(recordatorios.minOf { it.creado }) }.getOrDefault(hoy)
        var n = 0
        val deHoy = ocurrenciasDe(hoy)
        if (deHoy.isNotEmpty() && deHoy.all { estaHecho(it.clave) }) n++
        var d = hoy.minusDays(1)
        while (!d.isBefore(inicio) && n < 3650) {
            val ocs = ocurrenciasDe(d)
            if (ocs.isNotEmpty()) {
                if (ocs.all { estaHecho(it.clave) }) n++ else break
            }
            d = d.minusDays(1)
        }
        return n
    }

    /** Próximo momento en que debe sonar este recordatorio. */
    fun siguiente(r: Recordatorio, desde: LocalDateTime): LocalDateTime? {
        if (!r.activo || r.horas.isEmpty()) return null
        val horas = r.horas.sorted().mapNotNull { runCatching { LocalTime.parse(it) }.getOrNull() }
        if (r.tipo == Tipo.PUNTUAL) {
            val d = runCatching { LocalDate.parse(r.fecha) }.getOrNull() ?: return null
            return horas.map { LocalDateTime.of(d, it) }.firstOrNull { it.isAfter(desde) }
        }
        for (dia in 0..8) {
            val d = desde.toLocalDate().plusDays(dia.toLong())
            if (!tocaEnFecha(r, d)) continue
            for (h in horas) {
                val momento = LocalDateTime.of(d, h)
                if (momento.isAfter(desde)) return momento
            }
        }
        return null
    }

    fun describirDias(r: Recordatorio): String = when (r.tipo) {
        Tipo.DIARIO -> "Todos los días"
        Tipo.FIJO -> if (r.dias.isEmpty() || r.dias.size == 7) "Todos los días"
        else r.dias.sorted().joinToString(" ") { NOMBRES_DIAS[it - 1] }
        Tipo.PUNTUAL -> runCatching {
            LocalDate.parse(r.fecha).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        }.getOrDefault("?")
    }

    fun describir(r: Recordatorio): String = describirDias(r) + " · " + r.horas.sorted().joinToString(", ")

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
        put("insistir", r.insistir)
        put("voz", r.voz ?: JSONObject.NULL)
        put("sonido", r.sonido ?: JSONObject.NULL)
        put("adjuntos", JSONArray().apply { r.adjuntos.forEach { put(it) } })
        put("intervalo", r.intervalo)
        put("desde", r.desde)
        put("hasta", r.hasta)
        put("fin", r.fin ?: JSONObject.NULL)
        put("salud", r.salud ?: JSONObject.NULL)
        put("dosis", r.dosis)
        put("lugar", r.lugar)
        put("previos", JSONArray().apply { r.previos.forEach { put(it) } })
    }

    private fun texto(o: JSONObject, campo: String): String? =
        if (!o.has(campo) || o.isNull(campo)) null else o.optString(campo).ifBlank { null }

    private fun desdeJson(o: JSONObject): Recordatorio {
        val horas = o.optJSONArray("horas") ?: JSONArray()
        val dias = o.optJSONArray("dias") ?: JSONArray()
        val adj = o.optJSONArray("adjuntos") ?: JSONArray()
        val listaDias = (0 until dias.length()).map { dias.getInt(it) }.toSet()
        var tipo = runCatching { Tipo.valueOf(o.optString("tipo")) }.getOrDefault(Tipo.DIARIO)
        // Versión 1: un "fijo" sin días era en realidad diario.
        if (tipo == Tipo.FIJO && (listaDias.isEmpty() || listaDias.size == 7)) tipo = Tipo.DIARIO
        return Recordatorio(
            id = o.getInt("id"),
            titulo = o.optString("titulo"),
            notas = o.optString("notas"),
            categoria = o.optString("categoria").ifBlank { "Otra" },
            tipo = tipo,
            horas = (0 until horas.length()).map { horas.getString(it) },
            dias = listaDias,
            fecha = texto(o, "fecha"),
            activo = o.optBoolean("activo", true),
            creado = o.optString("creado", "2000-01-01"),
            insistir = o.optBoolean("insistir", false),
            voz = texto(o, "voz"),
            sonido = texto(o, "sonido"),
            adjuntos = (0 until adj.length()).map { adj.getString(it) },
            intervalo = o.optInt("intervalo", 0),
            desde = o.optString("desde", "09:00"),
            hasta = o.optString("hasta", "21:00"),
            fin = texto(o, "fin"),
            salud = texto(o, "salud"),
            dosis = o.optString("dosis"),
            lugar = o.optString("lugar"),
            previos = (o.optJSONArray("previos") ?: JSONArray()).let { a -> (0 until a.length()).map { a.getInt(it) } }
        )
    }
}
