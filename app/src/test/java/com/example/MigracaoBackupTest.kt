package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SegurancaPrefs
import com.example.data.TecSellerDatabase
import com.example.data.TecSellerRepository
import com.example.sync.CalendarEventRequestDto
import com.example.sync.CalendarEventResponseDto
import com.example.sync.CalendarEventsListResponseDto
import com.example.sync.CalendarSyncManager
import com.example.sync.GoogleCalendarApi
import com.example.sync.SyncItemResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response

/** Garante que um backup v4 feito antes da troca do applicationId entra completo no app atual. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MigracaoBackupTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: TecSellerDatabase
    private lateinit var prefs: SegurancaPrefs
    private lateinit var repository: TecSellerRepository

    @Before
    fun preparar() {
        db = Room.inMemoryDatabaseBuilder(context, TecSellerDatabase::class.java).build()
        prefs = SegurancaPrefs(context)
        repository = TecSellerRepository(db, prefs)
    }

    @After
    fun fechar() = db.close()

    @Test
    fun `backup do app anterior importa cadastros, demandas e linha do tempo`() = runBlocking {
        repository.garantirTiposIniciais()
        val resultado = repository.importarBackupJson(BACKUP_ANTERIOR)

        assertEquals(1, resultado.clientesImportados)
        assertEquals(1, resultado.demandasImportadas)
        assertEquals(1, resultado.eventosImportados)
        assertEquals("Fazenda Teste", repository.clientes.first().single().propriedadesEfetivas.single().nome)

        val demanda = repository.buscarDemandaPorId("d1")!!
        assertEquals("evento-google-1", demanda.googleEventId)
        assertEquals("confirmar entrega", demanda.payload.lembrete01)
        assertTrue(repository.listarTiposSnapshot().containsKey(demanda.tipoId))
    }

    @Test
    fun `demanda importada atualiza o evento existente no Google Agenda sem duplicar`() = runBlocking {
        repository.importarBackupJson(BACKUP_ANTERIOR)
        val demanda = repository.buscarDemandaPorId("d1")!!
        val api = ApiFalsa()

        val resultado = CalendarSyncManager(api).sincronizarDemanda("token", demanda, null, null, false)

        assertTrue(resultado is SyncItemResult.Sucesso)
        assertEquals(listOf("PATCH evento-google-1"), api.chamadas)
    }

    @Test
    fun `pin criado no app atual confere e pin errado e recusado`() = runBlocking {
        prefs.salvarPin("4821")
        val hash = prefs.state.first().pinHash
        assertTrue(hash.isNotBlank())
        assertTrue(prefs.verificarPin("4821", hash))
        assertFalse(prefs.verificarPin("0000", hash))
        prefs.desativarPin()
    }

    private class ApiFalsa : GoogleCalendarApi {
        val chamadas = mutableListOf<String>()

        override suspend fun findByExtendedProperty(
            bearerAuth: String,
            privateExtendedProperty: String,
            maxResults: Int,
        ): Response<CalendarEventsListResponseDto> {
            chamadas += "FIND"
            return Response.success(CalendarEventsListResponseDto())
        }

        override suspend fun insertEvent(
            bearerAuth: String,
            body: CalendarEventRequestDto,
        ): Response<CalendarEventResponseDto> {
            chamadas += "INSERT"
            return Response.success(CalendarEventResponseDto(id = "novo"))
        }

        override suspend fun patchEvent(
            bearerAuth: String,
            eventId: String,
            body: CalendarEventRequestDto,
        ): Response<CalendarEventResponseDto> {
            chamadas += "PATCH $eventId"
            return Response.success(CalendarEventResponseDto(id = eventId))
        }

        override suspend fun deleteEvent(bearerAuth: String, eventId: String): Response<Unit> {
            chamadas += "DELETE $eventId"
            return Response.success(Unit)
        }
    }

    private companion object {
        val BACKUP_ANTERIOR = """
            {
              "schemaVersion": 4, "app": "Tec. Seller", "exportedAt": 1796300000000,
              "localidades": [],
              "clientes": [{
                "id": "c1", "nome": "Cliente Teste", "telefone": "27999998888",
                "propriedade": "Fazenda Teste", "localidadeCache": "", "localizacao": "",
                "propriedadesJson": "[]", "observacoes": "", "createdAt": 1, "updatedAt": 2
              }],
              "tiposCustomizados": [],
              "demandas": [{
                "id": "d1", "categoria": "EXTERNA", "tipoId": "tipo_entrega",
                "clienteId": "c1", "clienteNomeCache": "Cliente Teste", "prioridade": "COMUM",
                "dataInclusao": 1, "dataInicioIso": "2026-12-01", "prazoFinalDataIso": "2026-12-10",
                "solicitadaPor": "Balcão", "observacoes": "", "status": "ABERTA",
                "lembretesQtd": 2, "lembretesIntervaloMinutos": 1440,
                "payloadJson": "{\"lembrete01\":\"confirmar entrega\"}",
                "googleEventId": "evento-google-1", "updatedAt": 2
              }],
              "eventosTimeline": [{
                "id": "e1", "clienteId": "c1", "titulo": "Visita", "dataIso": "2026-12-02",
                "observacao": "", "anexosJson": "[]", "createdAt": 1, "updatedAt": 2
              }],
              "tabelasSalvas": []
            }
        """.trimIndent()
    }
}
