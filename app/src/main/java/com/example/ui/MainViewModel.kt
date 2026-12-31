package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferencesState
import com.example.data.TecSellerDatabase
import com.example.data.TecSellerRepository
import com.example.data.SegurancaPrefs
import com.example.data.SyncOutboxEntity
import com.example.domain.CategoriaDemanda
import com.example.domain.Cliente
import com.example.domain.DataSimples
import com.example.domain.DefinicaoCampo
import com.example.domain.Demanda
import com.example.domain.DiaSemana
import com.example.domain.EventoTimelineCliente
import com.example.domain.HoraSimples
import com.example.domain.LembreteProgramado
import com.example.domain.Localidade
import com.example.domain.ModoCalendario
import com.example.domain.ModoOrdenacao
import com.example.domain.RegrasNegocio
import com.example.domain.ResultadoOrdenacao
import com.example.domain.StatusDemanda
import com.example.domain.TabelaSalva
import com.example.domain.TipoDemanda
import com.example.notifications.NotificacaoHelper
import com.example.notifications.NotificacaoScheduler
import com.example.sync.CalendarSyncManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class FiltroStatusAgenda(val rotulo: String) {
    ABERTAS("Abertas"),
    TODAS("Todas"),
    CONCLUIDAS("Concluídas"),
}

@Immutable
data class UiFiltersState(
    val mesVisivel: DataSimples = DataSimples.hoje().inicioDoMes(),
    val semanaReferencia: DataSimples = DataSimples.hoje().segundaDaSemana(),
    val diaSelecionado: DataSimples? = null,
    val modoCalendario: ModoCalendario = ModoCalendario.MENSAL,
    val modoOrdenacao: ModoOrdenacao = ModoOrdenacao.CRONOLOGICA,
    val filtroStatus: FiltroStatusAgenda = FiltroStatusAgenda.ABERTAS,
    val termoBusca: String = "",
    val termoBuscaClientes: String = "",
    val filtroLocalidadeClientesId: String? = null,
    val desbloqueadoLgpd: Boolean = false,
    val mensagemFeedback: String? = null,
)

@Immutable
data class TecSellerUiState(
    val hojeReferencia: DataSimples = DataSimples.hoje(),
    val agoraReferencia: HoraSimples = HoraSimples.agora(),
    val demandas: List<Demanda> = emptyList(),
    val tipos: List<TipoDemanda> = emptyList(),
    val tiposPorId: Map<String, TipoDemanda> = emptyMap(),
    val clientes: List<Cliente> = emptyList(),
    val clientesFiltrados: List<Cliente> = emptyList(),
    val abertasPorCliente: Map<String, Int> = emptyMap(),
    val localidades: List<Localidade> = emptyList(),
    val localidadesPorId: Map<String, Localidade> = emptyMap(),
    val eventosTimeline: List<EventoTimelineCliente> = emptyList(),
    val tabelasSalvas: List<TabelaSalva> = emptyList(),
    val tagsTimelineDisponiveis: List<String> = emptyList(),
    val outbox: List<SyncOutboxEntity> = emptyList(),
    val prefs: AppPreferencesState = AppPreferencesState(),
    val filters: UiFiltersState = UiFiltersState(),
    val demandasFiltradas: List<Demanda> = emptyList(),
    val ordenacaoResultado: ResultadoOrdenacao = ResultadoOrdenacao(emptyList(), emptyList(), emptyList()),
    val demandasAbertasPorDia: Map<DataSimples, List<Demanda>> = emptyMap(),
    val lembretesPorDia: Map<DataSimples, List<LembreteProgramado>> = emptyMap(),
    val tiposPorDia: Map<DataSimples, List<TipoDemanda>> = emptyMap(),
    val atrasadasHoje: List<Demanda> = emptyList(),
    val demandasParaHoje: List<Demanda> = emptyList(),
    val lembretesHoje: List<LembreteProgramado> = emptyList(),
    val acessoDesbloqueado: Boolean = true,
)

