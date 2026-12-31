package com.example.data

import androidx.room.withTransaction
import com.example.domain.CategoriaDemanda
import com.example.domain.Cliente
import com.example.domain.DataSimples
import com.example.domain.DefinicaoCampo
import com.example.domain.Demanda
import com.example.domain.EventoTimelineCliente
import com.example.domain.Localidade
import com.example.domain.PrioridadeDemanda
import com.example.domain.PropriedadeCliente
import com.example.domain.RegrasNegocio
import com.example.domain.SeedTipos
import com.example.domain.StatusDemanda
import com.example.domain.SyncStatus
import com.example.domain.TabelaSalva
import com.example.domain.TipoDemanda
import com.example.sync.CalendarSyncManager
import com.example.sync.SyncItemResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

data class ResultadoSincronizacaoLote(
    val sincronizados: Int,
    val falhas: Int,
    val mensagemResumo: String,
)

class TecSellerRepository(
    private val db: TecSellerDatabase,
    private val prefs: SegurancaPrefs,
    private val syncManager: CalendarSyncManager = CalendarSyncManager(),
) {
    private val localidadeDao = db.localidadeDao()
    private val clienteDao = db.clienteDao()
    private val eventoTimelineDao = db.eventoTimelineDao()
    private val tabelaSalvaDao = db.tabelaSalvaDao()
    private val tipoDao = db.tipoDemandaDao()
    private val demandaDao = db.demandaDao()
    private val outboxDao = db.syncOutboxDao()

    val localidades: Flow<List<Localidade>> = localidadeDao.observeAll()
        .map { list -> list.map { it.toDomain() } }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val clientes: Flow<List<Cliente>> = clienteDao.observeAll()
        .map { list -> list.map { it.toDomain() } }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val eventosTimeline: Flow<List<EventoTimelineCliente>> = eventoTimelineDao.observeAll()
        .map { list -> list.map { it.toDomain() } }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val tabelasSalvas: Flow<List<TabelaSalva>> = tabelaSalvaDao.observeAll()
        .map { list -> list.map { it.toDomain() } }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val tipos: Flow<List<TipoDemanda>> = tipoDao.observeAll()
        .map { list -> list.map { it.toDomain() } }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val demandas: Flow<List<Demanda>> = demandaDao.observeAll()
        .map { list -> list.map { it.toDomain() } }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val outbox: Flow<List<SyncOutboxEntity>> = outboxDao.observeAll().distinctUntilChanged()

    suspend fun garantirTiposIniciais() = withContext(Dispatchers.IO) {
        if (tipoDao.count() >= SeedTipos.predefinidos.size) return@withContext
        val entities = SeedTipos.predefinidos.map { it.toEntity() }
        tipoDao.insertMissing(entities)
    }

    suspend fun salvarOuReutilizarLocalidade(
        nomeLocalidade: String,
        municipio: String,
        estado: String,
    ): Localidade {
        val agora = System.currentTimeMillis()
        val candidata = Localidade(
            id = UUID.randomUUID().toString(),
            nomeLocalidade = nomeLocalidade.trim(),
            municipio = municipio.trim(),
            estado = estado.trim().uppercase().take(2),
            createdAt = agora,
            updatedAt = agora,
        )
        val chave = candidata.chaveDeduplicacao()
        val existente = localidadeDao.getAllSnapshot()
            .map { it.toDomain() }
            .firstOrNull { it.chaveDeduplicacao() == chave }

        if (existente != null) {
            return existente
        }
        localidadeDao.upsert(candidata.toEntity())
        return candidata
    }

    suspend fun salvarCliente(
        cliente: Cliente,
        novaLocalidade: Localidade? = null,
        novasLocalidadesPorPropriedade: Map<String, Localidade> = emptyMap(),
    ): Cliente = withContext(Dispatchers.IO) {
        val agora = System.currentTimeMillis()
        val clienteIdFinal = cliente.id.ifBlank { UUID.randomUUID().toString() }

        val propsBase: List<PropriedadeCliente> = when {
            cliente.propriedades.isNotEmpty() -> cliente.propriedades
            cliente.propriedade.isNotBlank() ||
                !cliente.localidadeId.isNullOrBlank() ||
                cliente.localidadeCache.isNotBlank() ||
                cliente.localizacao.isNotBlank() ||
                novaLocalidade != null -> listOf(
                PropriedadeCliente(
                    id = "${clienteIdFinal}_prop_0",
                    nome = cliente.propriedade,
                    localidadeId = cliente.localidadeId,
                    localidadeCache = cliente.localidadeCache,
                    localizacao = cliente.localizacao,
                )
            )
            else -> emptyList()
        }

        val propsResolvidas = propsBase.mapIndexedNotNull { idx, prop ->
            val novaLocCandidata = novasLocalidadesPorPropriedade[prop.id]
                ?: if (idx == 0) novaLocalidade else null
            val localidadeResolvida: Localidade? = when {
                novaLocCandidata != null && novaLocCandidata.nomeLocalidade.isNotBlank() ->
                    salvarOuReutilizarLocalidade(
                        nomeLocalidade = novaLocCandidata.nomeLocalidade,
                        municipio = novaLocCandidata.municipio,
                        estado = novaLocCandidata.estado,
                    )
                !prop.localidadeId.isNullOrBlank() ->
                    localidadeDao.getById(prop.localidadeId)?.toDomain()
                else -> null
            }
            val normalizada = prop.copy(
                id = prop.id.ifBlank { UUID.randomUUID().toString() },
                nome = prop.nome.trim(),
                localidadeId = localidadeResolvida?.id ?: prop.localidadeId,
                localidadeCache = localidadeResolvida?.formatResumo() ?: prop.localidadeCache.trim(),
                localizacao = prop.localizacao.trim(),
            )
            if (normalizada.temConteudo()) normalizada else null
        }

        val principal = propsResolvidas.firstOrNull()
        val normalizado = cliente.copy(
            id = clienteIdFinal,
            nome = cliente.nome.trim(),
            telefone = cliente.telefone.trim(),
            propriedade = principal?.nome.orEmpty(),
            localidadeId = principal?.localidadeId,
            localidadeCache = principal?.localidadeCache.orEmpty(),
            localizacao = principal?.localizacao.orEmpty(),
            propriedades = propsResolvidas,
            observacoes = cliente.observacoes.trim(),
            createdAt = if (cliente.createdAt == 0L) agora else cliente.createdAt,
            updatedAt = agora,
        )
        clienteDao.upsert(normalizado.toEntity())
        normalizado
    }

    suspend fun excluirCliente(cliente: Cliente) = withContext(Dispatchers.IO) {
        val eventos = eventoTimelineDao.getByClienteId(cliente.id).map { it.toDomain() }
        eventos.forEach { ev ->
            ev.anexos.forEach { AnexoStorageManager.excluirArquivoInterno(it.caminhoInterno) }
        }
        db.withTransaction {
            demandaDao.desvincularCliente(cliente.id)
            eventoTimelineDao.deleteByClienteId(cliente.id)
            clienteDao.deleteById(cliente.id)
        }
    }

    suspend fun listarDemandasSnapshot(): List<Demanda> =
        demandaDao.getAllSnapshot().map { it.toDomain() }

    suspend fun listarTiposSnapshot(): Map<String, TipoDemanda> =
        tipoDao.getAllSnapshot().associate { it.id to it.toDomain() }

    suspend fun buscarDemandaPorId(id: String): Demanda? =
        demandaDao.getById(id)?.toDomain()

    suspend fun salvarEventoTimeline(evento: EventoTimelineCliente): EventoTimelineCliente = withContext(Dispatchers.IO) {
        val agora = System.currentTimeMillis()
        val blocosLimpos = evento.blocosTexto.mapNotNull { bloco ->
            val tit = bloco.titulo.trim()
            val cont = bloco.conteudo.trim()
            if (tit.isEmpty() && cont.isEmpty()) null
            else bloco.copy(
                id = bloco.id.ifBlank { UUID.randomUUID().toString() },
                titulo = tit.ifBlank { "Bloco de texto" },
                conteudo = cont,
            )
        }
        val tabelasLimpas = evento.tabelas.map { tabela ->
            val cols = tabela.colunas.map { it.trim() }.ifEmpty { listOf("Coluna 1") }
            val rows = tabela.linhas.map { row ->
                List(cols.size) { idx -> row.getOrElse(idx) { "" }.trim() }
            }
            tabela.copy(
                id = tabela.id.ifBlank { UUID.randomUUID().toString() },
                titulo = tabela.titulo.trim().ifBlank { "Tabela" },
                colunas = cols,
                linhas = rows,
            )
        }
        val tagsLimpas = RegrasNegocio.normalizarListaTags(evento.tags)
        val normalizado = evento.copy(
            id = evento.id.ifBlank { UUID.randomUUID().toString() },
            titulo = evento.titulo.trim(),
            observacao = evento.observacao.trim(),
            anexos = evento.anexos.map { anexo ->
                anexo.copy(titulo = anexo.titulo.trim().ifBlank { anexo.tipo.rotulo })
            },
            blocosTexto = blocosLimpos,
            tabelas = tabelasLimpas,
            tags = tagsLimpas,
            createdAt = if (evento.createdAt == 0L) agora else evento.createdAt,
            updatedAt = agora,
        )
        val anterior = eventoTimelineDao.getById(normalizado.id)?.toDomain()
        if (anterior != null) {
            val caminhosMantidos = normalizado.anexos.map { it.caminhoInterno }.toSet()
            anterior.anexos
                .filter { it.caminhoInterno !in caminhosMantidos }
                .forEach { AnexoStorageManager.excluirArquivoInterno(it.caminhoInterno) }
        }
        eventoTimelineDao.upsert(normalizado.toEntity())
        normalizado
    }

    suspend fun excluirEventoTimeline(evento: EventoTimelineCliente) = withContext(Dispatchers.IO) {
        evento.anexos.forEach { AnexoStorageManager.excluirArquivoInterno(it.caminhoInterno) }
        eventoTimelineDao.deleteById(evento.id)
    }

    suspend fun salvarTabelaSalva(tabela: TabelaSalva): TabelaSalva = withContext(Dispatchers.IO) {
        val agora = System.currentTimeMillis()
        val cols = tabela.colunas.mapIndexed { idx, col -> col.trim().ifBlank { "Coluna ${idx + 1}" } }
            .ifEmpty { listOf("Coluna 1") }
        val rows = tabela.linhas.map { row ->
            List(cols.size) { idx -> row.getOrElse(idx) { "" }.trim() }
        }
        val normalizada = tabela.copy(
            id = tabela.id.ifBlank { UUID.randomUUID().toString() },
            nome = tabela.nome.trim().ifBlank { "Tabela sem nome" },
            colunas = cols,
            linhas = rows,
            createdAt = if (tabela.createdAt == 0L) agora else tabela.createdAt,
            updatedAt = agora,
        )
        tabelaSalvaDao.upsert(normalizada.toEntity())
        normalizada
    }

    suspend fun excluirTabelaSalva(id: String) = withContext(Dispatchers.IO) {
        tabelaSalvaDao.deleteById(id)
    }

    suspend fun salvarTipoCustomizado(
        nome: String,
        sigla: String,
        categoria: CategoriaDemanda,
        corHex: Long,
        camposExtras: List<DefinicaoCampo>,
    ): TipoDemanda {
        val tipo = TipoDemanda(
            id = "custom_${UUID.randomUUID()}",
            nome = nome.trim(),
            sigla = sigla.trim().uppercase().take(4).ifBlank { nome.take(3).uppercase() },
            categoria = categoria,
            corHex = corHex,
            isPredefinido = false,
            ativo = true,
            esquemaCampos = camposExtras,
            ordemAtalho = 50,
        )
        tipoDao.upsert(tipo.toEntity())
        return tipo
    }

    suspend fun atualizarCorTipo(tipo: TipoDemanda, novaCorHex: Long) {
        tipoDao.upsert(tipo.copy(corHex = novaCorHex).toEntity())
    }

    suspend fun salvarDemanda(
        demanda: Demanda,
        gerarPosColetaSolo: Boolean = false,
    ): List<Demanda> {
        val agora = System.currentTimeMillis()
        val baseId = demanda.id.ifBlank { UUID.randomUUID().toString() }
        val concluidaEmFinal = when (demanda.status) {
            StatusDemanda.CONCLUIDA -> demanda.concluidaEm ?: agora
            StatusDemanda.ABERTA -> null
            StatusDemanda.CANCELADA -> demanda.concluidaEm
        }
        val principal = demanda.copy(
            id = baseId,
            dataInclusao = if (demanda.dataInclusao == 0L) agora else demanda.dataInclusao,
            concluidaEm = concluidaEmFinal,
            syncStatus = if (demanda.status == StatusDemanda.ABERTA || demanda.googleEventId != null) {
                SyncStatus.PENDENTE
            } else {
                demanda.syncStatus
            },
            updatedAt = agora,
        )

        val criadas = mutableListOf(principal)

        if (gerarPosColetaSolo && principal.tipoId == SeedTipos.ID_SOLO_COLETAR) {
            val dataColeta = DataSimples.fromBrOrNull(principal.payload.dataColeta) ?: principal.prazoFinalData
            val cronograma = RegrasNegocio.calcularCronogramaPosColeta(
                dataColeta = dataColeta,
                hoje = DataSimples.hoje(),
            )
            val payloadDerivado = principal.payload.copy()

            val calcular = Demanda(
                id = UUID.randomUUID().toString(),
                categoria = CategoriaDemanda.EXTERNA,
                tipoId = SeedTipos.ID_SOLO_CALCULAR,
                clienteId = principal.clienteId,
                clienteNomeCache = principal.clienteNomeCache,
                propriedadeId = principal.propriedadeId,
                propriedadeNomeCache = principal.propriedadeNomeCache,
                prioridade = PrioridadeDemanda.COMUM,
                dataInclusao = agora,
                dataInicio = cronograma.dataInicio,
                prazoFinalData = cronograma.prazoFinal,
                prazoFinalHora = null,
                solicitadaPor = principal.solicitadaPor,
                observacoes = "Gerada automaticamente após coleta de ${dataColeta.formatPtBr()}",
                status = StatusDemanda.ABERTA,
                concluidaEm = null,
                lembretesQtd = principal.lembretesQtd,
                lembretesIntervaloMinutos = principal.lembretesIntervaloMinutos,
                payload = payloadDerivado,
                syncStatus = SyncStatus.PENDENTE,
                updatedAt = agora,
            )

            val adubacao = calcular.copy(
                id = UUID.randomUUID().toString(),
                tipoId = SeedTipos.ID_ADUBACAO,
            )

            criadas.add(calcular)
            criadas.add(adubacao)
        }

        criadas.forEach { item ->
            demandaDao.upsert(item.toEntity())
            val acao = if (item.status == StatusDemanda.CANCELADA) "DELETE" else "UPSERT"
            outboxDao.enqueue(
                SyncOutboxEntity(
                    demandaId = item.id,
                    acao = acao,
                    criadoEm = agora,
                )
            )
        }

        prefs.salvarUltimoVendedor(principal.solicitadaPor)
        return criadas
    }

    suspend fun atualizarStatusDemanda(demanda: Demanda, novoStatus: StatusDemanda) {
        val agora = System.currentTimeMillis()
        val concluidaEmFinal = when (novoStatus) {
            StatusDemanda.CONCLUIDA -> demanda.concluidaEm ?: agora
            StatusDemanda.ABERTA -> null
            StatusDemanda.CANCELADA -> demanda.concluidaEm
        }
        val atualizada = demanda.copy(
            status = novoStatus,
            concluidaEm = concluidaEmFinal,
            syncStatus = SyncStatus.PENDENTE,
            updatedAt = agora,
        )
        demandaDao.upsert(atualizada.toEntity())
        outboxDao.enqueue(
            SyncOutboxEntity(
                demandaId = atualizada.id,
                acao = if (novoStatus == StatusDemanda.CANCELADA) "DELETE" else "UPSERT",
                criadoEm = agora,
            )
        )
    }

    suspend fun excluirDemanda(demanda: Demanda) {
        val config = prefs.state.first()
        if (config.googleAccessToken.isNotBlank()) {
            syncManager.removerEventoRemoto(
                accessToken = config.googleAccessToken,
                googleEventId = demanda.googleEventId,
                demandaId = demanda.id,
            )
        }
        outboxDao.remove(demanda.id)
        demandaDao.deleteById(demanda.id)
    }

    suspend fun sincronizarPendenciasGoogleAgenda(): ResultadoSincronizacaoLote {
        val config = prefs.state.first()
        val pendentes = outboxDao.getAllSnapshot()
        if (pendentes.isEmpty()) {
            return ResultadoSincronizacaoLote(0, 0, "Nenhuma demanda pendente na fila de sincronização.")
        }

        val tiposMap = tipoDao.getAllSnapshot().associate { it.id to it.toDomain() }
        val clientesMap = clienteDao.getAllSnapshot().associate { it.id to it.toDomain() }

        var ok = 0
        var erros = 0
        var ultimaMensagem = ""

        for (item in pendentes) {
            val entity = demandaDao.getById(item.demandaId)
            if (entity == null) {
                outboxDao.remove(item.demandaId)
                continue
            }
            val demanda = entity.toDomain()
            val tipo = tiposMap[demanda.tipoId]
            val cliente = demanda.clienteId?.let { clientesMap[it] }

            when (
                val res = syncManager.sincronizarDemanda(
                    accessToken = config.googleAccessToken,
                    demanda = demanda,
                    tipo = tipo,
                    cliente = cliente,
                    removerAoConcluir = config.removerEventoAoConcluir,
                )
            ) {
                is SyncItemResult.Sucesso -> {
                    demandaDao.upsert(
                        demanda.copy(
                            googleEventId = res.googleEventId,
                            syncStatus = SyncStatus.SINCRONIZADO,
                            syncErro = null,
                        ).toEntity()
                    )
                    outboxDao.remove(item.demandaId)
                    ok++
                }
                is SyncItemResult.Falha -> {
                    demandaDao.upsert(
                        demanda.copy(
                            syncStatus = if (res.requerAutenticacao) SyncStatus.PENDENTE else SyncStatus.ERRO,
                            syncErro = res.mensagem,
                        ).toEntity()
                    )
                    outboxDao.enqueue(
                        item.copy(
                            tentativas = item.tentativas + 1,
                            ultimoErro = res.mensagem,
                        )
                    )
                    erros++
                    ultimaMensagem = res.mensagem
                    if (res.requerAutenticacao) break
                }
            }
        }

        val resumo = when {
            ok > 0 && erros == 0 -> "$ok demanda(s) sincronizada(s) com sua agenda principal."
            ok == 0 && erros > 0 -> ultimaMensagem
            else -> "$ok sincronizada(s), $erros pendente(s): $ultimaMensagem"
        }
        return ResultadoSincronizacaoLote(ok, erros, resumo)
    }

    suspend fun gerarBackupJson(): String = withContext(Dispatchers.IO) {
        val localidadesSnap = localidadeDao.getAllSnapshot()
        val clientesSnap = clienteDao.getAllSnapshot()
        val tiposSnap = tipoDao.getAllSnapshot()
        val demandasSnap = demandaDao.getAllSnapshot()
        val eventosSnap = eventoTimelineDao.getAllSnapshot()
        val tabelasSnap = tabelaSalvaDao.getAllSnapshot()
        val json = withContext(Dispatchers.Default) {
            BackupJsonManager.exportarJson(
                localidades = localidadesSnap,
                clientes = clientesSnap,
                tipos = tiposSnap,
                demandas = demandasSnap,
                eventosTimeline = eventosSnap,
                tabelasSalvas = tabelasSnap,
            )
        }
        prefs.registrarBackup(System.currentTimeMillis())
        json
    }

    suspend fun importarBackupJson(conteudoJson: String): ResultadoImportacao = withContext(Dispatchers.IO) {
        val doc = withContext(Dispatchers.Default) {
            BackupJsonManager.parseJson(conteudoJson)
        }

        val localidadesAtuais = localidadeDao.getAllSnapshot().associateBy { it.id }
        val localidadesParaSalvar = doc.localidades.mapNotNull { dto ->
            val existente = localidadesAtuais[dto.id]
            if (existente == null || dto.updatedAt >= existente.updatedAt) {
                LocalidadeEntity(
                    id = dto.id,
                    nomeLocalidade = dto.nomeLocalidade,
                    municipio = dto.municipio,
                    estado = dto.estado,
                    createdAt = dto.createdAt,
                    updatedAt = dto.updatedAt,
                )
            } else null
        }
        if (localidadesParaSalvar.isNotEmpty()) localidadeDao.upsertAll(localidadesParaSalvar)

        val clientesAtuais = clienteDao.getAllSnapshot().associateBy { it.id }
        val clientesParaSalvar = doc.clientes.mapNotNull { dto ->
            val existente = clientesAtuais[dto.id]
            if (existente == null || dto.updatedAt >= existente.updatedAt) {
                val propResolvida = dto.propriedade.ifBlank { dto.propriedadeLocalidade.orEmpty() }
                val propriedadesJsonFinal = if (dto.propriedadesJson.isNotBlank() && dto.propriedadesJson != "[]") {
                    dto.propriedadesJson
                } else {
                    val legado = PropriedadeCliente(
                        id = "${dto.id}_prop_0",
                        nome = propResolvida,
                        localidadeId = dto.localidadeId,
                        localidadeCache = dto.localidadeCache,
                        localizacao = dto.localizacao,
                    )
                    if (legado.temConteudo()) JsonCodec.encodePropriedades(listOf(legado)) else "[]"
                }
                ClienteEntity(
                    id = dto.id,
                    nome = dto.nome,
                    telefone = dto.telefone,
                    propriedade = propResolvida,
                    localidadeId = dto.localidadeId,
                    localidadeCache = dto.localidadeCache,
                    localizacao = dto.localizacao,
                    propriedadesJson = propriedadesJsonFinal,
                    observacoes = dto.observacoes,
                    createdAt = dto.createdAt,
                    updatedAt = dto.updatedAt,
                )
            } else null
        }
        if (clientesParaSalvar.isNotEmpty()) clienteDao.upsertAll(clientesParaSalvar)

        val tiposParaSalvar = doc.tiposCustomizados.map { dto ->
            TipoDemandaEntity(
                id = dto.id,
                nome = dto.nome,
                sigla = dto.sigla,
                categoria = dto.categoria,
                corHex = dto.corHex,
                isPredefinido = false,
                ativo = dto.ativo,
                esquemaCamposJson = dto.esquemaCamposJson,
                ordemAtalho = dto.ordemAtalho,
            )
        }
        if (tiposParaSalvar.isNotEmpty()) tipoDao.upsertAll(tiposParaSalvar)

        val demandasAtuais = demandaDao.getAllSnapshot().associateBy { it.id }
        val demandasParaSalvar = doc.demandas.mapNotNull { dto ->
            val existente = demandasAtuais[dto.id]
            if (existente == null || dto.updatedAt >= existente.updatedAt) {
                val concluidaFallback = if (dto.status == StatusDemanda.CONCLUIDA.name) {
                    dto.concluidaEm ?: dto.updatedAt
                } else {
                    dto.concluidaEm
                }
                DemandaEntity(
                    id = dto.id,
                    categoria = dto.categoria,
                    tipoId = dto.tipoId,
                    clienteId = dto.clienteId,
                    clienteNomeCache = dto.clienteNomeCache,
                    propriedadeId = dto.propriedadeId,
                    propriedadeNomeCache = dto.propriedadeNomeCache,
                    prioridade = dto.prioridade,
                    dataInclusao = dto.dataInclusao,
                    dataInicioIso = dto.dataInicioIso,
                    prazoFinalDataIso = dto.prazoFinalDataIso,
                    prazoFinalHoraText = dto.prazoFinalHoraText,
                    solicitadaPor = dto.solicitadaPor,
                    observacoes = dto.observacoes,
                    status = dto.status,
                    concluidaEm = concluidaFallback,
                    lembretesQtd = dto.lembretesQtd,
                    lembretesIntervaloMinutos = dto.lembretesIntervaloMinutos,
                    payloadJson = dto.payloadJson,
                    googleEventId = dto.googleEventId,
                    syncStatus = SyncStatus.PENDENTE.name,
                    syncErro = null,
                    updatedAt = dto.updatedAt,
                )
            } else null
        }
        if (demandasParaSalvar.isNotEmpty()) demandaDao.upsertAll(demandasParaSalvar)

        val eventosAtuais = eventoTimelineDao.getAllSnapshot().associateBy { it.id }
        val eventosParaSalvar = doc.eventosTimeline.mapNotNull { dto ->
            val existente = eventosAtuais[dto.id]
            if (existente == null || dto.updatedAt >= existente.updatedAt) {
                EventoTimelineEntity(
                    id = dto.id,
                    clienteId = dto.clienteId,
                    titulo = dto.titulo,
                    dataIso = dto.dataIso,
                    observacao = dto.observacao,
                    anexosJson = dto.anexosJson,
                    blocosTextoJson = dto.blocosTextoJson,
                    tabelasJson = dto.tabelasJson,
                    tagsJson = dto.tagsJson,
                    createdAt = dto.createdAt,
                    updatedAt = dto.updatedAt,
                )
            } else null
        }
        if (eventosParaSalvar.isNotEmpty()) eventoTimelineDao.upsertAll(eventosParaSalvar)

        val tabelasAtuais = tabelaSalvaDao.getAllSnapshot().associateBy { it.id }
        val tabelasParaSalvar = doc.tabelasSalvas.mapNotNull { dto ->
            val existente = tabelasAtuais[dto.id]
            if (existente == null || dto.updatedAt >= existente.updatedAt) {
                TabelaSalvaEntity(
                    id = dto.id,
                    nome = dto.nome,
                    colunasJson = dto.colunasJson,
                    linhasJson = dto.linhasJson,
                    createdAt = dto.createdAt,
                    updatedAt = dto.updatedAt,
                )
            } else null
        }
        if (tabelasParaSalvar.isNotEmpty()) tabelaSalvaDao.upsertAll(tabelasParaSalvar)

        ResultadoImportacao(
            localidadesImportadas = localidadesParaSalvar.size,
            clientesImportados = clientesParaSalvar.size,
            tiposImportados = tiposParaSalvar.size,
            demandasImportadas = demandasParaSalvar.size,
            eventosImportados = eventosParaSalvar.size,
            tabelasImportadas = tabelasParaSalvar.size,
        )
    }
}
