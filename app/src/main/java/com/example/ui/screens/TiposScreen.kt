package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.CategoriaDemanda
import com.example.domain.DefinicaoCampo
import com.example.domain.RegrasNegocio
import com.example.domain.TipoCampoExtra
import com.example.domain.TipoDemanda
import com.example.ui.TecSellerUiState
import com.example.ui.components.BoundedModalDialog
import com.example.ui.components.IndicadorTipoAcessivel
import com.example.ui.theme.AgroAlertRed
import com.example.ui.theme.AgroForest
import com.example.ui.theme.PaletaCoresTipos

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TiposScreen(
    state: TecSellerUiState,
    onAtualizarCorTipo: (TipoDemanda, Long) -> Unit,
    onCriarTipoCustomizado: (String, String, CategoriaDemanda, Long, List<DefinicaoCampo>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var mostrarDialogNovoTipo by remember { mutableStateOf(false) }
    var tipoEditandoCor by remember { mutableStateOf<TipoDemanda?>(null) }

    val internas = remember(state.tipos) { state.tipos.filter { it.categoria == CategoriaDemanda.INTERNA } }
    val externas = remember(state.tipos) { state.tipos.filter { it.categoria == CategoriaDemanda.EXTERNA } }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "header_tipos") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Tipos e Cores", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Personalize cores ou crie novos tipos com campos extras opcionais.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { mostrarDialogNovoTipo = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_novo_tipo"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Novo Tipo")
                }
            }
        }

        item(key = "cat_interna") {
            Text(
                text = "Categoria Interna (${internas.size})",
                style = MaterialTheme.typography.titleMedium,
                color = AgroForest,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        items(internas, key = { it.id }) { tipo ->
            TipoItemCard(
                tipo = tipo,
                onTrocarCor = { tipoEditandoCor = tipo },
                modifier = Modifier.animateItem(),
            )
        }

        item(key = "cat_externa") {
            Text(
                text = "Categoria Externa (${externas.size})",
                style = MaterialTheme.typography.titleMedium,
                color = AgroForest,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        items(externas, key = { it.id }) { tipo ->
            TipoItemCard(
                tipo = tipo,
                onTrocarCor = { tipoEditandoCor = tipo },
                modifier = Modifier.animateItem(),
            )
        }
    }

    if (tipoEditandoCor != null) {
        val alvo = tipoEditandoCor!!
        BoundedModalDialog(
            onDismissRequest = { tipoEditandoCor = null },
            maxWidth = 420.dp,
            header = {
                Text(
                    text = "Cor de \"${alvo.nome}\"",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                )
            },
            footer = {
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    OutlinedButton(
                        onClick = { tipoEditandoCor = null },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Fechar")
                    }
                }
            },
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PaletaCoresTipos.forEach { (nomeCor, hex) ->
                    val selecionada = alvo.corHex == hex
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (selecionada) 3.dp else 1.dp,
                                color = if (selecionada) Color.Black else Color.White,
                                shape = CircleShape,
                            )
                            .clickable {
                                onAtualizarCorTipo(alvo, hex)
                                tipoEditandoCor = null
                            },
                    ) {
                        if (selecionada) {
                            Icon(Icons.Filled.Check, contentDescription = nomeCor, tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (mostrarDialogNovoTipo) {
        NovoTipoDialog(
            onDismiss = { mostrarDialogNovoTipo = false },
            onCriar = { nome, sigla, cat, cor, campos ->
                onCriarTipoCustomizado(nome, sigla, cat, cor, campos)
                mostrarDialogNovoTipo = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TipoItemCard(
    tipo: TipoDemanda,
    onTrocarCor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resumoCampos = remember(tipo.esquemaCampos) {
        if (tipo.esquemaCampos.isEmpty()) {
            "Apenas campos comuns"
        } else {
            "Campos: " + tipo.esquemaCampos.joinToString(", ") { it.rotulo }
        }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(12.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                // FlowRow: se o chip do tipo ocupar a linha toda, o rótulo
                // "Padrão"/"Personalizado" desce para a linha de baixo em vez
                // de ser espremido e quebrar letra por letra.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IndicadorTipoAcessivel(
                        tipo = tipo,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                    Text(
                        text = if (tipo.isPredefinido) "Padrão" else "Personalizado",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
                Text(
                    text = resumoCampos,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onTrocarCor,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_cor_${tipo.id}"),
            ) {
                Icon(Icons.Filled.Palette, contentDescription = "Alterar cor de ${tipo.nome}", tint = Color(tipo.corHex))
            }
        }
    }
}

private data class CampoDraft(
    val rotulo: String = "",
    val tipoDado: TipoCampoExtra = TipoCampoExtra.TEXTO,
    val obrigatorio: Boolean = false,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NovoTipoDialog(
    onDismiss: () -> Unit,
    onCriar: (String, String, CategoriaDemanda, Long, List<DefinicaoCampo>) -> Unit,
) {
    var nome by remember { mutableStateOf("") }
    var sigla by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf(CategoriaDemanda.EXTERNA) }
    var corHex by remember { mutableLongStateOf(PaletaCoresTipos.first().second) }
    val camposExtras = remember { mutableStateListOf<CampoDraft>() }

    BoundedModalDialog(
        onDismissRequest = onDismiss,
        maxWidth = 520.dp,
        modifier = Modifier.testTag("dialog_novo_tipo"),
        header = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                Text("Criar Novo Tipo (+)", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Herda todos os campos comuns automaticamente. Adicione campos extras opcionais abaixo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                    enabled = nome.isNotBlank(),
                    onClick = {
                        val definicoes = camposExtras
                            .filter { it.rotulo.isNotBlank() }
                            .map {
                                DefinicaoCampo(
                                    chave = if (it.tipoDado == TipoCampoExtra.CLIENTE) "cliente" else RegrasNegocio.normalizarChaveCustom(it.rotulo),
                                    rotulo = it.rotulo.trim(),
                                    tipoDado = it.tipoDado,
                                    obrigatorio = it.obrigatorio,
                                )
                            }
                        onCriar(nome.trim(), sigla, categoria, corHex, definicoes)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("btn_salvar_novo_tipo"),
                ) {
                    Text("Criar Tipo")
                }
            }
        },
    ) {

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nome,
                        onValueChange = { nome = it },
                        label = { Text("Nome do tipo *") },
                        singleLine = true,
                        modifier = Modifier.weight(1.6f).testTag("input_novo_tipo_nome"),
                    )
                    OutlinedTextField(
                        value = sigla,
                        onValueChange = { sigla = it.take(4).uppercase() },
                        label = { Text("Sigla") },
                        placeholder = { Text("VIS") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoriaDemanda.entries.forEach { cat ->
                        FilterChip(
                            selected = categoria == cat,
                            onClick = { categoria = cat },
                            label = { Text(cat.rotulo) },
                        )
                    }
                }

                Text("Cor identificadora:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PaletaCoresTipos.forEach { (nomeCor, hex) ->
                        val sel = corHex == hex
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (sel) 3.dp else 1.dp,
                                    color = if (sel) Color.Black else Color.White,
                                    shape = CircleShape,
                                )
                                .clickable { corHex = hex },
                        ) {
                            if (sel) Icon(Icons.Filled.Check, contentDescription = nomeCor, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                HorizontalDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Campos extras opcionais", style = MaterialTheme.typography.labelLarge)
                    OutlinedButton(onClick = { camposExtras.add(CampoDraft()) }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Campo")
                    }
                }

                camposExtras.forEachIndexed { idx, campo ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = campo.rotulo,
                                    onValueChange = { camposExtras[idx] = campo.copy(rotulo = it) },
                                    label = { Text("Nome do campo") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { camposExtras.removeAt(idx) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remover", tint = AgroAlertRed)
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    TipoCampoExtra.TEXTO to "Texto",
                                    TipoCampoExtra.TEXTO_LONGO to "Texto longo",
                                    TipoCampoExtra.INTEIRO to "Número",
                                    TipoCampoExtra.DATA to "Data",
                                    TipoCampoExtra.CLIENTE to "Cliente",
                                ).forEach { (td, label) ->
                                    FilterChip(
                                        selected = campo.tipoDado == td,
                                        onClick = { camposExtras[idx] = campo.copy(tipoDado = td) },
                                        label = { Text(label) },
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = campo.obrigatorio,
                                    onCheckedChange = { camposExtras[idx] = campo.copy(obrigatorio = it) },
                                )
                                Text("Campo obrigatório", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
    }
}