private data class BaseDerivations(
    val hoje: DataSimples,
    val agora: HoraSimples,
    val demandas: List<Demanda>,
    val tipos: List<TipoDemanda>,
    val tiposPorId: Map<String, TipoDemanda>,
    val clientes: List<Cliente>,
    val localidades: List<Localidade>,
    val localidadesPorId: Map<String, Localidade>,
    val eventosTimeline: List<EventoTimelineCliente>,
    val tabelasSalvas: List<TabelaSalva>,
    val tagsTimelineDisponiveis: List<String>,
    val demandasAbertasPorDia: Map<DataSimples, List<Demanda>>,
    val lembretesPorDia: Map<DataSimples, List<LembreteProgramado>>,
    val tiposPorDia: Map<DataSimples, List<TipoDemanda>>,
    val atrasadasHoje: List<Demanda>,
    val demandasParaHoje: List<Demanda>,
    val lembretesHoje: List<LembreteProgramado>,
    val abertasPorCliente: Map<String, Int>,
)

private data class DemandaNotifKey(
    val id: String,
    val tipoId: String,
    val clienteNome: String?,
    val prazoData: DataSimples,
    val prazoHora: HoraSimples?,
    val lembretesQtd: Int,
    val intervalo: Int,
    val lembrete01: String,
    val lembrete02: String,
)

private data class NotificacaoScheduleSignature(
    val lembretesAtivos: Boolean,
    val resumoAtivo: Boolean,
    val resumoHora: Int,
    val resumoMinuto: Int,
    val resumoDias: Set<DiaSemana>,
    val demandasAbertas: List<DemandaNotifKey>,
)

