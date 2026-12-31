package com.example.domain

import androidx.compose.runtime.Immutable

@Immutable
data class CronogramaPosColeta(
    val dataInicio: DataSimples,
    val prazoFinal: DataSimples,
)

@Immutable
data class GrupoSemanaUrgencia(
    val inicioSemana: DataSimples,
    val fimSemana: DataSimples,
    val demandas: List<Demanda>,
)

@Immutable
data class ResultadoOrdenacao(
    val atrasadas: List<Demanda>,
    val cronologicas: List<Demanda>,
    val gruposPorSemana: List<GrupoSemanaUrgencia>,
)

object RegrasNegocio {

    private val REGEX_CONDICAO_3_DIGITOS = Regex("^\\d{3}$")
    private val REGEX_ESPACAMENTO = Regex("^\\d,\\d{2}\\s*x\\s*\\d,\\d{2}$")
    private val REGEX_COORDENADAS = Regex("^-?(?:[1-8]?\\d|90)(?:\\.\\d+)?\\s*,\\s*-?(?:1[0-7]\\d|\\d{1,2}|180)(?:\\.\\d+)?$")
    private val REGEX_MAPS_URL = Regex("^https?://(maps\\.google\\.com|www\\.google\\.com/maps|maps\\.app\\.goo\\.gl|goo\\.gl/maps).*$", RegexOption.IGNORE_CASE)

    private val COMPARATOR_CRONOLOGICO = Comparator<Demanda> { a, b ->
        val cmpData = a.prazoFinalData.compareTo(b.prazoFinalData)
        if (cmpData != 0) return@Comparator cmpData
        val cmpHora = when {
            a.prazoFinalHora != null && b.prazoFinalHora != null -> a.prazoFinalHora.compareTo(b.prazoFinalHora)
            a.prazoFinalHora != null -> -1
            b.prazoFinalHora != null -> 1
            else -> 0
        }
        if (cmpHora != 0) return@Comparator cmpHora
        val cmpPrio = a.prioridade.peso.compareTo(b.prioridade.peso)
        if (cmpPrio != 0) return@Comparator cmpPrio
        a.dataInclusao.compareTo(b.dataInclusao)
    }

    private val COMPARATOR_URGENCIA = Comparator<Demanda> { a, b ->
        val cmpPrio = a.prioridade.peso.compareTo(b.prioridade.peso)
        if (cmpPrio != 0) return@Comparator cmpPrio
        COMPARATOR_CRONOLOGICO.compare(a, b)
    }

    /**
     * Função pura da automação de Análise de Solo a Coletar:
     * - Referência: dataColeta (se já passada em relação a hoje, usar hoje).
     * - Semana de segunda a domingo.
     * - Referência na segunda ou terça: início na quinta-feira da semana seguinte (+1 semana + 3 dias da segunda).
     * - Referência de quarta a domingo: início na quinta-feira da semana subsequente (pula 1 semana: +2 semanas + 3 dias da segunda).
     * - Prazo final = data de início + 7 dias.
     */
    fun calcularCronogramaPosColeta(
        dataColeta: DataSimples,
        hoje: DataSimples,
    ): CronogramaPosColeta {
        val referencia = if (dataColeta < hoje) hoje else dataColeta
        val segundaDaSemanaRef = referencia.segundaDaSemana()
        val semanasParaSomar = when (referencia.diaSemana) {
            DiaSemana.SEGUNDA, DiaSemana.TERCA -> 1
            else -> 2
        }
        val dataInicio = segundaDaSemanaRef.plusWeeks(semanasParaSomar).plusDays(3) // Quinta-feira
        val prazoFinal = dataInicio.plusDays(7)
        return CronogramaPosColeta(
            dataInicio = dataInicio,
            prazoFinal = prazoFinal,
        )
    }

    fun estaAtrasada(
        demanda: Demanda,
        hoje: DataSimples,
        agoraHora: HoraSimples,
    ): Boolean {
        if (demanda.status != StatusDemanda.ABERTA) return false
        val cmpData = demanda.prazoFinalData.compareTo(hoje)
        if (cmpData < 0) return true
        if (cmpData > 0) return false
        val horaAlvo = demanda.prazoFinalHora ?: return false
        return horaAlvo < agoraHora
    }

