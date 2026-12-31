package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.DataSimples
import com.example.domain.Demanda
import com.example.domain.HoraSimples
import com.example.domain.RegrasNegocio
import com.example.domain.TipoAlertaDemanda
import com.example.domain.TipoDemanda

object NotificacaoHelper {
    const val CHANNEL_LEMBRETES = "tec_seller_lembretes"
    const val CHANNEL_RESUMO_DIARIO = "tec_seller_resumo_diario"

    const val EXTRA_DESTINO_ABA = "extra_destino_aba"
    const val DESTINO_HOJE = "hoje"

    const val ACTION_DISPARAR_RESUMO_DIARIO = "com.example.ACTION_DISPARAR_RESUMO_DIARIO"
    const val ACTION_DISPARAR_ALERTA_DEMANDA = "com.example.ACTION_DISPARAR_ALERTA_DEMANDA"

    const val EXTRA_DEMANDA_ID = "extra_demanda_id"
    const val EXTRA_TIPO_ALERTA = "extra_tipo_alerta"
    const val EXTRA_ANTECEDENCIA_MIN = "extra_antecedencia_min"

    const val NOTIFICATION_ID_RESUMO_DIARIO = 90001

    fun garantirCanais(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val canalLembretes = NotificationChannel(
            CHANNEL_LEMBRETES,
            "Lembretes e prazos de demandas",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Alertas nos horários dos lembretes regressivos e vencimentos de tarefas."
            enableVibration(true)
        }

        val canalResumo = NotificationChannel(
            CHANNEL_RESUMO_DIARIO,
            "Resumo diário (aba Hoje)",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Notificação diária com atalho direto para o Resumo do Dia."
            enableVibration(true)
        }

        manager.createNotificationChannel(canalLembretes)
        manager.createNotificationChannel(canalResumo)
    }

    fun temPermissaoNotificacao(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun criarPendingIntentAbrirHoje(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DESTINO_ABA, DESTINO_HOJE)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun exibirNotificacaoResumoDiario(
        context: Context,
        demandas: List<Demanda>,
        hoje: DataSimples = DataSimples.hoje(),
        agoraHora: HoraSimples = HoraSimples.agora(),
    ): Boolean {
        garantirCanais(context)
        if (!temPermissaoNotificacao(context)) return false

        val resumo = RegrasNegocio.montarTextoResumoDiario(
            demandas = demandas,
            hoje = hoje,
            agoraHora = agoraHora,
        )
        val pendingIntent = criarPendingIntentAbrirHoje(context, NOTIFICATION_ID_RESUMO_DIARIO)

        val notification = NotificationCompat.Builder(context, CHANNEL_RESUMO_DIARIO)
            .setSmallIcon(R.drawable.ic_notification_tec_seller)
            .setContentTitle(resumo.titulo)
            .setContentText(resumo.corpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(resumo.corpo))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_RESUMO_DIARIO, notification)
            true
        }.getOrDefault(false)
    }

    fun exibirNotificacaoAlertaDemanda(
        context: Context,
        demanda: Demanda,
        tipo: TipoDemanda?,
        tipoAlerta: TipoAlertaDemanda,
        antecedenciaMinutos: Int,
        ocultarDadosSensiveis: Boolean,
        notificationId: Int,
    ): Boolean {
        garantirCanais(context)
        if (!temPermissaoNotificacao(context)) return false

        val nomeTipo = tipo?.nome ?: "Demanda"
        val clienteParte = if (!ocultarDadosSensiveis && !demanda.clienteNomeCache.isNullOrBlank()) {
            " • ${demanda.clienteNomeCache}"
        } else {
            ""
        }
        val horaTexto = demanda.prazoFinalHora?.formatPtBr() ?: "09:00"

        val titulo = when (tipoAlerta) {
            TipoAlertaDemanda.LEMBRETE -> "Lembrete: $nomeTipo$clienteParte"
            TipoAlertaDemanda.EXPIRANDO -> "Prazo vencendo: $nomeTipo$clienteParte"
        }

        val corpo = buildString {
            when (tipoAlerta) {
                TipoAlertaDemanda.LEMBRETE -> {
                    append("${RegrasNegocio.formatarAntecedenciaPtBr(antecedenciaMinutos)} do prazo (${demanda.prazoFinalData.formatPtBr()} às $horaTexto).")
                }
                TipoAlertaDemanda.EXPIRANDO -> {
                    append("Vencimento programado para ${demanda.prazoFinalData.formatPtBr()} às $horaTexto.")
                }
            }
            if (!ocultarDadosSensiveis && demanda.payload.descricaoTarefa.isNotBlank()) {
                append(" ${demanda.payload.descricaoTarefa}")
            }
        }

        val pendingIntent = criarPendingIntentAbrirHoje(context, notificationId)
        val notification = NotificationCompat.Builder(context, CHANNEL_LEMBRETES)
            .setSmallIcon(R.drawable.ic_notification_tec_seller)
            .setContentTitle(titulo)
            .setContentText(corpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(corpo))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }
}
