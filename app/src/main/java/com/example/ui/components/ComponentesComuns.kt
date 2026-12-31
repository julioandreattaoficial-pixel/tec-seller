package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.Demanda
import com.example.domain.PrioridadeDemanda
import com.example.domain.StatusDemanda
import com.example.domain.SyncStatus
import com.example.domain.TipoDemanda
import com.example.ui.theme.AgroAlertRed
import com.example.ui.theme.AgroAlertRedBg
import com.example.ui.theme.AgroCommonBlue
import com.example.ui.theme.AgroCommonBlueBg
import com.example.ui.theme.AgroForest
import com.example.ui.theme.AgroForestContainer
import com.example.ui.theme.AgroTrivialSlate
import com.example.ui.theme.AgroTrivialSlateBg
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun IndicadorTipoAcessivel(
    tipo: TipoDemanda?,
    modifier: Modifier = Modifier,
) {
    val cor = tipo?.let { Color(it.corHex) } ?: MaterialTheme.colorScheme.primary
    val sigla = tipo?.sigla ?: "DEM"
    val nome = tipo?.nome ?: "Demanda"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(cor.copy(alpha = 0.12f))
            .border(1.dp, cor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Tipo $nome"
            },
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(cor)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = sigla,
            style = MaterialTheme.typography.labelSmall,
            color = cor,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = nome,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun BadgePrioridade(prioridade: PrioridadeDemanda) {
    val (bg, fg, texto) = when (prioridade) {
        PrioridadeDemanda.URGENTE -> Triple(AgroAlertRedBg, AgroAlertRed, "URGENTE")
        PrioridadeDemanda.COMUM -> Triple(AgroCommonBlueBg, AgroCommonBlue, "COMUM")
        PrioridadeDemanda.TRIVIAL -> Triple(AgroTrivialSlateBg, AgroTrivialSlate, "TRIVIAL")
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        if (prioridade == PrioridadeDemanda.URGENTE) {
            Icon(
                imageVector = Icons.Filled.PriorityHigh,
                contentDescription = "Prioridade urgente",
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(2.dp))
        }
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun ConfirmarExclusaoDemandaDialog(
    nomeTipo: String,
    clienteNome: String?,
    onDismiss: () -> Unit,
    onConfirmar: () -> Unit,
) {
    val detalhe = buildString {
        append(nomeTipo)
        if (!clienteNome.isNullOrBlank()) {
            append(" — ")
            append(clienteNome)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Excluir demanda?") },
        text = {
            Text("Deseja excluir definitivamente \"$detalhe\"? Esta ação remove a demanda da lista, do resumo e da linha do tempo do cliente.")
        },
        confirmButton = {
            Button(
                onClick = onConfirmar,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AgroAlertRed,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_confirmar_excluir_demanda"),
            ) {
                Text("Excluir")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("Voltar")
            }
        },
        modifier = Modifier.testTag("dialog_confirmar_exclusao_demanda"),
    )
}

@Composable
fun ConfirmarExclusaoClienteDialog(
    nomeCliente: String,
    qtdDemandasVinculadas: Int,
    onDismiss: () -> Unit,
    onConfirmar: () -> Unit,
) {
    val detalheDemandas = if (qtdDemandasVinculadas > 0) {
        " As $qtdDemandasVinculadas demanda(s) vinculada(s) permanecerão no histórico sem vínculo."
    } else {
        " Nenhuma demanda aberta será perdida."
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Excluir perfil de cliente?") },
        text = {
            Text("Deseja excluir \"$nomeCliente\"? A ficha, eventos e anexos da linha do tempo deste cliente serão removidos.$detalheDemandas")
        },
        confirmButton = {
            Button(
                onClick = onConfirmar,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AgroAlertRed,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_confirmar_excluir_cliente"),
            ) {
                Text("Excluir")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("Voltar")
            }
        },
        modifier = Modifier.testTag("dialog_confirmar_exclusao_cliente"),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DemandaCard(
    demanda: Demanda,
    tipo: TipoDemanda?,
    atrasada: Boolean,
    ocultarDadosSensiveis: Boolean,
    onEditar: () -> Unit,
    onConcluir: () -> Unit,
    onCancelar: () -> Unit,
    onExcluir: () -> Unit,
    onAbrirAgendaIntent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var mostrarConfirmacaoExclusao by remember { mutableStateOf(false) }
    val corTipo = tipo?.let { Color(it.corHex) } ?: MaterialTheme.colorScheme.primary
    val borda = if (atrasada) {
        BorderStroke(2.dp, AgroAlertRed)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (atrasada) Color(0xFFFFF8F8) else MaterialTheme.colorScheme.surface,
        ),
        border = borda,
        elevation = CardDefaults.cardElevation(defaultElevation = if (atrasada) 3.dp else 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("demanda_card_${demanda.id}"),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Barra lateral de cor do tipo
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(140.dp)
                    .background(if (atrasada) AgroAlertRed else corTipo)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IndicadorTipoAcessivel(tipo = tipo)
                    BadgePrioridade(demanda.prioridade)
                    if (atrasada) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(AgroAlertRed)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "Demanda atrasada",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "ATRASADA",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    if (demanda.status != StatusDemanda.ABERTA) {
                        Surface(
                            color = AgroForestContainer,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = demanda.status.rotulo.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = AgroForest,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Cliente ou tarefa principal
                val clienteExibicao = if (ocultarDadosSensiveis && !demanda.clienteNomeCache.isNullOrBlank()) {
                    "Cliente protegido (LGPD)"
                } else {
                    demanda.clienteNomeCache
                }

                if (!clienteExibicao.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "Cliente",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = clienteExibicao,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (!ocultarDadosSensiveis && !demanda.propriedadeNomeCache.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Agriculture,
                                contentDescription = "Propriedade",
                                tint = AgroForest,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Propriedade: ${demanda.propriedadeNomeCache}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AgroForest,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }

                val resumoEspecifico = remember(demanda, ocultarDadosSensiveis) {
                    construirResumoCard(demanda, ocultarDadosSensiveis)
                }
                if (resumoEspecifico.isNotBlank()) {
                    Text(
                        text = resumoEspecifico,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                }

                if (demanda.observacoes.isNotBlank() && !ocultarDadosSensiveis) {
                    Text(
                        text = "Obs: ${demanda.observacoes}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                }

                // Metadados de prazo, lembretes e sync
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = "Prazo final",
                            tint = if (atrasada) AgroAlertRed else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Prazo: ${demanda.prazoFinalData.formatPtBr()}" +
                                (demanda.prazoFinalHora?.let { " ${it.formatPtBr()}" } ?: ""),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFamily,
                            color = if (atrasada) AgroAlertRed else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (demanda.lembretesQtd > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Lembretes",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${demanda.lembretesQtd}x (${demanda.lembretesIntervaloMinutos}m)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (demanda.syncStatus == SyncStatus.SINCRONIZADO) {
                                Icons.Filled.CloudDone
                            } else {
                                Icons.Filled.CloudQueue
                            },
                            contentDescription = "Status Google Agenda",
                            tint = if (demanda.syncStatus == SyncStatus.SINCRONIZADO) AgroForest else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = demanda.syncStatus.rotulo,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Ações rápidas com toque mínimo 48dp
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (demanda.status == StatusDemanda.ABERTA) {
                        FilledTonalButton(
                            onClick = onConcluir,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("btn_concluir_${demanda.id}"),
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Concluir")
                        }
                    }
                    OutlinedButton(
                        onClick = onEditar,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_editar_${demanda.id}"),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Editar")
                    }
                    IconButton(
                        onClick = onAbrirAgendaIntent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_agenda_intent_${demanda.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarToday,
                            contentDescription = "Enviar para aplicativo Agenda",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (demanda.status == StatusDemanda.ABERTA) {
                        IconButton(
                            onClick = onCancelar,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("btn_cancelar_${demanda.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Cancel,
                                contentDescription = "Cancelar demanda",
                                tint = AgroTrivialSlate,
                            )
                        }
                    }
                    IconButton(
                        onClick = { mostrarConfirmacaoExclusao = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_excluir_${demanda.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Excluir demanda",
                            tint = AgroAlertRed,
                        )
                    }
                }
            }
        }
    }

    if (mostrarConfirmacaoExclusao) {
        ConfirmarExclusaoDemandaDialog(
            nomeTipo = tipo?.nome ?: "Demanda",
            clienteNome = if (ocultarDadosSensiveis) null else demanda.clienteNomeCache,
            onDismiss = { mostrarConfirmacaoExclusao = false },
            onConfirmar = {
                mostrarConfirmacaoExclusao = false
                onExcluir()
            },
        )
    }
}

private fun construirResumoCard(demanda: Demanda, ocultarSensiveis: Boolean): String {
    val p = demanda.payload
    val partes = mutableListOf<String>()
    if (p.descricaoTarefa.isNotBlank()) partes.add(p.descricaoTarefa)
    if (p.numeroOrcamento.isNotBlank()) partes.add("Orç. #${p.numeroOrcamento}")
    if (p.condicaoPagamento.isNotBlank()) partes.add("Cond. ${p.condicaoPagamento}")
    if (p.produtos.isNotEmpty()) {
        partes.add(p.produtos.joinToString(", ") { "${it.item} (${it.quantidade})" })
    }
    if (p.lembrete01.isNotBlank()) partes.add("Entregador: ${p.lembrete01}")
    if (p.lembrete02.isNotBlank()) partes.add("Superior: ${p.lembrete02}")
    if (p.dataPrevistaCobranca.isNotBlank() && !ocultarSensiveis) {
        partes.add("Cobrança: ${p.dataPrevistaCobranca}")
    }
    if (p.numeroAmostras != null) partes.add("${p.numeroAmostras} amostras")
    if (p.dataColeta.isNotBlank()) partes.add("Coleta: ${p.dataColeta}")
    if (p.culturasEspacamentos.isNotEmpty()) {
        partes.add(p.culturasEspacamentos.joinToString("; ") { "${it.cultura} ${it.espacamentoMetros}m" })
    }
    if (p.cultura.isNotBlank()) {
        val est = p.estagioCultura.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
        partes.add("${p.cultura}$est")
    }
    if (p.situacaoDescrita.isNotBlank()) partes.add(p.situacaoDescrita)
    if (p.acompanhanteAnalise.isNotBlank()) partes.add("Acomp.: ${p.acompanhanteAnalise}")
    if (p.extrasCustomizados.isNotEmpty()) {
        p.extrasCustomizados.entries.take(2).forEach { (k, v) ->
            if (v.isNotBlank()) partes.add("$k: $v")
        }
    }
    if (demanda.solicitadaPor.isNotBlank()) partes.add("Solic.: ${demanda.solicitadaPor}")
    return partes.joinToString(" • ")
}

@Composable
fun LgpdLockView(
    onDesbloquear: (String) -> Boolean,
    modifier: Modifier = Modifier,
) {
    var pinDigitado by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 380.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = AgroForestContainer,
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Proteção LGPD",
                            tint = AgroForest,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Tec. Seller • Proteção LGPD",
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Digite seu PIN para acessar fichas de clientes e cobranças.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "•".repeat(pinDigitado.length).ifEmpty { "----" },
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = JetBrainsMonoFamily,
                    color = if (erro) AgroAlertRed else MaterialTheme.colorScheme.primary,
                )
                if (erro) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "PIN incorreto. Tente novamente.",
                        style = MaterialTheme.typography.labelMedium,
                        color = AgroAlertRed,
                    )
                }
                Spacer(Modifier.height(18.dp))
                val teclas = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("Limpar", "0", "OK"),
                )
                teclas.forEach { linha ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 4.dp),
                    ) {
                        linha.forEach { tecla ->
                            Button(
                                onClick = {
                                    erro = false
                                    when (tecla) {
                                        "Limpar" -> pinDigitado = ""
                                        "OK" -> {
                                            if (!onDesbloquear(pinDigitado)) {
                                                erro = true
                                                pinDigitado = ""
                                            }
                                        }
                                        else -> if (pinDigitado.length < 6) {
                                            pinDigitado += tecla
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (tecla == "OK") AgroForest else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (tecla == "OK") Color.White else MaterialTheme.colorScheme.onSurface,
                                ),
                                modifier = Modifier
                                    .width(86.dp)
                                    .height(54.dp)
                                    .testTag("pin_key_$tecla"),
                            ) {
                                Text(tecla, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Janela modal com altura estritamente limitada (~80% da área útil da tela) e margem inferior
 * ampliada acima da barra de navegação do aparelho e do teclado, mantendo cabeçalho e rodapé fixos.
 */
@Composable
fun BoundedModalDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 560.dp,
    maxHeightFraction: Float = 0.80f,
    header: @Composable () -> Unit,
    footer: (@Composable () -> Unit)? = null,
    body: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true,
        ),
    ) {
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
            val fracaoSegura = maxHeightFraction.coerceIn(0.55f, 0.85f)
            val maxAlturaModal = (maxHeight * fracaoSegura).coerceAtLeast(220.dp)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = maxWidth)
                    .heightIn(max = maxAlturaModal),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    header()
                    HorizontalDivider()
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .testTag("corpo_modal_rolavel")
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        content = body,
                    )
                    if (footer != null) {
                        HorizontalDivider()
                        footer()
                    }
                }
            }
        }
    }
}
