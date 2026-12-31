package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CategoriaDemanda
import com.example.domain.Cliente
import com.example.domain.DadosEspecificosPayload
import com.example.domain.DataSimples
import com.example.domain.Demanda
import com.example.domain.HoraSimples
import com.example.domain.Localidade
import com.example.domain.PrioridadeDemanda
import com.example.domain.RegrasNegocio
import com.example.domain.SeedTipos
import com.example.domain.StatusDemanda
import com.example.domain.SyncStatus
import com.example.domain.TipoCampoExtra
import com.example.domain.TipoDemanda
import com.example.ui.components.ConfirmarExclusaoDemandaDialog
import com.example.ui.theme.AgroAlertRed
import com.example.ui.theme.AgroForest
import com.example.ui.theme.AgroForestContainer
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DemandaFormDialog(
    demandaEdicao: Demanda?,
    tipos: List<TipoDemanda>,
    clientes: List<Cliente>,
    localidades: List<Localidade>,
    ultimoVendedor: String,
    diaSugerido: DataSimples?,
    onDismiss: () -> Unit,
    onCriarClienteRapido: suspend (Cliente, Localidade?) -> Cliente,
    onSalvar: (Demanda, Boolean) -> Unit,
    onExcluir: (Demanda) -> Unit = {},
) {
    val hoje = remember { DataSimples.hoje() }
    val isEdicao = demandaEdicao != null

    val tipoInicial = remember(demandaEdicao, tipos) {
        if (demandaEdicao != null) {
            tipos.firstOrNull { it.id == demandaEdicao.tipoId } ?: tipos.firstOrNull()
        } else {
            tipos.firstOrNull { it.id == SeedTipos.ID_ORCAMENTO } ?: tipos.firstOrNull()
        }
    }

    var categoria by remember { mutableStateOf(demandaEdicao?.categoria ?: tipoInicial?.categoria ?: CategoriaDemanda.EXTERNA) }
    var tipoSelecionadoId by remember { mutableStateOf(tipoInicial?.id ?: SeedTipos.ID_ORCAMENTO) }
    val tipoAtual = remember(tipoSelecionadoId, tipos) {
        tipos.firstOrNull { it.id == tipoSelecionadoId }
            ?: tipos.firstOrNull { it.categoria == categoria }
            ?: tipos.first()
    }

    var clienteSelecionado by remember {
        mutableStateOf(
            demandaEdicao?.clienteId?.let { cid -> clientes.firstOrNull { it.id == cid } }
        )
    }
    var propriedadeSelecionadaId by remember {
        mutableStateOf(demandaEdicao?.propriedadeId)
    }
    var payload by remember {
        mutableStateOf(
            demandaEdicao?.payload ?: DadosEspecificosPayload(
                dataColeta = hoje.formatPtBr(),
                dataPrevistaCobranca = hoje.formatPtBr(),
            )
        )
    }

    var prioridade by remember { mutableStateOf(demandaEdicao?.prioridade ?: PrioridadeDemanda.COMUM) }
    var dataInicioStr by remember { mutableStateOf((demandaEdicao?.dataInicio ?: hoje).formatPtBr()) }
    var prazoFinalStr by remember {
        mutableStateOf((demandaEdicao?.prazoFinalData ?: diaSugerido ?: hoje).formatPtBr())
    }
    var prazoHoraStr by remember { mutableStateOf(demandaEdicao?.prazoFinalHora?.formatPtBr() ?: "") }
    var solicitadaPor by remember { mutableStateOf(demandaEdicao?.solicitadaPor ?: ultimoVendedor) }
    var observacoes by remember { mutableStateOf(demandaEdicao?.observacoes ?: "") }
    var status by remember { mutableStateOf(demandaEdicao?.status ?: StatusDemanda.ABERTA) }
    var lembretesQtd by remember { mutableIntStateOf(demandaEdicao?.lembretesQtd ?: 1) }
    var lembretesIntervaloMin by remember { mutableIntStateOf(demandaEdicao?.lembretesIntervaloMinutos ?: 60) }
    var gerarPosColetaSolo by remember { mutableStateOf(true) }
    var erroValidacao by remember { mutableStateOf<String?>(null) }
    var confirmarExclusao by remember { mutableStateOf(false) }

    val tiposDaCategoria = remember(tipos, categoria) {
        tipos.filter { it.categoria == categoria && it.ativo }
    }
    val atalhosRapidos = remember(tipos) {
        tipos.filter { it.ordemAtalho <= 4 && it.ativo }.sortedBy { it.ordemAtalho }
    }
    val localidadesPorId = remember(localidades) { localidades.associateBy { it.id } }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("overlay_form_demanda"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing
                        .union(WindowInsets.navigationBars)
                        .union(WindowInsets.ime)
                )
                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 36.dp),
        ) {
        val maxAlturaModal = (maxHeight * 0.80f).coerceAtLeast(220.dp)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .heightIn(max = maxAlturaModal)
                .pointerInput(Unit) {
                    detectTapGestures { }
                },
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Cabeçalho fixo
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
                ) {
                    Text(
                        text = if (isEdicao) "Editar Demanda" else "Nova Demanda (Rápida)",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    if (demandaEdicao != null) {
                        IconButton(
                            onClick = { confirmarExclusao = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("btn_excluir_demanda_form"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Excluir demanda",
                                tint = AgroAlertRed,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_fechar_form_demanda"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Fechar formulário")
                    }
                }
                HorizontalDivider()

                // Corpo rolável
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {

                // Atalhos de <15s para tipos mais usados
                if (!isEdicao && atalhosRapidos.isNotEmpty()) {
                    Text(
                        text = "Atalhos de balcão:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        atalhosRapidos.forEach { atalho ->
                            FilterChip(
                                selected = tipoSelecionadoId == atalho.id,
                                onClick = {
                                    categoria = atalho.categoria
                                    tipoSelecionadoId = atalho.id
                                    if (!isEdicao && atalho.id == SeedTipos.ID_ENTREGA) {
                                        lembretesQtd = 2
                                        lembretesIntervaloMin = 1440
                                        if (payload.lembrete01.isBlank() && payload.lembrete02.isBlank()) {
                                            payload = payload.copy(
                                                lembrete01 = "Entregador: confirmar entrega e conferência no local",
                                                lembrete02 = "Superior: acompanhar rota e liberação da entrega",
                                            )
                                        }
                                    }
                                    erroValidacao = null
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(atalho.corHex))
                                    )
                                },
                                label = { Text(atalho.nome) },
                                modifier = Modifier.testTag("atalho_${atalho.id}"),
                            )
                        }
                    }
                }

                // Passo 1: Categoria -> Tipo
                Text("1. Categoria e Tipo", style = MaterialTheme.typography.titleMedium, color = AgroForest)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoriaDemanda.entries.forEach { cat ->
                        FilterChip(
                            selected = categoria == cat,
                            onClick = {
                                categoria = cat
                                val primeiro = tipos.firstOrNull { it.categoria == cat && it.ativo }
                                if (primeiro != null) tipoSelecionadoId = primeiro.id
                                erroValidacao = null
                            },
                            label = { Text(cat.rotulo) },
                            modifier = Modifier.testTag("form_cat_${cat.name}"),
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tiposDaCategoria.forEach { tipo ->
                        FilterChip(
                            selected = tipoAtual.id == tipo.id,
                            onClick = {
                                tipoSelecionadoId = tipo.id
                                if (!isEdicao && tipo.id == SeedTipos.ID_ENTREGA) {
                                    lembretesQtd = 2
                                    lembretesIntervaloMin = 1440
                                    if (payload.lembrete01.isBlank() && payload.lembrete02.isBlank()) {
                                        payload = payload.copy(
                                            lembrete01 = "Entregador: confirmar entrega e conferência no local",
                                            lembrete02 = "Superior: acompanhar rota e liberação da entrega",
                                        )
                                    }
                                }
                                erroValidacao = null
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(tipo.corHex))
                                )
                            },
                            label = { Text(tipo.nome) },
                            modifier = Modifier.testTag("form_tipo_${tipo.id}"),
                        )
                    }
                }

                HorizontalDivider()

                // Passo 2: Campos específicos do tipo
                Text("2. Campos de ${tipoAtual.nome}", style = MaterialTheme.typography.titleMedium, color = AgroForest)
                DemandaCamposEspecificosEditor(
                    tipo = tipoAtual,
                    payload = payload,
                    onPayloadChange = { payload = it },
                    clientes = clientes,
                    localidades = localidades,
                    clienteSelecionado = clienteSelecionado,
                    onSelecionarCliente = { novoCliente ->
                        clienteSelecionado = novoCliente
                        if (novoCliente == null ||
                            novoCliente.propriedadesEfetivas.none { it.id == propriedadeSelecionadaId }
                        ) {
                            propriedadeSelecionadaId = null
                        }
                    },
                    propriedadeSelecionadaId = propriedadeSelecionadaId,
                    onSelecionarPropriedade = { prop ->
                        propriedadeSelecionadaId = prop?.id
                        if (prop != null &&
                            prop.localizacao.isNotBlank() &&
                            payload.localizacao.isBlank() &&
                            (tipoAtual.id == SeedTipos.ID_INADIMPLENCIA || tipoAtual.id == SeedTipos.ID_AVALIACAO_CAMPO)
                        ) {
                            payload = payload.copy(localizacao = prop.localizacao)
                        }
                    },
                    onCriarClienteRapido = onCriarClienteRapido,
                )

                // Card de automação para Análise de Solo a Coletar
                AnimatedVisibility(visible = !isEdicao && tipoAtual.id == SeedTipos.ID_SOLO_COLETAR) {
                    val dataColetaRef = DataSimples.fromBrOrNull(payload.dataColeta) ?: hoje
                    val cronograma = remember(dataColetaRef, hoje) {
                        RegrasNegocio.calcularCronogramaPosColeta(dataColetaRef, hoje)
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AgroForestContainer.copy(alpha = 0.5f)),
                        border = BorderStroke(1.dp, AgroForest),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = AgroForest)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Criar também Análise a Calcular e Recomendação de Adubação",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AgroForest,
                                    )
                                }
                                Switch(
                                    checked = gerarPosColetaSolo,
                                    onCheckedChange = { gerarPosColetaSolo = it },
                                    modifier = Modifier.testTag("switch_automacao_solo"),
                                )
                            }
                            if (gerarPosColetaSolo) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Baseado na coleta ${dataColetaRef.formatPtBr()} (${dataColetaRef.diaSemana.nomePt}): Início em ${cronograma.dataInicio.formatPtBr()} • Prazo final em ${cronograma.prazoFinal.formatPtBr()} (para ambas).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = AgroForest,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Passo 3: Campos comuns
                Text("3. Prazo, Prioridade e Lembretes", style = MaterialTheme.typography.titleMedium, color = AgroForest)

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrioridadeDemanda.entries.forEach { prio ->
                        FilterChip(
                            selected = prioridade == prio,
                            onClick = { prioridade = prio },
                            label = { Text(prio.rotulo) },
                            modifier = Modifier.testTag("form_prio_${prio.name}"),
                        )
                    }
                }

                // Atalhos rápidos de prazo
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "Prazo Hoje" to hoje,
                        "Amanhã" to hoje.plusDays(1),
                        "+3 dias" to hoje.plusDays(3),
                        "+7 dias" to hoje.plusDays(7),
                    ).forEach { (rotulo, dataAlvo) ->
                        OutlinedButton(
                            onClick = { prazoFinalStr = dataAlvo.formatPtBr() },
                            modifier = Modifier.testTag("chip_prazo_$rotulo"),
                        ) {
                            Text(rotulo)
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = dataInicioStr,
                        onValueChange = { dataInicioStr = it },
                        label = { Text("Início") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = prazoFinalStr,
                        onValueChange = { prazoFinalStr = it },
                        label = { Text("Prazo final *") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("campo_prazo_final"),
                    )
                    OutlinedTextField(
                        value = prazoHoraStr,
                        onValueChange = { prazoHoraStr = it },
                        label = { Text("Hora (opc.)") },
                        placeholder = { Text("17:00") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier.weight(0.8f),
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = solicitadaPor,
                        onValueChange = { solicitadaPor = it },
                        label = { Text("Solicitada por") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    if (isEdicao) {
                        // Seletor rápido de status ao editar
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Status", style = MaterialTheme.typography.labelMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusDemanda.entries.forEach { st ->
                                    FilterChip(
                                        selected = status == st,
                                        onClick = { status = st },
                                        label = { Text(st.rotulo) },
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = observacoes,
                    onValueChange = { observacoes = it },
                    label = { Text("Observações (texto livre)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Lembretes regressivos (máx. 5)
                Text(
                    text = "Lembretes regressivos antes do prazo (máx. 5): $lembretesQtd",
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..5).forEach { qtd ->
                        FilterChip(
                            selected = lembretesQtd == qtd,
                            onClick = { lembretesQtd = qtd },
                            label = { Text(if (qtd == 0) "Sem" else "${qtd}x") },
                            modifier = Modifier.testTag("lembrete_qtd_$qtd"),
                        )
                    }
                }
                if (lembretesQtd > 0) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            15 to "15 min",
                            30 to "30 min",
                            60 to "1 hora",
                            120 to "2 horas",
                            1440 to "1 dia",
                            4320 to "3 dias",
                            7200 to "5 dias",
                            10080 to "7 dias",
                        ).forEach { (mins, rotulo) ->
                            FilterChip(
                                selected = lembretesIntervaloMin == mins,
                                onClick = { lembretesIntervaloMin = mins },
                                label = { Text("a cada $rotulo") },
                                modifier = Modifier.testTag("lembrete_intervalo_$mins"),
                            )
                        }
                    }
                }

                if (erroValidacao != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = erroValidacao.orEmpty(),
                            color = AgroAlertRed,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
                }

                // Rodapé fixo sempre visível acima dos botões do dispositivo
                HorizontalDivider()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = {
                            val erro = validarFormularioDemanda(
                                tipo = tipoAtual,
                                clienteSelecionado = clienteSelecionado,
                                payload = payload,
                                dataInicioStr = dataInicioStr,
                                prazoFinalStr = prazoFinalStr,
                                prazoHoraStr = prazoHoraStr,
                            )
                            if (erro != null) {
                                erroValidacao = erro
                            } else {
                                val dataIni = DataSimples.fromBrOrNull(dataInicioStr) ?: hoje
                                val dataFim = DataSimples.fromBrOrNull(prazoFinalStr) ?: hoje
                                val horaFim = HoraSimples.parseOrNull(prazoHoraStr)
                                val produtosLimpos = payload.produtos.filter { it.item.isNotBlank() }
                                val culturasLimpas = payload.culturasEspacamentos
                                    .filter { it.cultura.isNotBlank() }
                                    .map { it.copy(espacamentoMetros = RegrasNegocio.formatarEspacamentoOuManter(it.espacamentoMetros)) }

                                val propSelecionada = clienteSelecionado?.propriedadesEfetivas
                                    ?.firstOrNull { it.id == propriedadeSelecionadaId }
                                val propNomeCache = propSelecionada?.let { prop ->
                                    prop.nome.trim()
                                        .ifBlank { prop.resolverLocalidadeTexto(localidadesPorId) }
                                        .ifBlank { prop.localizacao.trim() }
                                }?.takeIf { it.isNotBlank() }

                                val demandaFinal = Demanda(
                                    id = demandaEdicao?.id ?: UUID.randomUUID().toString(),
                                    categoria = categoria,
                                    tipoId = tipoAtual.id,
                                    clienteId = clienteSelecionado?.id,
                                    clienteNomeCache = clienteSelecionado?.nome,
                                    propriedadeId = propSelecionada?.id,
                                    propriedadeNomeCache = propNomeCache,
                                    prioridade = prioridade,
                                    dataInclusao = demandaEdicao?.dataInclusao ?: System.currentTimeMillis(),
                                    dataInicio = dataIni,
                                    prazoFinalData = dataFim,
                                    prazoFinalHora = horaFim,
                                    solicitadaPor = solicitadaPor.trim().ifBlank { "Balcão" },
                                    observacoes = observacoes.trim(),
                                    status = status,
                                    lembretesQtd = lembretesQtd.coerceIn(0, 5),
                                    lembretesIntervaloMinutos = lembretesIntervaloMin,
                                    payload = payload.copy(
                                        produtos = produtosLimpos,
                                        culturasEspacamentos = culturasLimpas,
                                    ),
                                    googleEventId = demandaEdicao?.googleEventId,
                                    syncStatus = SyncStatus.PENDENTE,
                                    updatedAt = System.currentTimeMillis(),
                                )
                                onSalvar(
                                    demandaFinal,
                                    !isEdicao && tipoAtual.id == SeedTipos.ID_SOLO_COLETAR && gerarPosColetaSolo,
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("btn_salvar_demanda"),
                    ) {
                        Text(if (isEdicao) "Salvar alterações" else "Salvar Demanda")
                    }
                }
            }
        }
        }
    }

    if (confirmarExclusao && demandaEdicao != null) {
        ConfirmarExclusaoDemandaDialog(
            nomeTipo = tipoAtual.nome,
            clienteNome = demandaEdicao.clienteNomeCache,
            onDismiss = { confirmarExclusao = false },
            onConfirmar = {
                confirmarExclusao = false
                onExcluir(demandaEdicao)
            },
        )
    }
}

private fun validarFormularioDemanda(
    tipo: TipoDemanda,
    clienteSelecionado: Cliente?,
    payload: DadosEspecificosPayload,
    dataInicioStr: String,
    prazoFinalStr: String,
    prazoHoraStr: String,
): String? {
    if (DataSimples.fromBrOrNull(dataInicioStr) == null) return "Data de início inválida (use DD/MM/AAAA)."
    if (DataSimples.fromBrOrNull(prazoFinalStr) == null) return "Prazo final inválido (use DD/MM/AAAA)."
    if (prazoHoraStr.isNotBlank() && HoraSimples.parseOrNull(prazoHoraStr) == null) {
        return "Hora do prazo inválida (use HH:MM, ex: 17:00)."
    }

    val precisaCliente = tipo.esquemaCampos.any { it.tipoDado == TipoCampoExtra.CLIENTE && it.obrigatorio }
    if (precisaCliente && clienteSelecionado == null) {
        return "Selecione ou crie a ficha do cliente."
    }

    if (!tipo.isPredefinido) {
        tipo.esquemaCampos.filter { it.obrigatorio && it.tipoDado != TipoCampoExtra.CLIENTE }.forEach { campo ->
            if (payload.extrasCustomizados[campo.chave].isNullOrBlank()) {
                return "Preencha o campo obrigatório \"${campo.rotulo}\"."
            }
        }
        return null
    }

    return when (tipo.id) {
        SeedTipos.ID_BALCAO, SeedTipos.ID_ESTOQUE, SeedTipos.ID_DIGITAL ->
            if (payload.descricaoTarefa.isBlank()) "Descreva a tarefa interna." else null
        SeedTipos.ID_NOTA_FATURAR -> when {
            payload.produtos.none { it.item.isNotBlank() && it.quantidade.isNotBlank() } ->
                "Adicione pelo menos 1 produto com quantidade."
            !RegrasNegocio.validarCondicaoPagamento(payload.condicaoPagamento) ->
                "Condição de pagamento deve ter exatamente 3 dígitos (ex: 030)."
            else -> null
        }
        SeedTipos.ID_ASSINATURA ->
            if (payload.numeroOrcamento.isBlank()) "Informe o nº do orçamento." else null
        SeedTipos.ID_INADIMPLENCIA -> when {
            !RegrasNegocio.validarLocalizacao(payload.localizacao) ->
                "Informe uma localização válida (link do Google Maps ou coordenadas lat, lng)."
            DataSimples.fromBrOrNull(payload.dataPrevistaCobranca) == null ->
                "Informe uma data prevista de cobrança válida (DD/MM/AAAA)."
            else -> null
        }
        SeedTipos.ID_SOLO_COLETAR, SeedTipos.ID_SOLO_CALCULAR, SeedTipos.ID_ADUBACAO -> when {
            (payload.numeroAmostras ?: 0) <= 0 -> "Informe um número válido de amostras."
            DataSimples.fromBrOrNull(payload.dataColeta) == null ->
                "Informe uma data da coleta válida (DD/MM/AAAA)."
            payload.culturasEspacamentos.none { it.cultura.isNotBlank() } ->
                "Informe ao menos uma cultura."
            payload.culturasEspacamentos.any {
                it.cultura.isNotBlank() && !RegrasNegocio.validarEspacamento(it.espacamentoMetros)
            } -> "Espaçamento deve seguir o formato _,__ x _,__ em metros (ex: 3,50 x 1,20)."
            else -> null
        }
        SeedTipos.ID_PULVERIZACAO ->
            if (payload.cultura.isBlank()) "Informe a cultura para recomendação de pulverização." else null
        SeedTipos.ID_AVALIACAO_CAMPO -> when {
            !RegrasNegocio.validarLocalizacao(payload.localizacao) ->
                "Informe uma localização válida (link do Maps ou coordenadas)."
            payload.situacaoDescrita.isBlank() -> "Descreva a situação observada a campo."
            payload.acompanhanteAnalise.isBlank() -> "Informe o acompanhante da análise."
            else -> null
        }
        else -> null
    }
}
