package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.TecSellerDatabase
import com.example.data.SegurancaPrefs
import com.example.domain.StatusDemanda
import com.example.domain.TipoAlertaDemanda
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

class NotificacaoAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val action = intent.action ?: return
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = TecSellerDatabase.getInstance(appContext)
                val prefs = SegurancaPrefs(appContext).state.first()
                val demandas = db.demandaDao().getAllSnapshot().map { it.toDomain() }

                when (action) {
                    NotificacaoHelper.ACTION_DISPARAR_RESUMO_DIARIO -> {
                        if (prefs.resumoDiarioAtivo) {
                            NotificacaoHelper.exibirNotificacaoResumoDiario(
                                context = appContext,
                                demandas = demandas,
                            )
                        }
                        // Agenda o próximo dia configurado
                        NotificacaoScheduler.reagendarTudo(
                            context = appContext,
                            demandas = demandas,
                            prefs = prefs,
                            agoraEpochMillis = System.currentTimeMillis() + 1_000L,
                        )
                    }

                    NotificacaoHelper.ACTION_DISPARAR_ALERTA_DEMANDA -> {
                        if (!prefs.notificacoesLembretesAtivas) return@launch
                        val demandaId = intent.getStringExtra(NotificacaoHelper.EXTRA_DEMANDA_ID).orEmpty()
                        val tipoAlertaStr = intent.getStringExtra(NotificacaoHelper.EXTRA_TIPO_ALERTA).orEmpty()
                        val antecedenciaMin = intent.getIntExtra(NotificacaoHelper.EXTRA_ANTECEDENCIA_MIN, 0)
                        val demanda = demandas.firstOrNull { it.id == demandaId } ?: return@launch
                        if (demanda.status != StatusDemanda.ABERTA) return@launch

                        val tipoAlerta = TipoAlertaDemanda.entries.firstOrNull { it.name == tipoAlertaStr }
                            ?: TipoAlertaDemanda.LEMBRETE
                        val tipo = db.tipoDemandaDao().getAllSnapshot()
                            .firstOrNull { it.id == demanda.tipoId }
                            ?.toDomain()
                        val ocultarSensiveis = prefs.pinAtivo && prefs.protegerClientesEInadimplencia
                        val notifId = 200_000 + (abs("${demandaId}_${tipoAlertaStr}_$antecedenciaMin".hashCode()) % 1_000_000_000)

                        NotificacaoHelper.exibirNotificacaoAlertaDemanda(
                            context = appContext,
                            demanda = demanda,
                            tipo = tipo,
                            tipoAlerta = tipoAlerta,
                            antecedenciaMinutos = antecedenciaMin,
                            ocultarDadosSensiveis = ocultarSensiveis,
                            notificationId = notifId,
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
