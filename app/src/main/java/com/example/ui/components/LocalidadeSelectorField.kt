package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.Localidade
import com.example.domain.RegrasNegocio
import com.example.ui.theme.AgroForest
import com.example.ui.theme.AgroForestContainer

private val WhatsAppGreen = Color(0xFF15803D)
private val WhatsAppGreenContainer = Color(0xFFDCFCE7)

@Composable
fun WhatsAppIconButton(
    telefone: String,
    nomeCliente: String,
    onErro: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "btn_whatsapp",
) {
    val context = LocalContext.current
    val url = RegrasNegocio.criarUrlWhatsApp(telefone) ?: return

    Surface(
        color = WhatsAppGreenContainer,
        shape = CircleShape,
        border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.45f)),
        modifier = modifier.size(48.dp),
    ) {
        IconButton(
            onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                runCatching { context.startActivity(intent) }
                    .onFailure {
                        onErro("Não foi possível abrir o WhatsApp para $nomeCliente.")
                    }
            },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .semantics { contentDescription = "Abrir WhatsApp de $nomeCliente" }
                .testTag(testTag),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Chat,
                contentDescription = "Abrir WhatsApp de $nomeCliente",
                tint = WhatsAppGreen,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocalidadeSelectorField(
    localidadesSalvas: List<Localidade>,
    localidadeSelecionadaId: String?,
    onSelecionarLocalidadeId: (String?) -> Unit,
    criarNovaLocalidade: Boolean,
    onToggleCriarNova: (Boolean) -> Unit,
    novaLocalidadeNome: String,
    onNovaLocalidadeNomeChange: (String) -> Unit,
    novoMunicipio: String,
    onNovoMunicipioChange: (String) -> Unit,
    novoEstado: String,
    onNovoEstadoChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = "",
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LocationCity,
                    contentDescription = null,
                    tint = AgroForest,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Localidade (reutilizável)",
                    style = MaterialTheme.typography.labelLarge,
                    color = AgroForest,
                )
            }
            TextButton(
                onClick = {
                    val proximo = !criarNovaLocalidade
                    onToggleCriarNova(proximo)
                    if (proximo) onSelecionarLocalidadeId(null)
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${tagPrefix}btn_toggle_nova_localidade"),
            ) {
                Icon(Icons.Filled.AddLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (criarNovaLocalidade) "Usar salva" else "+ Nova localidade")
            }
        }

        if (localidadesSalvas.isNotEmpty() && !criarNovaLocalidade) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilterChip(
                    selected = localidadeSelecionadaId == null,
                    onClick = { onSelecionarLocalidadeId(null) },
                    label = { Text("Nenhuma") },
                    modifier = Modifier.testTag("${tagPrefix}chip_sel_loc_nenhuma"),
                )
                localidadesSalvas.forEach { loc ->
                    FilterChip(
                        selected = localidadeSelecionadaId == loc.id,
                        onClick = { onSelecionarLocalidadeId(loc.id) },
                        label = { Text(loc.formatResumo()) },
                        modifier = Modifier.testTag("${tagPrefix}chip_sel_loc_${loc.id}"),
                    )
                }
            }
        } else if (localidadesSalvas.isEmpty() && !criarNovaLocalidade) {
            Text(
                text = "Nenhuma localidade salva ainda. Toque em \"+ Nova localidade\" para cadastrar e reutilizar nos próximos clientes.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        AnimatedVisibility(visible = criarNovaLocalidade) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AgroForestContainer.copy(alpha = 0.35f)),
                border = BorderStroke(1.dp, AgroForest.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(10.dp),
                ) {
                    Text(
                        text = "Nova localidade padrão",
                        style = MaterialTheme.typography.labelLarge,
                        color = AgroForest,
                    )
                    OutlinedTextField(
                        value = novaLocalidadeNome,
                        onValueChange = onNovaLocalidadeNomeChange,
                        label = { Text("Localidade (córrego / distrito) *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${tagPrefix}input_localidade_nome"),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = novoMunicipio,
                            onValueChange = onNovoMunicipioChange,
                            label = { Text("Município *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("${tagPrefix}input_localidade_municipio"),
                        )
                        OutlinedTextField(
                            value = novoEstado,
                            onValueChange = { raw ->
                                onNovoEstadoChange(raw.filter { it.isLetter() }.uppercase().take(2))
                            },
                            label = { Text("UF *") },
                            placeholder = { Text("ES") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.7f)
                                .testTag("${tagPrefix}input_localidade_estado"),
                        )
                    }
                }
            }
        }
    }
}
