package com.example

import com.example.data.BackupJsonManager
import com.example.data.ClienteEntity
import com.example.data.DemandaEntity
import com.example.data.EventoTimelineEntity
import com.example.data.JsonCodec
import com.example.data.TabelaSalvaEntity
import com.example.domain.AnexoEvento
import com.example.domain.BlocoTextoEvento
import com.example.domain.CategoriaDemanda
import com.example.domain.Cliente
import com.example.domain.DadosEspecificosPayload
import com.example.domain.DataSimples
import com.example.domain.Demanda
import com.example.domain.DiaSemana
import com.example.domain.EventoTimelineCliente
import com.example.domain.HoraSimples
import com.example.domain.ItemLinhaDoTempoCliente
import com.example.domain.Localidade
import com.example.domain.PrioridadeDemanda
import com.example.domain.PropriedadeCliente
import com.example.domain.RegrasNegocio
import com.example.domain.SeedTipos
import com.example.domain.StatusDemanda
import com.example.domain.TabelaEvento
import com.example.domain.TabelaSalva
import com.example.domain.TipoAlertaDemanda
import com.example.domain.TipoAnexo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class RegrasNegocioTest {

    private val hoje = DataSimples(2026, 11, 21) // Sábado

    @Test
    fun `automacao solo - coleta segunda 23-11-2026 inicia 03-12 e vence 10-12`() {
        val res = RegrasNegocio.calcularCronogramaPosColeta(
            dataColeta = DataSimples(2026, 11, 23),
            hoje = hoje,
        )
        assertEquals(DataSimples(2026, 12, 3), res.dataInicio)
        assertEquals(DataSimples(2026, 12, 10), res.prazoFinal)
    }

    @Test
    fun `automacao solo - coleta terca 24-11-2026 inicia 03-12 e vence 10-12`() {
        val res = RegrasNegocio.calcularCronogramaPosColeta(
            dataColeta = DataSimples(2026, 11, 24),
            hoje = hoje,
        )
        assertEquals(DataSimples(2026, 12, 3), res.dataInicio)
        assertEquals(DataSimples(2026, 12, 10), res.prazoFinal)
    }

    @Test
    fun `automacao solo - coleta quarta 25-11-2026 inicia 10-12 e vence 17-12`() {
        val res = RegrasNegocio.calcularCronogramaPosColeta(
            dataColeta = DataSimples(2026, 11, 25),
            hoje = hoje,
        )
        assertEquals(DataSimples(2026, 12, 10), res.dataInicio)
        assertEquals(DataSimples(2026, 12, 17), res.prazoFinal)
    }

    @Test
    fun `automacao solo - coleta quinta 26-11-2026 inicia 10-12 e vence 17-12`() {
        val res = RegrasNegocio.calcularCronogramaPosColeta(
            dataColeta = DataSimples(2026, 11, 26),
            hoje = hoje,
        )
        assertEquals(DataSimples(2026, 12, 10), res.dataInicio)
        assertEquals(DataSimples(2026, 12, 17), res.prazoFinal)
    }

    @Test
    fun `automacao solo - coleta sabado 28-11-2026 inicia 10-12 e vence 17-12`() {
        val res = RegrasNegocio.calcularCronogramaPosColeta(
            dataColeta = DataSimples(2026, 11, 28),
            hoje = hoje,
        )
        assertEquals(DataSimples(2026, 12, 10), res.dataInicio)
        assertEquals(DataSimples(2026, 12, 17), res.prazoFinal)
    }

    @Test
    fun `automacao solo - coleta segunda 30-11-2026 inicia 10-12 e vence 17-12`() {
        val res = RegrasNegocio.calcularCronogramaPosColeta(
            dataColeta = DataSimples(2026, 11, 30),
            hoje = hoje,
        )
        assertEquals(DataSimples(2026, 12, 10), res.dataInicio)
        assertEquals(DataSimples(2026, 12, 17), res.prazoFinal)
    }

    @Test
    fun `automacao solo - coleta no passado usa hoje como referencia`() {
        val res = RegrasNegocio.calcularCronogramaPosColeta(
            dataColeta = DataSimples(2026, 11, 18),
            hoje = hoje,
        )
        assertEquals(DataSimples(2026, 12, 3), res.dataInicio)
        assertEquals(DataSimples(2026, 12, 10), res.prazoFinal)
    }

    @Test
    fun `validadores de campos agro e pagamento`() {
        assertTrue(RegrasNegocio.validarCondicaoPagamento("030"))
        assertTrue(RegrasNegocio.validarCondicaoPagamento("000"))
        assertFalse(RegrasNegocio.validarCondicaoPagamento("30"))
        assertFalse(RegrasNegocio.validarCondicaoPagamento("30A"))

        assertTrue(RegrasNegocio.validarEspacamento("3,50 x 1,20"))
        assertTrue(RegrasNegocio.validarEspacamento("0,80x0,45"))
        assertFalse(RegrasNegocio.validarEspacamento("3.50 x 1.20"))
        assertFalse(RegrasNegocio.validarEspacamento("3,5 x 1,2"))

        assertTrue(RegrasNegocio.validarLocalizacao("-19.5321, -40.6311"))
        assertTrue(RegrasNegocio.validarLocalizacao("https://maps.app.goo.gl/xyz123"))
        assertFalse(RegrasNegocio.validarLocalizacao("perto da venda"))
    }

    @Test
    fun `ordenacao fixa atrasadas no topo e agrupa por semana na urgencia`() {
        val dAtrasada = criarDemanda("1", DataSimples(2026, 11, 20), PrioridadeDemanda.TRIVIAL)
        val dTrivialSeg = criarDemanda("2", DataSimples(2026, 11, 23), PrioridadeDemanda.TRIVIAL)
        val dUrgenteSex = criarDemanda("3", DataSimples(2026, 11, 27), PrioridadeDemanda.URGENTE)
        val dComumQua = criarDemanda("4", DataSimples(2026, 11, 25), PrioridadeDemanda.COMUM)

        val res = RegrasNegocio.ordenarDemandas(
            demandas = listOf(dAtrasada, dTrivialSeg, dUrgenteSex, dComumQua),
            hoje = hoje,
            agoraHora = HoraSimples(10, 0),
        )

        assertEquals(listOf("1"), res.atrasadas.map { it.id })
        assertEquals(listOf("2", "4", "3"), res.cronologicas.map { it.id })
        assertEquals(1, res.gruposPorSemana.size)
        assertEquals(listOf("3", "4", "2"), res.gruposPorSemana.first().demandas.map { it.id })
    }

    @Test
    fun `lembretes regressivos com intervalos de 1 3 5 e 7 dias`() {
        val prazo = DataSimples(2026, 11, 30)
        val d3Dias = criarDemanda("l1", prazo, PrioridadeDemanda.COMUM).copy(
            lembretesQtd = 2,
            lembretesIntervaloMinutos = 4320, // 3 dias
        )
        val lembretes3d = RegrasNegocio.calcularLembretesProgramados(d3Dias)
        assertEquals(listOf(DataSimples(2026, 11, 27), DataSimples(2026, 11, 24)), lembretes3d.map { it.dataLembrete })

        val d7Dias = criarDemanda("l2", prazo, PrioridadeDemanda.COMUM).copy(
            lembretesQtd = 1,
            lembretesIntervaloMinutos = 10080, // 7 dias
        )
        val lembretes7d = RegrasNegocio.calcularLembretesProgramados(d7Dias)
        assertEquals(listOf(DataSimples(2026, 11, 23)), lembretes7d.map { it.dataLembrete })
        assertEquals("7 dias antes", RegrasNegocio.formatarAntecedenciaPtBr(10080))
        assertEquals("5 dias antes", RegrasNegocio.formatarAntecedenciaPtBr(7200))
    }

    @Test
    fun `whatsapp assume DDI +55 automaticamente e preserva DDI explicito`() {
        assertEquals("https://wa.me/5527999998888", RegrasNegocio.criarUrlWhatsApp("(27) 99999-8888"))
        assertEquals("https://wa.me/5527999998888", RegrasNegocio.criarUrlWhatsApp("027 99999-8888"))
        assertEquals("https://wa.me/5527999998888", RegrasNegocio.criarUrlWhatsApp("+55 (27) 99999-8888"))
        assertEquals("https://wa.me/14155550100", RegrasNegocio.criarUrlWhatsApp("+1 415 555 0100"))
        assertNull(RegrasNegocio.criarUrlWhatsApp("12345"))
    }

    @Test
    fun `localidade formata resumo e chave de deduplicacao`() {
        val loc1 = Localidade("id1", "Córrego São Pedro", "Linhares", "es")
        val loc2 = Localidade("id2", " córrego são pedro ", "linhares", "ES")
        assertEquals("Córrego São Pedro — Linhares/ES", loc1.formatResumo())
        assertEquals(loc1.chaveDeduplicacao(), loc2.chaveDeduplicacao())
    }

    @Test
    fun `linha do tempo unificada mistura demanda inserida, finalizada e eventos manuais`() {
        val tsDia10 = epochMs(2026, 11, 10, 9)
        val tsDia15 = epochMs(2026, 11, 15, 16)
        val tsDia12 = epochMs(2026, 11, 12, 11)

        val demConcluida = criarDemanda("d1", DataSimples(2026, 11, 20), PrioridadeDemanda.COMUM).copy(
            dataInclusao = tsDia10,
            status = StatusDemanda.CONCLUIDA,
            concluidaEm = tsDia15,
        )
        val eventoManual = EventoTimelineCliente(
            id = "e1",
            clienteId = "c1",
            titulo = "Visita técnica pós-plantio",
            data = DataSimples(2026, 11, 12),
            anexos = listOf(
                AnexoEvento("a1", "Foto lavoura", TipoAnexo.FOTO, "/tmp/foto.jpg", "image/jpeg", "foto.jpg"),
                AnexoEvento("a2", "Laudo Solo", TipoAnexo.PDF, "/tmp/laudo.pdf", "application/pdf", "laudo.pdf"),
            ),
            createdAt = tsDia12,
            updatedAt = tsDia12,
        )

        val tiposMap = SeedTipos.predefinidos.associateBy { it.id }
        val timeline = RegrasNegocio.montarLinhaDoTempoCliente(
            demandasCliente = listOf(demConcluida),
            eventosManuais = listOf(eventoManual),
            tiposPorId = tiposMap,
        )

        assertEquals(3, timeline.size)
        assertTrue(timeline[0] is ItemLinhaDoTempoCliente.DemandaFinalizada)
        assertEquals(DataSimples(2026, 11, 15), timeline[0].data)
        assertTrue(timeline[1] is ItemLinhaDoTempoCliente.EventoManual)
        assertEquals(2, (timeline[1] as ItemLinhaDoTempoCliente.EventoManual).evento.anexos.size)
        assertTrue(timeline[2] is ItemLinhaDoTempoCliente.DemandaInserida)
        assertEquals(DataSimples(2026, 11, 10), timeline[2].data)
    }

    @Test
    fun `resumo diario pula domingo por padrao e dispara 07_30 de segunda a sabado`() {
        val diasPadrao = setOf(
            DiaSemana.SEGUNDA,
            DiaSemana.TERCA,
            DiaSemana.QUARTA,
            DiaSemana.QUINTA,
            DiaSemana.SEXTA,
            DiaSemana.SABADO,
        )
        // Sábado 21/11 às 08:00 -> próximo deve ser Segunda 23/11 às 07:30 (pula Domingo 22/11)
        val sabado08h = epochMs(2026, 11, 21, 8)
        val proximoTs = RegrasNegocio.calcularProximoResumoDiarioEpoch(
            agoraEpochMillis = sabado08h,
            hora = 7,
            minuto = 30,
            diasSemana = diasPadrao,
        )
        val calProximo = Calendar.getInstance().apply { timeInMillis = proximoTs!! }
        assertEquals(2026, calProximo.get(Calendar.YEAR))
        assertEquals(Calendar.NOVEMBER, calProximo.get(Calendar.MONTH))
        assertEquals(23, calProximo.get(Calendar.DAY_OF_MONTH))
        assertEquals(7, calProximo.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, calProximo.get(Calendar.MINUTE))

        // Com Domingo habilitado, dispara no Domingo 22/11 às 07:30
        val comDomingo = RegrasNegocio.calcularProximoResumoDiarioEpoch(
            agoraEpochMillis = sabado08h,
            hora = 7,
            minuto = 30,
            diasSemana = diasPadrao + DiaSemana.DOMINGO,
        )
        val calDom = Calendar.getInstance().apply { timeInMillis = comDomingo!! }
        assertEquals(22, calDom.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `alertas de notificacao incluem lembrete regressivo e vencimento apenas para demandas abertas futuras`() {
        val agora = epochMs(2026, 11, 24, 8)
        val aberta = criarDemanda("a1", DataSimples(2026, 11, 24), PrioridadeDemanda.URGENTE).copy(
            prazoFinalHora = HoraSimples(10, 0),
            lembretesQtd = 1,
            lembretesIntervaloMinutos = 60, // Lembrete às 09:00, vencimento às 10:00
        )
        val concluida = criarDemanda("c1", DataSimples(2026, 11, 24), PrioridadeDemanda.COMUM).copy(
            status = StatusDemanda.CONCLUIDA,
            prazoFinalHora = HoraSimples(11, 0),
        )
        val alertas = RegrasNegocio.calcularAlertasNotificacaoDemandas(listOf(aberta, concluida), agora)
        assertEquals(2, alertas.size)
        assertEquals(TipoAlertaDemanda.LEMBRETE, alertas[0].tipoAlerta)
        assertEquals(HoraSimples(9, 0), alertas[0].horaDisparo)
        assertEquals(TipoAlertaDemanda.EXPIRANDO, alertas[1].tipoAlerta)
        assertEquals(HoraSimples(10, 0), alertas[1].horaDisparo)
    }

    @Test
    fun `texto do resumo diario funciona com pendencias e quando a agenda esta livre`() {
        val semPendencias = RegrasNegocio.montarTextoResumoDiario(emptyList(), hoje, HoraSimples(7, 30))
        assertTrue(semPendencias.titulo.contains("Tec. Seller"))
        assertTrue(semPendencias.corpo.contains("Resumo do Dia"))

        val dHoje = criarDemanda("h1", hoje, PrioridadeDemanda.COMUM).copy(prazoFinalHora = HoraSimples(16, 0))
        val dAtrasada = criarDemanda("a1", DataSimples(2026, 11, 20), PrioridadeDemanda.URGENTE)
        val comPendencias = RegrasNegocio.montarTextoResumoDiario(listOf(dHoje, dAtrasada), hoje, HoraSimples(7, 30))
        assertTrue(comPendencias.corpo.contains("1 atrasada(s)"))
        assertTrue(comPendencias.corpo.contains("1 para hoje"))
    }

    @Test
    fun `aritmetica pura de DataSimples trata bissexto virada de ano e semanas corretamente`() {
        val bissexto = DataSimples(2024, 2, 28)
        assertEquals(DataSimples(2024, 2, 29), bissexto.plusDays(1))
        assertEquals(DataSimples(2024, 3, 1), bissexto.plusDays(2))
        assertEquals(29, bissexto.diasNoMes())

        assertEquals(DataSimples(2024, 2, 29), DataSimples.fromBrOrNull("29/02/2024"))
        assertNull(DataSimples.fromBrOrNull("29/02/2026"))

        val viradaAno = DataSimples(2026, 12, 31)
        assertEquals(DataSimples(2027, 1, 1), viradaAno.plusDays(1))
        assertEquals(DataSimples(2027, 1, 1), viradaAno.inicioDoMes().plusMonths(1))
        assertEquals(DataSimples(2026, 12, 28), DataSimples(2027, 1, 3).segundaDaSemana())
        assertEquals(DiaSemana.DOMINGO, DataSimples(2027, 1, 3).diaSemana)
    }

    @Test
    fun `tags sao normalizadas deduplicadas e filtram apenas eventos correspondentes`() {
        val normalizadas = RegrasNegocio.normalizarListaTags(listOf(" #Café ", "solo", "CAFÉ", "   ", "Pós   venda"))
        assertEquals(listOf("Café", "solo", "Pós venda"), normalizadas)

        val ev1 = EventoTimelineCliente(
            id = "e1",
            clienteId = "c1",
            titulo = "Adubação foliar",
            data = hoje,
            tags = listOf("Café", "Nutrição"),
            createdAt = 10L,
            updatedAt = 10L,
        )
        val ev2 = EventoTimelineCliente(
            id = "e2",
            clienteId = "c1",
            titulo = "Coleta de solo",
            data = hoje.plusDays(-1),
            tags = listOf("Solo"),
            createdAt = 5L,
            updatedAt = 5L,
        )
        val dem = criarDemanda("d1", hoje, PrioridadeDemanda.COMUM)
        assertEquals(listOf("Café", "Nutrição", "Solo"), RegrasNegocio.extrairTagsUnicasEventos(listOf(ev1, ev2)))

        val timeline = RegrasNegocio.montarLinhaDoTempoCliente(
            demandasCliente = listOf(dem),
            eventosManuais = listOf(ev1, ev2),
            tiposPorId = SeedTipos.predefinidos.associateBy { it.id },
        )
        val filtrada = RegrasNegocio.filtrarLinhaDoTempoPorTag(timeline, "café")
        assertEquals(1, filtrada.size)
        assertEquals("e1", (filtrada.first() as ItemLinhaDoTempoCliente.EventoManual).evento.id)
    }

    @Test
    fun `tabela salva clona dados para evento de forma independente`() {
        val modelo = TabelaSalva(
            id = "t1",
            nome = "Recomendação NPK",
            colunas = listOf("Produto", "Dose"),
            linhas = listOf(listOf("Ureia", "150 kg/ha"), listOf("KCl", "120 kg/ha")),
            createdAt = 1L,
            updatedAt = 1L,
        )
        val copiaEvento = modelo.clonarParaEvento("ev_t1")
        assertEquals("ev_t1", copiaEvento.id)
        assertEquals("Recomendação NPK", copiaEvento.titulo)
        assertEquals(listOf("Produto", "Dose"), copiaEvento.colunas)
        assertEquals(listOf(listOf("Ureia", "150 kg/ha"), listOf("KCl", "120 kg/ha")), copiaEvento.linhas)

        val linhasEditadas = copiaEvento.linhas.toMutableList().apply {
            set(0, listOf("Sulfato de Amônio", "200 kg/ha"))
        }
        val eventoModificado = copiaEvento.copy(linhas = linhasEditadas)
        assertEquals("Ureia", modelo.linhas[0][0])
        assertEquals("Sulfato de Amônio", eventoModificado.linhas[0][0])
    }

    @Test
    fun `backup json v3 preserva blocos tabelas tags e tabelas salvas e aceita legado v2`() {
        val blocos = listOf(BlocoTextoEvento("b1", "Diagnóstico", "Lavoura vigorosa"))
        val tabelas = listOf(TabelaEvento("tb1", "Amostragem", listOf("Talhão", "pH"), listOf(listOf("T1", "6,1"))))
        val tags = listOf("Solo", "Café")

        val evEntity = EventoTimelineEntity(
            id = "e1",
            clienteId = "c1",
            titulo = "Visita",
            dataIso = hoje.toIsoString(),
            observacao = "Obs",
            anexosJson = "[]",
            blocosTextoJson = JsonCodec.encodeBlocosTexto(blocos),
            tabelasJson = JsonCodec.encodeTabelas(tabelas),
            tagsJson = JsonCodec.encodeStrings(tags),
            createdAt = 10L,
            updatedAt = 10L,
        )
        val tabEntity = TabelaSalvaEntity(
            id = "ts1",
            nome = "Padrão Solo",
            colunasJson = JsonCodec.encodeStrings(listOf("Elemento", "Teor")),
            linhasJson = JsonCodec.encodeMatrizStrings(listOf(listOf("P", "18"))),
            createdAt = 20L,
            updatedAt = 20L,
        )

        val json = BackupJsonManager.exportarJson(
            clientes = emptyList(),
            tipos = emptyList(),
            demandas = emptyList(),
            eventosTimeline = listOf(evEntity),
            tabelasSalvas = listOf(tabEntity),
            agoraMs = 999L,
        )
        val parsed = BackupJsonManager.parseJson(json)
        assertEquals(4, parsed.schemaVersion)
        assertEquals(1, parsed.eventosTimeline.size)
        assertEquals(1, parsed.tabelasSalvas.size)
        assertEquals(blocos, JsonCodec.decodeBlocosTexto(parsed.eventosTimeline.first().blocosTextoJson))
        assertEquals(tabelas, JsonCodec.decodeTabelas(parsed.eventosTimeline.first().tabelasJson))
        assertEquals(tags, JsonCodec.decodeStrings(parsed.eventosTimeline.first().tagsJson))
        assertEquals(listOf("Elemento", "Teor"), JsonCodec.decodeStrings(parsed.tabelasSalvas.first().colunasJson))

        val legadoJson = """
            {
              "schemaVersion": 2,
              "exportedAt": 500,
              "clientes": [],
              "tiposCustomizados": [],
              "demandas": [],
              "eventosTimeline": [
                {
                  "id": "old1",
                  "clienteId": "c1",
                  "titulo": "Antigo",
                  "dataIso": "2026-11-20",
                  "observacao": "",
                  "anexosJson": "[]",
                  "createdAt": 100,
                  "updatedAt": 100
                }
              ]
            }
        """.trimIndent()
        val parsedLegado = BackupJsonManager.parseJson(legadoJson)
        assertEquals(1, parsedLegado.eventosTimeline.size)
        assertEquals("[]", parsedLegado.eventosTimeline.first().blocosTextoJson)
        assertEquals("[]", parsedLegado.eventosTimeline.first().tabelasJson)
        assertEquals("[]", parsedLegado.eventosTimeline.first().tagsJson)
        assertTrue(parsedLegado.tabelasSalvas.isEmpty())
    }

    @Test
    fun `cliente suporta multiplas propriedades com localidades distintas e backup v4`() {
        val loc1 = Localidade("loc1", "Córrego Alto", "Linhares", "ES")
        val loc2 = Localidade("loc2", "Barra Seca", "Jaguaré", "ES")
        val prop1 = PropriedadeCliente("p1", "Fazenda Sol", "loc1", loc1.formatResumo(), "-19.40, -40.10")
        val prop2 = PropriedadeCliente("p2", "Sítio Lua", "loc2", loc2.formatResumo(), "-18.90, -40.05")

        val cliente = Cliente(
            id = "c1",
            nome = "Carlos Agro",
            telefone = "27999990000",
            propriedade = prop1.nome,
            localidadeId = prop1.localidadeId,
            localidadeCache = prop1.localidadeCache,
            localizacao = prop1.localizacao,
            propriedades = listOf(prop1, prop2),
            createdAt = 10L,
            updatedAt = 20L,
        )
        assertEquals(setOf("loc1", "loc2"), cliente.todosLocalidadeIds)
        assertTrue("loc2" in cliente.todosLocalidadeIds)
        assertEquals("Fazenda Sol • Córrego Alto — Linhares/ES (+1)", cliente.formatarResumoPropriedades(mapOf("loc1" to loc1, "loc2" to loc2)))

        val clienteEntity = ClienteEntity(
            id = cliente.id,
            nome = cliente.nome,
            telefone = cliente.telefone,
            propriedade = cliente.propriedade,
            localidadeId = cliente.localidadeId,
            localidadeCache = cliente.localidadeCache,
            localizacao = cliente.localizacao,
            propriedadesJson = JsonCodec.encodePropriedades(cliente.propriedades),
            observacoes = "",
            createdAt = 10L,
            updatedAt = 20L,
        )
        val demandaEntity = DemandaEntity(
            id = "d1",
            categoria = CategoriaDemanda.EXTERNA.name,
            tipoId = SeedTipos.ID_ORCAMENTO,
            clienteId = "c1",
            clienteNomeCache = "Carlos Agro",
            propriedadeId = "p2",
            propriedadeNomeCache = "Sítio Lua",
            prioridade = PrioridadeDemanda.COMUM.name,
            dataInclusao = 10L,
            dataInicioIso = hoje.toIsoString(),
            prazoFinalDataIso = hoje.toIsoString(),
            prazoFinalHoraText = null,
            solicitadaPor = "Vendedor",
            observacoes = "",
            status = StatusDemanda.ABERTA.name,
            concluidaEm = null,
            lembretesQtd = 1,
            lembretesIntervaloMinutos = 60,
            payloadJson = "{}",
            googleEventId = null,
            syncStatus = "PENDENTE",
            syncErro = null,
            updatedAt = 20L,
        )

        val json = BackupJsonManager.exportarJson(
            localidades = emptyList(),
            clientes = listOf(clienteEntity),
            tipos = emptyList(),
            demandas = listOf(demandaEntity),
            agoraMs = 123L,
        )
        val parsed = BackupJsonManager.parseJson(json)
        assertEquals(4, parsed.schemaVersion)
        assertEquals(listOf(prop1, prop2), JsonCodec.decodePropriedades(parsed.clientes.first().propriedadesJson))
        assertEquals("p2", parsed.demandas.first().propriedadeId)
        assertEquals("Sítio Lua", parsed.demandas.first().propriedadeNomeCache)
    }

    private fun epochMs(ano: Int, mes: Int, dia: Int, hora: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(ano, mes - 1, dia, hora, 0, 0)
        }.timeInMillis

    private fun criarDemanda(
        id: String,
        prazo: DataSimples,
        prioridade: PrioridadeDemanda,
    ) = Demanda(
        id = id,
        categoria = CategoriaDemanda.EXTERNA,
        tipoId = SeedTipos.ID_ORCAMENTO,
        prioridade = prioridade,
        dataInclusao = 1L,
        dataInicio = hoje,
        prazoFinalData = prazo,
        prazoFinalHora = null,
        solicitadaPor = "Balcão",
        observacoes = "",
        status = StatusDemanda.ABERTA,
        lembretesQtd = 1,
        lembretesIntervaloMinutos = 60,
        payload = DadosEspecificosPayload(),
        updatedAt = 1L,
    )
}
