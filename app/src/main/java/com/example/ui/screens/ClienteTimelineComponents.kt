package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AnexoStorageManager
import com.example.domain.AnexoEvento
import com.example.domain.BlocoTextoEvento
import com.example.domain.DataSimples
import com.example.domain.Demanda
import com.example.domain.EventoTimelineCliente
import com.example.domain.ItemLinhaDoTempoCliente
import com.example.domain.RegrasNegocio
import com.example.domain.StatusDemanda
import com.example.domain.TabelaEvento
import com.example.domain.TabelaSalva
import com.example.domain.TipoAnexo
import com.example.ui.components.BoundedModalDialog
import com.example.ui.components.IndicadorTipoAcessivel
import com.example.ui.theme.AgroAlertRed
import com.example.ui.theme.AgroForest
import com.example.ui.theme.AgroForestContainer
import com.example.ui.theme.AgroHarvestAmber
import com.example.ui.theme.AgroHarvestContainer
import com.example.ui.theme.AgroOnForestContainer
import com.example.ui.theme.AgroOnHarvestContainer
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LinhaDoTempoItemRow(
    item: ItemLinhaDoTempoCliente,
    onEditarDemanda: (Demanda) -> Unit,
    onConcluirDemanda: (Demanda) -> Unit,
    onAbrirDetalheEvento: (EventoTimelineCliente) -> Unit,
    onEditarEvento: (EventoTimelineCliente) -> Unit,
    onExcluirEvento: (EventoTimelineCliente) -> Unit,
    onFeedback: (String) -> Unit,
) {
    val context = LocalContext.current
    val corNo = when (item) {
        is ItemLinhaDoTempoCliente.DemandaInserida ->
            item.tipo?.let { Color(it.corHex) } ?: AgroForest
        is ItemLinhaDoTempoCliente.DemandaFinalizada -> AgroForest
        is ItemLinhaDoTempoCliente.EventoManual -> AgroHarvestAmber
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(28.dp)
                .fillMaxHeight(),
        ) {
            Spacer(Modifier.height(6.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(corNo),
            ) {
                when (item) {
                    is ItemLinhaDoTempoCliente.DemandaFinalizada ->
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    is ItemLinhaDoTempoCliente.DemandaInserida ->
                        Icon(Icons.Filled.PostAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    is ItemLinhaDoTempoCliente.EventoManual ->
                        Icon(Icons.AutoMirrored.Filled.EventNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .padding(top = 4.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
        }

        Spacer(Modifier.width(8.dp))

        val cardModifier = if (item is ItemLinhaDoTempoCliente.EventoManual) {
            Modifier
                .weight(1f)
                .padding(bottom = 10.dp)
                .clickable { onAbrirDetalheEvento(item.evento) }
                .testTag("card_evento_${item.evento.id}")
        } else {
            Modifier
                .weight(1f)
                .padding(bottom = 10.dp)
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = when (item) {
                    is ItemLinhaDoTempoCliente.DemandaFinalizada -> AgroForestContainer.copy(alpha = 0.28f)
                    is ItemLinhaDoTempoCliente.EventoManual -> MaterialTheme.colorScheme.surface
                    is ItemLinhaDoTempoCliente.DemandaInserida -> MaterialTheme.colorScheme.surface
                },
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = cardModifier,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = item.data.formatPtBr(),
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMonoFamily,
                        color = corNo,
                    )
                    Surface(
                        color = when (item) {
                            is ItemLinhaDoTempoCliente.DemandaInserida -> MaterialTheme.colorScheme.surfaceVariant
                            is ItemLinhaDoTempoCliente.DemandaFinalizada -> AgroForestContainer
                            is ItemLinhaDoTempoCliente.EventoManual -> AgroHarvestContainer
                        },
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = when (item) {
                                is ItemLinhaDoTempoCliente.DemandaInserida -> "Demanda inserida"
                                is ItemLinhaDoTempoCliente.DemandaFinalizada -> "Demanda finalizada"
                                is ItemLinhaDoTempoCliente.EventoManual -> "Evento do cliente"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when (item) {
                                is ItemLinhaDoTempoCliente.DemandaInserida -> MaterialTheme.colorScheme.onSurfaceVariant
                                is ItemLinhaDoTempoCliente.DemandaFinalizada -> AgroForest
                                is ItemLinhaDoTempoCliente.EventoManual -> AgroOnHarvestContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                when (item) {
                    is ItemLinhaDoTempoCliente.DemandaInserida -> {
                        IndicadorTipoAcessivel(tipo = item.tipo)
                        if (!item.demanda.propriedadeNomeCache.isNullOrBlank()) {
                            Text(
                                text = "Propriedade: ${item.demanda.propriedadeNomeCache}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AgroForest,
                            )
                        }
                        val resumo = item.demanda.payload.descricaoTarefa
                            .ifBlank { item.demanda.observacoes }
                            .ifBlank { "Prazo final: ${item.demanda.prazoFinalData.formatPtBr()} • Status: ${item.demanda.status.rotulo}" }
                        Text(resumo, style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = { onEditarDemanda(item.demanda) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Abrir demanda")
                            }
                            if (item.demanda.status == StatusDemanda.ABERTA) {
                                TextButton(
                                    onClick = { onConcluirDemanda(item.demanda) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text("Finalizar agora")
                                }
                            }
                        }
                    }

                    is ItemLinhaDoTempoCliente.DemandaFinalizada -> {
                        IndicadorTipoAcessivel(tipo = item.tipo)
                        if (!item.demanda.propriedadeNomeCache.isNullOrBlank()) {
                            Text(
                                text = "Propriedade: ${item.demanda.propriedadeNomeCache}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AgroForest,
                            )
                        }
                        val resumo = item.demanda.payload.descricaoTarefa
                            .ifBlank { item.demanda.observacoes }
                            .ifBlank { "Demanda concluída em ${item.data.formatPtBr()}" }
                        Text(resumo, style = MaterialTheme.typography.bodyMedium)
                        TextButton(
                            onClick = { onEditarDemanda(item.demanda) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text("Ver detalhes")
                        }
                    }

                    is ItemLinhaDoTempoCliente.EventoManual -> {
                        val ev = item.evento
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = ev.titulo,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onEditarEvento(ev) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_editar_evento_${ev.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Editar evento ${ev.titulo}",
                                    tint = AgroForest,
                                )
                            }
                            IconButton(
                                onClick = { onExcluirEvento(ev) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_excluir_evento_${ev.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Excluir evento ${ev.titulo}",
                                    tint = AgroAlertRed,
                                )
                            }
                        }

                        if (ev.tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                ev.tags.forEach { tag ->
                                    Surface(
                                        color = AgroForestContainer,
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            text = "#$tag",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AgroOnForestContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (ev.observacao.isNotBlank()) {
                            Text(
                                text = ev.observacao,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (ev.blocosTexto.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                ev.blocosTexto.take(2).forEach { bloco ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.background,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = bloco.titulo,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = AgroForest,
                                            )
                                            if (bloco.conteudo.isNotBlank()) {
                                                Text(
                                                    text = bloco.conteudo,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                                if (ev.blocosTexto.size > 2) {
                                    Text(
                                        text = "+${ev.blocosTexto.size - 2} bloco(s) de texto",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AgroForest,
                                    )
                                }
                            }
                        }

                        if (ev.tabelas.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                ev.tabelas.forEach { tabela ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.TableChart,
                                                contentDescription = null,
                                                tint = AgroForest,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "${tabela.titulo} (${tabela.colunas.size}x${tabela.linhas.size})",
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (ev.anexos.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ev.anexos.forEach { anexo ->
                                    AnexoTimelineItemCard(
                                        anexo = anexo,
                                        onClick = {
                                            if (anexo.tipo == TipoAnexo.FOTO) {
                                                onAbrirDetalheEvento(ev)
                                            } else {
                                                val intent = AnexoStorageManager.criarIntentAbrirAnexo(context, anexo)
                                                if (intent == null) {
                                                    onFeedback("Arquivo local \"${anexo.titulo}\" não encontrado neste aparelho.")
                                                } else {
                                                    runCatching { context.startActivity(intent) }
                                                        .onFailure {
                                                            onFeedback("Nenhum aplicativo disponível para abrir ${anexo.tipo.rotulo}.")
                                                        }
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            TextButton(
                                onClick = { onAbrirDetalheEvento(ev) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ZoomOutMap,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Expandir / Ver HD")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnexoTimelineItemCard(
    anexo: AnexoEvento,
    onClick: () -> Unit,
) {
    val existe by produceState(initialValue = true, key1 = anexo.caminhoInterno) {
        value = withContext(Dispatchers.IO) { AnexoStorageManager.arquivoExiste(anexo) }
    }
    val arquivoLocal = remember(anexo.caminhoInterno) { File(anexo.caminhoInterno) }
    Surface(
        color = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("anexo_card_${anexo.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(8.dp),
        ) {
            if (anexo.tipo == TipoAnexo.FOTO && existe) {
                AsyncImage(
                    model = arquivoLocal,
                    contentDescription = anexo.titulo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            } else {
                Surface(
                    color = when (anexo.tipo) {
                        TipoAnexo.FOTO -> AgroForestContainer
                        TipoAnexo.PDF -> Color(0xFFFEE2E2)
                        TipoAnexo.DOCX -> Color(0xFFDBEAFE)
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (anexo.tipo) {
                                TipoAnexo.FOTO -> Icons.Filled.AddPhotoAlternate
                                TipoAnexo.PDF -> Icons.Filled.PictureAsPdf
                                TipoAnexo.DOCX -> Icons.Filled.Description
                            },
                            contentDescription = null,
                            tint = when (anexo.tipo) {
                                TipoAnexo.FOTO -> AgroForest
                                TipoAnexo.PDF -> Color(0xFFB91C1C)
                                TipoAnexo.DOCX -> Color(0xFF1D4ED8)
                            },
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = anexo.titulo,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${anexo.tipo.rotulo} • ${anexo.nomeOriginal}" + if (!existe) " (arquivo ausente)" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Abrir ${anexo.titulo}",
                tint = AgroForest,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventoTimelineDialog(
    clienteId: String,
    clienteNome: String,
    eventoEdicao: EventoTimelineCliente? = null,
    tagsDisponiveis: List<String> = emptyList(),
    tabelasSalvas: List<TabelaSalva> = emptyList(),
    onSalvarTabelaModelo: (TabelaSalva) -> Unit = {},
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit,
    onSalvar: (EventoTimelineCliente) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hoje = remember { DataSimples.hoje() }

    var titulo by remember(eventoEdicao?.id) { mutableStateOf(eventoEdicao?.titulo ?: "") }
    var dataStr by remember(eventoEdicao?.id) {
        mutableStateOf((eventoEdicao?.data ?: hoje).formatPtBr())
    }
    var observacao by remember(eventoEdicao?.id) { mutableStateOf(eventoEdicao?.observacao ?: "") }
    var novaTagInput by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }
    var copiandoAnexo by remember { mutableStateOf(false) }
    var mostrarPickerTabelaSalva by remember { mutableStateOf(false) }
    var tabelaParaNomear by remember { mutableStateOf<TabelaEvento?>(null) }

    val tags = remember(eventoEdicao?.id) {
        mutableStateListOf<String>().apply { addAll(eventoEdicao?.tags.orEmpty()) }
    }
    val blocosTexto = remember(eventoEdicao?.id) {
        mutableStateListOf<BlocoTextoEvento>().apply { addAll(eventoEdicao?.blocosTexto.orEmpty()) }
    }
    val tabelas = remember(eventoEdicao?.id) {
        mutableStateListOf<TabelaEvento>().apply {
            addAll(
                eventoEdicao?.tabelas.orEmpty().map { t ->
                    t.copy(colunas = t.colunas.toList(), linhas = t.linhas.map { it.toList() })
                }
            )
        }
    }
    val anexos = remember(eventoEdicao?.id) {
        mutableStateListOf<AnexoEvento>().apply { addAll(eventoEdicao?.anexos.orEmpty()) }
    }
    val caminhosAdicionadosNaSessao = remember(eventoEdicao?.id) { mutableSetOf<String>() }

    val fotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    copiandoAnexo = true
                    val copiado = withContext(Dispatchers.IO) {
                        AnexoStorageManager.copiarUriParaInterno(context, uri, TipoAnexo.FOTO)
                    }
                    copiandoAnexo = false
                    if (copiado != null) {
                        caminhosAdicionadosNaSessao.add(copiado.caminhoInterno)
                        anexos.add(copiado)
                    } else {
                        onFeedback("Não foi possível copiar a foto selecionada.")
                    }
                }
            }
        },
    )

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    copiandoAnexo = true
                    val copiado = withContext(Dispatchers.IO) {
                        AnexoStorageManager.copiarUriParaInterno(context, uri, null)
                    }
                    copiandoAnexo = false
                    if (copiado != null) {
                        caminhosAdicionadosNaSessao.add(copiado.caminhoInterno)
                        anexos.add(copiado)
                    } else {
                        onFeedback("Não foi possível importar o documento selecionado.")
                    }
                }
            }
        },
    )

    val cancelarELimpar: () -> Unit = {
        val caminhosRemover = caminhosAdicionadosNaSessao.toList()
        if (caminhosRemover.isNotEmpty()) {
            CoroutineScope(Dispatchers.IO).launch {
                caminhosRemover.forEach { AnexoStorageManager.excluirArquivoInterno(it) }
            }
        }
        onDismiss()
    }

    val adicionarTag: (String) -> Unit = { raw ->
        val limpa = RegrasNegocio.normalizarTag(raw)
        if (limpa.isNotEmpty() && tags.none { it.equals(limpa, ignoreCase = true) }) {
            tags.add(limpa)
        }
        novaTagInput = ""
    }

    BoundedModalDialog(
        onDismissRequest = cancelarELimpar,
        maxWidth = 600.dp,
        modifier = Modifier.testTag("dialog_evento_timeline"),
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
                        text = if (eventoEdicao == null) "Novo Evento na Linha do Tempo" else "Editar Evento",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = clienteNome,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AgroForest,
                        fontWeight = FontWeight.Medium,
                    )
                }
                IconButton(
                    onClick = cancelarELimpar,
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
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                OutlinedButton(
                    onClick = cancelarELimpar,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize(),
                ) {
                    Text("Cancelar")
                }
                Button(
                    enabled = !copiandoAnexo,
                    onClick = {
                        val dataParsed = DataSimples.fromBrOrNull(dataStr)
                        when {
                            titulo.isBlank() -> erro = "Informe o título do evento."
                            dataParsed == null -> erro = "Data inválida (use DD/MM/AAAA)."
                            anexos.any { it.titulo.isBlank() } -> erro = "Informe o título de cada anexo."
                            else -> {
                                val agora = System.currentTimeMillis()
                                val tagDigitada = RegrasNegocio.normalizarTag(novaTagInput)
                                val tagsFinais = RegrasNegocio.normalizarListaTags(
                                    if (tagDigitada.isNotEmpty()) tags + tagDigitada else tags.toList()
                                )
                                onSalvar(
                                    EventoTimelineCliente(
                                        id = eventoEdicao?.id ?: UUID.randomUUID().toString(),
                                        clienteId = clienteId,
                                        titulo = titulo.trim(),
                                        data = dataParsed,
                                        observacao = observacao.trim(),
                                        anexos = anexos.toList(),
                                        blocosTexto = blocosTexto.toList(),
                                        tabelas = tabelas.toList(),
                                        tags = tagsFinais,
                                        createdAt = eventoEdicao?.createdAt ?: agora,
                                        updatedAt = agora,
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .minimumInteractiveComponentSize()
                        .testTag("btn_salvar_evento_timeline"),
                ) {
                    Text(if (eventoEdicao == null) "Salvar Evento" else "Atualizar Evento")
                }
            }
        },
    ) {
        OutlinedTextField(
            value = titulo,
            onValueChange = {
                titulo = it
                erro = null
            },
            label = { Text("Título do evento *") },
            placeholder = { Text("Ex: Visita técnica, Recebimento de laudo...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_evento_titulo"),
        )

        OutlinedTextField(
            value = dataStr,
            onValueChange = {
                dataStr = it
                erro = null
            },
            label = { Text("Data (DD/MM/AAAA) *") },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_evento_data"),
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { dataStr = hoje.formatPtBr() }) {
                Text("Hoje")
            }
            OutlinedButton(onClick = { dataStr = hoje.plusDays(-1).formatPtBr() }) {
                Text("Ontem")
            }
        }

        // TAGS DO EVENTO
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null, tint = AgroForest, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Tags do evento", style = MaterialTheme.typography.titleMedium, color = AgroForest)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = novaTagInput,
                onValueChange = { novaTagInput = it },
                label = { Text("Nova tag") },
                placeholder = { Text("Ex: Café, Solo, Pós-venda") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("input_nova_tag_evento"),
            )
            OutlinedButton(
                enabled = novaTagInput.isNotBlank(),
                onClick = { adicionarTag(novaTagInput) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_add_tag_evento"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Tag")
            }
        }
        if (tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tags.forEach { tag ->
                    InputChip(
                        selected = true,
                        onClick = { tags.remove(tag) },
                        label = { Text("#$tag") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remover tag $tag",
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = InputChipDefaults.inputChipColors(
                            selectedContainerColor = AgroForestContainer,
                            selectedLabelColor = AgroOnForestContainer,
                        ),
                        modifier = Modifier.testTag("chip_tag_evento_$tag"),
                    )
                }
            }
        }
        val sugestoesTags = remember(tagsDisponiveis, tags.toList()) {
            tagsDisponiveis.filter { disp -> tags.none { it.equals(disp, ignoreCase = true) } }
        }
        if (sugestoesTags.isNotEmpty()) {
            Text(
                text = "Sugestões rápidas:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                sugestoesTags.take(10).forEach { sugestao ->
                    SuggestionChip(
                        onClick = { adicionarTag(sugestao) },
                        label = { Text("+ $sugestao") },
                        modifier = Modifier.testTag("sugestao_tag_$sugestao"),
                    )
                }
            }
        }

        // OBSERVAÇÃO RESUMO
        OutlinedTextField(
            value = observacao,
            onValueChange = { observacao = it },
            label = { Text("Resumo / observação geral (opcional)") },
            minLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_evento_observacao"),
        )

        // BLOCOS DE TEXTO COM TÍTULO
        HorizontalDivider()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.Notes, contentDescription = null, tint = AgroForest, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Blocos de texto (${blocosTexto.size})", style = MaterialTheme.typography.titleMedium, color = AgroForest)
            }
            OutlinedButton(
                onClick = {
                    blocosTexto.add(
                        BlocoTextoEvento(
                            id = UUID.randomUUID().toString(),
                            titulo = "",
                            conteudo = "",
                        )
                    )
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_add_bloco_texto"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("+ Bloco")
            }
        }

        blocosTexto.forEachIndexed { idx, bloco ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Bloco ${idx + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = AgroForest,
                        )
                        IconButton(
                            onClick = { blocosTexto.removeAt(idx) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remover bloco ${idx + 1}", tint = AgroAlertRed)
                        }
                    }
                    OutlinedTextField(
                        value = bloco.titulo,
                        onValueChange = { novoTitulo -> blocosTexto[idx] = bloco.copy(titulo = novoTitulo) },
                        label = { Text("Título do bloco") },
                        placeholder = { Text("Ex: Diagnóstico em campo") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_bloco_titulo_$idx"),
                    )
                    OutlinedTextField(
                        value = bloco.conteudo,
                        onValueChange = { novoConteudo -> blocosTexto[idx] = bloco.copy(conteudo = novoConteudo) },
                        label = { Text("Texto do bloco") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_bloco_conteudo_$idx"),
                    )
                }
            }
        }

        // TABELAS FLEXÍVEIS E MODELOS SALVOS
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.TableChart, contentDescription = null, tint = AgroForest, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Tabelas (${tabelas.size})", style = MaterialTheme.typography.titleMedium, color = AgroForest)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedButton(
                onClick = {
                    tabelas.add(
                        TabelaEvento(
                            id = UUID.randomUUID().toString(),
                            titulo = "Tabela ${tabelas.size + 1}",
                            colunas = listOf("Item", "Valor"),
                            linhas = listOf(listOf("", "")),
                        )
                    )
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_add_tabela_evento"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("+ Nova tabela")
            }
            OutlinedButton(
                onClick = { mostrarPickerTabelaSalva = true },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_usar_tabela_salva"),
            ) {
                Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Usar tabela salva (${tabelasSalvas.size})")
            }
        }

        tabelas.forEachIndexed { idx, tabela ->
            TabelaGradeEditorCard(
                tabela = tabela,
                indiceTabela = idx,
                onChange = { atualizada -> tabelas[idx] = atualizada },
                onRemoverTabela = { tabelas.removeAt(idx) },
                onSolicitarSalvarModelo = { tabelaParaNomear = it },
            )
        }

        // ANEXOS (FOTOS, PDF, DOCX)
        HorizontalDivider()
        Text(
            text = "Anexos (Fotos em HD, PDFs ou DOCX)",
            style = MaterialTheme.typography.titleMedium,
            color = AgroForest,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedButton(
                enabled = !copiandoAnexo,
                onClick = {
                    fotoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("btn_anexar_foto"),
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("+ Foto")
            }
            OutlinedButton(
                enabled = !copiandoAnexo,
                onClick = {
                    docPickerLauncher.launch(
                        arrayOf(
                            "application/pdf",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            "application/msword",
                        )
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("btn_anexar_documento"),
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("+ PDF / DOCX")
            }
        }

        AnimatedVisibility(visible = copiandoAnexo) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("progress_copiando_anexo"),
            ) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = "Copiando anexo com segurança...",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgroForest,
                )
            }
        }

        if (anexos.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                anexos.forEachIndexed { idx, anexo ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(8.dp),
                        ) {
                            Text(
                                text = anexo.tipo.rotulo,
                                style = MaterialTheme.typography.labelMedium,
                                color = AgroForest,
                            )
                            OutlinedTextField(
                                value = anexo.titulo,
                                onValueChange = { novoTitulo ->
                                    anexos[idx] = anexo.copy(titulo = novoTitulo)
                                },
                                label = { Text("Título do anexo *") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_titulo_anexo_$idx"),
                            )
                            IconButton(
                                onClick = {
                                    val removido = anexos.removeAt(idx)
                                    if (caminhosAdicionadosNaSessao.remove(removido.caminhoInterno)) {
                                        scope.launch(Dispatchers.IO) {
                                            AnexoStorageManager.excluirArquivoInterno(removido.caminhoInterno)
                                        }
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remover anexo", tint = AgroAlertRed)
                            }
                        }
                    }
                }
            }
        }

        if (erro != null) {
            Text(
                text = erro.orEmpty(),
                color = AgroAlertRed,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    if (mostrarPickerTabelaSalva) {
        SelecionarTabelaSalvaDialog(
            tabelasSalvas = tabelasSalvas,
            onDismiss = { mostrarPickerTabelaSalva = false },
            onSelecionar = { modelo ->
                tabelas.add(modelo.clonarParaEvento(UUID.randomUUID().toString()))
                mostrarPickerTabelaSalva = false
            },
        )
    }

    val alvoNomear = tabelaParaNomear
    if (alvoNomear != null) {
        NomearTabelaDialog(
            nomeInicial = alvoNomear.titulo,
            onDismiss = { tabelaParaNomear = null },
            onConfirmar = { nomeEscolhido ->
                val agora = System.currentTimeMillis()
                onSalvarTabelaModelo(
                    TabelaSalva(
                        id = UUID.randomUUID().toString(),
                        nome = nomeEscolhido,
                        colunas = alvoNomear.colunas.toList(),
                        linhas = alvoNomear.linhas.map { it.toList() },
                        createdAt = agora,
                        updatedAt = agora,
                    )
                )
                tabelaParaNomear = null
            },
        )
    }
}
