package com.example.domain

import androidx.compose.runtime.Immutable
import java.util.Calendar

private val MESES_PT_BR = arrayOf(
    "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
)

private fun isAnoBissexto(ano: Int): Boolean =
    (ano % 4 == 0 && ano % 100 != 0) || (ano % 400 == 0)

private fun diasNoMesCivil(ano: Int, mes: Int): Int = when (mes) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if (isAnoBissexto(ano)) 29 else 28
    else -> 30
}

private fun pad2(v: Int): String = if (v in 0..9) "0$v" else v.toString()

private fun pad4(v: Int): String = when {
    v < 0 -> v.toString()
    v < 10 -> "000$v"
    v < 100 -> "00$v"
    v < 1000 -> "0$v"
    else -> v.toString()
}

enum class DiaSemana(val numeroIso: Int, val abreviacaoPt: String, val nomePt: String) {
    SEGUNDA(1, "Seg", "Segunda-feira"),
    TERCA(2, "Ter", "Terça-feira"),
    QUARTA(3, "Qua", "Quarta-feira"),
    QUINTA(4, "Qui", "Quinta-feira"),
    SEXTA(5, "Sex", "Sexta-feira"),
    SABADO(6, "Sáb", "Sábado"),
    DOMINGO(7, "Dom", "Domingo");

    companion object {
        fun fromIso(iso: Int): DiaSemana = when (iso) {
            1 -> SEGUNDA
            2 -> TERCA
            3 -> QUARTA
            4 -> QUINTA
            5 -> SEXTA
            6 -> SABADO
            else -> DOMINGO
        }

        fun fromCalendarDayOfWeek(calDay: Int): DiaSemana = when (calDay) {
            Calendar.MONDAY -> SEGUNDA
            Calendar.TUESDAY -> TERCA
            Calendar.WEDNESDAY -> QUARTA
            Calendar.THURSDAY -> QUINTA
            Calendar.FRIDAY -> SEXTA
            Calendar.SATURDAY -> SABADO
            else -> DOMINGO
        }
    }
}

