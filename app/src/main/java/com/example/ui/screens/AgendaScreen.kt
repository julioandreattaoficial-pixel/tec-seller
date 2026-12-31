package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BoundedModalDialog
import com.example.domain.DataSimples
import com.example.domain.Demanda
import com.example.domain.HoraSimples
import com.example.domain.LembreteProgramado
import com.example.domain.ModoCalendario
import com.example.domain.ModoOrdenacao
import com.example.domain.RegrasNegocio
import com.example.domain.StatusDemanda
import com.example.domain.TipoDemanda
import com.example.ui.FiltroStatusAgenda
import com.example.ui.TecSellerUiState
import com.example.ui.components.BadgePrioridade
import com.example.ui.components.ConfirmarExclusaoDemandaDialog
import com.example.ui.components.DemandaCard
import com.example.ui.components.IndicadorTipoAcessivel
import com.example.ui.theme.AgroAlertRed
import com.example.ui.theme.AgroAlertRedBg
import com.example.ui.theme.AgroForest
import com.example.ui.theme.AgroForestContainer
import com.example.ui.theme.AgroHarvestAmber
import com.example.ui.theme.AgroHarvestContainer
import com.example.ui.theme.AgroOnHarvestContainer
import com.example.ui.theme.JetBrainsMonoFamily

private val CABECALHOS_DIAS = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
private val ShapeDiaCelula = RoundedCornerShape(8.dp)
private val ShapeBarraDia = RoundedCornerShape(2.dp)

