package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BackupJsonDocument(
    val schemaVersion: Int = 4,
    val app: String = "Tec. Seller",
    val exportedAt: Long,
    val localidades: List<LocalidadeBackupDto> = emptyList(),
    val clientes: List<ClienteBackupDto>,
    val tiposCustomizados: List<TipoBackupDto>,
    val demandas: List<DemandaBackupDto>,
    val eventosTimeline: List<EventoTimelineBackupDto> = emptyList(),
    val tabelasSalvas: List<TabelaSalvaBackupDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class LocalidadeBackupDto(
    val id: String,
    val nomeLocalidade: String,
    val municipio: String,
    val estado: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@JsonClass(generateAdapter = true)
data class ClienteBackupDto(
    val id: String,
    val nome: String,
    val telefone: String,
    val propriedade: String = "",
    val localidadeId: String? = null,
    val localidadeCache: String = "",
    val propriedadeLocalidade: String? = null, // Compatibilidade com backup v1
    val localizacao: String,
    val propriedadesJson: String = "[]",
    val observacoes: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@JsonClass(generateAdapter = true)
data class EventoTimelineBackupDto(
    val id: String,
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
)

@JsonClass(generateAdapter = true)
data class TabelaSalvaBackupDto(
    val id: String,
    val nome: String,
    val colunasJson: String,
    val linhasJson: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@JsonClass(generateAdapter = true)
data class TipoBackupDto(
    val id: String,
    val nome: String,
    val sigla: String,
    val categoria: String,
    val corHex: Long,
    val isPredefinido: Boolean,
    val ativo: Boolean,
    val esquemaCamposJson: String,
    val ordemAtalho: Int,
)

@JsonClass(generateAdapter = true)
data class DemandaBackupDto(
    val id: String,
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
    val concluidaEm: Long? = null,
    val lembretesQtd: Int,
    val lembretesIntervaloMinutos: Int,
    val payloadJson: String,
    val googleEventId: String?,
    val updatedAt: Long,
)

data class ResultadoImportacao(
    val localidadesImportadas: Int = 0,
    val clientesImportados: Int,
    val tiposImportados: Int,
    val demandasImportadas: Int,
    val eventosImportados: Int = 0,
    val tabelasImportadas: Int = 0,
)

object BackupJsonManager {
    private val adapter = JsonCodec.moshi.adapter(BackupJsonDocument::class.java).indent("  ")

    fun exportarJson(
        localidades: List<LocalidadeEntity> = emptyList(),
        clientes: List<ClienteEntity>,
        tipos: List<TipoDemandaEntity>,
        demandas: List<DemandaEntity>,
        eventosTimeline: List<EventoTimelineEntity> = emptyList(),
        tabelasSalvas: List<TabelaSalvaEntity> = emptyList(),
        agoraMs: Long = System.currentTimeMillis(),
    ): String {
        val doc = BackupJsonDocument(
            schemaVersion = 4,
            exportedAt = agoraMs,
            localidades = localidades.map {
                LocalidadeBackupDto(
                    id = it.id,
                    nomeLocalidade = it.nomeLocalidade,
                    municipio = it.municipio,
                    estado = it.estado,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                )
            },
            clientes = clientes.map {
                ClienteBackupDto(
                    id = it.id,
                    nome = it.nome,
                    telefone = it.telefone,
                    propriedade = it.propriedade,
                    localidadeId = it.localidadeId,
                    localidadeCache = it.localidadeCache,
                    localizacao = it.localizacao,
                    propriedadesJson = it.propriedadesJson,
                    observacoes = it.observacoes,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                )
            },
            tiposCustomizados = tipos.filter { !it.isPredefinido }.map {
                TipoBackupDto(
                    id = it.id,
                    nome = it.nome,
                    sigla = it.sigla,
                    categoria = it.categoria,
                    corHex = it.corHex,
                    isPredefinido = it.isPredefinido,
                    ativo = it.ativo,
                    esquemaCamposJson = it.esquemaCamposJson,
                    ordemAtalho = it.ordemAtalho,
                )
            },
            demandas = demandas.map {
                DemandaBackupDto(
                    id = it.id,
                    categoria = it.categoria,
                    tipoId = it.tipoId,
                    clienteId = it.clienteId,
                    clienteNomeCache = it.clienteNomeCache,
                    propriedadeId = it.propriedadeId,
                    propriedadeNomeCache = it.propriedadeNomeCache,
                    prioridade = it.prioridade,
                    dataInclusao = it.dataInclusao,
                    dataInicioIso = it.dataInicioIso,
                    prazoFinalDataIso = it.prazoFinalDataIso,
                    prazoFinalHoraText = it.prazoFinalHoraText,
                    solicitadaPor = it.solicitadaPor,
                    observacoes = it.observacoes,
                    status = it.status,
                    concluidaEm = it.concluidaEm,
                    lembretesQtd = it.lembretesQtd,
                    lembretesIntervaloMinutos = it.lembretesIntervaloMinutos,
                    payloadJson = it.payloadJson,
                    googleEventId = it.googleEventId,
                    updatedAt = it.updatedAt,
                )
            },
            eventosTimeline = eventosTimeline.map {
                EventoTimelineBackupDto(
                    id = it.id,
                    clienteId = it.clienteId,
                    titulo = it.titulo,
                    dataIso = it.dataIso,
                    observacao = it.observacao,
                    anexosJson = it.anexosJson,
                    blocosTextoJson = it.blocosTextoJson,
                    tabelasJson = it.tabelasJson,
                    tagsJson = it.tagsJson,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                )
            },
            tabelasSalvas = tabelasSalvas.map {
                TabelaSalvaBackupDto(
                    id = it.id,
                    nome = it.nome,
                    colunasJson = it.colunasJson,
                    linhasJson = it.linhasJson,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                )
            },
        )
        return adapter.toJson(doc)
    }

    fun parseJson(conteudo: String): BackupJsonDocument {
        return adapter.fromJson(conteudo)
            ?: throw IllegalArgumentException("Arquivo JSON inválido ou vazio.")
    }
}
