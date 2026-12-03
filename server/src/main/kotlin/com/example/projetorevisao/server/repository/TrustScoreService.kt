package com.example.projetorevisao.server.repository

import com.example.projetorevisao.server.database.DatabaseFactory
import com.example.projetorevisao.server.models.TrustEventDto
import com.example.projetorevisao.server.models.TrustSummaryDto
import java.security.MessageDigest
import java.sql.Connection
import java.sql.Timestamp
import java.util.UUID

/**
 * Score de confiabilidade (LEVANTAMENTO_V2 §A5). Cada acontecimento vira uma linha em `trust_events`
 * e o score é recalculado: [BASE] + soma dos pontos, limitado a [MIN]..[MAX]. O app só mostra.
 *
 * Os pesos são os aprovados pelo Erick em 03/12/2026. Cada evento vale uma vez (`event_key` único):
 * confirmar, retirar e confirmar de novo não soma pontos outra vez.
 */
object TrustScoreService {
    const val BASE = 500
    const val MIN = 0
    const val MAX = 1000

    const val CONFIRMATION_POINTS = 5
    const val MAX_CONFIRMATION_EVENTS_PER_INCIDENT = 10
    const val THREE_CONFIRMATIONS_POINTS = 15
    const val REMOVED_BY_MODERATION_POINTS = -60
    const val REPORT_UPHELD_POINTS = 10
    const val REPORT_REJECTED_POINTS = -10

    enum class Type { CONFIRMACAO_RECEBIDA, RELATO_CONFIRMADO_3, RELATO_REMOVIDO, DENUNCIA_PROCEDENTE, DENUNCIA_IMPROCEDENTE }

    /** Faixas mostradas no Perfil. Os limites também ficam no app (`trustLevelOf`). */
    fun levelOf(score: Int): String = when {
        score >= 850 -> "REFERENCIA"
        score >= 600 -> "CONFIAVEL"
        score >= 300 -> "NOVO"
        else -> "EM_REVISAO"
    }

    /** Outra pessoa marcou "Também vi" no relato. Chamado só quando a confirmação foi criada (não ao retirar). */
    fun onConfirmationAdded(conn: Connection, incidentId: String, confirmerId: String) {
        val author = authorOf(conn, incidentId) ?: return
        if (author == confirmerId) return
        val alreadyCounted = conn.prepareStatement(
            "SELECT COUNT(*) FROM trust_events WHERE user_id = ? AND incident_id = ? AND type = ?"
        ).use { st ->
            st.setString(1, author)
            st.setString(2, incidentId)
            st.setString(3, Type.CONFIRMACAO_RECEBIDA.name)
            st.executeQuery().use { rs -> if (rs.next()) rs.getInt(1) else 0 }
        }
        if (alreadyCounted < MAX_CONFIRMATION_EVENTS_PER_INCIDENT) {
            record(conn, author, Type.CONFIRMACAO_RECEBIDA, CONFIRMATION_POINTS, incidentId, source = confirmerId)
        }
        val confirmations = conn.prepareStatement(
            "SELECT COUNT(*) FROM incident_confirmations WHERE incident_id = ? AND user_id <> ?"
        ).use { st ->
            st.setString(1, incidentId)
            st.setString(2, author)
            st.executeQuery().use { rs -> if (rs.next()) rs.getInt(1) else 0 }
        }
        if (confirmations >= 3) record(conn, author, Type.RELATO_CONFIRMADO_3, THREE_CONFIRMATIONS_POINTS, incidentId)
    }

    /**
     * A moderação deu razão às denúncias e vai remover o relato. Chame **antes** de apagar
     * (as denúncias somem junto com o relato). Sem denúncia, não mexe em ninguém.
     */
    fun onRemovedByModeration(conn: Connection, incidentId: String) {
        val reporters = pendingReporters(conn, incidentId)
        if (reporters.isEmpty()) return
        authorOf(conn, incidentId)?.let { author ->
            record(conn, author, Type.RELATO_REMOVIDO, REMOVED_BY_MODERATION_POINTS, incidentId)
        }
        reporters.forEach { record(conn, it, Type.DENUNCIA_PROCEDENTE, REPORT_UPHELD_POINTS, incidentId) }
        markReports(conn, incidentId, "PROCEDENTE")
    }