@Composable
fun AgendaScreen(
    state: TecSellerUiState,
    isWideLayout: Boolean,
    onAlternarModoCalendario: (ModoCalendario) -> Unit,
    onNavegarPeriodo: (Int) -> Unit,
    onIrParaHoje: () -> Unit,
    onSelecionarDia: (DataSimples?) -> Unit,
    onAlternarModoOrdenacao: (ModoOrdenacao) -> Unit,
    onSetFiltroStatus: (FiltroStatusAgenda) -> Unit,
    onSetTermoBusca: (String) -> Unit,
    onNovaDemanda: () -> Unit,
    onEditarDemanda: (Demanda) -> Unit,
    onConcluirDemanda: (Demanda) -> Unit,
    onCancelarDemanda: (Demanda) -> Unit,
    onExcluirDemanda: (Demanda) -> Unit,
    onAbrirAgendaIntent: (Demanda) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hoje = state.hojeReferencia
    val agoraHora = state.agoraReferencia

    var diaPopup by remember { mutableStateOf<DataSimples?>(null) }

    val lembretesPorDia = state.lembretesPorDia
    val tiposPorDia = state.tiposPorDia

    val diasDoPeriodo = remember(state.filters.modoCalendario, state.filters.mesVisivel, state.filters.semanaReferencia) {
        if (state.filters.modoCalendario == ModoCalendario.SEMANAL) {
            val seg = state.filters.semanaReferencia.segundaDaSemana()
            (0..6).map { seg.plusDays(it) }
        } else {
            val primeiro = state.filters.mesVisivel.inicioDoMes()
            val totalDias = primeiro.diasNoMes()
            (0 until totalDias).map { primeiro.plusDays(it) }
        }
    }

    val tiposLegenda = remember(diasDoPeriodo, tiposPorDia) {
        diasDoPeriodo
            .flatMap { tiposPorDia[it].orEmpty() }
            .distinctBy { it.id }
    }

    val aoTocarDia: (DataSimples) -> Unit = remember {
        { dia -> diaPopup = dia }
    }

    if (isWideLayout) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.44f)
                    .fillMaxHeight(),
            ) {
                CalendarioPanel(
                    state = state,
                    hoje = hoje,
                    tiposPorDia = tiposPorDia,
                    lembretesPorDia = lembretesPorDia,
                    tiposLegenda = tiposLegenda,
                    onAlternarModoCalendario = onAlternarModoCalendario,
                    onNavegarPeriodo = onNavegarPeriodo,
                    onIrParaHoje = onIrParaHoje,
                    onTocarDia = aoTocarDia,
                )
            }
            Column(
                modifier = Modifier
                    .weight(0.56f)
                    .fillMaxHeight(),
            ) {
                ListaDemandasPanel(
                    state = state,
                    hoje = hoje,
                    agoraHora = agoraHora,
                    incluirCalendarioNoTopo = false,
                    onLimparDia = { onSelecionarDia(null) },
                    onAlternarModoOrdenacao = onAlternarModoOrdenacao,
                    onSetFiltroStatus = onSetFiltroStatus,
                    onSetTermoBusca = onSetTermoBusca,
                    onNovaDemanda = onNovaDemanda,
                    onEditarDemanda = onEditarDemanda,
                    onConcluirDemanda = onConcluirDemanda,
                    onCancelarDemanda = onCancelarDemanda,
                    onExcluirDemanda = onExcluirDemanda,
                    onAbrirAgendaIntent = onAbrirAgendaIntent,
                    calendarioSlot = {},
                )
            }
        }
    } else {
        ListaDemandasPanel(
            state = state,
            hoje = hoje,
            agoraHora = agoraHora,
            incluirCalendarioNoTopo = true,
            onLimparDia = { onSelecionarDia(null) },
            onAlternarModoOrdenacao = onAlternarModoOrdenacao,
            onSetFiltroStatus = onSetFiltroStatus,
            onSetTermoBusca = onSetTermoBusca,
            onNovaDemanda = onNovaDemanda,
            onEditarDemanda = onEditarDemanda,
            onConcluirDemanda = onConcluirDemanda,
            onCancelarDemanda = onCancelarDemanda,
            onExcluirDemanda = onExcluirDemanda,
            onAbrirAgendaIntent = onAbrirAgendaIntent,
            calendarioSlot = {
                CalendarioPanel(
                    state = state,
                    hoje = hoje,
                    tiposPorDia = tiposPorDia,
                    lembretesPorDia = lembretesPorDia,
                    tiposLegenda = tiposLegenda,
                    onAlternarModoCalendario = onAlternarModoCalendario,
                    onNavegarPeriodo = onNavegarPeriodo,
                    onIrParaHoje = onIrParaHoje,
                    onTocarDia = aoTocarDia,
                )
            },
            modifier = modifier.fillMaxSize(),
        )
    }

    val diaAtivoPopup = diaPopup
    if (diaAtivoPopup != null) {
        val demandasDoDia = remember(state.demandas, diaAtivoPopup) {
            state.demandas
                .filter { it.prazoFinalData == diaAtivoPopup }
                .sortedBy { it.prioridade.peso }
        }
        val lembretesDoDia = remember(lembretesPorDia, diaAtivoPopup) {
            lembretesPorDia[diaAtivoPopup].orEmpty().sortedBy { it.horaLembrete }
        }
        val ocultarSensiveis = state.prefs.pinAtivo && state.prefs.protegerClientesEInadimplencia && !state.acessoDesbloqueado

        DiaResumoDialog(
            dia = diaAtivoPopup,
            demandasDoDia = demandasDoDia,
            lembretesDoDia = lembretesDoDia,
            tiposPorId = state.tiposPorId,
            ocultarDadosSensiveis = ocultarSensiveis,
            onDismiss = { diaPopup = null },
            onFiltrarAgendaNoDia = {
                if (state.filters.diaSelecionado != diaAtivoPopup) {
                    onSelecionarDia(diaAtivoPopup)
                }
                diaPopup = null
            },
            onNovaDemandaNoDia = {
                if (state.filters.diaSelecionado != diaAtivoPopup) {
                    onSelecionarDia(diaAtivoPopup)
                }
                diaPopup = null
                onNovaDemanda()
            },
            onEditarDemanda = { d ->
                diaPopup = null
                onEditarDemanda(d)
            },
            onConcluirDemanda = onConcluirDemanda,
            onExcluirDemanda = onExcluirDemanda,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarioPanel(
    state: TecSellerUiState,
    hoje: DataSimples,
    tiposPorDia: Map<DataSimples, List<TipoDemanda>>,
    lembretesPorDia: Map<DataSimples, List<LembreteProgramado>>,
    tiposLegenda: List<TipoDemanda>,
    onAlternarModoCalendario: (ModoCalendario) -> Unit,
    onNavegarPeriodo: (Int) -> Unit,
    onIrParaHoje: () -> Unit,
    onTocarDia: (DataSimples) -> Unit,
) {
    val filters = state.filters
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("row_cal_modo_chips"),
                ) {
                    ModoCalendario.entries.forEach { modo ->
                        FilterChip(
                            selected = filters.modoCalendario == modo,
                            onClick = { onAlternarModoCalendario(modo) },
                            label = { Text(modo.rotulo) },
                            modifier = Modifier.testTag("chip_cal_${modo.name}"),
                        )
                    }
                }

                TextButton(
                    onClick = onIrParaHoje,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_cal_hoje"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Today,
                        contentDescription = "Ir para hoje",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Hoje")
                }
            }

            Spacer(Modifier.height(4.dp))

            val tituloPeriodo = if (filters.modoCalendario == ModoCalendario.MENSAL) {
                filters.mesVisivel.formatMesAnoPtBr()
            } else {
                val seg = filters.semanaReferencia.segundaDaSemana()
                "${seg.formatDiaMes()} - ${seg.plusDays(6).formatDiaMes()}"
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("row_cal_periodo_selector"),
            ) {
                IconButton(
                    onClick = { onNavegarPeriodo(-1) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_cal_prev"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Período anterior")
                }
                Text(
                    text = tituloPeriodo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("txt_cal_periodo"),
                )
                IconButton(
                    onClick = { onNavegarPeriodo(1) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_cal_next"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Próximo período")
                }
            }

            Spacer(Modifier.height(6.dp))

            // Cabeçalho Seg .. Dom
            Row(modifier = Modifier.fillMaxWidth()) {
                CABECALHOS_DIAS.forEach { nome ->
                    Text(
                        text = nome,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            if (filters.modoCalendario == ModoCalendario.SEMANAL) {
                val seg = filters.semanaReferencia.segundaDaSemana()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    (0..6).forEach { offset ->
                        val dia = seg.plusDays(offset)
                        DiaCelula(
                            dia = dia,
                            pertenceAoMes = true,
                            isHoje = dia == hoje,
                            isSelecionado = dia == filters.diaSelecionado,
                            tiposAbertos = tiposPorDia[dia].orEmpty(),
                            qtdLembretes = lembretesPorDia[dia].orEmpty().size,
                            onClick = { onTocarDia(dia) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                val primeiroDia = filters.mesVisivel.inicioDoMes()
                val leadingEmpty = primeiroDia.diaSemana.numeroIso - 1
                val totalDias = primeiroDia.diasNoMes()
                val totalCelulas = ((leadingEmpty + totalDias + 6) / 7) * 7
                val semanas = totalCelulas / 7

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (sem in 0 until semanas) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            for (col in 0..6) {
                                val idx = sem * 7 + col
                                val diaNum = idx - leadingEmpty + 1
                                if (diaNum in 1..totalDias) {
                                    val dia = DataSimples(primeiroDia.ano, primeiroDia.mes, diaNum)
                                    DiaCelula(
                                        dia = dia,
                                        pertenceAoMes = true,
                                        isHoje = dia == hoje,
                                        isSelecionado = dia == filters.diaSelecionado,
                                        tiposAbertos = tiposPorDia[dia].orEmpty(),
                                        qtdLembretes = lembretesPorDia[dia].orEmpty().size,
                                        onClick = { onTocarDia(dia) },
                                        modifier = Modifier.weight(1f),
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).height(52.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Legenda do período (toque no dia para ver resumo):",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(AgroHarvestContainer)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(AgroHarvestAmber)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Pontinhos = Lembrete ativo",
                        style = MaterialTheme.typography.labelSmall,
                        color = AgroOnHarvestContainer,
                    )
                }
                tiposLegenda.forEach { tipo ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(tipo.corHex))
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${tipo.sigla} · ${tipo.nome}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiaCelula(
    dia: DataSimples,
    pertenceAoMes: Boolean,
    isHoje: Boolean,
    isSelecionado: Boolean,
    tiposAbertos: List<TipoDemanda>,
    qtdLembretes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = when {
        isSelecionado -> AgroForestContainer
        isHoje -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.background.copy(alpha = 0.65f)
    }
    val borda = when {
        isSelecionado -> BorderStroke(2.dp, AgroForest)
        isHoje -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
        else -> BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    val desc = buildString {
        append("Dia ${dia.formatPtBr()}")
        if (tiposAbertos.isNotEmpty()) append(", ${tiposAbertos.size} tipos com demanda aberta")
        if (qtdLembretes > 0) append(", $qtdLembretes lembretes")
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .height(54.dp)
            .clip(ShapeDiaCelula)
            .background(bg)
            .border(borda, ShapeDiaCelula)
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = desc }
            .testTag("cal_day_${dia.toIsoString()}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        ) {
            Text(
                text = dia.dia.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isHoje || isSelecionado) FontWeight.Bold else FontWeight.Medium,
                color = if (pertenceAoMes) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
            )
            if (qtdLembretes > 0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("cal_dots_${dia.toIsoString()}"),
                ) {
                    repeat(qtdLembretes.coerceAtMost(3)) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(AgroHarvestAmber)
                        )
                    }
                }
            }
        }

        // Até 4 barras coloridas finas + "+N"
        if (tiposAbertos.isNotEmpty()) {
            val visiveis = tiposAbertos.take(4)
            val excedente = (tiposAbertos.size - 4).coerceAtLeast(0)
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    visiveis.forEach { tipo ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(ShapeBarraDia)
                                .background(Color(tipo.corHex))
                        )
                    }
                }
                if (excedente > 0) {
                    Text(
                        text = "+$excedente",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        } else {
            Spacer(Modifier.height(4.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListaDemandasPanel(
    state: TecSellerUiState,
    hoje: DataSimples,
    agoraHora: HoraSimples,
    incluirCalendarioNoTopo: Boolean,
    onLimparDia: () -> Unit,
    onAlternarModoOrdenacao: (ModoOrdenacao) -> Unit,
    onSetFiltroStatus: (FiltroStatusAgenda) -> Unit,
    onSetTermoBusca: (String) -> Unit,
    onNovaDemanda: () -> Unit,
    onEditarDemanda: (Demanda) -> Unit,
    onConcluirDemanda: (Demanda) -> Unit,
    onCancelarDemanda: (Demanda) -> Unit,
    onExcluirDemanda: (Demanda) -> Unit,
    onAbrirAgendaIntent: (Demanda) -> Unit,
    calendarioSlot: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ordenacao = state.filters.modoOrdenacao
    val res = state.ordenacaoResultado
    val ocultarSensiveis = state.prefs.pinAtivo && state.prefs.protegerClientesEInadimplencia && !state.acessoDesbloqueado

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.testTag("agenda_lista_demandas"),
    ) {
        if (incluirCalendarioNoTopo) {
            item(key = "calendario") {
                calendarioSlot()
            }
        }

        // Controles de busca, filtro de status e ordenação
        item(key = "controles_lista") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.filters.termoBusca,
                    onValueChange = onSetTermoBusca,
                    placeholder = { Text("Buscar por cliente, tipo, observação...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.filters.termoBusca.isNotEmpty()) {
                            IconButton(onClick = { onSetTermoBusca("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Limpar busca")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_busca_demandas"),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ModoOrdenacao.entries.forEach { modo ->
                        FilterChip(
                            selected = ordenacao == modo,
                            onClick = { onAlternarModoOrdenacao(modo) },
                            label = { Text(modo.rotulo) },
                            modifier = Modifier.testTag("chip_ord_${modo.name}"),
                        )
                    }
                    FiltroStatusAgenda.entries.forEach { filtro ->
                        FilterChip(
                            selected = state.filters.filtroStatus == filtro,
                            onClick = { onSetFiltroStatus(filtro) },
                            label = { Text(filtro.rotulo) },
                            modifier = Modifier.testTag("chip_status_${filtro.name}"),
                        )
                    }
                }

                val diaSel = state.filters.diaSelecionado
                if (diaSel != null) {
                    Surface(
                        color = AgroForestContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "Filtrando prazo em ${diaSel.formatPtBr()} (${diaSel.diaSemana.nomePt})",
                                style = MaterialTheme.typography.labelLarge,
                                color = AgroForest,
                            )
                            TextButton(
                                onClick = onLimparDia,
                                modifier = Modifier.testTag("btn_limpar_filtro_dia"),
                            ) {
                                Text("Mostrar todos")
                            }
                        }
                    }
                }
            }
        }

        // Seção fixa de Atrasadas no topo (em ambas as ordenações)
        if (res.atrasadas.isNotEmpty()) {
            item(key = "header_atrasadas") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AgroAlertRedBg)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = AgroAlertRed,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Atrasadas (${res.atrasadas.size}) — Prioridade Máxima",
                        style = MaterialTheme.typography.titleMedium,
                        color = AgroAlertRed,
                    )
                }
            }
            items(res.atrasadas, key = { "atr_${it.id}" }) { demanda ->
                DemandaCard(
                    demanda = demanda,
                    tipo = state.tiposPorId[demanda.tipoId],
                    atrasada = true,
                    ocultarDadosSensiveis = ocultarSensiveis,
                    onEditar = { onEditarDemanda(demanda) },
                    onConcluir = { onConcluirDemanda(demanda) },
                    onCancelar = { onCancelarDemanda(demanda) },
                    onExcluir = { onExcluirDemanda(demanda) },
                    onAbrirAgendaIntent = { onAbrirAgendaIntent(demanda) },
                    modifier = Modifier.animateItem(),
                )
            }
        }

        val temDemandasNormais = if (ordenacao == ModoOrdenacao.CRONOLOGICA) {
            res.cronologicas.isNotEmpty()
        } else {
            res.gruposPorSemana.isNotEmpty()
        }

        if (!temDemandasNormais && res.atrasadas.isEmpty()) {
            item(key = "estado_vazio") {
                EmptyAgendaCard(
                    diaSelecionado = state.filters.diaSelecionado,
                    onNovaDemanda = onNovaDemanda,
                )
            }
        } else if (ordenacao == ModoOrdenacao.CRONOLOGICA) {
            if (res.cronologicas.isNotEmpty()) {
                item(key = "header_crono") {
                    Text(
                        text = "Próximos prazos (${res.cronologicas.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            items(res.cronologicas, key = { "crono_${it.id}" }) { demanda ->
                DemandaCard(
                    demanda = demanda,
                    tipo = state.tiposPorId[demanda.tipoId],
                    atrasada = RegrasNegocio.estaAtrasada(demanda, hoje, agoraHora),
                    ocultarDadosSensiveis = ocultarSensiveis,
                    onEditar = { onEditarDemanda(demanda) },
                    onConcluir = { onConcluirDemanda(demanda) },
                    onCancelar = { onCancelarDemanda(demanda) },
                    onExcluir = { onExcluirDemanda(demanda) },
                    onAbrirAgendaIntent = { onAbrirAgendaIntent(demanda) },
                    modifier = Modifier.animateItem(),
                )
            }
        } else {
            res.gruposPorSemana.forEach { grupo ->
                item(key = "sem_${grupo.inicioSemana.toIsoString()}") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    ) {
                        Text(
                            text = "Semana ${grupo.inicioSemana.formatDiaMes()} a ${grupo.fimSemana.formatDiaMes()} (Urgente → Comum → Trivial)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
                items(grupo.demandas, key = { "urg_${it.id}" }) { demanda ->
                    DemandaCard(
                        demanda = demanda,
                        tipo = state.tiposPorId[demanda.tipoId],
                        atrasada = RegrasNegocio.estaAtrasada(demanda, hoje, agoraHora),
                        ocultarDadosSensiveis = ocultarSensiveis,
                        onEditar = { onEditarDemanda(demanda) },
                        onConcluir = { onConcluirDemanda(demanda) },
                        onCancelar = { onCancelarDemanda(demanda) },
                        onExcluir = { onExcluirDemanda(demanda) },
                        onAbrirAgendaIntent = { onAbrirAgendaIntent(demanda) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyAgendaCard(
    diaSelecionado: DataSimples?,
    onNovaDemanda: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 20.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_agro_banner),
                contentDescription = "Ilustração lavoura agropecuária Tec. Seller",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = if (diaSelecionado != null) {
                    "Nenhuma demanda para ${diaSelecionado.formatPtBr()}"
                } else {
                    "Balcão em dia! Nenhuma demanda aberta."
                },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Registre orçamentos, entregas, cobranças ou análises de solo em menos de 15 segundos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onNovaDemanda,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_empty_nova_demanda"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Registrar Demanda")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiaResumoDialog(
    dia: DataSimples,
    demandasDoDia: List<Demanda>,
    lembretesDoDia: List<LembreteProgramado>,
    tiposPorId: Map<String, TipoDemanda>,
    ocultarDadosSensiveis: Boolean,
    onDismiss: () -> Unit,
    onFiltrarAgendaNoDia: () -> Unit,
    onNovaDemandaNoDia: () -> Unit,
    onEditarDemanda: (Demanda) -> Unit,
    onConcluirDemanda: (Demanda) -> Unit,
    onExcluirDemanda: (Demanda) -> Unit,
) {
    var demandaParaExcluir by remember { mutableStateOf<Demanda?>(null) }

    BoundedModalDialog(
        onDismissRequest = onDismiss,
        maxWidth = 560.dp,
        modifier = Modifier.testTag("dialog_resumo_dia"),
        header = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Resumo de ${dia.formatPtBr()}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = dia.diaSemana.nomePt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Fechar resumo do dia")
                }
            }
        },
        footer = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                OutlinedButton(
                    onClick = onFiltrarAgendaNoDia,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                    Text("Filtrar lista")
                }
                Button(
                    onClick = onNovaDemandaNoDia,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Nova aqui")
                }
            }
        },
    ) {

                Text(
                    text = "Tarefas / Demandas com prazo (${demandasDoDia.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = AgroForest,
                )
                if (demandasDoDia.isEmpty()) {
                    Text(
                        text = "Nenhuma tarefa com prazo final nesta data.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    demandasDoDia.forEach { demanda ->
                        val tipo = tiposPorId[demanda.tipoId]
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(12.dp),
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    IndicadorTipoAcessivel(
                                        tipo = tipo,
                                        modifier = Modifier.align(Alignment.CenterVertically),
                                    )
                                    Box(Modifier.align(Alignment.CenterVertically)) {
                                        BadgePrioridade(demanda.prioridade)
                                    }
                                }
                                val clienteNome = if (ocultarDadosSensiveis && !demanda.clienteNomeCache.isNullOrBlank()) {
                                    "Cliente protegido (LGPD)"
                                } else {
                                    demanda.clienteNomeCache
                                }
                                if (!clienteNome.isNullOrBlank()) {
                                    Text(clienteNome, style = MaterialTheme.typography.titleMedium)
                                }
                                if (demanda.payload.descricaoTarefa.isNotBlank()) {
                                    Text(demanda.payload.descricaoTarefa, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (demanda.payload.lembrete01.isNotBlank()) {
                                    Text("Entregador: ${demanda.payload.lembrete01}", style = MaterialTheme.typography.bodyMedium)
                                }
                                if (demanda.payload.lembrete02.isNotBlank()) {
                                    Text("Superior: ${demanda.payload.lembrete02}", style = MaterialTheme.typography.bodyMedium)
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (demanda.status == StatusDemanda.ABERTA) {
                                        TextButton(onClick = { onConcluirDemanda(demanda) }) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Concluir")
                                        }
                                    }
                                    TextButton(onClick = { onEditarDemanda(demanda) }) {
                                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Abrir / Editar")
                                    }
                                    TextButton(
                                        onClick = { demandaParaExcluir = demanda },
                                        modifier = Modifier.testTag("btn_excluir_popup_${demanda.id}"),
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = null, tint = AgroAlertRed, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Excluir", color = AgroAlertRed)
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = AgroHarvestAmber)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Lembretes neste dia (${lembretesDoDia.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = AgroOnHarvestContainer,
                    )
                }
                if (lembretesDoDia.isEmpty()) {
                    Text(
                        text = "Nenhum lembrete agendado para esta data.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    lembretesDoDia.forEach { lemb ->
                        val tipo = tiposPorId[lemb.demanda.tipoId]
                        Surface(
                            color = AgroHarvestContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AgroHarvestAmber),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(10.dp),
                            ) {
                                Text(
                                    text = "${lemb.horaLembrete.formatPtBr()} • ${RegrasNegocio.formatarAntecedenciaPtBr(lemb.antecedenciaMinutos)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = AgroOnHarvestContainer,
                                )
                                Text(
                                    text = "${tipo?.nome ?: "Demanda"}" +
                                        (lemb.demanda.clienteNomeCache?.takeIf { it.isNotBlank() && !ocultarDadosSensiveis }
                                            ?.let { " — $it" } ?: ""),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (lemb.demanda.payload.lembrete01.isNotBlank()) {
                                    Text("Entregador: ${lemb.demanda.payload.lembrete01}", style = MaterialTheme.typography.bodyMedium)
                                }
                                if (lemb.demanda.payload.lembrete02.isNotBlank()) {
                                    Text("Superior: ${lemb.demanda.payload.lembrete02}", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
    }

    val pendenteExclusao = demandaParaExcluir
    if (pendenteExclusao != null) {
        ConfirmarExclusaoDemandaDialog(
            nomeTipo = tiposPorId[pendenteExclusao.tipoId]?.nome ?: "Demanda",
            clienteNome = if (ocultarDadosSensiveis) null else pendenteExclusao.clienteNomeCache,
            onDismiss = { demandaParaExcluir = null },
            onConfirmar = {
                demandaParaExcluir = null
                onExcluirDemanda(pendenteExclusao)
            },
        )
    }
}

