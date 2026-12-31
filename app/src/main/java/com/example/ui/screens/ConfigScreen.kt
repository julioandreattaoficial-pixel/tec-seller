package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DiaSemana
import com.example.domain.HoraSimples
import com.example.domain.TabelaSalva
import com.example.notifications.NotificacaoHelper
import com.example.ui.TecSellerUiState
import com.example.ui.theme.AgroAlertRed
import com.example.ui.theme.AgroForest
import com.example.ui.theme.AgroHarvestContainer
import com.example.ui.theme.AgroOnHarvestContainer
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import java.util.Date

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen(
    state: TecSellerUiState,
    onSalvarConfigGoogle: (String, String, Boolean, Boolean) -> Unit,
    onDesconectarGoogle: () -> Unit,
    onSincronizarAgora: () -> Unit,
    onExportarBackupJson: suspend () -> String,
    onImportarBackupJson: (String) -> Unit,
    onFeedback: (String) -> Unit,
    onDefinirPin: (String) -> Unit,
    onDesativarPin: () -> Unit,
    onSetProtegerLgpd: (Boolean) -> Unit,
    onBloquearAgora: () -> Unit,
    onSalvarConfigNotificacoes: (Boolean, Boolean, Int, Int, Set<DiaSemana>, String?) -> Unit,
    onTestarNotificacaoResumo: () -> Unit,
    onSalvarTabelaModelo: (TabelaSalva) -> Unit,
    onExcluirTabelaModelo: (TabelaSalva) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tokenInput by remember(state.prefs.googleAccessToken) { mutableStateOf(state.prefs.googleAccessToken) }
    var emailInput by remember(state.prefs.googleEmailConta) { mutableStateOf(state.prefs.googleEmailConta) }
    var autoSync by remember(state.prefs.googleAutoSync) { mutableStateOf(state.prefs.googleAutoSync) }
    var removerAoConcluir by remember(state.prefs.removerEventoAoConcluir) { mutableStateOf(state.prefs.removerEventoAoConcluir) }

    var novoPin by remember { mutableStateOf("") }
    var mostrarSeletorHorario by remember { mutableStateOf(false) }
    var mostrarEditorTabela by remember { mutableStateOf(false) }
    var tabelaEmEdicao by remember { mutableStateOf<TabelaSalva?>(null) }
    var tabelaParaExcluir by remember { mutableStateOf<TabelaSalva?>(null) }
    var temPermissaoNotif by remember {
        mutableStateOf(NotificacaoHelper.temPermissaoNotificacao(context))
    }

    val permissaoNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { concedida ->
        temPermissaoNotif = concedida || NotificacaoHelper.temPermissaoNotificacao(context)
        if (concedida) {
            onFeedback("Notificações autorizadas neste dispositivo.")
        } else {
            onFeedback("Permissão de notificação negada nas configurações do aparelho.")
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportarBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    onFeedback("Backup JSON exportado com sucesso.")
                }.onFailure { e ->
                    onFeedback("Erro ao exportar JSON: ${e.message}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("Arquivo ilegível")
            }.onSuccess { conteudo ->
                onImportarBackupJson(conteudo)
            }.onFailure { e ->
                onFeedback("Erro ao abrir arquivo: ${e.message}")
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("config_lista"),
    ) {
        item(key = "header_cfg") {
            Text("Configurações e Sincronização", style = MaterialTheme.typography.titleLarge)
        }

        // BLOCO 1: NOTIFICAÇÕES E RESUMO DIÁRIO
        item(key = "card_notificacoes") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_config_notificacoes"),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = AgroForest)
                        Spacer(Modifier.width(8.dp))
                        Text("Notificações e Resumo Diário", style = MaterialTheme.typography.titleMedium)
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !temPermissaoNotif) {
                        Surface(
                            color = AgroHarvestContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(10.dp),
                            ) {
                                Text(
                                    text = "Permita notificações para receber os lembretes das tarefas, prazos expirando e o resumo diário.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AgroOnHarvestContainer,
                                )
                                Button(
                                    onClick = {
                                        permissaoNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("btn_pedir_permissao_notif"),
                                ) {
                                    Text("Permitir notificações")
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Alertar lembretes e prazos vencendo", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Dispara no horário dos lembretes regressivos e no vencimento.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.prefs.notificacoesLembretesAtivas,
                            onCheckedChange = { ativo ->
                                if (ativo && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !temPermissaoNotif) {
                                    permissaoNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onSalvarConfigNotificacoes(
                                    ativo,
                                    state.prefs.resumoDiarioAtivo,
                                    state.prefs.resumoDiarioHora,
                                    state.prefs.resumoDiarioMinuto,
                                    state.prefs.resumoDiarioDiasSemana,
                                    if (ativo) "Alertas de lembretes ativados." else "Alertas de lembretes desativados.",
                                )
                            },
                            modifier = Modifier.testTag("switch_notif_lembretes"),
                        )
                    }

                    HorizontalDivider()

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notificação diária do resumo", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Abre diretamente a página Resumo do Dia (Hoje) ao tocar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.prefs.resumoDiarioAtivo,
                            onCheckedChange = { ativo ->
                                if (ativo && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !temPermissaoNotif) {
                                    permissaoNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onSalvarConfigNotificacoes(
                                    state.prefs.notificacoesLembretesAtivas,
                                    ativo,
                                    state.prefs.resumoDiarioHora,
                                    state.prefs.resumoDiarioMinuto,
                                    state.prefs.resumoDiarioDiasSemana,
                                    if (ativo) "Notificação diária ativada." else "Notificação diária desativada.",
                                )
                            },
                            modifier = Modifier.testTag("switch_notif_resumo"),
                        )
                    }

                    if (state.prefs.resumoDiarioAtivo) {
                        val horarioTexto = HoraSimples(
                            state.prefs.resumoDiarioHora,
                            state.prefs.resumoDiarioMinuto,
                        ).formatPtBr()

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, tint = AgroForest)
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text("Horário padrão do aviso", style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        text = horarioTexto,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("txt_horario_resumo"),
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { mostrarSeletorHorario = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_alterar_horario_resumo"),
                            ) {
                                Text("Alterar horário")
                            }
                        }

                        Text("Dias da semana do resumo:", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            DiaSemana.entries.forEach { dia ->
                                val selecionado = dia in state.prefs.resumoDiarioDiasSemana
                                FilterChip(
                                    selected = selecionado,
                                    onClick = {
                                        val atualizado = if (selecionado) {
                                            state.prefs.resumoDiarioDiasSemana - dia
                                        } else {
                                            state.prefs.resumoDiarioDiasSemana + dia
                                        }
                                        onSalvarConfigNotificacoes(
                                            state.prefs.notificacoesLembretesAtivas,
                                            state.prefs.resumoDiarioAtivo,
                                            state.prefs.resumoDiarioHora,
                                            state.prefs.resumoDiarioMinuto,
                                            atualizado,
                                            null,
                                        )
                                    },
                                    label = { Text(dia.abreviacaoPt) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("chip_dia_resumo_${dia.name}"),
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !temPermissaoNotif) {
                                    permissaoNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onTestarNotificacaoResumo()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("btn_testar_notificacao_resumo"),
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Testar notificação do resumo")
                        }
                    }
                }
            }
        }

        // BLOCO 2: TABELAS SALVAS PARA EVENTOS
        item(key = "card_tabelas_salvas") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_config_tabelas_salvas"),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.TableChart, contentDescription = null, tint = AgroForest)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Tabelas Salvas (${state.tabelasSalvas.size})",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                tabelaEmEdicao = null
                                mostrarEditorTabela = true
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("btn_nova_tabela_config"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Nova tabela")
                        }
                    }

                    Text(
                        text = "Modelos de tabela com colunas e dados salvos para copiar em novos eventos da linha do tempo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (state.tabelasSalvas.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Nenhuma tabela salva ainda. Crie uma aqui ou salve diretamente a partir de um evento na ficha do cliente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.tabelasSalvas.forEach { tabela ->
                                Surface(
                                    color = MaterialTheme.colorScheme.background,
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("item_tabela_config_${tabela.id}"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tabela.nome,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = AgroForest,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = "${tabela.colunas.size} col. • ${tabela.linhas.size} lin. • ${tabela.colunas.joinToString(" | ")}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                tabelaEmEdicao = tabela
                                                mostrarEditorTabela = true
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("btn_editar_tabela_config_${tabela.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "Editar tabela ${tabela.nome}",
                                                tint = AgroForest,
                                            )
                                        }
                                        IconButton(
                                            onClick = { tabelaParaExcluir = tabela },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("btn_excluir_tabela_config_${tabela.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Excluir tabela ${tabela.nome}",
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

        // BLOCO 3: GOOGLE AGENDA v1 UNIDIRECIONAL
        item(key = "card_google_agenda") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null, tint = AgroForest)
                        Spacer(Modifier.width(8.dp))
                        Text("Google Agenda (v1 Unidirecional)", style = MaterialTheme.typography.titleMedium)
                    }

                    Surface(
                        color = AgroHarvestContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(10.dp)) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = AgroOnHarvestContainer)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Ambiente Preview / OAuth: o provisionamento automático OAuth neste projeto não possui permissão GCP ativa e o emulador de preview não traz conta Google pessoal conectada. Todas as demandas entram na fila local (Outbox) de forma idempotente (extendedProperties) e podem ser enviadas via token OAuth ou pelo botão de Agenda no card.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AgroOnHarvestContainer,
                            )
                        }
                    }

                    Text(
                        text = "Destino: Agenda principal (primary) • Pendentes na fila: ${state.outbox.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = AgroForest,
                    )

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("E-mail da conta Google (referência)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("Token OAuth 2.0 Bearer (escopo calendar.events)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_google_oauth_token"),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Sincronizar automaticamente ao salvar", modifier = Modifier.weight(1f))
                        Switch(checked = autoSync, onCheckedChange = { autoSync = it })
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Remover evento ao concluir (senão marca [CONCLUÍDA])", modifier = Modifier.weight(1f))
                        Switch(checked = removerAoConcluir, onCheckedChange = { removerAoConcluir = it })
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onSalvarConfigGoogle(tokenInput, emailInput, autoSync, removerAoConcluir) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) {
                            Text("Salvar Config")
                        }
                        OutlinedButton(
                            onClick = onSincronizarAgora,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("btn_sync_agora"),
                        ) {
                            Text("Sincronizar (${state.outbox.size})")
                        }
                    }

                    if (state.prefs.googleAccessToken.isNotBlank()) {
                        OutlinedButton(
                            onClick = onDesconectarGoogle,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Desconectar token deste aparelho", color = AgroAlertRed)
                        }
                    }
                }
            }
        }

        // BLOCO 2: BACKUP JSON E LIMITAÇÃO DE DISPOSITIVO ÚNICO
        item(key = "card_backup_json") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Text("Backup Local e Portabilidade JSON", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Limitação de dispositivo único: localidades, clientes, demandas e registros da linha do tempo ficam salvos apenas no banco Room deste aparelho. Exporte/importe o .json para transferir dados estruturados; fotos, PDFs e DOCXs anexados permanecem armazenados na pasta interna segura deste dispositivo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val ultimoBackupTexto = state.prefs.ultimoBackupTimestamp?.let { ts ->
                        "Último backup: " + DateFormat.format("dd/MM/yyyy HH:mm", Date(ts)).toString()
                    } ?: "Nenhum backup exportado ainda."
                    Text(
                        text = ultimoBackupTexto,
                        style = MaterialTheme.typography.labelMedium,
                        color = AgroForest,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { exportLauncher.launch("tec-seller-backup.json") },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("btn_exportar_json"),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Exportar JSON")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("btn_importar_json"),
                        ) {
                            Icon(Icons.Filled.Upload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Importar JSON")
                        }
                    }
                }
            }
        }

        // BLOCO 3: PRIVACIDADE E LGPD
        item(key = "card_lgpd") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = AgroForest)
                        Spacer(Modifier.width(8.dp))
                        Text("Segurança e LGPD", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Proteja fichas de clientes e cobranças de inadimplência com um PIN de 4 a 6 dígitos neste dispositivo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Ocultar clientes e inadimplência até digitar PIN", modifier = Modifier.weight(1f))
                        Switch(
                            checked = state.prefs.protegerClientesEInadimplencia,
                            onCheckedChange = onSetProtegerLgpd,
                        )
                    }

                    HorizontalDivider()

                    OutlinedTextField(
                        value = novoPin,
                        onValueChange = { raw -> novoPin = raw.filter { it.isDigit() }.take(6) },
                        label = { Text(if (state.prefs.pinAtivo) "Alterar PIN (4 a 6 dígitos)" else "Definir PIN (4 a 6 dígitos)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth().testTag("input_config_pin"),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            enabled = novoPin.length in 4..6,
                            onClick = {
                                onDefinirPin(novoPin)
                                novoPin = ""
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_ativar_pin"),
                        ) {
                            Text(if (state.prefs.pinAtivo) "Atualizar PIN" else "Ativar PIN LGPD")
                        }
                        if (state.prefs.pinAtivo) {
                            OutlinedButton(
                                onClick = onBloquearAgora,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            ) {
                                Text("Bloquear agora")
                            }
                        }
                    }

                    if (state.prefs.pinAtivo) {
                        OutlinedButton(
                            onClick = onDesativarPin,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Desativar PIN", color = AgroAlertRed)
                        }
                    }
                }
            }
        }
    }

    if (mostrarSeletorHorario) {
        val timeState = rememberTimePickerState(
            initialHour = state.prefs.resumoDiarioHora,
            initialMinute = state.prefs.resumoDiarioMinuto,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { mostrarSeletorHorario = false },
            title = { Text("Horário do resumo diário") },
            text = {
                TimePicker(state = timeState)
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarSeletorHorario = false
                        val fmt = HoraSimples(timeState.hour, timeState.minute).formatPtBr()
                        onSalvarConfigNotificacoes(
                            state.prefs.notificacoesLembretesAtivas,
                            state.prefs.resumoDiarioAtivo,
                            timeState.hour,
                            timeState.minute,
                            state.prefs.resumoDiarioDiasSemana,
                            "Resumo diário atualizado para $fmt.",
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_confirmar_horario_resumo"),
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mostrarSeletorHorario = false },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text("Cancelar")
                }
            },
            modifier = Modifier.testTag("dialog_horario_resumo"),
        )
    }

    if (mostrarEditorTabela) {
        TabelaSalvaEditorDialog(
            tabelaEdicao = tabelaEmEdicao,
            onDismiss = {
                mostrarEditorTabela = false
                tabelaEmEdicao = null
            },
            onSalvar = { tabelaSalva ->
                onSalvarTabelaModelo(tabelaSalva)
                mostrarEditorTabela = false
                tabelaEmEdicao = null
            },
        )
    }

    val alvoExclusao = tabelaParaExcluir
    if (alvoExclusao != null) {
        AlertDialog(
            onDismissRequest = { tabelaParaExcluir = null },
            title = { Text("Excluir tabela salva?") },
            text = {
                Text("Deseja remover o modelo \"${alvoExclusao.nome}\" da biblioteca? Eventos passados que já usaram esta tabela não serão alterados.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onExcluirTabelaModelo(alvoExclusao)
                        tabelaParaExcluir = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AgroAlertRed,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_confirmar_excluir_tabela_config"),
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { tabelaParaExcluir = null },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text("Cancelar")
                }
            },
        )
    }
}
