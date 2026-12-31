package com.example.sync

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import com.example.data.JsonCodec
import com.example.domain.Cliente
import com.example.domain.Demanda
import com.example.domain.RegrasNegocio
import com.example.domain.StatusDemanda
import com.example.domain.TipoDemanda
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

sealed class SyncItemResult {
    data class Sucesso(val googleEventId: String?) : SyncItemResult()
    data class Falha(val mensagem: String, val requerAutenticacao: Boolean = false) : SyncItemResult()
}

class CalendarSyncManager(
    private val api: GoogleCalendarApi = defaultApi(),
) {

    suspend fun sincronizarDemanda(
        accessToken: String,
        demanda: Demanda,
        tipo: TipoDemanda?,
        cliente: Cliente?,
        removerAoConcluir: Boolean,
    ): SyncItemResult {
        if (accessToken.isBlank()) {
            return SyncItemResult.Falha(
                mensagem = "Conta Google não autenticada neste dispositivo. A demanda permanece na fila.",
                requerAutenticacao = true,
            )
        }

        val bearer = "Bearer ${accessToken.trim()}"
        val deveRemover = demanda.status == StatusDemanda.CANCELADA ||
            (demanda.status == StatusDemanda.CONCLUIDA && removerAoConcluir)

        return try {
            if (deveRemover) {
                val eventId = demanda.googleEventId ?: localizarEventoIdempotente(bearer, demanda.id)
                if (eventId != null) {
                    val delResp = api.deleteEvent(bearer, eventId)
                    if (!delResp.isSuccessful && delResp.code() != 404 && delResp.code() != 410) {
                        return SyncItemResult.Falha(
                            mensagem = "Erro HTTP ${delResp.code()} ao remover evento do Google Agenda.",
                            requerAutenticacao = delResp.code() == 401,
                        )
                    }
                }
                SyncItemResult.Sucesso(googleEventId = null)
            } else {
                val payload = montarEventoRequest(demanda, tipo, cliente)
                val existingId = demanda.googleEventId ?: localizarEventoIdempotente(bearer, demanda.id)

                if (existingId != null) {
                    val patchResp = api.patchEvent(bearer, existingId, payload)
                    if (patchResp.isSuccessful) {
                        return SyncItemResult.Sucesso(patchResp.body()?.id ?: existingId)
                    }
                    if (patchResp.code() != 404 && patchResp.code() != 410) {
                        return SyncItemResult.Falha(
                            mensagem = "Erro HTTP ${patchResp.code()} ao atualizar evento.",
                            requerAutenticacao = patchResp.code() == 401,
                        )
                    }
                }

                val insertResp = api.insertEvent(bearer, payload)
                if (insertResp.isSuccessful) {
                    SyncItemResult.Sucesso(insertResp.body()?.id)
                } else {
                    SyncItemResult.Falha(
                        mensagem = "Erro HTTP ${insertResp.code()} ao criar evento no Google Agenda.",
                        requerAutenticacao = insertResp.code() == 401,
                    )
                }
            }
        } catch (e: Exception) {
            SyncItemResult.Falha("Sem conexão ou falha de rede: ${e.message ?: "erro desconhecido"}")
        }
    }

    suspend fun removerEventoRemoto(
        accessToken: String,
        googleEventId: String?,
        demandaId: String,
    ) {
        if (accessToken.isBlank()) return
        val bearer = "Bearer ${accessToken.trim()}"
        runCatching {
            val eventId = googleEventId ?: localizarEventoIdempotente(bearer, demandaId)
            if (eventId != null) {
                api.deleteEvent(bearer, eventId)
            }
        }
    }

    private suspend fun localizarEventoIdempotente(bearer: String, demandaId: String): String? {
        val resp = api.findByExtendedProperty(
            bearerAuth = bearer,
            privateExtendedProperty = "tecSellerDemandId=$demandaId",
        )
        if (!resp.isSuccessful) return null
        return resp.body()?.items?.firstOrNull()?.id
    }

    fun montarEventoRequest(
        demanda: Demanda,
        tipo: TipoDemanda?,
        cliente: Cliente?,
    ): CalendarEventRequestDto {
        val prefixoStatus = if (demanda.status == StatusDemanda.CONCLUIDA) "[CONCLUÍDA] " else ""
        val nomeTipo = tipo?.nome ?: "Demanda"
        val clienteTxt = demanda.clienteNomeCache?.takeIf { it.isNotBlank() }?.let { " — $it" } ?: ""
        val summary = "$prefixoStatus[$nomeTipo]$clienteTxt"

        val tz = TimeZone.getDefault().id
        val startDto: CalendarDateTimeDto
        val endDto: CalendarDateTimeDto

        val hora = demanda.prazoFinalHora
        if (hora == null) {
            startDto = CalendarDateTimeDto(date = demanda.prazoFinalData.toIsoString())
            endDto = CalendarDateTimeDto(date = demanda.prazoFinalData.plusDays(1).toIsoString())
        } else {
            val calFim = demanda.prazoFinalData.toCalendar().apply {
                set(Calendar.HOUR_OF_DAY, hora.hora)
                set(Calendar.MINUTE, hora.minuto)
                set(Calendar.SECOND, 0)
                add(Calendar.MINUTE, 30)
            }
            val dataFim = com.example.domain.DataSimples.fromCalendar(calFim)
            val horaFim = com.example.domain.HoraSimples(
                calFim.get(Calendar.HOUR_OF_DAY),
                calFim.get(Calendar.MINUTE),
            )
            startDto = CalendarDateTimeDto(
                dateTime = "${demanda.prazoFinalData.toIsoString()}T${hora.formatPtBr()}:00",
                timeZone = tz,
            )
            endDto = CalendarDateTimeDto(
                dateTime = "${dataFim.toIsoString()}T${horaFim.formatPtBr()}:00",
                timeZone = tz,
            )
        }

        val overrides = RegrasNegocio.calcularOverridesLembretesMinutos(
            qtd = demanda.lembretesQtd,
            intervaloMinutos = demanda.lembretesIntervaloMinutos,
        ).map { CalendarReminderOverrideDto(method = "popup", minutes = it) }

        val propVinculada = cliente?.let { c ->
            demanda.propriedadeId?.let { pid -> c.propriedadesEfetivas.firstOrNull { it.id == pid } }
                ?: c.propriedadePrincipal
        }
        val localizacaoEvento = demanda.payload.localizacao
            .ifBlank { propVinculada?.localizacao.orEmpty() }
            .ifBlank { cliente?.localizacao.orEmpty() }
            .ifBlank { propVinculada?.formatResumo().orEmpty() }
            .ifBlank { demanda.propriedadeNomeCache.orEmpty() }
            .ifBlank { cliente?.propriedadeELocalidadeResumo.orEmpty() }
            .ifBlank { null }

        return CalendarEventRequestDto(
            summary = summary,
            description = montarDescricaoTexto(demanda, tipo, cliente),
            location = localizacaoEvento,
            start = startDto,
            end = endDto,
            reminders = CalendarRemindersDto(useDefault = false, overrides = overrides),
            extendedProperties = CalendarExtendedPropertiesDto(
                privateProps = mapOf(
                    "tecSellerDemandId" to demanda.id,
                    "tecSellerCategoria" to demanda.categoria.name,
                )
            ),
        )
    }

    fun montarDescricaoTexto(
        demanda: Demanda,
        tipo: TipoDemanda?,
        cliente: Cliente?,
    ): String = buildString {
        appendLine("Tec. Seller • ${demanda.categoria.rotulo} • ${tipo?.nome ?: demanda.tipoId}")
        appendLine("Prioridade: ${demanda.prioridade.rotulo} | Status: ${demanda.status.rotulo}")
        appendLine("Início: ${demanda.dataInicio.formatPtBr()} | Prazo: ${demanda.prazoFinalData.formatPtBr()}${demanda.prazoFinalHora?.let { " às ${it.formatPtBr()}" } ?: ""}")
        if (demanda.solicitadaPor.isNotBlank()) appendLine("Solicitada por: ${demanda.solicitadaPor}")
        val propVinculada = cliente?.let { c ->
            demanda.propriedadeId?.let { pid -> c.propriedadesEfetivas.firstOrNull { it.id == pid } }
                ?: c.propriedadePrincipal
        }
        if (cliente != null) {
            appendLine("Cliente: ${cliente.nome} (${cliente.telefone})")
            val propNome = propVinculada?.nome?.takeIf { it.isNotBlank() }
                ?: demanda.propriedadeNomeCache?.takeIf { it.isNotBlank() }
                ?: cliente.propriedade
            val propLoc = propVinculada?.localidadeCache?.takeIf { it.isNotBlank() }
                ?: cliente.localidadeCache
            if (propNome.isNotBlank()) appendLine("Propriedade: $propNome")
            if (propLoc.isNotBlank()) appendLine("Localidade: $propLoc")
        } else if (!demanda.propriedadeNomeCache.isNullOrBlank()) {
            appendLine("Propriedade: ${demanda.propriedadeNomeCache}")
        }
        val p = demanda.payload
        if (p.descricaoTarefa.isNotBlank()) appendLine("Tarefa: ${p.descricaoTarefa}")
        if (p.numeroOrcamento.isNotBlank()) appendLine("Nº Orçamento: ${p.numeroOrcamento}")
        if (p.condicaoPagamento.isNotBlank()) appendLine("Condição de pagamento: ${p.condicaoPagamento}")
        if (p.produtos.isNotEmpty()) {
            appendLine("Produtos: " + p.produtos.joinToString("; ") { "${it.item} (${it.quantidade})" })
        }
        if (p.lembrete01.isNotBlank()) appendLine("Lembrete 01 (entregador): ${p.lembrete01}")
        if (p.lembrete02.isNotBlank()) appendLine("Lembrete 02 (superior): ${p.lembrete02}")
        if (p.dataPrevistaCobranca.isNotBlank()) appendLine("Data prevista cobrança: ${p.dataPrevistaCobranca}")
        if (p.numeroAmostras != null) appendLine("Nº de amostras: ${p.numeroAmostras}")
        if (p.dataColeta.isNotBlank()) appendLine("Data da coleta: ${p.dataColeta}")
        if (p.culturasEspacamentos.isNotEmpty()) {
            appendLine("Culturas: " + p.culturasEspacamentos.joinToString("; ") { "${it.cultura} (${it.espacamentoMetros} m)" })
        }
        if (p.cultura.isNotBlank()) appendLine("Cultura: ${p.cultura}")
        if (p.estagioCultura.isNotBlank()) appendLine("Estágio: ${p.estagioCultura}")
        if (p.situacaoDescrita.isNotBlank()) appendLine("Situação: ${p.situacaoDescrita}")
        if (p.acompanhanteAnalise.isNotBlank()) appendLine("Acompanhante: ${p.acompanhanteAnalise}")
        if (p.extrasCustomizados.isNotEmpty()) {
            p.extrasCustomizados.forEach { (k, v) -> if (v.isNotBlank()) appendLine("$k: $v") }
        }
        if (demanda.observacoes.isNotBlank()) appendLine("Obs: ${demanda.observacoes}")
    }.trim()

    fun criarIntentAgendaLocal(
        demanda: Demanda,
        tipo: TipoDemanda?,
        cliente: Cliente?,
    ): Intent {
        val nomeTipo = tipo?.nome ?: "Demanda"
        val clienteTxt = demanda.clienteNomeCache?.takeIf { it.isNotBlank() }?.let { " — $it" } ?: ""
        val calInicio = demanda.prazoFinalData.toCalendar().apply {
            val h = demanda.prazoFinalHora
            if (h != null) {
                set(Calendar.HOUR_OF_DAY, h.hora)
                set(Calendar.MINUTE, h.minuto)
            } else {
                set(Calendar.HOUR_OF_DAY, 8)
                set(Calendar.MINUTE, 0)
            }
        }
        val inicioMs = calInicio.timeInMillis
        val fimMs = inicioMs + 30 * 60_000L

        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "[$nomeTipo]$clienteTxt")
            putExtra(CalendarContract.Events.DESCRIPTION, montarDescricaoTexto(demanda, tipo, cliente))
            val propVinculada = cliente?.let { c ->
                demanda.propriedadeId?.let { pid -> c.propriedadesEfetivas.firstOrNull { it.id == pid } }
                    ?: c.propriedadePrincipal
            }
            val loc = demanda.payload.localizacao
                .ifBlank { propVinculada?.localizacao.orEmpty() }
                .ifBlank { cliente?.localizacao.orEmpty() }
            if (loc.isNotBlank()) putExtra(CalendarContract.Events.EVENT_LOCATION, loc)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, inicioMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, fimMs)
            if (demanda.prazoFinalHora == null) {
                putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
            }
        }
    }

    companion object {
        fun defaultApi(): GoogleCalendarApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()
            return Retrofit.Builder()
                .baseUrl("https://www.googleapis.com/calendar/v3/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(JsonCodec.moshi))
                .build()
                .create(GoogleCalendarApi::class.java)
        }
    }
}