    fun ordenarDemandas(
        demandas: List<Demanda>,
        hoje: DataSimples,
        agoraHora: HoraSimples,
    ): ResultadoOrdenacao {
        if (demandas.isEmpty()) {
            return ResultadoOrdenacao(emptyList(), emptyList(), emptyList())
        }

        val (atrasadasRaw, restantes) = demandas.partition { estaAtrasada(it, hoje, agoraHora) }
        val atrasadas = atrasadasRaw.sortedWith(COMPARATOR_CRONOLOGICO)
        val cronologicas = restantes.sortedWith(COMPARATOR_CRONOLOGICO)

        val agrupadasPorSegunda = restantes
            .groupBy { it.prazoFinalData.segundaDaSemana() }
            .toSortedMap()

        val gruposPorSemana = agrupadasPorSegunda.map { (segunda, itensSemana) ->
            GrupoSemanaUrgencia(
                inicioSemana = segunda,
                fimSemana = segunda.plusDays(6),
                demandas = itensSemana.sortedWith(COMPARATOR_URGENCIA),
            )
        }

        return ResultadoOrdenacao(
            atrasadas = atrasadas,
            cronologicas = cronologicas,
            gruposPorSemana = gruposPorSemana,
        )
    }

    fun validarCondicaoPagamento(valor: String): Boolean =
        REGEX_CONDICAO_3_DIGITOS.matches(valor.trim())

    fun sanitizarCondicaoPagamento(raw: String): String =
        raw.filter { it.isDigit() }.take(3)

    fun validarEspacamento(valor: String): Boolean =
        REGEX_ESPACAMENTO.matches(valor.trim())

    fun formatarEspacamentoOuManter(raw: String): String {
        val limpo = raw.trim()
        if (REGEX_ESPACAMENTO.matches(limpo)) {
            val partes = limpo.split("x", ignoreCase = true)
            return "${partes[0].trim()} x ${partes[1].trim()}"
        }
        return limpo
    }

    fun validarLocalizacao(valor: String): Boolean {
        val limpo = valor.trim()
        if (limpo.isEmpty()) return false
        return REGEX_COORDENADAS.matches(limpo) || REGEX_MAPS_URL.matches(limpo)
    }

    /**
     * Calcula os minutos regressivos antes do prazo final para até 5 lembretes.
     * Ex.: qtd = 3, intervalo = 30 -> [30, 60, 90] minutos antes.
     */
    fun calcularOverridesLembretesMinutos(qtd: Int, intervaloMinutos: Int): List<Int> {
        val safeQtd = qtd.coerceIn(0, 5)
        val safeIntervalo = intervaloMinutos.coerceAtLeast(5)
        return (1..safeQtd).map { passo ->
            (passo * safeIntervalo).coerceIn(0, 40320)
        }
    }

    fun calcularLembretesProgramados(demanda: Demanda): List<LembreteProgramado> {
        if (demanda.status != StatusDemanda.ABERTA || demanda.lembretesQtd <= 0) return emptyList()
        val safeQtd = demanda.lembretesQtd.coerceIn(0, 5)
        val safeIntervalo = demanda.lembretesIntervaloMinutos.coerceAtLeast(5)
        val horaBase = demanda.prazoFinalHora ?: HoraSimples(9, 0)
        val baseEpochDay = demanda.prazoFinalData.toEpochDay()
        val baseMinutosDia = horaBase.hora * 60L + horaBase.minuto

        return List(safeQtd) { idx ->
            val passo = idx + 1
            val antecedencia = passo * safeIntervalo
            val totalMinutos = baseMinutosDia - antecedencia.toLong()
            val deltaDias = Math.floorDiv(totalMinutos, 1440L)
            val minutosNoDia = Math.floorMod(totalMinutos, 1440L).toInt()
            LembreteProgramado(
                demanda = demanda,
                dataLembrete = DataSimples.fromEpochDay(baseEpochDay + deltaDias),
                horaLembrete = HoraSimples(
                    hora = minutosNoDia / 60,
                    minuto = minutosNoDia % 60,
                ),
                antecedenciaMinutos = antecedencia,
                numeroPasso = passo,
            )
        }
    }

