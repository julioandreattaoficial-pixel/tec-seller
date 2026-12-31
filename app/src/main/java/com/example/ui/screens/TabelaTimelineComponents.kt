package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.TabelaEvento
import com.example.domain.TabelaSalva
import com.example.ui.components.BoundedModalDialog
import com.example.ui.theme.AgroAlertRed
import com.example.ui.theme.AgroForest
import com.example.ui.theme.AgroForestContainer
import com.example.ui.theme.AgroOnForestContainer
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TabelaGradeEditorCard(
    tabela: TabelaEvento,
    indiceTabela: Int,
    onChange: (TabelaEvento) -> Unit,
    onRemoverTabela: (() -> Unit)? = null,
    onSolicitarSalvarModelo: ((TabelaEvento) -> Unit)? = null,
    exibirCampoTitulo: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val cols = tabela.colunas.ifEmpty { listOf("Coluna 1", "Coluna 2") }
    val rows = if (tabela.linhas.isEmpty()) listOf(List(cols.size) { "" }) else tabela.linhas
    val scrollHorizontal = rememberScrollState()

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_editor_tabela_$indiceTabela"),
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Filled.TableChart,
                        contentDescription = null,
                        tint = AgroForest,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (exibirCampoTitulo) "Tabela ${indiceTabela + 1}" else "Grade de colunas e dados",
                        style = MaterialTheme.typography.titleSmall,
                        color = AgroForest,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (onRemoverTabela != null) {
                    IconButton(
                        onClick = onRemoverTabela,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_remover_tabela_$indiceTabela"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Remover tabela",
                            tint = AgroAlertRed,
                        )
                    }
                }
            }

            if (exibirCampoTitulo) {
                OutlinedTextField(
                    value = tabela.titulo,
                    onValueChange = { novo -> onChange(tabela.copy(titulo = novo)) },
                    label = { Text("Nome / título da tabela *") },
                    placeholder = { Text("Ex: Análise de solo, Produtos aplicados...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_titulo_tabela_$indiceTabela"),
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val novasCols = cols + "Coluna ${cols.size + 1}"
                        val novasRows = rows.map { it + "" }
                        onChange(tabela.copy(colunas = novasCols, linhas = novasRows))
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_add_coluna_tabela_$indiceTabela"),
                ) {
                    Icon(Icons.Filled.ViewColumn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("+ Coluna")
                }
                OutlinedButton(
                    onClick = {
                        val novasRows = rows + listOf(List(cols.size) { "" })
                        onChange(tabela.copy(colunas = cols, linhas = novasRows))
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_add_linha_tabela_$indiceTabela"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("+ Linha")
                }
                if (onSolicitarSalvarModelo != null) {
                    OutlinedButton(
                        onClick = { onSolicitarSalvarModelo(tabela.copy(colunas = cols, linhas = rows)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_salvar_modelo_tabela_$indiceTabela"),
                    ) {
                        Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Salvar modelo")
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollHorizontal)
                    .padding(bottom = 4.dp),
            ) {
                // Cabeçalho editável das colunas
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.width(34.dp),
                    ) {
                        Text(
                            text = "#",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    cols.forEachIndexed { colIdx, colNome ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.width(164.dp),
                        ) {
                            OutlinedTextField(
                                value = colNome,
                                onValueChange = { novoCol ->
                                    val novasCols = cols.toMutableList().apply { set(colIdx, novoCol) }
                                    onChange(tabela.copy(colunas = novasCols, linhas = rows))
                                },
                                label = { Text("Col ${colIdx + 1}") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("col_tabela_${indiceTabela}_$colIdx"),
                            )
                            if (cols.size > 1) {
                                IconButton(
                                    onClick = {
                                        val novasCols = cols.filterIndexed { i, _ -> i != colIdx }
                                        val novasRows = rows.map { row ->
                                            row.filterIndexed { i, _ -> i != colIdx }
                                        }
                                        onChange(tabela.copy(colunas = novasCols, linhas = novasRows))
                                    },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remover coluna ${colIdx + 1}",
                                        tint = AgroAlertRed,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Linhas editáveis
                rows.forEachIndexed { rowIdx, linha ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.width(34.dp),
                        ) {
                            Text(
                                text = "${rowIdx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = AgroForest,
                            )
                        }
                        cols.indices.forEach { colIdx ->
                            val valor = linha.getOrElse(colIdx) { "" }
                            OutlinedTextField(
                                value = valor,
                                onValueChange = { novoValor ->
                                    val linhaAjustada = List(cols.size) { c ->
                                        if (c == colIdx) novoValor else linha.getOrElse(c) { "" }
                                    }
                                    val novasRows = rows.toMutableList().apply { set(rowIdx, linhaAjustada) }
                                    onChange(tabela.copy(colunas = cols, linhas = novasRows))
                                },
                                placeholder = { Text("Dado") },
                                singleLine = true,
                                modifier = Modifier
                                    .width(164.dp)
                                    .testTag("celula_tabela_${indiceTabela}_${rowIdx}_$colIdx"),
                            )
                        }
                        if (rows.size > 1) {
                            IconButton(
                                onClick = {
                                    val novasRows = rows.filterIndexed { i, _ -> i != rowIdx }
                                    onChange(tabela.copy(colunas = cols, linhas = novasRows))
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_remover_linha_${indiceTabela}_$rowIdx"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Remover linha ${rowIdx + 1}",
                                    tint = AgroAlertRed,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabelaGradeVisualizacao(
    tabela: TabelaEvento,
    onSalvarNaBiblioteca: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cols = tabela.colunas.ifEmpty { listOf("Coluna 1") }
    val scrollHorizontal = rememberScrollState()

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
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
                    Icon(
                        imageVector = Icons.Filled.TableChart,
                        contentDescription = null,
                        tint = AgroForest,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tabela.titulo.ifBlank { "Tabela" },
                        style = MaterialTheme.typography.titleSmall,
                        color = AgroForest,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (onSalvarNaBiblioteca != null) {
                    TextButton(
                        onClick = onSalvarNaBiblioteca,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Salvar modelo")
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollHorizontal)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
            ) {
                Row(
                    modifier = Modifier.background(AgroForestContainer),
                ) {
                    cols.forEach { colNome ->
                        Text(
                            text = colNome.ifBlank { "-" },
                            style = MaterialTheme.typography.labelLarge,
                            color = AgroOnForestContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .widthIn(min = 120.dp, max = 220.dp)
                                .width(136.dp)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }
                if (tabela.linhas.isEmpty()) {
                    Text(
                        text = "Sem linhas preenchidas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp),
                    )
                } else {
                    tabela.linhas.forEachIndexed { rowIdx, linha ->
                        val rowBg = if (rowIdx % 2 == 1) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                        Row(
                            modifier = Modifier
                                .background(rowBg)
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            cols.indices.forEach { colIdx ->
                                val cel = linha.getOrElse(colIdx) { "" }
                                Text(
                                    text = cel.ifBlank { "-" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .widthIn(min = 120.dp, max = 220.dp)
                                        .width(136.dp)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SelecionarTabelaSalvaDialog(
    tabelasSalvas: List<TabelaSalva>,
    onDismiss: () -> Unit,
    onSelecionar: (TabelaSalva) -> Unit,
) {
    BoundedModalDialog(
        onDismissRequest = onDismiss,
        maxWidth = 520.dp,
        modifier = Modifier.testTag("dialog_selecionar_tabela_salva"),
        header = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Usar tabela salva", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Os cabeçalhos e dados serão copiados de forma independente para este evento.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text("Fechar")
                }
            }
        },
    ) {
        if (tabelasSalvas.isEmpty()) {
            Text(
                text = "Nenhuma tabela salva ainda. Monte uma tabela no evento ou crie modelos em Configurações para reutilizar aqui.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            tabelasSalvas.forEach { modelo ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelecionar(modelo) }
                        .testTag("item_tabela_salva_picker_${modelo.id}"),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = modelo.nome,
                                style = MaterialTheme.typography.titleMedium,
                                color = AgroForest,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${modelo.colunas.size} col. • ${modelo.linhas.size} lin.",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "Colunas: ${modelo.colunas.joinToString(" | ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NomearTabelaDialog(
    nomeInicial: String,
    onDismiss: () -> Unit,
    onConfirmar: (String) -> Unit,
) {
    var nome by remember { mutableStateOf(nomeInicial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Salvar tabela para reutilizar") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "A estrutura e os dados atuais serão salvos na biblioteca em Configurações.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it },
                    label = { Text("Nome da tabela *") },
                    placeholder = { Text("Ex: Análise foliar padrão") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_nome_tabela_salva"),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = nome.isNotBlank(),
                onClick = { onConfirmar(nome.trim()) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_confirmar_salvar_tabela"),
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("Cancelar")
            }
        },
        modifier = Modifier.testTag("dialog_nomear_tabela"),
    )
}

@Composable
fun TabelaSalvaEditorDialog(
    tabelaEdicao: TabelaSalva?,
    onDismiss: () -> Unit,
    onSalvar: (TabelaSalva) -> Unit,
) {
    var nome by remember { mutableStateOf(tabelaEdicao?.nome ?: "") }
    var grade by remember {
        mutableStateOf(
            TabelaEvento(
                id = tabelaEdicao?.id ?: UUID.randomUUID().toString(),
                titulo = tabelaEdicao?.nome ?: "",
                colunas = tabelaEdicao?.colunas?.ifEmpty { listOf("Item", "Valor") } ?: listOf("Item", "Valor"),
                linhas = tabelaEdicao?.linhas?.ifEmpty { listOf(listOf("", "")) } ?: listOf(listOf("", "")),
            )
        )
    }

    BoundedModalDialog(
        onDismissRequest = onDismiss,
        maxWidth = 600.dp,
        modifier = Modifier.testTag("dialog_editor_tabela_salva"),
        header = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
            ) {
                Text(
                    text = if (tabelaEdicao == null) "Nova Tabela Salva" else "Editar Tabela Salva",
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
                    .padding(horizontal = 18.dp, vertical = 12.dp),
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
                        val agora = System.currentTimeMillis()
                        onSalvar(
                            TabelaSalva(
                                id = tabelaEdicao?.id ?: UUID.randomUUID().toString(),
                                nome = nome.trim(),
                                colunas = grade.colunas,
                                linhas = grade.linhas,
                                createdAt = tabelaEdicao?.createdAt ?: agora,
                                updatedAt = agora,
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1.2f)
                        .minimumInteractiveComponentSize()
                        .testTag("btn_salvar_tabela_salva_config"),
                ) {
                    Text("Salvar tabela")
                }
            }
        },
    ) {
        OutlinedTextField(
            value = nome,
            onValueChange = { nome = it },
            label = { Text("Nome da tabela na biblioteca *") },
            placeholder = { Text("Ex: Recomendação padrão café") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_nome_tabela_config"),
        )
        TabelaGradeEditorCard(
            tabela = grade,
            indiceTabela = 0,
            onChange = { grade = it },
            exibirCampoTitulo = false,
        )
    }
}
