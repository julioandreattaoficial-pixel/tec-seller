package com.example

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.notifications.NotificacaoHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Tec. Seller", appName)
    }

    @Test
    fun `home screen renders fab, today tab, Tec Seller title without Balcao tag, and calendar navigation`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("top_app_bar_title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tec. Seller").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Balcão").fetchSemanticsNodes().size)

        composeTestRule.onNodeWithTag("fab_nova_demanda").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_cal_hoje").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chip_cal_MENSAL").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chip_cal_SEMANAL").assertIsDisplayed()
        composeTestRule.onNodeWithTag("txt_cal_periodo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_hoje").assertIsDisplayed()

        val modoBounds = composeTestRule.onNodeWithTag("row_cal_modo_chips").fetchSemanticsNode().boundsInWindow
        val periodoBounds = composeTestRule.onNodeWithTag("row_cal_periodo_selector").fetchSemanticsNode().boundsInWindow
        assertTrue(
            "Tags Mês/Semana devem ficar acima do seletor de meses",
            modoBounds.bottom <= periodoBounds.top,
        )
    }

    @Test
    fun `nova demanda overlay keeps header and bottom save button visible`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fab_nova_demanda").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("overlay_form_demanda").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_fechar_form_demanda").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_salvar_demanda").assertIsDisplayed()
    }

    @Test
    fun `clientes workflow creates reusable locality, shows whatsapp, timeline event dialog, and deletes client`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_clientes").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("btn_novo_cliente").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("input_cliente_nome").performTextInput("João Lavrador")
        composeTestRule.onNodeWithTag("input_cliente_telefone").performTextInput("27999998888")
        composeTestRule.onNodeWithTag("input_cliente_propriedade").performTextInput("Sítio Bela Vista")

        composeTestRule.onNodeWithTag("btn_toggle_nova_localidade").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_localidade_nome").performScrollTo().performTextInput("Córrego Fundo")
        composeTestRule.onNodeWithTag("input_localidade_municipio").performScrollTo().performTextInput("Linhares")
        composeTestRule.onNodeWithTag("input_localidade_estado").performScrollTo().performTextInput("ES")

        composeTestRule.onNodeWithTag("btn_salvar_cliente_dialog").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Propriedade: Sítio Bela Vista").assertIsDisplayed()
        composeTestRule.onNodeWithText("Localidade: Córrego Fundo — Linhares/ES").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_whatsapp_detalhe").assertIsDisplayed()

        composeTestRule.onNodeWithTag("lista_cliente_detalhe")
            .performTouchInput { swipeUp() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_add_evento_timeline").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("input_evento_titulo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_anexar_foto").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_anexar_documento").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("input_evento_titulo").performScrollTo().performTextInput("Visita de acompanhamento")
        composeTestRule.onNodeWithTag("btn_salvar_evento_timeline").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Visita de acompanhamento").assertIsDisplayed()

        composeTestRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chip_filtro_loc_todas").assertIsDisplayed()
        composeTestRule.onNodeWithText("Córrego Fundo — Linhares/ES").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("João Lavrador").assertIsDisplayed()

        // Exclui o perfil do cliente na lista com confirmação (garante que eventual snackbar anterior já tenha fechado)
        composeTestRule.mainClock.advanceTimeBy(4500)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lista_clientes")
            .performScrollToNode(hasContentDescription("Excluir cliente João Lavrador"))
        composeTestRule.onNodeWithContentDescription("Excluir cliente João Lavrador").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("Excluir perfil de cliente?").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Excluir perfil de cliente?").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_confirmar_excluir_cliente").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("João Lavrador").fetchSemanticsNodes().isEmpty()
        }

        assertEquals(0, composeTestRule.onAllNodesWithText("João Lavrador").fetchSemanticsNodes().size)
    }

    @Test
    fun `demanda card excluir button removes demand after confirmation`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fab_nova_demanda").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("form_cat_INTERNA").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("campo_descricao_tarefa").performScrollTo().performTextInput("Conferir estoque de adubo")
        composeTestRule.onNodeWithTag("btn_salvar_demanda").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithTag("overlay_form_demanda").fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("agenda_lista_demandas")
            .performScrollToNode(hasText("Conferir estoque de adubo", substring = true))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Conferir estoque de adubo", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("agenda_lista_demandas")
            .performScrollToNode(hasContentDescription("Excluir demanda"))
        composeTestRule.onNodeWithTag("agenda_lista_demandas")
            .performTouchInput { swipeUp(startY = bottom * 0.7f, endY = bottom * 0.2f) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Excluir demanda").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("Excluir demanda?").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithText("Excluir demanda?").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_confirmar_excluir_demanda").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_confirmar_excluir_demanda").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("Conferir estoque de adubo", substring = true)
                .fetchSemanticsNodes().isEmpty()
        }

        composeTestRule.onAllNodesWithText("Conferir estoque de adubo", substring = true)
            .fetchSemanticsNodes().let { nodes ->
                assertEquals(0, nodes.size)
            }
    }

    @Test
    fun `config notifications defaults to 07_30 Mon to Sat and allows toggling days and time`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_config").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("card_config_notificacoes").assertIsDisplayed()
        composeTestRule.onNodeWithTag("txt_horario_resumo").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("07:30").assertIsDisplayed()

        composeTestRule.onNodeWithTag("chip_dia_resumo_SEGUNDA").performScrollTo().assertIsSelected()
        composeTestRule.onNodeWithTag("chip_dia_resumo_SABADO").performScrollTo().assertIsSelected()
        composeTestRule.onNodeWithTag("chip_dia_resumo_DOMINGO").performScrollTo().assertIsNotSelected()

        composeTestRule.onNodeWithTag("chip_dia_resumo_DOMINGO").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            runCatching {
                composeTestRule.onNodeWithTag("chip_dia_resumo_DOMINGO").assertIsSelected()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("chip_dia_resumo_DOMINGO").assertIsSelected()

        composeTestRule.onNodeWithTag("btn_alterar_horario_resumo").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Horário do resumo diário").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_confirmar_horario_resumo").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun `daily summary notification intent navigates directly to Hoje tab`() {
        composeTestRule.waitForIdle()
        composeTestRule.activityRule.scenario.onActivity { activity ->
            val intent = Intent(activity, MainActivity::class.java).apply {
                putExtra(NotificacaoHelper.EXTRA_DESTINO_ABA, NotificacaoHelper.DESTINO_HOJE)
            }
            activity.processarDestinoIntent(intent)
        }
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithTag("hoje_screen_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("hoje_screen_list").assertIsDisplayed()
        composeTestRule.onNodeWithText("Resumo de Hoje").assertIsDisplayed()
    }

    @Test
    fun `config saved tables library creates and displays reusable table`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_config").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("config_lista")
            .performScrollToNode(hasTestTag("card_config_tabelas_salvas"))
        composeTestRule.onNodeWithTag("card_config_tabelas_salvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_nova_tabela_config").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dialog_editor_tabela_salva").assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_nome_tabela_config").performTextInput("Planilha Adubação")
        composeTestRule.onNodeWithTag("celula_tabela_0_0_0").performScrollTo().performTextInput("NPK 20-05-20")
        composeTestRule.onNodeWithTag("celula_tabela_0_0_1").performScrollTo().performTextInput("300 kg/ha")
        composeTestRule.onNodeWithTag("btn_salvar_tabela_salva_config").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("Planilha Adubação").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("config_lista")
            .performScrollToNode(hasText("Planilha Adubação"))
        composeTestRule.onNodeWithText("Tabelas Salvas (", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Planilha Adubação").assertIsDisplayed()
    }

    @Test
    fun `timeline event supports tags, text blocks, flexible tables, saved table library, expanded view and edit`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_clientes").performClick()
        composeTestRule.waitForIdle()

        // Cria cliente com nova localidade garantindo que botão salvar continue visível e clicável
        composeTestRule.onNodeWithTag("btn_novo_cliente").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dialog_form_cliente").assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_cliente_nome").performTextInput("Maria Produtora")
        composeTestRule.onNodeWithTag("input_cliente_telefone").performTextInput("27988887777")
        composeTestRule.onNodeWithTag("btn_toggle_nova_localidade").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_localidade_nome").performScrollTo().performTextInput("Alto Rio Novo")
        composeTestRule.onNodeWithTag("input_localidade_municipio").performScrollTo().performTextInput("Colatina")
        composeTestRule.onNodeWithTag("input_localidade_estado").performScrollTo().performTextInput("ES")
        val modalBounds = composeTestRule.onNodeWithTag("dialog_form_cliente").fetchSemanticsNode().boundsInWindow
        val screenHeightPx = ApplicationProvider.getApplicationContext<Context>().resources.displayMetrics.heightPixels.toFloat()
        assertTrue(
            "Janela de cliente deve ficar limitada a ~80% da altura da tela (era ${modalBounds.height} / $screenHeightPx)",
            modalBounds.height <= screenHeightPx * 0.82f,
        )
        assertTrue(
            "Janela de cliente deve manter folga na parte inferior acima dos botões do sistema",
            screenHeightPx - modalBounds.bottom > 24f,
        )
        composeTestRule.onNodeWithTag("btn_salvar_cliente_dialog").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithTag("lista_cliente_detalhe").fetchSemanticsNodes().isNotEmpty()
        }

        // Abre criação de evento na linha do tempo
        composeTestRule.onNodeWithTag("lista_cliente_detalhe").performTouchInput { swipeUp() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_add_evento_timeline").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("input_evento_titulo").performTextInput("Análise Foliar")
        composeTestRule.onNodeWithTag("input_nova_tag_evento").performScrollTo().performTextInput("Café")
        composeTestRule.onNodeWithTag("btn_add_tag_evento").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Adiciona bloco de texto com título
        composeTestRule.onNodeWithTag("btn_add_bloco_texto").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_bloco_titulo_0").performScrollTo().performTextInput("Observação Técnica")
        composeTestRule.onNodeWithTag("input_bloco_conteudo_0").performScrollTo().performTextInput("Deficiência leve de boro")

        // Adiciona tabela flexível, adiciona coluna/linha e salva como modelo reutilizável
        composeTestRule.onNodeWithTag("btn_add_tabela_evento").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_titulo_tabela_0").performScrollTo().performTextClearance()
        composeTestRule.onNodeWithTag("input_titulo_tabela_0").performTextInput("Resultado Foliar")
        composeTestRule.onNodeWithTag("btn_add_coluna_tabela_0").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_add_linha_tabela_0").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("celula_tabela_0_0_0").performScrollTo().performTextInput("Boro")
        composeTestRule.onNodeWithTag("celula_tabela_0_0_1").performScrollTo().performTextInput("35 ppm")

        composeTestRule.onNodeWithTag("btn_salvar_modelo_tabela_0").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dialog_nomear_tabela").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_confirmar_salvar_tabela").performClick()
        composeTestRule.waitForIdle()

        // Salva o evento
        composeTestRule.onNodeWithTag("btn_salvar_evento_timeline").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("Análise Foliar").fetchSemanticsNodes().isNotEmpty()
        }

        // Filtra por tag na linha do tempo
        composeTestRule.onNodeWithTag("lista_cliente_detalhe")
            .performScrollToNode(hasTestTag("chips_filtro_tags_timeline"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chip_filtro_tag_Café").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Análise Foliar").assertIsDisplayed()

        // Toca no card do evento para abrir a visualização expandida
        composeTestRule.onNodeWithText("Análise Foliar").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dialog_evento_detalhe").assertIsDisplayed()
        composeTestRule.onNode(hasAnyAncestor(isDialog()) and hasText("Observação Técnica"))
            .performScrollTo().assertIsDisplayed()
        composeTestRule.onNode(hasAnyAncestor(isDialog()) and hasText("Deficiência leve de boro"))
            .performScrollTo().assertIsDisplayed()
        composeTestRule.onNode(hasAnyAncestor(isDialog()) and hasText("Resultado Foliar"))
            .performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("corpo_modal_rolavel").performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(0f, -140f))
            advanceEventTime(300)
            up()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasAnyAncestor(isDialog()) and hasText("Boro"))
            .performScrollTo().assertIsDisplayed()
        composeTestRule.onNode(hasAnyAncestor(isDialog()) and hasText("35 ppm"))
            .performScrollTo().assertIsDisplayed()

        // Edita o evento diretamente a partir da visualização expandida
        composeTestRule.onNodeWithTag("btn_editar_evento_detalhe").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_evento_titulo").performTextClearance()
        composeTestRule.onNodeWithTag("input_evento_titulo").performTextInput("Análise Foliar Revisada")
        composeTestRule.onNodeWithTag("btn_salvar_evento_timeline").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("Análise Foliar Revisada").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNode(hasAnyAncestor(isDialog()) and hasText("Análise Foliar Revisada"))
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_fechar_evento_detalhe").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("dialog_evento_detalhe").fetchSemanticsNodes().size)

        // Verifica que o modelo salvo no evento aparece em Configurações -> Tabelas Salvas
        composeTestRule.onNodeWithTag("nav_config").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("config_lista")
            .performScrollToNode(hasTestTag("card_config_tabelas_salvas"))
        composeTestRule.onNodeWithText("Tabelas Salvas (", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("config_lista")
            .performScrollToNode(hasText("Resultado Foliar"))
        composeTestRule.onNodeWithText("Resultado Foliar").assertIsDisplayed()
    }

    @Test
    fun `cliente com multiplas propriedades filtra por qualquer localidade e permite selecao opcional na demanda`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_clientes").performClick()
        composeTestRule.waitForIdle()

        // Cria cliente com 2 propriedades, cada uma com localidade e localização próprias
        composeTestRule.onNodeWithTag("btn_novo_cliente").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_cliente_nome").performTextInput("Fazendeiro Multi")
        composeTestRule.onNodeWithTag("input_cliente_telefone").performTextInput("27977776666")

        composeTestRule.onNodeWithTag("input_cliente_propriedade").performScrollTo().performTextInput("Fazenda Norte")
        composeTestRule.onNodeWithTag("btn_toggle_nova_localidade").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_localidade_nome").performScrollTo().performTextInput("Córrego Norte")
        composeTestRule.onNodeWithTag("input_localidade_municipio").performScrollTo().performTextInput("Sooretama")
        composeTestRule.onNodeWithTag("input_localidade_estado").performScrollTo().performTextInput("ES")
        composeTestRule.onNodeWithTag("input_cliente_localizacao").performScrollTo().performTextInput("-19.11, -40.09")

        // Adiciona segunda propriedade com localidade e localização próprias
        composeTestRule.onNodeWithTag("btn_add_propriedade").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_cliente_propriedade_1").performScrollTo().performTextInput("Sítio Sul")
        composeTestRule.onNodeWithTag("prop_1_btn_toggle_nova_localidade").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("prop_1_input_localidade_nome").performScrollTo().performTextInput("Vila Sul")
        composeTestRule.onNodeWithTag("prop_1_input_localidade_municipio").performScrollTo().performTextInput("Aracruz")
        composeTestRule.onNodeWithTag("prop_1_input_localidade_estado").performScrollTo().performTextInput("ES")
        composeTestRule.onNodeWithTag("input_cliente_localizacao_1").performScrollTo().performTextInput("-19.82, -40.27")

        composeTestRule.onNodeWithTag("btn_salvar_cliente_dialog").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithTag("lista_cliente_detalhe").fetchSemanticsNodes().isNotEmpty()
        }

        // Verifica que ambas as propriedades aparecem nos detalhes com suas localidades e localizações
        composeTestRule.onNodeWithTag("detalhe_propriedade_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("detalhe_propriedade_1").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Fazenda Norte").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sítio Sul").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_abrir_loc_prop_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_abrir_loc_prop_1").performScrollTo().assertIsDisplayed()

        // Volta para a lista e filtra pela localidade da 2ª propriedade ("Vila Sul — Aracruz/ES")
        composeTestRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chips_filtro_localidades")
            .performScrollToNode(hasText("Vila Sul — Aracruz/ES"))
        composeTestRule.onNodeWithText("Vila Sul — Aracruz/ES").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Fazendeiro Multi").assertIsDisplayed()

        // Vai para Agenda e cria uma demanda vinculando opcionalmente a 2ª propriedade ("Sítio Sul")
        composeTestRule.onNodeWithTag("nav_agenda").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fab_nova_demanda").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("campo_cliente_autocomplete").performScrollTo().performTextInput("Fazendeiro Multi")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Selecionar").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chip_demanda_prop_nenhuma").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Propriedade do cliente (opcional)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Sítio Sul", substring = true).performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("btn_salvar_demanda").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithTag("overlay_form_demanda").fetchSemanticsNodes().isEmpty()
        }

        // Verifica que o card da demanda na Agenda exibe a propriedade vinculada e limpa o registro criado
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("agenda_lista_demandas")
            .performScrollToNode(hasText("Propriedade: Sítio Sul", substring = true))
        composeTestRule.onNodeWithText("Propriedade: Sítio Sul", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("agenda_lista_demandas")
            .performScrollToNode(hasText("Editar"))
        composeTestRule.onNodeWithText("Editar").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_excluir_demanda_form").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_confirmar_excluir_demanda").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("Propriedade: Sítio Sul", substring = true)
                .fetchSemanticsNodes().isEmpty()
        }
    }
}
