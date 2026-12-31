package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.DiaSemana
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.tecSellerPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "tec_seller_prefs")

val DIAS_RESUMO_PADRAO: Set<DiaSemana> = setOf(
    DiaSemana.SEGUNDA,
    DiaSemana.TERCA,
    DiaSemana.QUARTA,
    DiaSemana.QUINTA,
    DiaSemana.SEXTA,
    DiaSemana.SABADO,
)

@Immutable
data class AppPreferencesState(
    val pinAtivo: Boolean = false,
    val pinHash: String = "",
    val protegerClientesEInadimplencia: Boolean = true,
    val ultimoVendedor: String = "Balcão",
    val ultimoBackupTimestamp: Long? = null,
    val googleAccessToken: String = "",
    val googleEmailConta: String = "",
    val googleAutoSync: Boolean = true,
    val removerEventoAoConcluir: Boolean = false,
    val notificacoesLembretesAtivas: Boolean = true,
    val resumoDiarioAtivo: Boolean = true,
    val resumoDiarioHora: Int = 7,
    val resumoDiarioMinuto: Int = 30,
    val resumoDiarioDiasSemana: Set<DiaSemana> = DIAS_RESUMO_PADRAO,
)

class SegurancaPrefs(private val context: Context) {

    private object Keys {
        val PIN_ATIVO = booleanPreferencesKey("pin_ativo")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PROTEGER_LGPD = booleanPreferencesKey("proteger_clientes_inadimplencia")
        val ULTIMO_VENDEDOR = stringPreferencesKey("ultimo_vendedor")
        val ULTIMO_BACKUP_TS = longPreferencesKey("ultimo_backup_ts")
        val GOOGLE_ACCESS_TOKEN = stringPreferencesKey("google_access_token")
        val GOOGLE_EMAIL = stringPreferencesKey("google_email")
        val GOOGLE_AUTO_SYNC = booleanPreferencesKey("google_auto_sync")
        val REMOVER_AO_CONCLUIR = booleanPreferencesKey("remover_evento_concluir")
        val NOTIF_LEMBRETES_ATIVAS = booleanPreferencesKey("notif_lembretes_ativas")
        val RESUMO_DIARIO_ATIVO = booleanPreferencesKey("resumo_diario_ativo")
        val RESUMO_DIARIO_HORA = intPreferencesKey("resumo_diario_hora")
        val RESUMO_DIARIO_MINUTO = intPreferencesKey("resumo_diario_minuto")
        val RESUMO_DIARIO_DIAS = stringPreferencesKey("resumo_diario_dias")
    }

    val state: Flow<AppPreferencesState> = context.tecSellerPrefsDataStore.data.map { prefs ->
        val diasRaw = prefs[Keys.RESUMO_DIARIO_DIAS]
        val diasParsed = if (diasRaw == null) {
            DIAS_RESUMO_PADRAO
        } else if (diasRaw.isBlank()) {
            emptySet()
        } else {
            diasRaw.split(",")
                .mapNotNull { nome -> DiaSemana.entries.firstOrNull { it.name == nome.trim() } }
                .toSet()
        }

        AppPreferencesState(
            pinAtivo = prefs[Keys.PIN_ATIVO] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            protegerClientesEInadimplencia = prefs[Keys.PROTEGER_LGPD] ?: true,
            ultimoVendedor = prefs[Keys.ULTIMO_VENDEDOR] ?: "Balcão",
            ultimoBackupTimestamp = prefs[Keys.ULTIMO_BACKUP_TS],
            googleAccessToken = prefs[Keys.GOOGLE_ACCESS_TOKEN] ?: "",
            googleEmailConta = prefs[Keys.GOOGLE_EMAIL] ?: "",
            googleAutoSync = prefs[Keys.GOOGLE_AUTO_SYNC] ?: true,
            removerEventoAoConcluir = prefs[Keys.REMOVER_AO_CONCLUIR] ?: false,
            notificacoesLembretesAtivas = prefs[Keys.NOTIF_LEMBRETES_ATIVAS] ?: true,
            resumoDiarioAtivo = prefs[Keys.RESUMO_DIARIO_ATIVO] ?: true,
            resumoDiarioHora = (prefs[Keys.RESUMO_DIARIO_HORA] ?: 7).coerceIn(0, 23),
            resumoDiarioMinuto = (prefs[Keys.RESUMO_DIARIO_MINUTO] ?: 30).coerceIn(0, 59),
            resumoDiarioDiasSemana = diasParsed,
        )
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    suspend fun salvarPin(pin: String) {
        val hash = hashPin(pin)
        context.tecSellerPrefsDataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.PIN_ATIVO] = true
        }
    }

    suspend fun desativarPin() {
        context.tecSellerPrefsDataStore.edit { prefs ->
            prefs[Keys.PIN_ATIVO] = false
            prefs[Keys.PIN_HASH] = ""
        }
    }

    suspend fun setProtegerLgpd(proteger: Boolean) {
        context.tecSellerPrefsDataStore.edit { it[Keys.PROTEGER_LGPD] = proteger }
    }

    suspend fun salvarUltimoVendedor(nome: String) {
        if (nome.isNotBlank()) {
            context.tecSellerPrefsDataStore.edit { it[Keys.ULTIMO_VENDEDOR] = nome.trim() }
        }
    }

    suspend fun registrarBackup(timestamp: Long) {
        context.tecSellerPrefsDataStore.edit { it[Keys.ULTIMO_BACKUP_TS] = timestamp }
    }

    suspend fun salvarConfigGoogle(token: String, email: String, autoSync: Boolean, removerAoConcluir: Boolean) {
        context.tecSellerPrefsDataStore.edit { prefs ->
            prefs[Keys.GOOGLE_ACCESS_TOKEN] = token.trim()
            prefs[Keys.GOOGLE_EMAIL] = email.trim()
            prefs[Keys.GOOGLE_AUTO_SYNC] = autoSync
            prefs[Keys.REMOVER_AO_CONCLUIR] = removerAoConcluir
        }
    }

    suspend fun desconectarGoogle() {
        context.tecSellerPrefsDataStore.edit { prefs ->
            prefs[Keys.GOOGLE_ACCESS_TOKEN] = ""
            prefs[Keys.GOOGLE_EMAIL] = ""
        }
    }

    suspend fun salvarConfigNotificacoes(
        lembretesAtivos: Boolean,
        resumoAtivo: Boolean,
        hora: Int,
        minuto: Int,
        diasSemana: Set<DiaSemana>,
    ) {
        context.tecSellerPrefsDataStore.edit { prefs ->
            prefs[Keys.NOTIF_LEMBRETES_ATIVAS] = lembretesAtivos
            prefs[Keys.RESUMO_DIARIO_ATIVO] = resumoAtivo
            prefs[Keys.RESUMO_DIARIO_HORA] = hora.coerceIn(0, 23)
            prefs[Keys.RESUMO_DIARIO_MINUTO] = minuto.coerceIn(0, 59)
            prefs[Keys.RESUMO_DIARIO_DIAS] = diasSemana
                .sortedBy { it.numeroIso }
                .joinToString(",") { it.name }
        }
    }

    fun verificarPin(pinDigitado: String, hashSalvo: String): Boolean {
        if (hashSalvo.isBlank()) return true
        return hashPin(pinDigitado) == hashSalvo
    }

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("tec_seller_lgpd:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