@OptIn(FlowPreview::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = SegurancaPrefs(application)
    private val syncManager = CalendarSyncManager()
    private val repository = TecSellerRepository(
        db = TecSellerDatabase.getInstance(application),
        prefs = prefs,
        syncManager = syncManager,
    )

    private val filtersFlow = MutableStateFlow(UiFiltersState())
    private val tempoReferenciaFlow = MutableStateFlow(DataSimples.hoje() to HoraSimples.agora())

    private val buscaAgendaDebounced = filtersFlow
        .map { it.termoBusca.trim().lowercase() }
        .distinctUntilChanged()
        .debounce { termo -> if (termo.isEmpty()) 0L else 120L }
        .distinctUntilChanged()

    private val buscaClientesDebounced = filtersFlow
        .map { it.termoBuscaClientes.trim().lowercase() }
        .distinctUntilChanged()
        .debounce { termo -> if (termo.isEmpty()) 0L else 120L }
        .distinctUntilChanged()

    // Pré-computa mapas do calendário, resumo de Hoje e contagens uma única vez em background
    private val baseDerivationsFlow = combine(
        repository.demandas,
        repository.tipos,
        repository.clientes,
        repository.localidades,
        repository.eventosTimeline,
        repository.tabelasSalvas,
        tempoReferenciaFlow,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val demandas = values[0] as List<Demanda>
        @Suppress("UNCHECKED_CAST")
        val tipos = values[1] as List<TipoDemanda>
        @Suppress("UNCHECKED_CAST")
        val clientes = values[2] as List<Cliente>
        @Suppress("UNCHECKED_CAST")
        val localidades = values[3] as List<Localidade>
        @Suppress("UNCHECKED_CAST")
        val eventosTimeline = values[4] as List<EventoTimelineCliente>
        @Suppress("UNCHECKED_CAST")
        val tabelasSalvas = values[5] as List<TabelaSalva>
        @Suppress("UNCHECKED_CAST")
        val (hoje, agora) = values[6] as Pair<DataSimples, HoraSimples>

        val tiposPorId = tipos.associateBy { it.id }
        val localidadesPorId = localidades.associateBy { it.id }
        val tagsDisponiveis = RegrasNegocio.extrairTagsUnicasEventos(eventosTimeline)

        val abertas = demandas.filter { it.status == StatusDemanda.ABERTA }
        val demandasAbertasPorDia = abertas.groupBy { it.prazoFinalData }

        val todosLembretes = abertas.flatMap { RegrasNegocio.calcularLembretesProgramados(it) }
        val lembretesPorDia = todosLembretes.groupBy { it.dataLembrete }

        val tiposPorDia = demandasAbertasPorDia.mapValues { (_, list) ->
            list.sortedBy { it.prioridade.peso }
                .mapNotNull { tiposPorId[it.tipoId] }
                .distinctBy { it.id }
        }

        val atrasadasHoje = abertas
            .filter { RegrasNegocio.estaAtrasada(it, hoje, agora) }
            .sortedBy { it.prazoFinalData }

        val demandasParaHoje = abertas
            .filter { it.prazoFinalData == hoje }
            .sortedBy { it.prioridade.peso }

        val lembretesHoje = lembretesPorDia[hoje]
            .orEmpty()
            .sortedBy { it.horaLembrete }

        val abertasPorCliente = abertas
            .mapNotNull { it.clienteId }
            .groupingBy { it }
            .eachCount()

        BaseDerivations(
            hoje = hoje,
            agora = agora,
            demandas = demandas,
            tipos = tipos,
            tiposPorId = tiposPorId,
            clientes = clientes,
            localidades = localidades,
            localidadesPorId = localidadesPorId,
            eventosTimeline = eventosTimeline,
            tabelasSalvas = tabelasSalvas,
            tagsTimelineDisponiveis = tagsDisponiveis,
            demandasAbertasPorDia = demandasAbertasPorDia,
            lembretesPorDia = lembretesPorDia,
            tiposPorDia = tiposPorDia,
            atrasadasHoje = atrasadasHoje,
            demandasParaHoje = demandasParaHoje,
            lembretesHoje = lembretesHoje,
            abertasPorCliente = abertasPorCliente,
        )
    }.flowOn(Dispatchers.Default)

    private val filtrosAgendaFlow = combine(
        baseDerivationsFlow,
        filtersFlow.map { Triple(it.filtroStatus, it.diaSelecionado, Unit) }.distinctUntilChanged(),
        buscaAgendaDebounced,
    ) { base, (filtroStatus, diaSelecionado, _), q ->
        val filtradas = base.demandas.filter { d ->
            val passaStatus = when (filtroStatus) {
                FiltroStatusAgenda.ABERTAS -> d.status == StatusDemanda.ABERTA
                FiltroStatusAgenda.CONCLUIDAS -> d.status == StatusDemanda.CONCLUIDA
                FiltroStatusAgenda.TODAS -> true
            }
            if (!passaStatus) return@filter false
            if (diaSelecionado != null && d.prazoFinalData != diaSelecionado) return@filter false
            if (q.isEmpty()) return@filter true

            val tipoNome = base.tiposPorId[d.tipoId]?.nome.orEmpty()
            val clienteNome = d.clienteNomeCache.orEmpty()
            tipoNome.contains(q, ignoreCase = true) ||
                clienteNome.contains(q, ignoreCase = true) ||
                d.observacoes.contains(q, ignoreCase = true) ||
                d.payload.descricaoTarefa.contains(q, ignoreCase = true) ||
                d.solicitadaPor.contains(q, ignoreCase = true)
        }
        val ordenacao = RegrasNegocio.ordenarDemandas(filtradas, base.hoje, base.agora)
        filtradas to ordenacao
    }.flowOn(Dispatchers.Default)

    private val clientesFiltradosFlow = combine(
        baseDerivationsFlow,
        filtersFlow.map { it.filtroLocalidadeClientesId }.distinctUntilChanged(),
        buscaClientesDebounced,
    ) { base, filtroLocalidadeId, q ->
        if (filtroLocalidadeId == null && q.isEmpty()) {
            base.clientes
        } else {
            base.clientes.filter { c ->
                if (filtroLocalidadeId != null && filtroLocalidadeId !in c.todosLocalidadeIds) {
                    return@filter false
                }
                if (q.isEmpty()) return@filter true
                val props = c.propriedadesEfetivas
                val matchPropriedade = props.any { prop ->
                    val locResumo = prop.resolverLocalidadeTexto(base.localidadesPorId)
                    prop.nome.contains(q, ignoreCase = true) ||
                        locResumo.contains(q, ignoreCase = true) ||
                        prop.localizacao.contains(q, ignoreCase = true)
                }
                val locLegado = c.localidadeId?.let { base.localidadesPorId[it]?.formatResumo() }
                    ?: c.localidadeCache
                c.nome.contains(q, ignoreCase = true) ||
                    c.propriedade.contains(q, ignoreCase = true) ||
                    locLegado.contains(q, ignoreCase = true) ||
                    c.localizacao.contains(q, ignoreCase = true) ||
                    c.telefone.contains(q, ignoreCase = true) ||
                    matchPropriedade
            }
        }
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<TecSellerUiState> = combine(
        baseDerivationsFlow,
        filtrosAgendaFlow,
        clientesFiltradosFlow,
        repository.outbox,
        prefs.state,
        filtersFlow,
    ) { values ->
        val base = values[0] as BaseDerivations
        @Suppress("UNCHECKED_CAST")
        val (filtradas, ordenacao) = values[1] as Pair<List<Demanda>, ResultadoOrdenacao>
        @Suppress("UNCHECKED_CAST")
        val clientesFiltrados = values[2] as List<Cliente>
        @Suppress("UNCHECKED_CAST")
        val outbox = values[3] as List<SyncOutboxEntity>
        val appPrefs = values[4] as AppPreferencesState
        val filters = values[5] as UiFiltersState

        val desbloqueado = !appPrefs.pinAtivo || filters.desbloqueadoLgpd

        TecSellerUiState(
            hojeReferencia = base.hoje,
            agoraReferencia = base.agora,
            demandas = base.demandas,
            tipos = base.tipos,
            tiposPorId = base.tiposPorId,
            clientes = base.clientes,
            clientesFiltrados = clientesFiltrados,
            abertasPorCliente = base.abertasPorCliente,
            localidades = base.localidades,
            localidadesPorId = base.localidadesPorId,
            eventosTimeline = base.eventosTimeline,
            tabelasSalvas = base.tabelasSalvas,
            tagsTimelineDisponiveis = base.tagsTimelineDisponiveis,
            outbox = outbox,
            prefs = appPrefs,
            filters = filters,
            demandasFiltradas = filtradas,
            ordenacaoResultado = ordenacao,
            demandasAbertasPorDia = base.demandasAbertasPorDia,
            lembretesPorDia = base.lembretesPorDia,
            tiposPorDia = base.tiposPorDia,
            atrasadasHoje = base.atrasadasHoje,
            demandasParaHoje = base.demandasParaHoje,
            lembretesHoje = base.lembretesHoje,
            acessoDesbloqueado = desbloqueado,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TecSellerUiState(),
    )

    init {
        viewModelScope.launch {
            repository.garantirTiposIniciais()
        }
        viewModelScope.launch(Dispatchers.Default) {
            combine(repository.demandas, prefs.state) { demandas, appPrefs ->
                val assinatura = NotificacaoScheduleSignature(
                    lembretesAtivos = appPrefs.notificacoesLembretesAtivas,
                    resumoAtivo = appPrefs.resumoDiarioAtivo,
                    resumoHora = appPrefs.resumoDiarioHora,
                    resumoMinuto = appPrefs.resumoDiarioMinuto,
                    resumoDias = appPrefs.resumoDiarioDiasSemana,
                    demandasAbertas = demandas
                        .filter { it.status == StatusDemanda.ABERTA }
                        .map { d ->
                            DemandaNotifKey(
                                id = d.id,
                                tipoId = d.tipoId,
                                clienteNome = d.clienteNomeCache,
                                prazoData = d.prazoFinalData,
                                prazoHora = d.prazoFinalHora,
                                lembretesQtd = d.lembretesQtd,
                                intervalo = d.lembretesIntervaloMinutos,
                                lembrete01 = d.payload.lembrete01,
                                lembrete02 = d.payload.lembrete02,
                            )
                        },
                )
                Triple(assinatura, demandas, appPrefs)
            }
                .distinctUntilChanged { old, new -> old.first == new.first }
                .collect { (_, demandas, appPrefs) ->
                    withContext(Dispatchers.IO) {
                        runCatching {
                            NotificacaoScheduler.reagendarTudo(
                                context = getApplication(),
                                demandas = demandas,
                                prefs = appPrefs,
                            )
                        }
                    }
                }
        }
    }

    fun atualizarReferenciaTemporal() {
        val atual = DataSimples.hoje() to HoraSimples.agora()
        if (tempoReferenciaFlow.value != atual) {
            tempoReferenciaFlow.value = atual
        }
    }

    fun alternarModoCalendario(modo: ModoCalendario) {
        filtersFlow.update { it.copy(modoCalendario = modo) }
    }

    fun alternarModoOrdenacao(modo: ModoOrdenacao) {
        filtersFlow.update { it.copy(modoOrdenacao = modo) }
    }

    fun setFiltroStatus(filtro: FiltroStatusAgenda) {
        filtersFlow.update { it.copy(filtroStatus = filtro) }
    }

    fun setTermoBusca(termo: String) {
        filtersFlow.update { it.copy(termoBusca = termo) }
    }

    fun setTermoBuscaClientes(termo: String) {
        filtersFlow.update { it.copy(termoBuscaClientes = termo) }
    }

    fun setFiltroLocalidadeClientes(localidadeId: String?) {
        filtersFlow.update { it.copy(filtroLocalidadeClientesId = localidadeId) }
    }

    fun selecionarDia(dia: DataSimples?) {
        filtersFlow.update { current ->
            val novoDia = if (current.diaSelecionado == dia) null else dia
            current.copy(diaSelecionado = novoDia)
        }
    }

    fun navegarPeriodo(delta: Int) {
        filtersFlow.update { current ->
            if (current.modoCalendario == ModoCalendario.MENSAL) {
                current.copy(mesVisivel = current.mesVisivel.plusMonths(delta))
            } else {
                val novaSemana = current.semanaReferencia.plusWeeks(delta)
                current.copy(
                    semanaReferencia = novaSemana,
                    mesVisivel = novaSemana.inicioDoMes(),
                )
            }
        }
    }

    fun irParaHoje() {
        val hoje = DataSimples.hoje()
        atualizarReferenciaTemporal()
        filtersFlow.update {
            it.copy(
                mesVisivel = hoje.inicioDoMes(),
                semanaReferencia = hoje.segundaDaSemana(),
                diaSelecionado = hoje,
            )
        }
    }

    fun salvarDemanda(demanda: Demanda, gerarPosColetaSolo: Boolean) {
        viewModelScope.launch {
            val criadas = repository.salvarDemanda(demanda, gerarPosColetaSolo)
            val msg = if (criadas.size > 1) {
                "Demanda salva + Análise a Calcular e Recomendação de Adubação agendadas automaticamente."
            } else {
                "Demanda salva com sucesso."
            }
            filtersFlow.update { it.copy(mensagemFeedback = msg) }
            if (uiState.value.prefs.googleAutoSync && uiState.value.prefs.googleAccessToken.isNotBlank()) {
                repository.sincronizarPendenciasGoogleAgenda()
            }
        }
    }

    fun atualizarStatusDemanda(demanda: Demanda, novoStatus: StatusDemanda) {
        viewModelScope.launch {
            repository.atualizarStatusDemanda(demanda, novoStatus)
            filtersFlow.update {
                it.copy(mensagemFeedback = "Status atualizado para ${novoStatus.rotulo}.")
            }
            if (uiState.value.prefs.googleAutoSync && uiState.value.prefs.googleAccessToken.isNotBlank()) {
                repository.sincronizarPendenciasGoogleAgenda()
            }
        }
    }

    fun excluirDemanda(demanda: Demanda) {
        viewModelScope.launch {
            repository.excluirDemanda(demanda)
            filtersFlow.update {
                it.copy(mensagemFeedback = "Demanda excluída.")
            }
        }
    }

    suspend fun salvarClienteRapido(cliente: Cliente, novaLocalidade: Localidade? = null): Cliente {
        return repository.salvarCliente(cliente, novaLocalidade)
    }

    fun salvarCliente(
        cliente: Cliente,
        novaLocalidade: Localidade? = null,
        novasLocalidadesPorPropriedade: Map<String, Localidade> = emptyMap(),
    ) {
        viewModelScope.launch {
            repository.salvarCliente(cliente, novaLocalidade, novasLocalidadesPorPropriedade)
            filtersFlow.update { it.copy(mensagemFeedback = "Ficha de ${cliente.nome} salva.") }
        }
    }

    fun excluirCliente(cliente: Cliente) {
        viewModelScope.launch {
            repository.excluirCliente(cliente)
            filtersFlow.update {
                it.copy(mensagemFeedback = "Perfil de ${cliente.nome} excluído. Demandas mantidas no histórico.")
            }
        }
    }

    fun salvarEventoTimeline(evento: EventoTimelineCliente) {
        viewModelScope.launch {
            repository.salvarEventoTimeline(evento)
            filtersFlow.update { it.copy(mensagemFeedback = "Evento \"${evento.titulo}\" salvo na linha do tempo.") }
        }
    }

    fun excluirEventoTimeline(evento: EventoTimelineCliente) {
        viewModelScope.launch {
            repository.excluirEventoTimeline(evento)
            filtersFlow.update { it.copy(mensagemFeedback = "Evento removido da linha do tempo.") }
        }
    }

    fun salvarTabelaModelo(tabela: TabelaSalva) {
        viewModelScope.launch {
            val salva = repository.salvarTabelaSalva(tabela)
            filtersFlow.update {
                it.copy(mensagemFeedback = "Tabela \"${salva.nome}\" salva na biblioteca.")
            }
        }
    }

    fun excluirTabelaModelo(tabela: TabelaSalva) {
        viewModelScope.launch {
            repository.excluirTabelaSalva(tabela.id)
            filtersFlow.update {
                it.copy(mensagemFeedback = "Tabela \"${tabela.nome}\" removida.")
            }
        }
    }

    fun salvarTipoCustomizado(
        nome: String,
        sigla: String,
        categoria: CategoriaDemanda,
        corHex: Long,
        camposExtras: List<DefinicaoCampo>,
    ) {
        viewModelScope.launch {
            repository.salvarTipoCustomizado(nome, sigla, categoria, corHex, camposExtras)
            filtersFlow.update { it.copy(mensagemFeedback = "Tipo \"$nome\" criado com sucesso.") }
        }
    }

    fun atualizarCorTipo(tipo: TipoDemanda, novaCorHex: Long) {
        viewModelScope.launch {
            repository.atualizarCorTipo(tipo, novaCorHex)
            filtersFlow.update { it.copy(mensagemFeedback = "Cor de \"${tipo.nome}\" atualizada.") }
        }
    }

    fun salvarConfigGoogle(token: String, email: String, autoSync: Boolean, removerAoConcluir: Boolean) {
        viewModelScope.launch {
            prefs.salvarConfigGoogle(token, email, autoSync, removerAoConcluir)
            filtersFlow.update { it.copy(mensagemFeedback = "Configurações do Google Agenda salvas.") }
        }
    }

    fun desconectarGoogle() {
        viewModelScope.launch {
            prefs.desconectarGoogle()
            filtersFlow.update { it.copy(mensagemFeedback = "Conexão com Google Agenda removida deste aparelho.") }
        }
    }

    fun salvarConfigNotificacoes(
        lembretesAtivos: Boolean,
        resumoAtivo: Boolean,
        hora: Int,
        minuto: Int,
        diasSemana: Set<DiaSemana>,
        mensagemFeedback: String? = null,
    ) {
        viewModelScope.launch {
            prefs.salvarConfigNotificacoes(
                lembretesAtivos = lembretesAtivos,
                resumoAtivo = resumoAtivo,
                hora = hora,
                minuto = minuto,
                diasSemana = diasSemana,
            )
            if (!mensagemFeedback.isNullOrBlank()) {
                filtersFlow.update { it.copy(mensagemFeedback = mensagemFeedback) }
            }
        }
    }

    fun enviarNotificacaoResumoTeste() {
        val enviada = NotificacaoHelper.exibirNotificacaoResumoDiario(
            context = getApplication(),
            demandas = uiState.value.demandas,
        )
        filtersFlow.update {
            it.copy(
                mensagemFeedback = if (enviada) {
                    "Notificação de resumo diário enviada."
                } else {
                    "Conceda a permissão de notificações do Android para exibir alertas."
                }
            )
        }
    }

    fun sincronizarAgora() {
        viewModelScope.launch {
            val resultado = repository.sincronizarPendenciasGoogleAgenda()
            filtersFlow.update { it.copy(mensagemFeedback = resultado.mensagemResumo) }
        }
    }

    fun criarIntentAgendaFallback(demanda: Demanda): Intent {
        val tipo = uiState.value.tiposPorId[demanda.tipoId]
        val cliente = demanda.clienteId?.let { cid -> uiState.value.clientes.firstOrNull { it.id == cid } }
        return syncManager.criarIntentAgendaLocal(demanda, tipo, cliente)
    }

    suspend fun exportarBackupJsonString(): String = repository.gerarBackupJson()

    fun importarBackupJsonString(conteudo: String) {
        viewModelScope.launch {
            runCatching { repository.importarBackupJson(conteudo) }
                .onSuccess { res ->
                    filtersFlow.update {
                        it.copy(
                            mensagemFeedback = "Importação concluída: ${res.clientesImportados} cliente(s), ${res.localidadesImportadas} localidade(s), ${res.demandasImportadas} demanda(s), ${res.eventosImportados} evento(s), ${res.tabelasImportadas} tabela(s)."
                        )
                    }
                }
                .onFailure { e ->
                    filtersFlow.update {
                        it.copy(mensagemFeedback = "Falha ao importar JSON: ${e.message ?: "formato inválido"}")
                    }
                }
        }
    }

    fun registrarFeedback(mensagem: String) {
        filtersFlow.update { it.copy(mensagemFeedback = mensagem) }
    }

    fun limparFeedback() {
        filtersFlow.update { it.copy(mensagemFeedback = null) }
    }

    fun definirPin(pin: String) {
        viewModelScope.launch {
            prefs.salvarPin(pin)
            filtersFlow.update {
                it.copy(
                    desbloqueadoLgpd = true,
                    mensagemFeedback = "PIN de proteção LGPD ativado.",
                )
            }
        }
    }

    fun desativarPin() {
        viewModelScope.launch {
            prefs.desativarPin()
            filtersFlow.update { it.copy(mensagemFeedback = "PIN LGPD desativado.") }
        }
    }

    fun setProtegerLgpd(proteger: Boolean) {
        viewModelScope.launch {
            prefs.setProtegerLgpd(proteger)
        }
    }

    fun tentarDesbloquearPin(pin: String): Boolean {
        val ok = prefs.verificarPin(pin, uiState.value.prefs.pinHash)
        if (ok) {
            filtersFlow.update { it.copy(desbloqueadoLgpd = true) }
        }
        return ok
    }

    fun bloquearSessao() {
        filtersFlow.update { it.copy(desbloqueadoLgpd = false) }
    }
}
