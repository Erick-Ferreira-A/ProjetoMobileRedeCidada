package com.example.projetorevisao.ui.home

import com.example.projetorevisao.data.remote.RailLine
import com.example.projetorevisao.ui.theme.RcTone
import com.example.projetorevisao.ui.viewmodel.IncidentAlert
import com.example.projetorevisao.ui.viewmodel.IncidentCategory
import com.example.projetorevisao.ui.viewmodel.IncidentStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSummaryTest {

    private fun alert(
        id: String,
        category: IncidentCategory,
        distance: Int,
        address: String = "Rua Teodoro Sampaio, 2100 - Pinheiros",
        confirmations: Int = 1,
        createdAt: Long = 0,
        status: IncidentStatus = IncidentStatus.REPORTADO,
        trust: String? = null
    ) = IncidentAlert(
        id = id, category = category, title = "t", description = "d", address = address,
        neighborhood = "Pinheiros", distanceMeters = distance, timeAgo = "agora", verified = false,
        confirmations = confirmations, commentsCount = 0, sharesCount = 0, status = status,
        authorityAssigned = "", isAnonymous = true, mapXFraction = 0f, mapYFraction = 0f,
        aiSafetyRecommendation = "", createdAtEpochMs = createdAt,
        reporterTrustLevel = trust
    )

    private fun rail(line: String, normal: Boolean, situation: String = "Velocidade reduzida") =
        RailLine("Metrô", line, "L", if (normal) "Operação normal" else situation, "", "", normal)

    @Test
    fun nothingAround_isCalmAndSafeTone() {
        val s = homeSummary(emptyList(), listOf(rail("Linha 5", true)), loading = false)
        assertEquals("Seu caminho está tranquilo agora.", s.text)
        assertEquals(RcTone.SAFE, s.tone)
    }

    @Test
    fun whenAlertsCouldNotLoad_neverClaimsCalm() {
        val s = homeSummary(emptyList(), emptyList(), loading = false, alertsUnavailable = true)
        assertEquals(null, s.tone)
        assertTrue(s.text.startsWith("Não consegui ver os alertas"))
    }

    @Test
    fun whileLoading_doesNotClaimCalm() {
        val s = homeSummary(emptyList(), emptyList(), loading = true)
        assertEquals(null, s.tone)
        assertTrue(s.text.startsWith("Verificando"))
    }

    private val now = 1_800_000_000_000L
    private val tenMinutesAgo = now - 10 * 60 * 1000L

    @Test
    fun criticalWithin500m_namesTheStreet() {
        val s = homeSummary(
            listOf(alert("a", IncidentCategory.ROUBO_FURTO, 320, "Av. Carlos Caldeira Filho, 1200 - Capão Redondo", createdAt = tenMinutesAgo)),
            emptyList(), loading = false, nowEpochMs = now
        )
        assertEquals("Cuidado perto de Av. Carlos Caldeira Filho agora.", s.text)
        assertEquals(RcTone.CRITICAL, s.tone)
    }

    @Test
    fun criticalWithUnknownDistance_doesNotBecomeAlarm() {
        val s = homeSummary(listOf(alert("a", IncidentCategory.ROUBO_FURTO, 0)), emptyList(), loading = false)
        assertEquals(RcTone.WARNING, s.tone)
        assertEquals("Atenção a 1 ponto perto de você.", s.text)
    }

    @Test
    fun farAlerts_areNotCountedAsNearby() {
        val s = homeSummary(listOf(alert("a", IncidentCategory.TRANSITO, 5_000)), emptyList(), loading = false)
        assertEquals("Seu caminho está tranquilo agora.", s.text)
    }

    @Test
    fun railProblemAlone_isReportedWithLineName() {
        val s = homeSummary(emptyList(), listOf(rail("Linha 5-Lilás", false), rail("Linha 4", true)), loading = false)
        assertEquals("Linha 5-Lilás: velocidade reduzida.", s.text)
    }

    @Test
    fun alertsAndRail_areBothMentioned() {
        val s = homeSummary(
            listOf(alert("a", IncidentCategory.ALAGAMENTO, 800), alert("b", IncidentCategory.TRANSITO, 900)),
            listOf(rail("Linha 9", false)), loading = false
        )
        assertEquals("Atenção a 2 pontos e ao transporte.", s.text)
    }

    @Test
    fun relevance_prefersCloserAndMoreConfirmed() {
        val now = 10_000_000_000L
        val near = alert("near", IncidentCategory.UTILIDADE_PUBLICA, 200, confirmations = 1, createdAt = now)
        val far = alert("far", IncidentCategory.UTILIDADE_PUBLICA, 1_800, confirmations = 1, createdAt = now)
        val confirmed = alert("conf", IncidentCategory.UTILIDADE_PUBLICA, 1_800, confirmations = 40, createdAt = now)
        assertTrue(relevanceScore(near, now) < relevanceScore(far, now))
        assertTrue(relevanceScore(confirmed, now) < relevanceScore(far, now))
    }

    @Test
    fun weatherKind_mapsServiceLabelsToHowPeopleSpeak() {
        assertEquals(com.example.projetorevisao.ui.designsystem.RcWeatherKind.CLOUDY, com.example.projetorevisao.ui.designsystem.weatherKindOf("Nublado", 14))
        assertEquals(com.example.projetorevisao.ui.designsystem.RcWeatherKind.PARTLY_CLOUDY, com.example.projetorevisao.ui.designsystem.weatherKindOf("Parcialmente Nublado", 14))
        assertEquals(com.example.projetorevisao.ui.designsystem.RcWeatherKind.RAIN, com.example.projetorevisao.ui.designsystem.weatherKindOf("Pancadas de Chuva Forte", 14))
        assertEquals(com.example.projetorevisao.ui.designsystem.RcWeatherKind.STORM, com.example.projetorevisao.ui.designsystem.weatherKindOf("Tempestade com Raios e Rajadas de Vento", 14))
        assertEquals(com.example.projetorevisao.ui.designsystem.RcWeatherKind.SUNNY, com.example.projetorevisao.ui.designsystem.weatherKindOf("Céu Limpo", 13))
        assertEquals(com.example.projetorevisao.ui.designsystem.RcWeatherKind.CLEAR_NIGHT, com.example.projetorevisao.ui.designsystem.weatherKindOf("Céu Limpo", 23))
    }

    @Test
    fun streetOf_handlesMissingSeparators() {
        assertEquals("Praça da Sé", streetOf("Praça da Sé"))
        assertEquals("a região", streetOf(""))
        assertEquals("Conjunto Habitacional Instituto Adventista", streetOf("Próximo a Conjunto Habitacional Instituto Adventista"))
    }

    @Test
    fun oldCritical_isNotCalledAgora() {
        val fiveHoursAgo = now - 5 * 60 * 60 * 1000L
        val s = homeSummary(
            listOf(alert("a", IncidentCategory.ROUBO_FURTO, 320, createdAt = fiveHoursAgo)),
            emptyList(), loading = false, nowEpochMs = now
        )
        assertEquals(RcTone.WARNING, s.tone)
        assertEquals("Atenção a 1 ponto perto de você.", s.text)
    }

    @Test
    fun closedReports_doNotAskForAttention() {
        val s = homeSummary(
            listOf(alert("a", IncidentCategory.ROUBO_FURTO, 320, createdAt = tenMinutesAgo, status = IncidentStatus.ENCERRADO)),
            emptyList(), loading = false, nowEpochMs = now
        )
        assertEquals("Seu caminho está tranquilo agora.", s.text)
    }

    @Test
    fun withoutGps_doesNotSayNearYou() {
        val s = homeSummary(
            listOf(alert("a", IncidentCategory.TRANSITO, 0)),
            emptyList(), loading = false, nearLabel = "na região"
        )
        assertEquals("Atenção a 1 ponto na região.", s.text)
    }

    @Test
    fun reporterInReview_doesNotTurnSummaryRed() {
        val s = homeSummary(
            listOf(alert("a", IncidentCategory.ROUBO_FURTO, 300, createdAt = tenMinutesAgo, trust = "EM_REVISAO")),
            emptyList(), loading = false, nowEpochMs = now
        )
        assertEquals(RcTone.WARNING, s.tone)
    }

    @Test
    fun trustedReporter_comesFirstWhenEverythingElseIsEqual() {
        val novo = alert("n", IncidentCategory.TRANSITO, 400, createdAt = tenMinutesAgo)
        val confiavel = novo.copy(id = "c", reporterTrustLevel = "CONFIAVEL")
        val revisao = novo.copy(id = "r", reporterTrustLevel = "EM_REVISAO")
        val feed = listOf(revisao, novo, confiavel).sortedBy { relevanceScore(it, now) }.map { it.id }
        assertEquals(listOf("c", "n", "r"), feed)
    }

    @Test
    fun reels_trustIsWorthAFewHoursOnly() {
        val hour = 3_600_000L
        val referenciaOld = alert("ref", IncidentCategory.TRANSITO, 400, createdAt = now - 3 * hour, trust = "REFERENCIA")
        val novoFresh = alert("novo", IncidentCategory.TRANSITO, 400, createdAt = now - 2 * hour)
        val referenciaVeryOld = alert("ref-old", IncidentCategory.TRANSITO, 400, createdAt = now - 6 * hour, trust = "REFERENCIA")
        // 3 h de Referência (−2 h) fica antes de 2 h sem score; 6 h de Referência fica depois.
        val order = listOf(referenciaVeryOld, novoFresh, referenciaOld).sortedBy { reelsRank(it, now) }.map { it.id }
        assertEquals(listOf("ref", "novo", "ref-old"), order)
    }
}
