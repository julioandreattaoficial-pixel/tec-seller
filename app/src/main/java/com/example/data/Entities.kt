package com.example.data

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.CategoriaDemanda
import com.example.domain.Cliente
import com.example.domain.DataSimples
import com.example.domain.Demanda
import com.example.domain.EventoTimelineCliente
import com.example.domain.HoraSimples
import com.example.domain.Localidade
import com.example.domain.PrioridadeDemanda
import com.example.domain.PropriedadeCliente
import com.example.domain.StatusDemanda
import com.example.domain.SyncStatus
import com.example.domain.TabelaSalva
import com.example.domain.TipoDemanda

@Entity(tableName = "localidades")
data class LocalidadeEntity(
    @PrimaryKey val id: String,
    val nomeLocalidade: String,
    val municipio: String,
    val estado: String,
    val createdAt: Long,
    val updatedAt: Long,
) {
    fun toDomain(): Localidade = Localidade(
        id = id,
        nomeLocalidade = nomeLocalidade,
        municipio = municipio,
        estado = estado,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

fun Localidade.toEntity(): LocalidadeEntity = LocalidadeEntity(
    id = id,
    nomeLocalidade = nomeLocalidade,
    municipio = municipio,
    estado = estado,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

@Entity(
    tableName = "clientes",
    indices = [
        Index(value = ["localidadeId"]),
        Index(value = ["nome"]),
    ],
)
data class ClienteEntity(
    @PrimaryKey val id: String,
    val nome: String,
    val telefone: String,
    val propriedade: String,
    val localidadeId: String?,
    val localidadeCache: String,
    val localizacao: String,
    val propriedadesJson: String = "[]",
    val observacoes: String,
    val createdAt: Long,
    val updatedAt: Long,
) {
    fun toDomain(): Cliente {
        val decodificadas = JsonCodec.decodePropriedades(propriedadesJson)
        val efetivas = if (decodificadas.isNotEmpty()) {
            decodificadas
        } else {
            val legado = PropriedadeCliente(
                id = "${id}_prop_0",
                nome = propriedade,
                localidadeId = localidadeId,
                localidadeCache = localidadeCache,
                localizacao = localizacao,
            )
            if (legado.temConteudo()) listOf(legado) else emptyList()
        }
        val principal = efetivas.firstOrNull()
        return Cliente(
            id = id,
            nome = nome,
            telefone = telefone,
            propriedade = principal?.nome ?: propriedade,
            localidadeId = principal?.localidadeId ?: localidadeId,
            localidadeCache = principal?.localidadeCache ?: localidadeCache,
            localizacao = principal?.localizacao ?: localizacao,
            propriedades = efetivas,
            observacoes = observacoes,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }
}

fun Cliente.toEntity(): ClienteEntity {
    val efetivas = propriedadesEfetivas
    val principal = efetivas.firstOrNull()
    return ClienteEntity(
        id = id,
        nome = nome,
        telefone = telefone,
        propriedade = principal?.nome ?: propriedade,
        localidadeId = principal?.localidadeId ?: localidadeId,
        localidadeCache = principal?.localidadeCache ?: localidadeCache,
        localizacao = principal?.localizacao ?: localizacao,
        propriedadesJson = JsonCodec.encodePropriedades(efetivas),
        observacoes = observacoes,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

@Entity(
    tableName = "cliente_eventos_timeline",
    indices = [
        Index(value = ["clienteId"]),
        Index(value = ["dataIso"]),
    ],
)
data class EventoTimelineEntity(
    @PrimaryKey val id: String,
    val clienteId: String,
    val titulo: String,
    val dataIso: String,
    val observacao: String,
    val anexosJson: String,
    val blocosTextoJson: String = "[]",
    val tabelasJson: String = "[]",
    val tagsJson: String = "[]",
    val createdAt: Long,
    val updatedAt: Long,
) {
    fun toDomain(): EventoTimelineCliente = EventoTimelineCliente(
        id = id,
        clienteId = clienteId,
        titulo = titulo,
        data = DataSimples.fromIsoOrNull(dataIso) ?: DataSimples.hoje(),
        observacao = observacao,
        anexos = JsonCodec.decodeAnexos(anexosJson),
        blocosTexto = JsonCodec.decodeBlocosTexto(blocosTextoJson),
        tabelas = JsonCodec.decodeTabelas(tabelasJson),
        tags = JsonCodec.decodeStrings(tagsJson),
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

fun EventoTimelineCliente.toEntity(): EventoTimelineEntity = EventoTimelineEntity(
    id = id,
    clienteId = clienteId,
    titulo = titulo,
    dataIso = data.toIsoString(),
    observacao = observacao,
    anexosJson = JsonCodec.encodeAnexos(anexos),
    blocosTextoJson = JsonCodec.encodeBlocosTexto(blocosTexto),
    tabelasJson = JsonCodec.encodeTabelas(tabelas),
    tagsJson = JsonCodec.encodeStrings(tags),
    createdAt = createdAt,
    updatedAt = updatedAt,
)

@Entity(
    tableName = "tabelas_salvas",
    indices = [
        Index(value = ["nome"]),
    ],
)
data class TabelaSalvaEntity(
    @PrimaryKey val id: String,
    val nome: String,
    val colunasJson: String,
    val linhasJson: String,
    val createdAt: Long,
    val updatedAt: Long,
) {
    fun toDomain(): TabelaSalva = TabelaSalva(
        id = id,
        nome = nome,
        colunas = JsonCodec.decodeStrings(colunasJson),
        linhas = JsonCodec.decodeMatrizStrings(linhasJson),
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

fun TabelaSalva.toEntity(): TabelaSalvaEntity = TabelaSalvaEntity(
    id = id,
    nome = nome,
    colunasJson = JsonCodec.encodeStrings(colunas),
    linhasJson = JsonCodec.encodeMatrizStrings(linhas),
    createdAt = createdAt,
    updatedAt = updatedAt,
)

@Entity(tableName = "tipos_demanda")
data class TipoDemandaEntity(
    @PrimaryKey val id: String,
    val nome: String,
    val sigla: String,
    val categoria: String,
    val corHex: Long,
    val isPredefinido: Boolean,
    val ativo: Boolean,
    val esquemaCamposJson: String,
    val ordemAtalho: Int,
) {
    fun toDomain(): TipoDemanda = TipoDemanda(
        id = id,
        nome = nome,
        sigla = sigla,
        categoria = runCatching { CategoriaDemanda.valueOf(categoria) }.getOrDefault(CategoriaDemanda.EXTERNA),
        corHex = corHex,
        isPredefinido = isPredefinido,
        ativo = ativo,
        esquemaCampos = JsonCodec.decodeEsquema(esquemaCamposJson),
        ordemAtalho = ordemAtalho,
    )
}

fun TipoDemanda.toEntity(): TipoDemandaEntity = TipoDemandaEntity(
    id = id,
    nome = nome,
    sigla = sigla,
    categoria = categoria.name,
    corHex = corHex,
    isPredefinido = isPredefinido,
    ativo = ativo,
    esquemaCamposJson = JsonCodec.encodeEsquema(esquemaCampos),
    ordemAtalho = ordemAtalho,
)

@Entity(
    tableName = "demandas",
    indices = [
        Index(value = ["clienteId"]),
        Index(value = ["prazoFinalDataIso"]),
        Index(value = ["status"]),
        Index(value = ["tipoId"]),
    ],
)
data class DemandaEntity(
    @PrimaryKey val id: String,
    val categoria: String,
    val tipoId: String,
    val clienteId: String?,
    val clienteNomeCache: String?,
    val propriedadeId: String? = null,
    val propriedadeNomeCache: String? = null,
    val prioridade: String,
    val dataInclusao: Long,
    val dataInicioIso: String,
    val prazoFinalDataIso: String,
    val prazoFinalHoraText: String?,
    val solicitadaPor: String,
    val observacoes: String,
    val status: String,
    val concluidaEm: Long?,
    val lembretesQtd: Int,
    val lembretesIntervaloMinutos: Int,
    val payloadJson: String,
    val googleEventId: String?,
    val syncStatus: String,
    val syncErro: String?,
    val updatedAt: Long,
) {
    fun toDomain(): Demanda = Demanda(
        id = id,
        categoria = runCatching { CategoriaDemanda.valueOf(categoria) }.getOrDefault(CategoriaDemanda.EXTERNA),
        tipoId = tipoId,
        clienteId = clienteId,
        clienteNomeCache = clienteNomeCache,
        propriedadeId = propriedadeId,
        propriedadeNomeCache = propriedadeNomeCache,
        prioridade = runCatching { PrioridadeDemanda.valueOf(prioridade) }.getOrDefault(PrioridadeDemanda.COMUM),
        dataInclusao = dataInclusao,
        dataInicio = DataSimples.fromIsoOrNull(dataInicioIso) ?: DataSimples.hoje(),
        prazoFinalData = DataSimples.fromIsoOrNull(prazoFinalDataIso) ?: DataSimples.hoje(),
        prazoFinalHora = HoraSimples.parseOrNull(prazoFinalHoraText),
        solicitadaPor = solicitadaPor,
        observacoes = observacoes,
        status = runCatching { StatusDemanda.valueOf(status) }.getOrDefault(StatusDemanda.ABERTA),
        concluidaEm = concluidaEm,
        lembretesQtd = lembretesQtd.coerceIn(0, 5),
        lembretesIntervaloMinutos = lembretesIntervaloMinutos.coerceAtLeast(5),
        payload = JsonCodec.decodePayload(payloadJson),
        googleEventId = googleEventId,
        syncStatus = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.PENDENTE),
        syncErro = syncErro,
        updatedAt = updatedAt,
    )
}

fun Demanda.toEntity(): DemandaEntity = DemandaEntity(
    id = id,
    categoria = categoria.name,
    tipoId = tipoId,
    clienteId = clienteId,
    clienteNomeCache = clienteNomeCache,
    propriedadeId = propriedadeId,
    propriedadeNomeCache = propriedadeNomeCache,
    prioridade = prioridade.name,
    dataInclusao = dataInclusao,
    dataInicioIso = dataInicio.toIsoString(),
    prazoFinalDataIso = prazoFinalData.toIsoString(),
    prazoFinalHoraText = prazoFinalHora?.formatPtBr(),
    solicitadaPor = solicitadaPor,
    observacoes = observacoes,
    status = status.name,
    concluidaEm = concluidaEm,
    lembretesQtd = lembretesQtd,
    lembretesIntervaloMinutos = lembretesIntervaloMinutos,
    payloadJson = JsonCodec.encodePayload(payload),
    googleEventId = googleEventId,
    syncStatus = syncStatus.name,
    syncErro = syncErro,
    updatedAt = updatedAt,
)

@Immutable
@Entity(tableName = "sync_outbox")
data class SyncOutboxEntity(
    @PrimaryKey val demandaId: String,
    val acao: String, // UPSERT | DELETE
    val criadoEm: Long,
    val tentativas: Int = 0,
    val ultimoErro: String? = null,
)
