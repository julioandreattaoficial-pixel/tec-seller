package com.example.domain

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass

enum class CategoriaDemanda(val rotulo: String) {
    INTERNA("Interna"),
    EXTERNA("Externa"),
}

enum class PrioridadeDemanda(val rotulo: String, val peso: Int) {
    URGENTE("Urgente", 0),
    COMUM("Comum", 1),
    TRIVIAL("Trivial", 2),
}

enum class StatusDemanda(val rotulo: String) {
    ABERTA("Aberta"),
    CONCLUIDA("Concluída"),
    CANCELADA("Cancelada"),
}

enum class ModoOrdenacao(val rotulo: String) {
    CRONOLOGICA("Cronológica"),
    URGENCIA("Por urgência"),
}

enum class ModoCalendario(val rotulo: String) {
    MENSAL("Mês"),
    SEMANAL("Semana"),
}

enum class SyncStatus(val rotulo: String) {
    PENDENTE("Aguardando sync"),
    SINCRONIZADO("Sincronizada"),
    ERRO("Erro no sync"),
    DESATIVADO("Somente local"),
}

enum class TipoCampoExtra(val rotulo: String) {
    TEXTO("Texto curto"),
    TEXTO_LONGO("Descrição / Texto longo"),
    INTEIRO("Número inteiro"),
    DATA("Data (DD/MM/AAAA)"),
    CLIENTE("Cliente (ficha)"),
    LOCALIZACAO("Maps ou Coordenadas"),
    LISTA_PRODUTOS("Lista de produtos"),
    CULTURAS_ESPACAMENTO("Culturas e espaçamento"),
    CONDICAO_PAGAMENTO("Condição de pagamento (NNN)"),
    LEMBRETE_DESTINATARIO("Lembrete para destinatário"),
}

@Immutable
@JsonClass(generateAdapter = true)
data class DefinicaoCampo(
    val chave: String,
    val rotulo: String,
    val tipoDado: TipoCampoExtra,
    val obrigatorio: Boolean = false,
    val dica: String = "",
    val destinatarioFixo: String? = null,
)

@Immutable
data class TipoDemanda(
    val id: String,
    val nome: String,
    val sigla: String,
    val categoria: CategoriaDemanda,
    val corHex: Long,
    val isPredefinido: Boolean,
    val ativo: Boolean = true,
    val esquemaCampos: List<DefinicaoCampo>,
    val ordemAtalho: Int = 99,
)

@Immutable
data class Localidade(
    val id: String,
    val nomeLocalidade: String,
    val municipio: String,
    val estado: String,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    fun formatResumo(): String {
        val loc = nomeLocalidade.trim()
        val munUf = listOf(municipio.trim(), estado.trim().uppercase())
            .filter { it.isNotBlank() }
            .joinToString("/")
        return listOf(loc, munUf).filter { it.isNotBlank() }.joinToString(" — ")
    }

    fun chaveDeduplicacao(): String =
        "${nomeLocalidade.trim().lowercase()}|${municipio.trim().lowercase()}|${estado.trim().uppercase()}"
}

@Immutable
@JsonClass(generateAdapter = true)
data class PropriedadeCliente(
    val id: String,
    val nome: String = "",
    val localidadeId: String? = null,
    val localidadeCache: String = "",
    val localizacao: String = "",
) {
    fun temConteudo(): Boolean =
        nome.isNotBlank() ||
            !localidadeId.isNullOrBlank() ||
            localidadeCache.isNotBlank() ||
            localizacao.isNotBlank()

    fun resolverLocalidadeTexto(localidadesPorId: Map<String, Localidade> = emptyMap()): String =
        localidadeId?.let { localidadesPorId[it]?.formatResumo() }
            ?.takeIf { it.isNotBlank() }
            ?: localidadeCache

    fun formatResumo(localidadesPorId: Map<String, Localidade> = emptyMap()): String =
        listOf(nome.trim(), resolverLocalidadeTexto(localidadesPorId).trim())
            .filter { it.isNotBlank() }
            .joinToString(" • ")
}