    fun formatarAntecedenciaPtBr(minutos: Int): String = when {
        minutos >= 1440 && minutos % 1440 == 0 -> {
            val dias = minutos / 1440
            if (dias == 1) "1 dia antes" else "$dias dias antes"
        }
        minutos >= 60 && minutos % 60 == 0 -> {
            val horas = minutos / 60
            if (horas == 1) "1 hora antes" else "$horas horas antes"
        }
        else -> "$minutos min antes"
    }

    fun normalizarChaveCustom(rotulo: String): String =
        rotulo.lowercase()
            .replace(Regex("[áàãâ]"), "a")
            .replace(Regex("[éèê]"), "e")
            .replace(Regex("[íì]"), "i")
            .replace(Regex("[óòõô]"), "o")
            .replace(Regex("[úù]"), "u")
            .replace("ç", "c")
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "campo_extra" }

    /**
     * Normaliza telefone para abertura no WhatsApp via wa.me.
     * - Se o usuário digitou '+' explícito no início, preserva o DDI informado.
     * - Caso contrário, remove zeros à esquerda e assume automaticamente DDI 55 (Brasil)
     *   quando o número não começar com 55 (12-13 dígitos).
     */
    fun formatarNumeroWhatsAppBrasil(telefone: String): String? {
        val trimmed = telefone.trim()
        if (trimmed.isEmpty()) return null
        val possuiMaisExplicito = trimmed.startsWith("+")
        val apenasDigitos = trimmed.filter { it.isDigit() }
        if (apenasDigitos.length < 8) return null
        if (possuiMaisExplicito) return apenasDigitos

        val semZero = apenasDigitos.trimStart('0')
        if (semZero.length < 8) return null
        return if (semZero.startsWith("55") && semZero.length in 12..13) {
            semZero
        } else {
            "55$semZero"
        }
    }

    fun criarUrlWhatsApp(telefone: String): String? =
        formatarNumeroWhatsAppBrasil(telefone)?.let { "https://wa.me/$it" }

    fun montarLinhaDoTempoCliente(
        demandasCliente: List<Demanda>,
        eventosManuais: List<EventoTimelineCliente>,
        tiposPorId: Map<String, TipoDemanda>,
    ): List<ItemLinhaDoTempoCliente> {
        val itens = mutableListOf<ItemLinhaDoTempoCliente>()
        demandasCliente.forEach { d ->
            val tipo = tiposPorId[d.tipoId]
            itens.add(
                ItemLinhaDoTempoCliente.DemandaInserida(
                    demanda = d,
                    tipo = tipo,
                    data = DataSimples.fromEpochMillis(d.dataInclusao),
                    timestampOrdenacao = d.dataInclusao,
                )
            )
            if (d.status == StatusDemanda.CONCLUIDA) {
                val tsFim = d.concluidaEm ?: d.updatedAt
                itens.add(
                    ItemLinhaDoTempoCliente.DemandaFinalizada(
                        demanda = d,
                        tipo = tipo,
                        data = DataSimples.fromEpochMillis(tsFim),
                        timestampOrdenacao = tsFim,
                    )
                )
            }
        }
        eventosManuais.forEach { ev ->
            val ts = if (DataSimples.fromEpochMillis(ev.createdAt) == ev.data) {
                ev.createdAt
            } else {
                ev.data.toCalendar().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 12)
                    set(java.util.Calendar.MINUTE, 0)
                }.timeInMillis
            }
            itens.add(
                ItemLinhaDoTempoCliente.EventoManual(
                    evento = ev,
                    data = ev.data,
                    timestampOrdenacao = ts,
                )
            )
        }
        return itens.sortedWith(
            Comparator { a, b ->
                val cmpData = b.data.compareTo(a.data)
                if (cmpData != 0) return@Comparator cmpData
                b.timestampOrdenacao.compareTo(a.timestampOrdenacao)
            }
        )
    }

    fun normalizarTag(raw: String): String =
        raw.trim().trimStart('#').trim().replace(Regex("\\s+"), " ")

    fun normalizarListaTags(tags: List<String>): List<String> {
        if (tags.isEmpty()) return emptyList()
        val vistas = LinkedHashSet<String>()
        val resultado = mutableListOf<String>()
        for (raw in tags) {
            val limpa = normalizarTag(raw)
            if (limpa.isNotEmpty() && vistas.add(limpa.lowercase())) {
                resultado.add(limpa)
            }
        }
        return resultado
    }

    fun extrairTagsUnicasEventos(eventos: List<EventoTimelineCliente>): List<String> {
        if (eventos.isEmpty()) return emptyList()
        val vistas = LinkedHashSet<String>()
        val resultado = mutableListOf<String>()
        for (evento in eventos) {
            for (tag in evento.tags) {
                val limpa = normalizarTag(tag)
                if (limpa.isNotEmpty() && vistas.add(limpa.lowercase())) {
                    resultado.add(limpa)
                }
            }
        }
        return resultado.sortedBy { it.lowercase() }
    }

    fun filtrarLinhaDoTempoPorTag(
        itens: List<ItemLinhaDoTempoCliente>,
        tagFiltro: String?,
    ): List<ItemLinhaDoTempoCliente> {
        val alvo = tagFiltro?.let { normalizarTag(it) }?.takeIf { it.isNotEmpty() } ?: return itens
        return itens.filter { item ->
            item is ItemLinhaDoTempoCliente.EventoManual &&
                item.evento.tags.any { normalizarTag(it).equals(alvo, ignoreCase = true) }
        }
    }

    fun dataHoraParaEpochMillis(data: DataSimples, hora: HoraSimples): Long =
        data.toCalendar().apply {
            set(java.util.Calendar.HOUR_OF_DAY, hora.hora)
            set(java.util.Calendar.MINUTE, hora.minuto)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

    /**
     * Calcula o próximo instante (epoch millis) para a notificação diária do resumo,
     * respeitando horário configurado e conjunto de dias da semana selecionados.
     */
    fun calcularProximoResumoDiarioEpoch(
        agoraEpochMillis: Long,
        hora: Int,
        minuto: Int,
        diasSemana: Set<DiaSemana>,
    ): Long? {
        if (diasSemana.isEmpty()) return null
        val h = hora.coerceIn(0, 23)
        val m = minuto.coerceIn(0, 59)
        val calBase = java.util.Calendar.getInstance().apply {
            timeInMillis = agoraEpochMillis
            set(java.util.Calendar.HOUR_OF_DAY, h)
            set(java.util.Calendar.MINUTE, m)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        for (offset in 0..7) {
            val candidato = (calBase.clone() as java.util.Calendar).apply {
                add(java.util.Calendar.DAY_OF_MONTH, offset)
            }
            val diaSem = DiaSemana.fromCalendarDayOfWeek(candidato.get(java.util.Calendar.DAY_OF_WEEK))
            if (diaSem in diasSemana && candidato.timeInMillis > agoraEpochMillis) {
                return candidato.timeInMillis
            }
        }
        return null
    }

    /**
     * Calcula todos os alertas futuros de lembretes regressivos e vencimento (prazo final)
     * para demandas abertas, ordenados cronologicamente.
     */
    fun calcularAlertasNotificacaoDemandas(
        demandas: List<Demanda>,
        agoraEpochMillis: Long,
    ): List<AlertaDemandaProgramado> {
        val alertas = mutableListOf<AlertaDemandaProgramado>()
        demandas.filter { it.status == StatusDemanda.ABERTA }.forEach { demanda ->
            calcularLembretesProgramados(demanda).forEach { lemb ->
                val ts = dataHoraParaEpochMillis(lemb.dataLembrete, lemb.horaLembrete)
                if (ts > agoraEpochMillis) {
                    alertas.add(
                        AlertaDemandaProgramado(
                            idAlarme = "lemb_${demanda.id}_${lemb.numeroPasso}",
                            demanda = demanda,
                            tipoAlerta = TipoAlertaDemanda.LEMBRETE,
                            dataDisparo = lemb.dataLembrete,
                            horaDisparo = lemb.horaLembrete,
                            epochMillis = ts,
                            antecedenciaMinutos = lemb.antecedenciaMinutos,
                        )
                    )
                }
            }
            val horaPrazo = demanda.prazoFinalHora ?: HoraSimples(9, 0)
            val tsPrazo = dataHoraParaEpochMillis(demanda.prazoFinalData, horaPrazo)
            if (tsPrazo > agoraEpochMillis) {
                alertas.add(
                    AlertaDemandaProgramado(
                        idAlarme = "exp_${demanda.id}",
                        demanda = demanda,
                        tipoAlerta = TipoAlertaDemanda.EXPIRANDO,
                        dataDisparo = demanda.prazoFinalData,
                        horaDisparo = horaPrazo,
                        epochMillis = tsPrazo,
                        antecedenciaMinutos = 0,
                    )
                )
            }
        }
        return alertas.sortedBy { it.epochMillis }
    }

    fun montarTextoResumoDiario(
        demandas: List<Demanda>,
        hoje: DataSimples,
        agoraHora: HoraSimples,
    ): ResumoDiarioTexto {
        val abertas = demandas.filter { it.status == StatusDemanda.ABERTA }
        val atrasadas = abertas.count { estaAtrasada(it, hoje, agoraHora) }
        val vencendoHoje = abertas.count { it.prazoFinalData == hoje && !estaAtrasada(it, hoje, agoraHora) }
        val lembretesHoje = abertas
            .flatMap { calcularLembretesProgramados(it) }
            .count { it.dataLembrete == hoje }

        val titulo = "Tec. Seller • Resumo de ${hoje.formatDiaMes()}"
        val partes = buildList {
            if (atrasadas > 0) add("$atrasadas atrasada(s)")
            if (vencendoHoje > 0) add("$vencendoHoje para hoje")
            if (lembretesHoje > 0) add("$lembretesHoje lembrete(s)")
        }
        val corpo = if (partes.isEmpty()) {
            "Nenhuma demanda pendente para hoje. Toque para abrir seu Resumo do Dia."
        } else {
            "${partes.joinToString(" • ")}. Toque para abrir seu Resumo do Dia."
        }
        return ResumoDiarioTexto(titulo = titulo, corpo = corpo)
    }
}

@Immutable
sealed class ItemLinhaDoTempoCliente {
    abstract val data: DataSimples
    abstract val timestampOrdenacao: Long
    abstract val chaveUnica: String

    @Immutable
    data class DemandaInserida(
        val demanda: Demanda,
        val tipo: TipoDemanda?,
        override val data: DataSimples,
        override val timestampOrdenacao: Long,
    ) : ItemLinhaDoTempoCliente() {
        override val chaveUnica: String get() = "dem_in_${demanda.id}"
    }

    @Immutable
    data class DemandaFinalizada(
        val demanda: Demanda,
        val tipo: TipoDemanda?,
        override val data: DataSimples,
        override val timestampOrdenacao: Long,
    ) : ItemLinhaDoTempoCliente() {
        override val chaveUnica: String get() = "dem_fim_${demanda.id}"
    }

    @Immutable
    data class EventoManual(
        val evento: EventoTimelineCliente,
        override val data: DataSimples,
        override val timestampOrdenacao: Long,
    ) : ItemLinhaDoTempoCliente() {
        override val chaveUnica: String get() = "ev_${evento.id}"
    }
}

@Immutable
data class LembreteProgramado(
    val demanda: Demanda,
    val dataLembrete: DataSimples,
    val horaLembrete: HoraSimples,
    val antecedenciaMinutos: Int,
    val numeroPasso: Int,
)

enum class TipoAlertaDemanda {
    LEMBRETE,
    EXPIRANDO,
}

@Immutable
data class AlertaDemandaProgramado(
    val idAlarme: String,
    val demanda: Demanda,
    val tipoAlerta: TipoAlertaDemanda,
    val dataDisparo: DataSimples,
    val horaDisparo: HoraSimples,
    val epochMillis: Long,
    val antecedenciaMinutos: Int,
)

@Immutable
data class ResumoDiarioTexto(
    val titulo: String,
    val corpo: String,
)
