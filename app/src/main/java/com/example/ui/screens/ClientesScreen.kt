package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.Cliente
import com.example.domain.Demanda
import com.example.domain.EventoTimelineCliente
import com.example.domain.Localidade
import com.example.domain.PropriedadeCliente
import com.example.domain.RegrasNegocio
import com.example.domain.StatusDemanda
import com.example.domain.TabelaSalva
import com.example.ui.TecSellerUiState
import com.example.ui.components.BoundedModalDialog
import com.example.ui.components.ConfirmarExclusaoClienteDialog
import com.example.ui.components.IndicadorTipoAcessivel
import com.example.ui.components.LgpdLockView
import com.example.ui.components.LocalidadeSelectorField
import com.example.ui.components.WhatsAppIconButton
import com.example.ui.theme.AgroAlertRed
import com.example.ui.theme.AgroForest
import com.example.ui.theme.AgroForestContainer
import java.util.UUID

@Composable
fun ClientesScreen(
    state: TecSellerUiState,
    isWideLayout: Boolean,
    onBuscaClientesChange: (String) -> Unit,
    onSelecionarFiltroLocalidade: (String?) -> Unit,
    onDesbloquearPin: (String) -> Boolean,
    onSalvarCliente: (Cliente, Localidade?, Map<String, Localidade>) -> Unit,
    onExcluirCliente: (Cliente) -> Unit,
    onSalvarEventoTimeline: (EventoTimelineCliente) -> Unit,
    onExcluirEventoTimeline: (EventoTimelineCliente) -> Unit,
    onSalvarTabelaModelo: (TabelaSalva) -> Unit,
    onEditarDemanda: (Demanda) -> Unit,
    onConcluirDemanda: (Demanda) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.prefs.pinAtivo && state.prefs.protegerClientesEInadimplencia && !state.acessoDesbloqueado) {
        LgpdLockView(onDesbloquear = onDesbloquearPin, modifier = modifier)
        return
    }

    val busca = state.filters.termoBuscaClientes
    val filtroLocalidadeId = state.filters.filtroLocalidadeClientesId
    val clientesFiltrados = state.clientesFiltrados

    var clienteSelecionadoId by remember { mutableStateOf<String?>(null) }
    var clienteEmEdicao by remember { mutableStateOf<Cliente?>(null) }
    var mostrarDialogNovo by remember { mutableStateOf(false) }
    var clienteParaExcluir by remember { mutableStateOf<Cliente?>(null) }

    val clienteSelecionado = remember(clienteSelecionadoId, state.clientes) {
        state.clientes.firstOrNull { it.id == clienteSelecionadoId }
    }

    if (!isWideLayout && clienteSelecionado != null) {
        BackHandler { clienteSelecionadoId = null }
    }

    if (isWideLayout) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
        ) {
            Column(modifier = Modifier.weight(0.42f).fillMaxHeight()) {
                ClientesListaPanel(
                    clientes = clientesFiltrados,
                    todosClientesCount = state.clientes.size,
                    localidades = state.localidades,
                    localidadesPorId = state.localidadesPorId,
                    filtroLocalidadeId = filtroLocalidadeId,
                    onSelecionarFiltroLocalidade = onSelecionarFiltroLocalidade,
                    abertasPorCliente = state.abertasPorCliente,
                    busca = busca,
                    onBuscaChange = onBuscaClientesChange,
                    selecionadoId = clienteSelecionado?.id,
                    onSelecionar = { clienteSelecionadoId = it.id },
                    onNovoCliente = {
                        clienteEmEdicao = null
                        mostrarDialogNovo = true
                    },
                    onSolicitarExclusao = { clienteParaExcluir = it },
                    onFeedback = onFeedback,
                )
            }
            Column(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                if (clienteSelecionado != null) {
                    ClienteDetalhePanel(
                        cliente = clienteSelecionado,
                        state = state,
                        exibirVoltar = false,
                        onVoltar = {},
                        onEditarFicha = {
                            clienteEmEdicao = clienteSelecionado
                            mostrarDialogNovo = true
                        },
                        onSolicitarExclusao = { clienteParaExcluir = clienteSelecionado },
                        onSalvarEventoTimeline = onSalvarEventoTimeline,
                        onExcluirEventoTimeline = onExcluirEventoTimeline,
                        onSalvarTabelaModelo = onSalvarTabelaModelo,
                        onEditarDemanda = onEditarDemanda,
                        onConcluirDemanda = onConcluirDemanda,
                        onFeedback = onFeedback,
                    )
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Icon(
                                Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Selecione um cliente ao lado ou cadastre uma nova ficha.",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }
        }
    } else {
        AnimatedContent(
            targetState = clienteSelecionado,
            transitionSpec = {
                (fadeIn(animationSpec = tween(180)) + slideInHorizontally(animationSpec = tween(180)) {
                    if (targetState != null) it / 16 else -it / 16
                }) togetherWith fadeOut(animationSpec = tween(140))
            },
            label = "clientes_list_detail",
            modifier = modifier.fillMaxSize(),
        ) { alvo ->
            if (alvo == null) {
                ClientesListaPanel(
                    clientes = clientesFiltrados,
                    todosClientesCount = state.clientes.size,
                    localidades = state.localidades,
                    localidadesPorId = state.localidadesPorId,
                    filtroLocalidadeId = filtroLocalidadeId,
                    onSelecionarFiltroLocalidade = onSelecionarFiltroLocalidade,
                    abertasPorCliente = state.abertasPorCliente,
                    busca = busca,
                    onBuscaChange = onBuscaClientesChange,
                    selecionadoId = null,
                    onSelecionar = { clienteSelecionadoId = it.id },
                    onNovoCliente = {
                        clienteEmEdicao = null
                        mostrarDialogNovo = true
                    },
                    onSolicitarExclusao = { clienteParaExcluir = it },
                    onFeedback = onFeedback,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            } else {
                ClienteDetalhePanel(
                    cliente = alvo,
                    state = state,
                    exibirVoltar = true,
                    onVoltar = { clienteSelecionadoId = null },
                    onEditarFicha = {
                        clienteEmEdicao = alvo
                        mostrarDialogNovo = true
                    },
                    onSolicitarExclusao = { clienteParaExcluir = alvo },
                    onSalvarEventoTimeline = onSalvarEventoTimeline,
                    onExcluirEventoTimeline = onExcluirEventoTimeline,
                    onSalvarTabelaModelo = onSalvarTabelaModelo,
                    onEditarDemanda = onEditarDemanda,
                    onConcluirDemanda = onConcluirDemanda,
                    onFeedback = onFeedback,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }

    if (mostrarDialogNovo) {
        ClienteFormDialog(
            clienteEdicao = clienteEmEdicao,
            localidadesSalvas = state.localidades,
            onDismiss = { mostrarDialogNovo = false },
            onSalvar = { salvo, novasLocsPorProp ->
                onSalvarCliente(salvo, null, novasLocsPorProp)
                clienteSelecionadoId = salvo.id
                mostrarDialogNovo = false
            },
        )
    }

    val alvoExclusao = clienteParaExcluir
    if (alvoExclusao != null) {
        val qtdDemandas = remember(state.demandas, alvoExclusao.id) {
            state.demandas.count { it.clienteId == alvoExclusao.id }
        }
        ConfirmarExclusaoClienteDialog(
            nomeCliente = alvoExclusao.nome,
            qtdDemandasVinculadas = qtdDemandas,
            onDismiss = { clienteParaExcluir = null },
            onConfirmar = {
                if (clienteSelecionadoId == alvoExclusao.id) {
                    clienteSelecionadoId = null
                }
                onExcluirCliente(alvoExclusao)
                clienteParaExcluir = null
            },
        )
    }
}

@Composable
private fun ClientesListaPanel(
    clientes: List<Cliente>,
    todosClientesCount: Int,
    localidades: List<Localidade>,
    localidadesPorId: Map<String, Localidade>,
    filtroLocalidadeId: String?,
    onSelecionarFiltroLocalidade: (String?) -> Unit,
    abertasPorCliente: Map<String, Int>,
    busca: String,
    onBuscaChange: (String) -> Unit,
    selecionadoId: String?,
    onSelecionar: (Cliente) -> Unit,
    onNovoCliente: () -> Unit,
    onSolicitarExclusao: (Cliente) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Fichas de Clientes (${clientes.size})",
                style = MaterialTheme.typography.titleLarge,
            )
            Button(
                onClick = onNovoCliente,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_novo_cliente"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Novo")
            }
        }

        OutlinedTextField(
            value = busca,
            onValueChange = onBuscaChange,
            placeholder = { Text("Buscar por nome, propriedade, localidade...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_busca_clientes"),
        )

        if (localidades.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chips_filtro_localidades"),
            ) {
                item(key = "todas_locs") {
                    FilterChip(
                        selected = filtroLocalidadeId == null,
                        onClick = { onSelecionarFiltroLocalidade(null) },
                        label = { Text("Todas ($todosClientesCount)") },
                        modifier = Modifier.testTag("chip_filtro_loc_todas"),
                    )
                }
                items(localidades, key = { it.id }) { loc ->
                    val selecionado = filtroLocalidadeId == loc.id
                    FilterChip(
                        selected = selecionado,
                        onClick = {
                            onSelecionarFiltroLocalidade(if (selecionado) null else loc.id)
                        },
                        label = { Text(loc.formatResumo()) },
                        modifier = Modifier.testTag("chip_filtro_loc_${loc.id}"),
                    )
                }
            }
        }

        if (clientes.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Nenhum cliente encontrado", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Cadastre clientes aqui ou ajuste o filtro de busca/localidade.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("lista_clientes"),
            ) {
                items(clientes, key = { it.id }) { cliente ->
                    val selecionada = cliente.id == selecionadoId
                    val abertas = abertasPorCliente[cliente.id] ?: 0
                    val props = cliente.propriedadesEfetivas
                    val locTextoUnica = cliente.localidadeId?.let { localidadesPorId[it]?.formatResumo() }
                        ?: cliente.localidadeCache
                    val nomesProps = props.mapNotNull { it.nome.trim().takeIf(String::isNotBlank) }
                    val locsUnicas = props.mapNotNull {
                        it.resolverLocalidadeTexto(localidadesPorId).trim().takeIf(String::isNotBlank)
                    }.distinct()

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (selecionada) AgroForestContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surface,
                        ),
                        border = BorderStroke(
                            if (selecionada) 2.dp else 1.dp,
                            if (selecionada) AgroForest else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .clickable { onSelecionar(cliente) }
                            .testTag("card_cliente_${cliente.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(cliente.nome, style = MaterialTheme.typography.titleMedium)
                                if (props.size > 1) {
                                    val resumoNomes = if (nomesProps.isNotEmpty()) {
                                        nomesProps.joinToString(" • ")
                                    } else {
                                        "${props.size} propriedades cadastradas"
                                    }
                                    Text(
                                        text = "Propriedades (${props.size}): $resumoNomes",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (locsUnicas.isNotEmpty()) {
                                        Text(
                                            text = if (locsUnicas.size == 1) "Localidade: ${locsUnicas.first()}"
                                            else "Localidades: ${locsUnicas.joinToString(" • ")}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    val propNome = props.firstOrNull()?.nome ?: cliente.propriedade
                                    val locMostrar = props.firstOrNull()?.resolverLocalidadeTexto(localidadesPorId)
                                        ?: locTextoUnica
                                    if (propNome.isNotBlank()) {
                                        Text(
                                            text = "Propriedade: $propNome",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (locMostrar.isNotBlank()) {
                                        Text(
                                            text = "Localidade: $locMostrar",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (cliente.telefone.isNotBlank()) {
                                        Text(
                                            text = cliente.telefone,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AgroForest,
                                        )
                                    }
                                    if (abertas > 0) {
                                        Surface(
                                            color = AgroForest,
                                            shape = MaterialTheme.shapes.small,
                                        ) {
                                            Text(
                                                text = "$abertas aberta(s)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                WhatsAppIconButton(
                                    telefone = cliente.telefone,
                                    nomeCliente = cliente.nome,
                                    onErro = onFeedback,
                                    testTag = "btn_whatsapp_lista_${cliente.id}",
                                )
                                IconButton(
                                    onClick = { onSolicitarExclusao(cliente) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("btn_excluir_cliente_${cliente.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Excluir cliente ${cliente.nome}",
                                        tint = AgroAlertRed,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClienteDetalhePanel(
    cliente: Cliente,
    state: TecSellerUiState,
    exibirVoltar: Boolean,
    onVoltar: () -> Unit,
    onEditarFicha: () -> Unit,
    onSolicitarExclusao: () -> Unit,
    onSalvarEventoTimeline: (EventoTimelineCliente) -> Unit,
    onExcluirEventoTimeline: (EventoTimelineCliente) -> Unit,
    onSalvarTabelaModelo: (TabelaSalva) -> Unit,
    onEditarDemanda: (Demanda) -> Unit,
    onConcluirDemanda: (Demanda) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var mostrarDialogEvento by remember { mutableStateOf(false) }
    var eventoEmEdicao by remember { mutableStateOf<EventoTimelineCliente?>(null) }
    var eventoExpandidoId by remember { mutableStateOf<String?>(null) }
    var tagFiltroSelecionada by remember(cliente.id) { mutableStateOf<String?>(null) }

    val demandasCliente = remember(state.demandas, cliente.id) {
        state.demandas.filter { it.clienteId == cliente.id }
    }
    val eventosCliente = remember(state.eventosTimeline, cliente.id) {
        state.eventosTimeline.filter { it.clienteId == cliente.id }
    }
    val tagsDoCliente = remember(eventosCliente) {
        RegrasNegocio.extrairTagsUnicasEventos(eventosCliente)
    }
    val linhaDoTempoCompleta = remember(demandasCliente, eventosCliente, state.tiposPorId) {
        RegrasNegocio.montarLinhaDoTempoCliente(demandasCliente, eventosCliente, state.tiposPorId)
    }
    val linhaDoTempo = remember(linhaDoTempoCompleta, tagFiltroSelecionada) {
        RegrasNegocio.filtrarLinhaDoTempoPorTag(linhaDoTempoCompleta, tagFiltroSelecionada)
    }
    val eventoExpandido = remember(eventoExpandidoId, eventosCliente) {
        eventoExpandidoId?.let { id -> eventosCliente.firstOrNull { it.id == id } }
    }
    val contagemPorTipo = remember(demandasCliente, state.tiposPorId) {
        demandasCliente.groupBy { it.tipoId }
            .mapNotNull { (tid, lista) ->
                val tipo = state.tiposPorId[tid] ?: return@mapNotNull null
                tipo to lista.size
            }
    }
    val localidadeTexto = cliente.localidadeId?.let { state.localidadesPorId[it]?.formatResumo() }
        ?: cliente.localidadeCache

    LazyColumn(
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.testTag("lista_cliente_detalhe"),
    ) {
        item(key = "header_cliente") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            if (exibirVoltar) {
                                IconButton(
                                    onClick = onVoltar,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                                }
                            }
                            Text(cliente.nome, style = MaterialTheme.typography.titleLarge)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = onEditarFicha, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Editar")
                            }
                            IconButton(
                                onClick = onSolicitarExclusao,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_excluir_cliente_detalhe"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Excluir perfil de ${cliente.nome}",
                                    tint = AgroAlertRed,
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Phone, contentDescription = null, tint = AgroForest, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(cliente.telefone.ifBlank { "Sem telefone" }, style = MaterialTheme.typography.bodyLarge)
                        }
                        WhatsAppIconButton(
                            telefone = cliente.telefone,
                            nomeCliente = cliente.nome,
                            onErro = onFeedback,
                            testTag = "btn_whatsapp_detalhe",
                        )
                    }

                    val propsDetalhe = cliente.propriedadesEfetivas
                    if (propsDetalhe.size > 1) {
                        HorizontalDivider()
                        Text(
                            text = "Propriedades (${propsDetalhe.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = AgroForest,
                        )
                        propsDetalhe.forEachIndexed { idx, prop ->
                            val locProp = prop.resolverLocalidadeTexto(state.localidadesPorId)
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("detalhe_propriedade_$idx"),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Agriculture, contentDescription = null, tint = AgroForest, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = prop.nome.ifBlank { "Propriedade ${idx + 1}" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    if (locProp.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.LocationCity, contentDescription = null, tint = AgroForest, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Localidade: $locProp",
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                        }
                                    }
                                    if (prop.localizacao.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                val uri = if (prop.localizacao.startsWith("http", ignoreCase = true)) {
                                                    Uri.parse(prop.localizacao)
                                                } else {
                                                    Uri.parse("geo:0,0?q=${Uri.encode(prop.localizacao)}")
                                                }
                                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("btn_abrir_loc_prop_$idx"),
                                        ) {
                                            Icon(Icons.Filled.LocationOn, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Abrir localização: ${prop.localizacao}")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val propUnica = propsDetalhe.firstOrNull()
                        val propNome = propUnica?.nome ?: cliente.propriedade
                        val locUnica = propUnica?.resolverLocalidadeTexto(state.localidadesPorId)
                            ?: localidadeTexto
                        val gpsUnico = propUnica?.localizacao ?: cliente.localizacao

                        if (propNome.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Agriculture, contentDescription = null, tint = AgroForest, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Propriedade: $propNome",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }

                        if (locUnica.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LocationCity, contentDescription = null, tint = AgroForest, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Localidade: $locUnica",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }

                        if (gpsUnico.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val uri = if (gpsUnico.startsWith("http", ignoreCase = true)) {
                                        Uri.parse(gpsUnico)
                                    } else {
                                        Uri.parse("geo:0,0?q=${Uri.encode(gpsUnico)}")
                                    }
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_abrir_loc_prop_0"),
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Abrir localização: $gpsUnico")
                            }
                        }
                    }

                    if (cliente.observacoes.isNotBlank()) {
                        Text(
                            text = "Observações: ${cliente.observacoes}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (contagemPorTipo.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Demandas por tipo:", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            contagemPorTipo.forEach { (tipo, qtd) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IndicadorTipoAcessivel(tipo = tipo)
                                    Spacer(Modifier.width(4.dp))
                                    Text("($qtd)", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "header_timeline") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Linha do Tempo (${linhaDoTempo.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = AgroForest,
                    )
                    Text(
                        text = "Demandas inseridas, finalizações e eventos registrados",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(
                    onClick = {
                        eventoEmEdicao = null
                        mostrarDialogEvento = true
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_add_evento_timeline"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Adicionar evento")
                    Spacer(Modifier.width(4.dp))
                    Text("Evento")
                }
            }
        }

        if (tagsDoCliente.isNotEmpty()) {
            item(key = "filtro_tags_timeline") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chips_filtro_tags_timeline"),
                ) {
                    item(key = "todas_tags") {
                        FilterChip(
                            selected = tagFiltroSelecionada == null,
                            onClick = { tagFiltroSelecionada = null },
                            label = { Text("Todas (${linhaDoTempoCompleta.size})") },
                            modifier = Modifier.testTag("chip_filtro_tag_todas"),
                        )
                    }
                    items(tagsDoCliente, key = { it }) { tag ->
                        val selecionada = tagFiltroSelecionada?.equals(tag, ignoreCase = true) == true
                        FilterChip(
                            selected = selecionada,
                            onClick = {
                                tagFiltroSelecionada = if (selecionada) null else tag
                            },
                            label = { Text("#$tag") },
                            modifier = Modifier.testTag("chip_filtro_tag_$tag"),
                        )
                    }
                }
            }
        }

        if (linhaDoTempo.isEmpty()) {
            item(key = "timeline_vazia") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Text(
                            text = if (tagFiltroSelecionada != null) {
                                "Nenhum evento encontrado para a tag #$tagFiltroSelecionada."
                            } else {
                                "Nenhum registro na linha do tempo ainda."
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (tagFiltroSelecionada != null) {
                                "Toque em \"Todas\" para voltar a visualizar todas as demandas e eventos."
                            } else {
                                "As demandas deste cliente aparecem automaticamente aqui na inclusão e na conclusão. Use o botão \"+ Evento\" para adicionar blocos de texto, tabelas, tags, fotos ou documentos."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(linhaDoTempo, key = { it.chaveUnica }) { item ->
                LinhaDoTempoItemRow(
                    item = item,
                    onEditarDemanda = onEditarDemanda,
                    onConcluirDemanda = onConcluirDemanda,
                    onAbrirDetalheEvento = { ev -> eventoExpandidoId = ev.id },
                    onEditarEvento = { ev ->
                        eventoEmEdicao = ev
                        mostrarDialogEvento = true
                    },
                    onExcluirEvento = onExcluirEventoTimeline,
                    onFeedback = onFeedback,
                )
            }
        }
    }

    if (eventoExpandido != null) {
        EventoTimelineDetalheDialog(
            evento = eventoExpandido,
            onDismiss = { eventoExpandidoId = null },
            onEditar = {
                eventoEmEdicao = eventoExpandido
                mostrarDialogEvento = true
            },
            onExcluir = {
                onExcluirEventoTimeline(eventoExpandido)
                eventoExpandidoId = null
            },
            onSalvarTabelaComoModelo = { tabela, nome ->
                val agora = System.currentTimeMillis()
                onSalvarTabelaModelo(
                    TabelaSalva(
                        id = UUID.randomUUID().toString(),
                        nome = nome,
                        colunas = tabela.colunas.toList(),
                        linhas = tabela.linhas.map { it.toList() },
                        createdAt = agora,
                        updatedAt = agora,
                    )
                )
            },
            onFeedback = onFeedback,
        )
    }

    if (mostrarDialogEvento) {
        EventoTimelineDialog(
            clienteId = cliente.id,
            clienteNome = cliente.nome,
            eventoEdicao = eventoEmEdicao,
            tagsDisponiveis = state.tagsTimelineDisponiveis,
            tabelasSalvas = state.tabelasSalvas,
            onSalvarTabelaModelo = onSalvarTabelaModelo,
            onDismiss = {
                mostrarDialogEvento = false
                eventoEmEdicao = null
            },
            onFeedback = onFeedback,
            onSalvar = { evento ->
                onSalvarEventoTimeline(evento)
                mostrarDialogEvento = false
                eventoEmEdicao = null
            },
        )
    }
}

private data class PropriedadeDraftState(
    val id: String,
    val nome: String = "",
    val localidadeSelecionadaId: String? = null,
    val criarNovaLocalidade: Boolean = false,
    val novaLocalidadeNome: String = "",
    val novoMunicipio: String = "",
    val novoEstado: String = "",
    val localizacao: String = "",
)

@Composable
private fun ClienteFormDialog(
    clienteEdicao: Cliente?,
    localidadesSalvas: List<Localidade>,
    onDismiss: () -> Unit,
    onSalvar: (Cliente, Map<String, Localidade>) -> Unit,
) {
    var nome by remember { mutableStateOf(clienteEdicao?.nome ?: "") }
    var telefone by remember { mutableStateOf(clienteEdicao?.telefone ?: "") }
    val propriedadesDrafts = remember(clienteEdicao?.id) {
        mutableStateListOf<PropriedadeDraftState>().apply {
            val existentes = clienteEdicao?.propriedadesEfetivas.orEmpty()
            if (existentes.isNotEmpty()) {
                existentes.forEach { prop ->
                    add(
                        PropriedadeDraftState(
                            id = prop.id.ifBlank { UUID.randomUUID().toString() },
                            nome = prop.nome,
                            localidadeSelecionadaId = prop.localidadeId,
                            localizacao = prop.localizacao,
                        )
                    )
                }
            } else {
                add(PropriedadeDraftState(id = UUID.randomUUID().toString()))
            }
        }
    }
    var observacoes by remember { mutableStateOf(clienteEdicao?.observacoes ?: "") }
    var erro by remember { mutableStateOf<String?>(null) }

    BoundedModalDialog(
        onDismissRequest = onDismiss,
        maxWidth = 560.dp,
        modifier = Modifier.testTag("dialog_form_cliente"),
        header = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
            ) {
                Text(
                    text = if (clienteEdicao == null) "Novo Cliente" else "Editar Ficha",
                    style = MaterialTheme.typography.titleLarge,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Fechar")
                }
            }
        },
        footer = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize(),
                ) {
                    Text("Cancelar")
                }
                Button(
                    enabled = nome.isNotBlank() && telefone.isNotBlank(),
                    onClick = {
                        val idxInvalida = propriedadesDrafts.indexOfFirst { draft ->
                            draft.criarNovaLocalidade && (
                                draft.novaLocalidadeNome.isBlank() ||
                                    draft.novoMunicipio.isBlank() ||
                                    draft.novoEstado.trim().length < 2
                                )
                        }
                        if (idxInvalida >= 0) {
                            erro = "Preencha Localidade, Município e Estado (UF) na Propriedade ${idxInvalida + 1} ou selecione uma salva."
                            return@Button
                        }

                        val agora = System.currentTimeMillis()
                        val novasLocsPorProp = LinkedHashMap<String, Localidade>()
                        val propriedadesFinais = propriedadesDrafts.mapNotNull { draft ->
                            val novaLoc = if (draft.criarNovaLocalidade) {
                                Localidade(
                                    id = UUID.randomUUID().toString(),
                                    nomeLocalidade = draft.novaLocalidadeNome.trim(),
                                    municipio = draft.novoMunicipio.trim(),
                                    estado = draft.novoEstado.trim().uppercase().take(2),
                                    createdAt = agora,
                                    updatedAt = agora,
                                ).also { novasLocsPorProp[draft.id] = it }
                            } else null

                            val locCache = novaLoc?.formatResumo()
                                ?: localidadesSalvas.firstOrNull { it.id == draft.localidadeSelecionadaId }?.formatResumo()
                                ?: ""

                            val propFinal = PropriedadeCliente(
                                id = draft.id,
                                nome = draft.nome.trim(),
                                localidadeId = novaLoc?.id ?: draft.localidadeSelecionadaId,
                                localidadeCache = locCache,
                                localizacao = draft.localizacao.trim(),
                            )
                            if (propFinal.temConteudo()) propFinal else null
                        }
                        val principal = propriedadesFinais.firstOrNull()

                        onSalvar(
                            Cliente(
                                id = clienteEdicao?.id ?: UUID.randomUUID().toString(),
                                nome = nome.trim(),
                                telefone = telefone.trim(),
                                propriedade = principal?.nome.orEmpty(),
                                localidadeId = principal?.localidadeId,
                                localidadeCache = principal?.localidadeCache.orEmpty(),
                                localizacao = principal?.localizacao.orEmpty(),
                                propriedades = propriedadesFinais,
                                observacoes = observacoes.trim(),
                                createdAt = clienteEdicao?.createdAt ?: agora,
                                updatedAt = agora,
                            ),
                            novasLocsPorProp,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("btn_salvar_cliente_dialog"),
                ) {
                    Text("Salvar")
                }
            }
        },
    ) {
        OutlinedTextField(
            value = nome,
            onValueChange = { nome = it; erro = null },
            label = { Text("Nome completo / Razão social *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_cliente_nome"),
        )
        OutlinedTextField(
            value = telefone,
            onValueChange = { telefone = it; erro = null },
            label = { Text("Telefone / WhatsApp *") },
            placeholder = { Text("(27) 99999-9999") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth().testTag("input_cliente_telefone"),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        ) {
            Text(
                text = "Propriedades (${propriedadesDrafts.size})",
                style = MaterialTheme.typography.titleSmall,
                color = AgroForest,
                fontWeight = FontWeight.SemiBold,
            )
        }

        propriedadesDrafts.forEachIndexed { idx, draft ->
            val tagPrefix = if (idx == 0) "" else "prop_${idx}_"
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_form_propriedade_$idx"),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Agriculture,
                                contentDescription = null,
                                tint = AgroForest,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (idx == 0) "Propriedade 1 (Principal)" else "Propriedade ${idx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = AgroForest,
                            )
                        }
                        if (propriedadesDrafts.size > 1) {
                            IconButton(
                                onClick = {
                                    propriedadesDrafts.removeAt(idx)
                                    erro = null
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_remover_propriedade_$idx"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Remover propriedade ${idx + 1}",
                                    tint = AgroAlertRed,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = draft.nome,
                        onValueChange = { novoNome ->
                            propriedadesDrafts[idx] = draft.copy(nome = novoNome)
                        },
                        label = { Text("Propriedade (fazenda / sítio)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(if (idx == 0) "input_cliente_propriedade" else "input_cliente_propriedade_$idx"),
                    )

                    LocalidadeSelectorField(
                        localidadesSalvas = localidadesSalvas,
                        localidadeSelecionadaId = draft.localidadeSelecionadaId,
                        onSelecionarLocalidadeId = { novaId ->
                            propriedadesDrafts[idx] = propriedadesDrafts[idx].copy(localidadeSelecionadaId = novaId)
                        },
                        criarNovaLocalidade = draft.criarNovaLocalidade,
                        onToggleCriarNova = { criar ->
                            propriedadesDrafts[idx] = propriedadesDrafts[idx].copy(criarNovaLocalidade = criar)
                            erro = null
                        },
                        novaLocalidadeNome = draft.novaLocalidadeNome,
                        onNovaLocalidadeNomeChange = { novaLocNome ->
                            propriedadesDrafts[idx] = propriedadesDrafts[idx].copy(novaLocalidadeNome = novaLocNome)
                            erro = null
                        },
                        novoMunicipio = draft.novoMunicipio,
                        onNovoMunicipioChange = { novoMun ->
                            propriedadesDrafts[idx] = propriedadesDrafts[idx].copy(novoMunicipio = novoMun)
                            erro = null
                        },
                        novoEstado = draft.novoEstado,
                        onNovoEstadoChange = { novoUf ->
                            propriedadesDrafts[idx] = propriedadesDrafts[idx].copy(novoEstado = novoUf)
                            erro = null
                        },
                        tagPrefix = tagPrefix,
                    )

                    OutlinedTextField(
                        value = draft.localizacao,
                        onValueChange = { novaLocalizacao ->
                            propriedadesDrafts[idx] = propriedadesDrafts[idx].copy(localizacao = novaLocalizacao)
                        },
                        label = { Text("Coordenadas ou Link do Maps") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(if (idx == 0) "input_cliente_localizacao" else "input_cliente_localizacao_$idx"),
                    )
                }
            }
        }

        OutlinedButton(
            onClick = {
                propriedadesDrafts.add(PropriedadeDraftState(id = UUID.randomUUID().toString()))
                erro = null
            },
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("btn_add_propriedade"),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Adicionar outra propriedade")
        }

        OutlinedTextField(
            value = observacoes,
            onValueChange = { observacoes = it },
            label = { Text("Observações") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )

        if (erro != null) {
            Text(
                text = erro.orEmpty(),
                color = AgroAlertRed,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