@Immutable
data class Cliente(
    val id: String,
    val nome: String,
    val telefone: String,
    val propriedade: String = "",
    val localidadeId: String? = null,
    val localidadeCache: String = "",
    val localizacao: String = "",
    val propriedades: List<PropriedadeCliente> = emptyList(),
    val observacoes: String = "",
    val createdAt: Long,
    val updatedAt: Long,
) {
    val propriedadesEfetivas: List<PropriedadeCliente>
        get() {
            if (propriedades.isNotEmpty()) return propriedades
            val legado = PropriedadeCliente(
                id = "${id}_prop_0",
                nome = propriedade,
                localidadeId = localidadeId,
                localidadeCache = localidadeCache,
                localizacao = localizacao,
            )
            return if (legado.temConteudo()) listOf(legado) else emptyList()
        }

    val propriedadePrincipal: PropriedadeCliente?
        get() = propriedadesEfetivas.firstOrNull()

    val todosLocalidadeIds: Set<String>
        get() = buildSet {
            if (!localidadeId.isNullOrBlank()) add(localidadeId)
            propriedadesEfetivas.forEach { prop ->
                if (!prop.localidadeId.isNullOrBlank()) add(prop.localidadeId)
            }
        }

    val propriedadeELocalidadeResumo: String
        get() = formatarResumoPropriedades(emptyMap())

    fun formatarResumoPropriedades(localidadesPorId: Map<String, Localidade> = emptyMap()): String {
        val props = propriedadesEfetivas
        if (props.isEmpty()) {
            return listOf(propriedade.trim(), localidadeCache.trim())
                .filter { it.isNotBlank() }
                .joinToString(" • ")
        }
        val primeira = props.first().formatResumo(localidadesPorId)
            .ifBlank { props.first().localizacao.trim() }
        return if (props.size <= 1) {
            primeira
        } else {
            val extra = props.size - 1
            if (primeira.isNotBlank()) "$primeira (+$extra)" else "${props.size} propriedades"
        }
    }
}

enum class TipoAnexo(val rotulo: String) {
    FOTO("Foto"),
    PDF("PDF"),
    DOCX("DOCX"),
}

@Immutable
@JsonClass(generateAdapter = true)
data class AnexoEvento(
    val id: String,
    val titulo: String,
    val tipo: TipoAnexo,
    val caminhoInterno: String,
    val mimeType: String,
    val nomeOriginal: String,
    val tamanhoBytes: Long = 0L,
)

@Immutable
@JsonClass(generateAdapter = true)
data class BlocoTextoEvento(
    val id: String,
    val titulo: String,
    val conteudo: String,
)

@Immutable
@JsonClass(generateAdapter = true)
data class TabelaEvento(
    val id: String,
    val titulo: String,
    val colunas: List<String>,
    val linhas: List<List<String>>,
)

@Immutable
data class TabelaSalva(
    val id: String,
    val nome: String,
    val colunas: List<String>,
    val linhas: List<List<String>>,
    val createdAt: Long,
    val updatedAt: Long,
) {
    fun clonarParaEvento(novoId: String): TabelaEvento = TabelaEvento(
        id = novoId,
        titulo = nome,
        colunas = colunas.toList(),
        linhas = linhas.map { it.toList() },
    )
}

@Immutable
data class EventoTimelineCliente(
    val id: String,
    val clienteId: String,
    val titulo: String,
    val data: DataSimples,
    val observacao: String = "",
    val anexos: List<AnexoEvento> = emptyList(),
    val blocosTexto: List<BlocoTextoEvento> = emptyList(),
    val tabelas: List<TabelaEvento> = emptyList(),
    val tags: List<String> = emptyList(),
    val createdAt: Long,
    val updatedAt: Long,
)

@Immutable
@JsonClass(generateAdapter = true)
data class ItemProduto(
    val item: String,
    val quantidade: String,
)

@Immutable
@JsonClass(generateAdapter = true)
data class CulturaEspacamento(
    val cultura: String,
    val espacamentoMetros: String,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DadosEspecificosPayload(
    val descricaoTarefa: String = "",
    val produtos: List<ItemProduto> = emptyList(),
    val condicaoPagamento: String = "",
    val numeroOrcamento: String = "",
    val lembrete01: String = "",
    val lembrete02: String = "",
    val localizacao: String = "",
    val dataPrevistaCobranca: String = "", // DD/MM/AAAA
    val numeroAmostras: Int? = null,
    val dataColeta: String = "", // DD/MM/AAAA
    val culturasEspacamentos: List<CulturaEspacamento> = emptyList(),
    val cultura: String = "",
    val estagioCultura: String = "",
    val situacaoDescrita: String = "",
    val acompanhanteAnalise: String = "",
    val extrasCustomizados: Map<String, String> = emptyMap(),
)

@Immutable
data class Demanda(
    val id: String,
    val categoria: CategoriaDemanda,
    val tipoId: String,
    val clienteId: String? = null,
    val clienteNomeCache: String? = null,
    val propriedadeId: String? = null,
    val propriedadeNomeCache: String? = null,
    val prioridade: PrioridadeDemanda,
    val dataInclusao: Long,
    val dataInicio: DataSimples,
    val prazoFinalData: DataSimples,
    val prazoFinalHora: HoraSimples? = null,
    val solicitadaPor: String,
    val observacoes: String,
    val status: StatusDemanda,
    val concluidaEm: Long? = null,
    val lembretesQtd: Int,
    val lembretesIntervaloMinutos: Int,
    val payload: DadosEspecificosPayload,
    val googleEventId: String? = null,
    val syncStatus: SyncStatus = SyncStatus.PENDENTE,
    val syncErro: String? = null,
    val updatedAt: Long,
)
