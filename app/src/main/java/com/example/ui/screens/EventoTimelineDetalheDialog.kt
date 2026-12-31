package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import coil.request.ImageRequest
import coil.size.Size
import com.example.data.AnexoStorageManager
import com.example.domain.AnexoEvento
import com.example.domain.EventoTimelineCliente
import com.example.domain.TabelaEvento
import com.example.domain.TipoAnexo
import com.example.ui.components.BoundedModalDialog
import com.example.ui.theme.AgroAlertRed
import com.example.ui.theme.AgroForest
import com.example.ui.theme.AgroForestContainer
import com.example.ui.theme.AgroOnForestContainer
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventoTimelineDetalheDialog(
    evento: EventoTimelineCliente,
    onDismiss: () -> Unit,
    onEditar: () -> Unit,
    onExcluir: () -> Unit,
    onSalvarTabelaComoModelo: (TabelaEvento, String) -> Unit,
    onFeedback: (String) -> Unit,
) {
    val context = LocalContext.current
    val fotos = remember(evento.anexos) {
        evento.anexos.filter { it.tipo == TipoAnexo.FOTO }
    }
    val documentos = remember(evento.anexos) {
        evento.anexos.filter { it.tipo != TipoAnexo.FOTO }
    }
    var tabelaParaNomear by remember { mutableStateOf<TabelaEvento?>(null) }

    BoundedModalDialog(
        onDismissRequest = onDismiss,
        maxWidth = 680.dp,
        modifier = Modifier.testTag("dialog_evento_detalhe"),
        header = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = evento.data.formatPtBr(),
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMonoFamily,
                        color = AgroForest,
                    )
                    Text(
                        text = evento.titulo,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEditar,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_editar_evento_detalhe"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Editar evento",
                            tint = AgroForest,
                        )
                    }
                    IconButton(
                        onClick = onExcluir,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_excluir_evento_detalhe"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Excluir evento",
                            tint = AgroAlertRed,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_fechar_evento_detalhe"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Fechar")
                    }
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
                    onClick = onEditar,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("btn_rodape_editar_evento"),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Editar evento")
                }
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(contentColor = AgroForest),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text("Fechar")
                }
            }
        },
    ) {
        if (evento.tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                evento.tags.forEach { tag ->
                    Surface(
                        color = AgroForestContainer,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelMedium,
                            color = AgroOnForestContainer,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        if (fotos.isNotEmpty()) {
            HdFotosHorizontalCarousel(
                fotos = fotos,
                onAbrirExterno = { foto ->
                    val intent = AnexoStorageManager.criarIntentAbrirAnexo(context, foto)
                    if (intent == null) {
                        onFeedback("Foto \"${foto.titulo}\" não encontrada neste aparelho.")
                    } else {
                        runCatching { context.startActivity(intent) }
                            .onFailure { onFeedback("Nenhum visualizador externo encontrado para abrir a foto.") }
                    }
                },
            )
        }

        if (evento.observacao.isNotBlank()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Text(
                        text = "Resumo / observações",
                        style = MaterialTheme.typography.labelLarge,
                        color = AgroForest,
                    )
                    Text(
                        text = evento.observacao,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        if (evento.blocosTexto.isNotEmpty()) {
            evento.blocosTexto.forEach { bloco ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detalhe_bloco_${bloco.id}"),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text(
                            text = bloco.titulo.ifBlank { "Bloco de texto" },
                            style = MaterialTheme.typography.titleMedium,
                            color = AgroForest,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (bloco.conteudo.isNotBlank()) {
                            Text(
                                text = bloco.conteudo,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        if (evento.tabelas.isNotEmpty()) {
            evento.tabelas.forEach { tabela ->
                TabelaGradeVisualizacao(
                    tabela = tabela,
                    onSalvarNaBiblioteca = { tabelaParaNomear = tabela },
                    modifier = Modifier.testTag("detalhe_tabela_${tabela.id}"),
                )
            }
        }

        if (documentos.isNotEmpty()) {
            Text(
                text = "Documentos (${documentos.size})",
                style = MaterialTheme.typography.titleSmall,
                color = AgroForest,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                documentos.forEach { doc ->
                    AnexoTimelineItemCard(
                        anexo = doc,
                        onClick = {
                            val intent = AnexoStorageManager.criarIntentAbrirAnexo(context, doc)
                            if (intent == null) {
                                onFeedback("Arquivo \"${doc.titulo}\" não encontrado neste aparelho.")
                            } else {
                                runCatching { context.startActivity(intent) }
                                    .onFailure { onFeedback("Nenhum aplicativo disponível para abrir ${doc.tipo.rotulo}.") }
                            }
                        },
                    )
                }
            }
        }
    }

    val alvoNomear = tabelaParaNomear
    if (alvoNomear != null) {
        NomearTabelaDialog(
            nomeInicial = alvoNomear.titulo,
            onDismiss = { tabelaParaNomear = null },
            onConfirmar = { nomeEscolhido ->
                onSalvarTabelaComoModelo(alvoNomear, nomeEscolhido)
                tabelaParaNomear = null
            },
        )
    }
}

@Composable
private fun HdFotosHorizontalCarousel(
    fotos: List<AnexoEvento>,
    onAbrirExterno: (AnexoEvento) -> Unit,
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { fotos.size })
    val fotoAtual = fotos[pagerState.currentPage.coerceIn(0, fotos.lastIndex)]

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("carrossel_fotos_hd"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF141815)),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val anexo = fotos[page]
                val existe by produceState(initialValue = true, key1 = anexo.caminhoInterno) {
                    value = withContext(Dispatchers.IO) { AnexoStorageManager.arquivoExiste(anexo) }
                }
                val request = remember(anexo.caminhoInterno, context) {
                    ImageRequest.Builder(context)
                        .data(File(anexo.caminhoInterno))
                        .size(Size.ORIGINAL)
                        .crossfade(true)
                        .build()
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onAbrirExterno(anexo) },
                ) {
                    if (existe) {
                        AsyncImage(
                            model = request,
                            contentDescription = anexo.titulo,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BrokenImage,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = "Imagem local ausente",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.75f),
                            )
                        }
                    }
                }
            }

            if (fotos.size > 1) {
                Surface(
                    color = Color.Black.copy(alpha = 0.62f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${fotos.size}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = fotoAtual.titulo,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (fotos.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    repeat(fotos.size) { index ->
                        val ativa = index == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .size(if (ativa) 8.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (ativa) AgroForest else MaterialTheme.colorScheme.outlineVariant
                                ),
                        )
                    }
                }
            }
            TextButton(
                onClick = { onAbrirExterno(fotoAtual) },
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Abrir")
            }
        }
    }
}