@Immutable
data class DataSimples(
    val ano: Int,
    val mes: Int, // 1..12
    val dia: Int, // 1..31
) : Comparable<DataSimples> {

    fun toEpochDay(): Long {
        val y = ano - (if (mes <= 2) 1 else 0)
        val era = if (y >= 0) y / 400 else (y - 399) / 400
        val yoe = y - era * 400
        val doy = (153 * (mes + (if (mes > 2) -3 else 9)) + 2) / 5 + dia - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097L + doe - 719468L
    }

    fun toCalendar(): Calendar = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, ano)
        set(Calendar.MONTH, mes - 1)
        set(Calendar.DAY_OF_MONTH, dia)
    }

    val diaSemana: DiaSemana
        get() {
            // 1970-01-01 (epochDay = 0) foi Quinta-feira (ISO = 4)
            val iso = Math.floorMod(toEpochDay() + 3L, 7L).toInt() + 1
            return DiaSemana.fromIso(iso)
        }

    fun plusDays(dias: Int): DataSimples {
        if (dias == 0) return this
        return fromEpochDay(toEpochDay() + dias.toLong())
    }

    fun plusWeeks(semanas: Int): DataSimples = plusDays(semanas * 7)

    fun plusMonths(meses: Int): DataSimples {
        val totalMeses = ano * 12 + (mes - 1) + meses
        val novoAno = Math.floorDiv(totalMeses, 12)
        val novoMes = Math.floorMod(totalMeses, 12) + 1
        return DataSimples(novoAno, novoMes, 1)
    }

    fun segundaDaSemana(): DataSimples {
        val offset = diaSemana.numeroIso - 1
        return if (offset == 0) this else plusDays(-offset)
    }

    fun inicioDoMes(): DataSimples = if (dia == 1) this else DataSimples(ano, mes, 1)

    fun diasNoMes(): Int = diasNoMesCivil(ano, mes)

    fun toIsoString(): String = "${pad4(ano)}-${pad2(mes)}-${pad2(dia)}"

    fun formatPtBr(): String = "${pad2(dia)}/${pad2(mes)}/${pad4(ano)}"

    fun formatDiaMes(): String = "${pad2(dia)}/${pad2(mes)}"

    fun formatMesAnoPtBr(): String = "${MESES_PT_BR[(mes - 1).coerceIn(0, 11)]} $ano"

    override fun compareTo(other: DataSimples): Int {
        if (ano != other.ano) return ano.compareTo(other.ano)
        if (mes != other.mes) return mes.compareTo(other.mes)
        return dia.compareTo(other.dia)
    }

    companion object {
        fun fromEpochDay(epochDay: Long): DataSimples {
            val z = epochDay + 719468L
            val era = if (z >= 0) z / 146097L else (z - 146096L) / 146097L
            val doe = (z - era * 146097L).toInt()
            val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
            var y = yoe + era.toInt() * 400
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val d = doy - (153 * mp + 2) / 5 + 1
            val m = mp + (if (mp < 10) 3 else -9)
            if (m <= 2) y += 1
            return DataSimples(y, m, d)
        }

        fun fromCalendar(cal: Calendar): DataSimples = DataSimples(
            ano = cal.get(Calendar.YEAR),
            mes = cal.get(Calendar.MONTH) + 1,
            dia = cal.get(Calendar.DAY_OF_MONTH),
        )

        fun fromEpochMillis(epochMillis: Long): DataSimples {
            val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
            return fromCalendar(cal)
        }

        fun hoje(): DataSimples = fromCalendar(Calendar.getInstance())

        fun fromIsoOrNull(iso: String?): DataSimples? {
            if (iso.isNullOrBlank()) return null
            val t = iso.trim()
            val p1 = t.indexOf('-')
            if (p1 <= 0) return null
            val p2 = t.indexOf('-', p1 + 1)
            if (p2 <= p1 + 1 || t.indexOf('-', p2 + 1) != -1) return null
            val a = t.substring(0, p1).toIntOrNull() ?: return null
            val m = t.substring(p1 + 1, p2).toIntOrNull() ?: return null
            val d = t.substring(p2 + 1).toIntOrNull() ?: return null
            if (m !in 1..12 || d !in 1..diasNoMesCivil(a, m)) return null
            return DataSimples(a, m, d)
        }

        fun fromBrOrNull(br: String?): DataSimples? {
            if (br.isNullOrBlank()) return null
            val t = br.trim()
            val p1 = t.indexOf('/')
            if (p1 <= 0) return null
            val p2 = t.indexOf('/', p1 + 1)
            if (p2 <= p1 + 1 || t.indexOf('/', p2 + 1) != -1) return null
            val d = t.substring(0, p1).toIntOrNull() ?: return null
            val m = t.substring(p1 + 1, p2).toIntOrNull() ?: return null
            val a = t.substring(p2 + 1).toIntOrNull() ?: return null
            if (a < 1900 || m !in 1..12 || d !in 1..diasNoMesCivil(a, m)) return null
            return DataSimples(a, m, d)
        }
    }
}

@Immutable
data class HoraSimples(
    val hora: Int,   // 0..23
    val minuto: Int, // 0..59
) : Comparable<HoraSimples> {

    fun formatPtBr(): String = "${pad2(hora)}:${pad2(minuto)}"

    override fun compareTo(other: HoraSimples): Int {
        if (hora != other.hora) return hora.compareTo(other.hora)
        return minuto.compareTo(other.minuto)
    }

    companion object {
        fun agora(): HoraSimples {
            val cal = Calendar.getInstance()
            return HoraSimples(
                hora = cal.get(Calendar.HOUR_OF_DAY),
                minuto = cal.get(Calendar.MINUTE),
            )
        }

        fun parseOrNull(texto: String?): HoraSimples? {
            if (texto.isNullOrBlank()) return null
            val t = texto.trim()
            val sep = t.indexOf(':')
            if (sep <= 0 || t.indexOf(':', sep + 1) != -1) return null
            val h = t.substring(0, sep).toIntOrNull() ?: return null
            val m = t.substring(sep + 1).toIntOrNull() ?: return null
            if (h !in 0..23 || m !in 0..59) return null
            return HoraSimples(h, m)
        }
    }
}
