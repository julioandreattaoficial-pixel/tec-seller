package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.Demanda
import com.example.domain.RegrasNegocio
import com.example.ui.TecSellerUiState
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HojeScreen(
    state: TecSellerUiState,
    onNovaDemanda: () -> Unit,
    onEditarDemanda: (Demanda) -> Unit,
    onConcluirDemanda: (Demanda) -> Unit,
    onCancelarDemanda: (Demanda) -> Unit,
    onExcluirDemanda: (Demanda) -> Unit,
    onAbrirAgendaIntent: (Demanda) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hoje = state.hojeReferencia
    val ocultarSensiveis = state.prefs.pinAtivo && state.prefs.protegerClientesEInadimplencia && !state.acessoDesbloqueado
    val atrasadas = state.atrasadasHoje
    val paraHoje = state.demandasParaHoje
    val lembretesHoje = state.lembretesHoje

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize().testTag("hoje_screen_list"),
    ) {
        item(key = "hoje_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Today, contentDescription = null, tint = AgroForest)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Resumo de Hoje", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${hoje.formatPtBr()} • ${hoje.diaSemana.nomePt}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ResumoMetricaCard(
                        titulo = "Atrasadas",
                        valor = atrasadas.size.toString(),
                        bg = if (atrasadas.isNotEmpty()) AgroAlertRedBg else MaterialTheme.colorScheme.surface,
                        fg = if (atrasadas.isNotEmpty()) AgroAlertRed else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    ResumoMetricaCard(
                        titulo = "Prazo hoje",
                        valor = paraHoje.size.toString(),
                        bg = AgroForestContainer,
                        fg = AgroForest,
                        modifier = Modifier.weight(1f),
                    )
                    ResumoMetricaCard(
                        titulo = "Lembretes",
                        valor = lembretesHoje.size.toString(),
                        bg = AgroHarvestContainer,
                        fg = AgroOnHarvestContainer,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (atrasadas.isNotEmpty()) {
            item(key = "hoje_atrasadas_title") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = AgroAlertRed)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Atrasadas (${atrasadas.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = AgroAlertRed,
                    )
                }
            }
            items(atrasadas, key = { "h_atr_${it.id}" }) { demanda ->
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

        if (lembretesHoje.isNotEmpty()) {
            item(key = "hoje_lembretes_title") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = AgroHarvestAmber)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Lembretes programados para hoje (${lembretesHoje.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = AgroOnHarvestContainer,
                    )
                }
            }
            items(lembretesHoje, key = { "h_lemb_${it.demanda.id}_${it.numeroPasso}" }) { lemb ->
                val tipo = state.tiposPorId[lemb.demanda.tipoId]
                Card(
                    colors = CardDefaults.cardColors(containerColor = AgroHarvestContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, AgroHarvestAmber),
                    modifier = Modifier.fillMaxWidth().animateItem(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            IndicadorTipoAcessivel(
                                tipo = tipo,
                                modifier = Modifier.align(Alignment.CenterVertically),
                            )
                            Text(
                                text = "${lemb.horaLembrete.formatPtBr()} • ${RegrasNegocio.formatarAntecedenciaPtBr(lemb.antecedenciaMinutos)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = AgroOnHarvestContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.align(Alignment.CenterVertically),
                            )
                        }
                        if (!lemb.demanda.clienteNomeCache.isNullOrBlank()) {
                            Text(
                                text = if (ocultarSensiveis) "Cliente protegido (LGPD)" else "Cliente: ${lemb.demanda.clienteNomeCache}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        if (lemb.demanda.payload.lembrete01.isNotBlank()) {
                            Text("Entregador: ${lemb.demanda.payload.lembrete01}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (lemb.demanda.payload.lembrete02.isNotBlank()) {
                            Text("Superior: ${lemb.demanda.payload.lembrete02}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            text = "Prazo da demanda: ${lemb.demanda.prazoFinalData.formatPtBr()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item(key = "hoje_demandas_title") {
            Text(
                text = "Demandas com prazo hoje (${paraHoje.size})",
                style = MaterialTheme.typography.titleMedium,
                color = AgroForest,
            )
        }

        if (paraHoje.isEmpty() && atrasadas.isEmpty() && lembretesHoje.isEmpty()) {
            item(key = "hoje_vazio") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(bottom = 18.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_agro_banner),
                            contentDescription = "Resumo diário sem pendências",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("Tudo em dia hoje!", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Nenhuma demanda vencendo hoje nem lembretes pendentes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onNovaDemanda,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Nova Demanda para Hoje")
                        }
                    }
                }
            }
        } else {
            items(paraHoje, key = { "h_dem_${it.id}" }) { demanda ->
                DemandaCard(
                    demanda = demanda,
                    tipo = state.tiposPorId[demanda.tipoId],
                    atrasada = false,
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

@Composable
private fun ResumoMetricaCard(
    titulo: String,
    valor: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
        ) {
            Text(
                text = valor,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = fg,
            )
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
            )
        }
    }
}