    /** A moderação manteve o relato: quem denunciou e ainda não tinha decisão perde pontos. */
    fun onKeptByModeration(conn: Connection, incidentId: String) {
        pendingReporters(conn, incidentId).forEach { record(conn, it, Type.DENUNCIA_IMPROCEDENTE, REPORT_REJECTED_POINTS, incidentId) }
        markReports(conn, incidentId, "IMPROCEDENTE")
    }

    /** Score atual e os últimos eventos ("por que mudou"). */
    fun summary(userId: String, limit: Int = 10): TrustSummaryDto? = DatabaseFactory.getConnection().use { conn ->
        val score = conn.prepareStatement("SELECT trust_score FROM users WHERE id = ?").use { st ->
            st.setString(1, userId)
            st.executeQuery().use { rs -> if (rs.next()) rs.getInt(1) else null }
        } ?: return@use null
        val events = conn.prepareStatement(
            "SELECT type, points, created_at FROM trust_events WHERE user_id = ? ORDER BY created_at DESC LIMIT ?"
        ).use { st ->
            st.setString(1, userId)
            st.setInt(2, limit)
            st.executeQuery().use { rs ->
                generateSequence {
                    if (rs.next()) TrustEventDto(rs.getString("type"), rs.getInt("points"), rs.getTimestamp("created_at").time) else null
                }.toList()
            }
        }
        TrustSummaryDto(score = score, level = levelOf(score), events = events)
    }

    /** Recalcula do zero a partir dos eventos. */
    fun recalculate(conn: Connection, userId: String) {
        conn.prepareStatement(
            """
            UPDATE users SET trust_score = LEAST(?, GREATEST(?, ? + COALESCE((SELECT SUM(points) FROM trust_events WHERE user_id = ?), 0)))
            WHERE id = ?
            """.trimIndent()
        ).use { st ->
            st.setInt(1, MAX)
            st.setInt(2, MIN)
            st.setInt(3, BASE)
            st.setString(4, userId)
            st.setString(5, userId)
            st.executeUpdate()
        }
    }

    private fun record(conn: Connection, userId: String, type: Type, points: Int, incidentId: String?, source: String = "") {
        val inserted = conn.prepareStatement(
            "INSERT INTO trust_events (id, user_id, type, points, incident_id, event_key, created_at) VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT DO NOTHING"
        ).use { st ->
            st.setString(1, "tev-${UUID.randomUUID()}")
            st.setString(2, userId)
            st.setString(3, type.name)
            st.setInt(4, points)
            st.setString(5, incidentId)
            st.setString(6, eventKey(type, userId, incidentId, source))
            st.setTimestamp(7, Timestamp(System.currentTimeMillis()))
            st.executeUpdate() > 0
        }
        if (inserted) recalculate(conn, userId)
    }

    /** Chave do evento sem guardar quem o gerou em texto (ex.: quem confirmou). */
    private fun eventKey(type: Type, userId: String, incidentId: String?, source: String): String {
        val raw = "${type.name}|$userId|${incidentId.orEmpty()}|$source"
        return MessageDigest.getInstance("SHA-256").digest(raw.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    /** Autor do relato; null se o relato não existe ou se o autor apagou a conta. */
    private fun authorOf(conn: Connection, incidentId: String): String? =
        conn.prepareStatement("SELECT reporter_id FROM incidents WHERE id = ?").use { st ->
            st.setString(1, incidentId)
            st.executeQuery().use { rs -> if (rs.next()) rs.getString(1) else null }
        }

    private fun pendingReporters(conn: Connection, incidentId: String): List<String> =
        conn.prepareStatement("SELECT reporter_user_id FROM incident_reports WHERE incident_id = ? AND outcome IS NULL").use { st ->
            st.setString(1, incidentId)
            st.executeQuery().use { rs -> generateSequence { if (rs.next()) rs.getString(1) else null }.toList() }
        }

    private fun markReports(conn: Connection, incidentId: String, outcome: String) {
        conn.prepareStatement("UPDATE incident_reports SET outcome = ? WHERE incident_id = ? AND outcome IS NULL").use { st ->
            st.setString(1, outcome)
            st.setString(2, incidentId)
            st.executeUpdate()
        }
    }
}
