package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.AppPreferencesState
import com.example.data.TecSellerDatabase
import com.example.data.SegurancaPrefs
import com.example.domain.Demanda
import com.example.domain.RegrasNegocio
import kotlinx.coroutines.flow.first
import kotlin.math.abs

object NotificacaoScheduler {

    private const val PREFS_ALARMES = "tec_seller_alarm_ids"
    private const val KEY_ACTIVE_IDS = "active_demand_alarm_codes"
    private const val REQUEST_CODE_RESUMO_DIARIO = 90001
    private const val MAX_ALERTAS_DEMANDA_AGENDADOS = 60

    suspend fun reagendarDoBanco(context: Context) {
        val appContext = context.applicationContext
        val db = TecSellerDatabase.getInstance(appContext)
        val prefsState = SegurancaPrefs(appContext).state.first()
        val demandas = db.demandaDao().getAllSnapshot().map { it.toDomain() }
        reagendarTudo(appContext, demandas, prefsState)
    }

    fun reagendarTudo(
        context: Context,
        demandas: List<Demanda>,
        prefs: AppPreferencesState,
        agoraEpochMillis: Long = System.currentTimeMillis(),
    ) {
        val appContext = context.applicationContext
        NotificacaoHelper.garantirCanais(appContext)

        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val alarmPrefs = appContext.getSharedPreferences(PREFS_ALARMES, Context.MODE_PRIVATE)
        val antigosCodes = alarmPrefs.getStringSet(KEY_ACTIVE_IDS, emptySet()).orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSet()

        val novosAlertas = if (prefs.notificacoesLembretesAtivas) {
            RegrasNegocio.calcularAlertasNotificacaoDemandas(
                demandas = demandas,
                agoraEpochMillis = agoraEpochMillis,
            ).take(MAX_ALERTAS_DEMANDA_AGENDADOS)
        } else {
            emptyList()
        }

        val novosCodes = mutableSetOf<Int>()
        novosAlertas.forEach { alerta ->
            val requestCode = gerarRequestCodeEstavel(alerta.idAlarme)
            novosCodes.add(requestCode)
            val pi = criarPendingIntentAlerta(
                context = appContext,
                requestCode = requestCode,
                demandaId = alerta.demanda.id,
                tipoAlerta = alerta.tipoAlerta.name,
                antecedenciaMin = alerta.antecedenciaMinutos,
            )
            agendarComAllowWhileIdle(alarmManager, alerta.epochMillis, pi)
        }

        // Cancela alarmes antigos que não existem mais (ex.: concluídos, cancelados, excluídos ou vencidos)
        antigosCodes.filterNot { it in novosCodes }.forEach { oldCode ->
            val pi = criarPendingIntentAlerta(
                context = appContext,
                requestCode = oldCode,
                demandaId = "",
                tipoAlerta = "",
                antecedenciaMin = 0,
            )
            alarmManager.cancel(pi)
            pi.cancel()
        }

        alarmPrefs.edit()
            .putStringSet(KEY_ACTIVE_IDS, novosCodes.map { it.toString() }.toSet())
            .apply()

        // Resumo diário
        val resumoPi = criarPendingIntentResumoDiario(appContext)
        val proximoResumo = if (prefs.resumoDiarioAtivo) {
            RegrasNegocio.calcularProximoResumoDiarioEpoch(
                agoraEpochMillis = agoraEpochMillis,
                hora = prefs.resumoDiarioHora,
                minuto = prefs.resumoDiarioMinuto,
                diasSemana = prefs.resumoDiarioDiasSemana,
            )
        } else {
            null
        }

        if (proximoResumo != null) {
            agendarComAllowWhileIdle(alarmManager, proximoResumo, resumoPi)
        } else {
            alarmManager.cancel(resumoPi)
        }
    }

    private fun agendarComAllowWhileIdle(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
    ) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
    }

    private fun criarPendingIntentResumoDiario(context: Context): PendingIntent {
        val intent = Intent(context, NotificacaoAlarmReceiver::class.java).apply {
            action = NotificacaoHelper.ACTION_DISPARAR_RESUMO_DIARIO
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_RESUMO_DIARIO,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun criarPendingIntentAlerta(
        context: Context,
        requestCode: Int,
        demandaId: String,
        tipoAlerta: String,
        antecedenciaMin: Int,
    ): PendingIntent {
        val intent = Intent(context, NotificacaoAlarmReceiver::class.java).apply {
            action = NotificacaoHelper.ACTION_DISPARAR_ALERTA_DEMANDA
            putExtra(NotificacaoHelper.EXTRA_DEMANDA_ID, demandaId)
            putExtra(NotificacaoHelper.EXTRA_TIPO_ALERTA, tipoAlerta)
            putExtra(NotificacaoHelper.EXTRA_ANTECEDENCIA_MIN, antecedenciaMin)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun gerarRequestCodeEstavel(chave: String): Int {
        val hash = abs(chave.hashCode())
        // Mantém faixa dedicada abaixo de REQUEST_CODE_RESUMO_DIARIO ou acima de 100_000
        return 100_000 + (hash % 2_000_000_000)
    }
}
