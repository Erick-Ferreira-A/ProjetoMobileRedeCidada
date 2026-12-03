package com.example.projetorevisao.ui.home

import com.example.projetorevisao.data.remote.RailLine
import com.example.projetorevisao.ui.theme.RcTone
import com.example.projetorevisao.ui.viewmodel.IncidentAlert
import com.example.projetorevisao.ui.viewmodel.IncidentStatus

/**
 * Frase-resumo do Início (TELAS §2.1): responde "está tudo bem no meu caminho agora?".
 * Função pura para poder ser testada sem tela.
 */
data class HomeSummary(val text: String, val tone: RcTone?)

/** Distância até a qual um alerta conta como "perto de você". */
const val NEARBY_METERS = 2_000

/** Distância até a qual um alerta crítico vira a frase principal. */
const val CRITICAL_METERS = 500

/**
 * Idade máxima de um relato crítico para virar a frase principal. Um assalto relatado há 10 horas
 * não é "agora": continua no mapa e na lista, mas não pinta o resumo de vermelho.
 */
const val CRITICAL_RECENT_MS = 2 * 60 * 60 * 1000L

/** Distância conhecida (o app usa 0 quando não sabe a posição da pessoa). */
private val IncidentAlert.hasKnownDistance get() = distanceMeters > 0

private fun IncidentAlert.isNearby() = !hasKnownDistance || distanceMeters <= NEARBY_METERS

/**
 * Nome curto do lugar para frases e cards:
 * "Av. Carlos Caldeira Filho, 1200 - Capão Redondo" → "Av. Carlos Caldeira Filho";
 * "Próximo a Conjunto Habitacional X" → "Conjunto Habitacional X" (o endereço automático vem com esse prefixo).
 */
internal fun streetOf(address: String): String =
    address.substringBefore(",").substringBefore(" - ").trim()
        .removePrefix("Próximo a ").removePrefix("Próximo ao ").removePrefix("Perto de ").trim()
        .ifBlank { "a região" }

fun homeSummary(
    alerts: List<IncidentAlert>,
    railLines: List<RailLine>,
    loading: Boolean,
    /** A busca de relatos falhou: sem alertas na tela não significa "tudo bem". */
    alertsUnavailable: Boolean = false,
    nowEpochMs: Long = System.currentTimeMillis(),
    /** Sem GPS, "perto de você" seria mentira: o raio conta do centro da cidade. */
    nearLabel: String = "perto de você"
): HomeSummary {
    // "Não está mais acontecendo" (encerrado pelo autor) não pede atenção.
    val active = alerts.filter { it.status != IncidentStatus.ENCERRADO }
    val critical = active
        .filter {
            it.category.tone == RcTone.CRITICAL && it.hasKnownDistance && it.distanceMeters <= CRITICAL_METERS &&
                it.createdAtEpochMs > 0 && nowEpochMs - it.createdAtEpochMs <= CRITICAL_RECENT_MS &&
                // Quem está "Em revisão" (score baixo) não pinta o resumo de vermelho.
                it.reporterTrustLevel != "EM_REVISAO"
        }
        .minByOrNull { it.distanceMeters }
    if (critical != null) {
        return HomeSummary("Cuidado perto de ${streetOf(critical.address)} agora.", RcTone.CRITICAL)
    }

    val nearby = active.count { it.isNearby() }
    val railProblems = railLines.filterNot { it.normal }
    return when {
        nearby == 1 && railProblems.isEmpty() -> HomeSummary("Atenção a 1 ponto $nearLabel.", RcTone.WARNING)
        nearby > 1 && railProblems.isEmpty() -> HomeSummary("Atenção a $nearby pontos $nearLabel.", RcTone.WARNING)
        nearby == 0 && railProblems.size == 1 -> HomeSummary("${railProblems[0].line}: ${railProblems[0].situation.lowercase()}.", RcTone.WARNING)
        nearby == 0 && railProblems.size > 1 -> HomeSummary("${railProblems.size} linhas de trem e metrô com problema.", RcTone.WARNING)
        nearby > 0 -> HomeSummary("Atenção a $nearby ${if (nearby == 1) "ponto" else "pontos"} e ao transporte.", RcTone.WARNING)
        loading -> HomeSummary("Verificando o que acontece perto de você…", null)
        alertsUnavailable -> HomeSummary("Não consegui ver os alertas agora. Puxe para tentar de novo.", null)
        else -> HomeSummary("Seu caminho está tranquilo agora.", RcTone.SAFE)
    }
}

/** Ordem do feed: perto, recente e confirmado primeiro (TELAS §2.1). Menor = mais relevante. */
fun relevanceScore(alert: IncidentAlert, nowEpochMs: Long): Double {
    val distanceKm = if (alert.hasKnownDistance) alert.distanceMeters / 1000.0 else 1.0
    val ageHours = if (alert.createdAtEpochMs > 0) ((nowEpochMs - alert.createdAtEpochMs).coerceAtLeast(0) / 3_600_000.0) else 1.0
    val confirmationBoost = kotlin.math.ln(1.0 + alert.confirmations.coerceAtLeast(0))
    val criticalBoost = if (alert.category.tone == RcTone.CRITICAL) 0.5 else 0.0
    return distanceKm + ageHours * 0.5 - confirmationBoost * 0.3 - criticalBoost + trustAdjustment(alert)
}

/** Peso do score de quem relatou (Etapa 4): confiável sobe um pouco, "Em revisão" desce. Menor = antes. */
internal fun trustAdjustment(alert: IncidentAlert): Double = when (alert.reporterTrustLevel) {
    "REFERENCIA" -> -0.5
    "CONFIAVEL" -> -0.3
    "EM_REVISAO" -> 1.0
    else -> 0.0
}

/**
 * Ordem dos Vídeos: o mais novo primeiro, com o score de quem relatou valendo algumas horas
 * (Referência +2 h, Confiável +1 h, Em revisão −3 h). Menor = antes.
 */
fun reelsRank(alert: IncidentAlert, nowEpochMs: Long): Double {
    val ageHours = (nowEpochMs - alert.createdAtEpochMs).coerceAtLeast(0) / 3_600_000.0
    val bonusHours = when (alert.reporterTrustLevel) {
        "REFERENCIA" -> 2.0
        "CONFIAVEL" -> 1.0
        "EM_REVISAO" -> -3.0
        else -> 0.0
    }
    return ageHours - bonusHours
}
