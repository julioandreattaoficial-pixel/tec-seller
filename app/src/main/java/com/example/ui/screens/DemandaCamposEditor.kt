package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.Cliente
import com.example.domain.CulturaEspacamento
import com.example.domain.DadosEspecificosPayload
import com.example.domain.DataSimples
import com.example.domain.ItemProduto
import com.example.domain.Localidade
import com.example.domain.PropriedadeCliente
import com.example.domain.RegrasNegocio
import com.example.domain.SeedTipos
import com.example.domain.TipoCampoExtra
import com.example.domain.TipoDemanda
import com.example.ui.components.LocalidadeSelectorField
import com.example.ui.theme.AgroAlertRed
import com.example.ui.theme.AgroForest
import com.example.ui.theme.AgroForestContainer
import com.example.ui.theme.AgroHarvestContainer
import com.example.ui.theme.AgroOnHarvestContainer
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DemandaCamposEspecificosEditor(
    tipo: TipoDemanda,
    payload: DadosEspecificosPayload,
    onPayloadChange: (DadosEspecificosPayload) -> Unit,
    clientes: List<Cliente>,
    localidades: List<Localidade>,
    clienteSelecionado: Cliente?,
    onSelecionarCliente: (Cliente?) -> Unit,
    propriedadeSelecionadaId: String? = null,
    onSelecionarPropriedade: (PropriedadeCliente?) -> Unit = {},
    onCriarClienteRapido: suspend (Cliente, Localidade?) -> Cliente,
) {
    val campos = tipo.esquemaCampos
    val precisaCliente = campos.any { it.tipoDado == TipoCampoExtra.CLIENTE }
    val localidadesPorId = remember(localidades) { localidades.associateBy { it.id } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (precisaCliente) {
            ClienteAutocompleteField(
                clientes = clientes,
                localidades = localidades,
                clienteSelecionado = clienteSelecionado,
                onSelecionarCliente = onSelecionarCliente,
                onCriarClienteRapido = onCriarClienteRapido,
            )

            val propsCliente = clienteSelecionado?.propriedadesEfetivas.orEmpty()
            if (clienteSelecionado != null && propsCliente.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("seletor_propriedade_demanda"),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Agriculture,
                                contentDescription = null,
                                tint = AgroForest,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Propriedade do cliente (opcional)",
                                style = MaterialTheme.typography.labelLarge,
                                color = AgroForest,
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            FilterChip(
                                selected = propriedadeSelecionadaId == null,
                                onClick = { onSelecionarPropriedade(null) },
                                label = { Text("Nenhuma") },
                                modifier = Modifier.testTag("chip_demanda_prop_nenhuma"),
                            )
                            propsCliente.forEachIndexed { idx, prop ->
                                val rotulo = prop.formatResumo(localidadesPorId)
                                    .ifBlank { prop.localizacao.trim() }
                                    .ifBlank { "Propriedade ${idx + 1}" }
                                FilterChip(
                                    selected = propriedadeSelecionadaId == prop.id,
                                    onClick = {
                                        val nova = if (propriedadeSelecionadaId == prop.id) null else prop
                                        onSelecionarPropriedade(nova)
                                    },
                                    label = { Text(rotulo) },
                                    modifier = Modifier.testTag("chip_demanda_prop_${prop.id}"),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (tipo.isPredefinido) {
            when (tipo.id) {
                SeedTipos.ID_BALCAO, SeedTipos.ID_ESTOQUE, SeedTipos.ID_DIGITAL -> {
                    OutlinedTextField(
                        value = payload.descricaoTarefa,
                        onValueChange = { onPayloadChange(payload.copy(descricaoTarefa = it)) },
                        label = { Text("Descrição da tarefa *") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campo_descricao_tarefa"),
                    )
                }

                SeedTipos.ID_ORCAMENTO -> Unit // Apenas cliente + campos comuns

                SeedTipos.ID_NOTA_FATURAR -> {
                    ProdutosListaEditor(
                        produtos = payload.produtos,
                        onChange = { onPayloadChange(payload.copy(produtos = it)) },
                    )
                    val condValida = payload.condicaoPagamento.isEmpty() ||
                        RegrasNegocio.validarCondicaoPagamento(payload.condicaoPagamento)
                    OutlinedTextField(
                        value = payload.condicaoPagamento,
                        onValueChange = { raw ->
                            onPayloadChange(payload.copy(condicaoPagamento = RegrasNegocio.sanitizarCondicaoPagamento(raw)))
                        },
                        label = { Text("Condição de pagamento (3 dígitos NNN) *") },
                        placeholder = { Text("030") },
                        isError = payload.condicaoPagamento.isNotEmpty() && !condValida,
                        supportingText = {
                            Text(
                                if (condValida) "Formato numérico exato de 3 dígitos (ex: 030, 045)"
                                else "Informe exatamente 3 dígitos numéricos (ex: 030)"
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campo_condicao_pagamento"),
                    )
                }

                SeedTipos.ID_ASSINATURA -> {
                    OutlinedTextField(
                        value = payload.numeroOrcamento,
                        onValueChange = { onPayloadChange(payload.copy(numeroOrcamento = it)) },
                        label = { Text("Nº do orçamento *") },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campo_numero_orcamento"),
                    )
                }

                SeedTipos.ID_ENTREGA -> {
                    OutlinedTextField(
                        value = payload.lembrete01,
                        onValueChange = { onPayloadChange(payload.copy(lembrete01 = it)) },
                        label = { Text("Lembrete 01 (Destinatário: entregador)") },
                        supportingText = { Text("Destinatário fixo: entregador") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campo_lembrete_01"),
                    )
                    OutlinedTextField(
                        value = payload.lembrete02,
                        onValueChange = { onPayloadChange(payload.copy(lembrete02 = it)) },
                        label = { Text("Lembrete 02 (Destinatário: superior)") },
                        supportingText = { Text("Destinatário fixo: superior") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campo_lembrete_02"),
                    )
                }

                SeedTipos.ID_INADIMPLENCIA -> {
                    LocalizacaoValidadaField(
                        valor = payload.localizacao,
                        onChange = { onPayloadChange(payload.copy(localizacao = it)) },
                    )
                    val dataValida = payload.dataPrevistaCobranca.isBlank() ||
                        DataSimples.fromBrOrNull(payload.dataPrevistaCobranca) != null
                    OutlinedTextField(
                        value = payload.dataPrevistaCobranca,
                        onValueChange = { onPayloadChange(payload.copy(dataPrevistaCobranca = it)) },
                        label = { Text("Data prevista da cobrança (DD/MM/AAAA) *") },
                        placeholder = { Text(DataSimples.hoje().formatPtBr()) },
                        isError = !dataValida,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campo_data_cobranca"),
                    )
                }

                SeedTipos.ID_SOLO_COLETAR, SeedTipos.ID_SOLO_CALCULAR, SeedTipos.ID_ADUBACAO -> {
                    OutlinedTextField(
                        value = payload.numeroAmostras?.toString() ?: "",
                        onValueChange = { raw ->
                            val num = raw.filter { it.isDigit() }.toIntOrNull()
                            onPayloadChange(payload.copy(numeroAmostras = num))
                        },
                        label = { Text("Nº de amostras *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campo_numero_amostras"),
                    )
                    val coletaValida = payload.dataColeta.isBlank() ||
                        DataSimples.fromBrOrNull(payload.dataColeta) != null
                    OutlinedTextField(
                        value = payload.dataColeta,
                        onValueChange = { onPayloadChange(payload.copy(dataColeta = it)) },
                        label = { Text("Data da coleta (DD/MM/AAAA) *") },
                        placeholder = { Text(DataSimples.hoje().formatPtBr()) },
                        isError = !coletaValida,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campo_data_coleta"),
                    )
                    CulturasEspacamentoEditor(
                        itens = payload.culturasEspacamentos,
                        onChange = { onPayloadChange(payload.copy(culturasEspacamentos = it)) },
                    )
                }

                SeedTipos.ID_PULVERIZACAO -> {
                    OutlinedTextField(
                        value = payload.cultura,
                        onValueChange = { onPayloadChange(payload.copy(cultura = it)) },
                        label = { Text("Cultura *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campo_cultura"),
                    )
                    OutlinedTextField(
                        value = payload.estagioCultura,
                        onValueChange = { onPayloadChange(payload.copy(estagioCultura = it)) },
                        label = { Text("Estágio da cultura (opcional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campo_estagio_cultura"),
                    )
                }

                SeedTipos.ID_AVALIACAO_CAMPO -> {
                    LocalizacaoValidadaField(
                        valor = payload.localizacao,
                        onChange = { onPayloadChange(payload.copy(localizacao = it)) },
                    )
                    OutlinedTextField(
                        value = payload.situacaoDescrita,
                        onValueChange = { onPayloadChange(payload.copy(situacaoDescrita = it)) },
                        label = { Text("Situação descrita *") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campo_situacao_descrita"),
                    )
                    OutlinedTextField(
                        value = payload.acompanhanteAnalise,
                        onValueChange = { onPayloadChange(payload.copy(acompanhanteAnalise = it)) },
                        label = { Text("Acompanhante da análise *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campo_acompanhante"),
                    )
                }
            }
        } else {
            // Tipo customizado pelo usuário: herda campos comuns + campos extras opcionais
            campos.filter { it.tipoDado != TipoCampoExtra.CLIENTE }.forEach { campo ->
                val valorAtual = payload.extrasCustomizados[campo.chave] ?: ""
                OutlinedTextField(
                    value = valorAtual,
                    onValueChange = { novo ->
                        val mapa = payload.extrasCustomizados.toMutableMap()
                        mapa[campo.chave] = novo
                        onPayloadChange(payload.copy(extrasCustomizados = mapa))
                    },
                    label = { Text(campo.rotulo + if (campo.obrigatorio) " *" else "") },
                    minLines = if (campo.tipoDado == TipoCampoExtra.TEXTO_LONGO) 2 else 1,
                    keyboardOptions = if (campo.tipoDado == TipoCampoExtra.INTEIRO) {
                        KeyboardOptions(keyboardType = KeyboardType.Number)
                    } else KeyboardOptions.Default,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campo_custom_${campo.chave}"),
                )
            }
        }
    }
}

@Composable
fun ClienteAutocompleteField(
    clientes: List<Cliente>,
    localidades: List<Localidade>,
    clienteSelecionado: Cliente?,
    onSelecionarCliente: (Cliente?) -> Unit,
    onCriarClienteRapido: suspend (Cliente, Localidade?) -> Cliente,
) {
    var textoBusca by remember(clienteSelecionado?.id) {
        mutableStateOf(clienteSelecionado?.nome ?: "")
    }
    var exibirCriacaoRapida by remember { mutableStateOf(false) }
    var novoTelefone by remember { mutableStateOf("") }
    var novaPropriedade by remember { mutableStateOf("") }
    var localidadeSelecionadaId by remember { mutableStateOf<String?>(null) }
    var criarNovaLocalidade by remember { mutableStateOf(false) }
    var novaLocalidadeNome by remember { mutableStateOf("") }
    var novoMunicipio by remember { mutableStateOf("") }
    var novoEstado by remember { mutableStateOf("") }
    var novaLocalizacao by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    val localidadesPorId = remember(localidades) { localidades.associateBy { it.id } }
    val sugestoes = remember(textoBusca, clientes, localidadesPorId) {
        val q = textoBusca.trim().lowercase()
        if (q.isEmpty()) clientes.take(4)
        else clientes.filter { c ->
            c.nome.lowercase().contains(q) ||
                c.propriedade.lowercase().contains(q) ||
                c.localidadeCache.lowercase().contains(q) ||
                c.propriedadesEfetivas.any { p ->
                    p.nome.lowercase().contains(q) ||
                        p.resolverLocalidadeTexto(localidadesPorId).lowercase().contains(q)
                }
        }.take(5)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = textoBusca,
            onValueChange = { novo ->
                textoBusca = novo
                if (clienteSelecionado != null && novo != clienteSelecionado.nome) {
                    onSelecionarCliente(null)
                }
            },
            label = { Text("Cliente (nome) *") },
            placeholder = { Text("Digite para buscar ou criar ficha...") },
            singleLine = true,
            trailingIcon = {
                if (clienteSelecionado != null) {
                    Icon(Icons.Filled.Check, contentDescription = "Cliente vinculado", tint = AgroForest)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("campo_cliente_autocomplete"),
        )

        if (clienteSelecionado == null && sugestoes.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(6.dp)) {
                    sugestoes.forEach { cliente ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    textoBusca = cliente.nome
                                    onSelecionarCliente(cliente)
                                    exibirCriacaoRapida = false
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("sugestao_cliente_${cliente.id}"),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cliente.nome, style = MaterialTheme.typography.labelLarge)
                                val subtitulo = listOf(
                                    cliente.formatarResumoPropriedades(localidadesPorId),
                                    cliente.telefone,
                                ).filter { it.isNotBlank() }.joinToString(" • ")
                                if (subtitulo.isNotBlank()) {
                                    Text(
                                        text = subtitulo,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text("Selecionar", style = MaterialTheme.typography.labelMedium, color = AgroForest)
                        }
                    }
                }
            }
        }

        if (clienteSelecionado == null && textoBusca.trim().isNotEmpty()) {
            TextButton(
                onClick = { exibirCriacaoRapida = !exibirCriacaoRapida },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_abrir_criar_cliente_inline"),
            ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("+ Criar ficha rápida para \"${textoBusca.trim()}\"")
            }
        }

        AnimatedVisibility(visible = exibirCriacaoRapida) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AgroForestContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, AgroForest),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Text(
                        text = "Nova ficha rápida de cliente",
                        style = MaterialTheme.typography.titleMedium,
                        color = AgroForest,
                    )
                    OutlinedTextField(
                        value = novoTelefone,
                        onValueChange = { novoTelefone = it },
                        label = { Text("Telefone / WhatsApp *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_cliente_rapido_telefone"),
                    )
                    OutlinedTextField(
                        value = novaPropriedade,
                        onValueChange = { novaPropriedade = it },
                        label = { Text("Propriedade (fazenda / sítio)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_cliente_rapido_propriedade"),
                    )
                    LocalidadeSelectorField(
                        localidadesSalvas = localidades,
                        localidadeSelecionadaId = localidadeSelecionadaId,
                        onSelecionarLocalidadeId = { localidadeSelecionadaId = it },
                        criarNovaLocalidade = criarNovaLocalidade,
                        onToggleCriarNova = { criarNovaLocalidade = it },
                        novaLocalidadeNome = novaLocalidadeNome,
                        onNovaLocalidadeNomeChange = { novaLocalidadeNome = it },
                        novoMunicipio = novoMunicipio,
                        onNovoMunicipioChange = { novoMunicipio = it },
                        novoEstado = novoEstado,
                        onNovoEstadoChange = { novoEstado = it },
                    )
                    OutlinedTextField(
                        value = novaLocalizacao,
                        onValueChange = { novaLocalizacao = it },
                        label = { Text("Link Maps ou Coordenadas (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { exibirCriacaoRapida = false }) {
                            Text("Cancelar")
                        }
                        val localidadeValida = !criarNovaLocalidade ||
                            (novaLocalidadeNome.isNotBlank() && novoMunicipio.isNotBlank() && novoEstado.trim().length >= 2)
                        Button(
                            enabled = textoBusca.isNotBlank() && novoTelefone.isNotBlank() && localidadeValida,
                            onClick = {
                                scope.launch {
                                    val agora = System.currentTimeMillis()
                                    val novaLoc = if (criarNovaLocalidade) {
                                        Localidade(
                                            id = UUID.randomUUID().toString(),
                                            nomeLocalidade = novaLocalidadeNome.trim(),
                                            municipio = novoMunicipio.trim(),
                                            estado = novoEstado.trim().uppercase().take(2),
                                            createdAt = agora,
                                            updatedAt = agora,
                                        )
                                    } else null
                                    val locCache = novaLoc?.formatResumo()
                                        ?: localidades.firstOrNull { it.id == localidadeSelecionadaId }?.formatResumo()
                                        ?: ""
                                    val novoClienteId = UUID.randomUUID().toString()
                                    val propInicial = PropriedadeCliente(
                                        id = UUID.randomUUID().toString(),
                                        nome = novaPropriedade.trim(),
                                        localidadeId = novaLoc?.id ?: localidadeSelecionadaId,
                                        localidadeCache = locCache,
                                        localizacao = novaLocalizacao.trim(),
                                    )
                                    val propsLista = if (propInicial.temConteudo()) listOf(propInicial) else emptyList()
                                    val salvo = onCriarClienteRapido(
                                        Cliente(
                                            id = novoClienteId,
                                            nome = textoBusca.trim(),
                                            telefone = novoTelefone.trim(),
                                            propriedade = novaPropriedade.trim(),
                                            localidadeId = novaLoc?.id ?: localidadeSelecionadaId,
                                            localidadeCache = locCache,
                                            localizacao = novaLocalizacao.trim(),
                                            propriedades = propsLista,
                                            createdAt = agora,
                                            updatedAt = agora,
                                        ),
                                        novaLoc,
                                    )
                                    onSelecionarCliente(salvo)
                                    exibirCriacaoRapida = false
                                }
                            },
                            modifier = Modifier.testTag("btn_salvar_cliente_rapido"),
                        ) {
                            Text("Salvar ficha e usar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalizacaoValidadaField(
    valor: String,
    onChange: (String) -> Unit,
) {
    val valido = valor.isBlank() || RegrasNegocio.validarLocalizacao(valor)
    OutlinedTextField(
        value = valor,
        onValueChange = onChange,
        label = { Text("Localização (link do Maps ou coordenadas) *") },
        placeholder = { Text("https://maps.app.goo.gl/... ou -19.5321, -40.6311") },
        leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
        isError = valor.isNotBlank() && !valido,
        supportingText = {
            Text(
                text = if (valido) "Aceita link do Google Maps ou latitude, longitude"
                else "Formato inválido. Use link Maps (https://maps...) ou coordenadas (-19.53, -40.63)",
                color = if (valido) MaterialTheme.colorScheme.onSurfaceVariant else AgroAlertRed,
            )
        },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("campo_localizacao"),
    )
}

@Composable
private fun ProdutosListaEditor(
    produtos: List<ItemProduto>,
    onChange: (List<ItemProduto>) -> Unit,
) {
    val listaAtual = if (produtos.isEmpty()) listOf(ItemProduto("", "")) else produtos

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Produtos a faturar *",
            style = MaterialTheme.typography.labelLarge,
        )
        listaAtual.forEachIndexed { idx, prod ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = prod.item,
                    onValueChange = { novoItem ->
                        val copia = listaAtual.toMutableList()
                        copia[idx] = prod.copy(item = novoItem)
                        onChange(copia)
                    },
                    label = { Text("Produto") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.5f)
                        .testTag("produto_item_$idx"),
                )
                OutlinedTextField(
                    value = prod.quantidade,
                    onValueChange = { novaQtd ->
                        val copia = listaAtual.toMutableList()
                        copia[idx] = prod.copy(quantidade = novaQtd)
                        onChange(copia)
                    },
                    label = { Text("Qtd") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("produto_qtd_$idx"),
                )
                if (listaAtual.size > 1) {
                    IconButton(onClick = {
                        onChange(listaAtual.filterIndexed { i, _ -> i != idx })
                    }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remover produto", tint = AgroAlertRed)
                    }
                }
            }
        }
        OutlinedButton(
            onClick = { onChange(listaAtual + ItemProduto("", "")) },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("btn_add_produto"),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Adicionar produto")
        }
    }
}

@Composable
private fun CulturasEspacamentoEditor(
    itens: List<CulturaEspacamento>,
    onChange: (List<CulturaEspacamento>) -> Unit,
) {
    val listaAtual = if (itens.isEmpty()) listOf(CulturaEspacamento("", "")) else itens

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Cultura(s) e espaçamento em metros (_,__ x _,__) *",
            style = MaterialTheme.typography.labelLarge,
        )
        listaAtual.forEachIndexed { idx, par ->
            val espValido = par.espacamentoMetros.isBlank() ||
                RegrasNegocio.validarEspacamento(par.espacamentoMetros)
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = par.cultura,
                    onValueChange = { nova ->
                        val copia = listaAtual.toMutableList()
                        copia[idx] = par.copy(cultura = nova)
                        onChange(copia)
                    },
                    label = { Text("Cultura") },
                    placeholder = { Text("Café") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("cultura_nome_$idx"),
                )
                OutlinedTextField(
                    value = par.espacamentoMetros,
                    onValueChange = { novoEsp ->
                        val copia = listaAtual.toMutableList()
                        copia[idx] = par.copy(espacamentoMetros = novoEsp)
                        onChange(copia)
                    },
                    label = { Text("Espaçamento (m)") },
                    placeholder = { Text("3,50 x 1,20") },
                    isError = par.espacamentoMetros.isNotBlank() && !espValido,
                    supportingText = {
                        if (par.espacamentoMetros.isNotBlank() && !espValido) {
                            Text("Use _,__ x _,__", color = AgroAlertRed)
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("cultura_esp_$idx"),
                )
                if (listaAtual.size > 1) {
                    IconButton(onClick = {
                        onChange(listaAtual.filterIndexed { i, _ -> i != idx })
                    }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remover cultura", tint = AgroAlertRed)
                    }
                }
            }
        }
        OutlinedButton(
            onClick = { onChange(listaAtual + CulturaEspacamento("", "")) },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("btn_add_cultura"),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Adicionar cultura")
        }
    }
}
