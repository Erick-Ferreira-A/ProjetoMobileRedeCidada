package com.example.projetorevisao.server.repository

import com.example.projetorevisao.server.database.DatabaseFactory
import com.example.projetorevisao.server.models.ModerationItemDto
import java.io.File
import java.sql.Timestamp
import java.util.UUID

/** Resultado de uma denúncia ou bloqueio feito pelo usuário. */
enum class CommunityActionResult { DONE, NOT_FOUND, OWN_CONTENT }

/**
 * Denúncias, bloqueios e moderação (exigidos pela política de conteúdo gerado por usuário do Google Play).
 *
 * - Quem denuncia deixa de ver o relato na hora.
 * - Com [AUTO_HIDE_REPORTS] denúncias de pessoas diferentes, o relato some para todos até a moderação decidir.
 * - Quem bloqueia o autor deixa de ver todos os relatos dele.
 */
class ModerationRepository(private val mediaRepository: MediaRepository = MediaRepository()) {

    companion object {
        const val AUTO_HIDE_REPORTS = 3
        val REASONS = setOf("FALSO", "OFENSIVO", "DADOS_PESSOAIS", "VIOLENCIA", "SPAM", "OUTRO")
    }

    fun reportIncident(userId: String, incidentId: String, reason: String, details: String): CommunityActionResult {
        DatabaseFactory.getConnection().use { conn ->
            val reporter = reporterOf(conn, incidentId) ?: return CommunityActionResult.NOT_FOUND
            if (reporter == userId) return CommunityActionResult.OWN_CONTENT
            conn.prepareStatement(
                "INSERT INTO incident_reports (id, incident_id, reporter_user_id, reason, details, created_at) VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT DO NOTHING"
            ).use { st ->
                st.setString(1, "rep-${UUID.randomUUID()}")
                st.setString(2, incidentId)
                st.setString(3, userId)
                st.setString(4, reason)
                st.setString(5, details.take(500))
                st.setTimestamp(6, Timestamp(System.currentTimeMillis()))
                st.executeUpdate()
            }
            val count = conn.prepareStatement("SELECT COUNT(*) FROM incident_reports WHERE incident_id = ?").use { st ->
                st.setString(1, incidentId)
                st.executeQuery().use { rs -> if (rs.next()) rs.getInt(1) else 0 }
            }
            if (count >= AUTO_HIDE_REPORTS) {
                conn.prepareStatement("UPDATE incidents SET hidden = TRUE WHERE id = ? AND NOT reviewed").use { st ->
                    st.setString(1, incidentId)
                    st.executeUpdate()
                }
            }
            return CommunityActionResult.DONE
        }
    }

    fun blockAuthorOf(userId: String, incidentId: String): CommunityActionResult {
        DatabaseFactory.getConnection().use { conn ->
            val author = reporterOf(conn, incidentId) ?: return CommunityActionResult.NOT_FOUND
            if (author == userId) return CommunityActionResult.OWN_CONTENT
            if (author.isEmpty()) return CommunityActionResult.DONE // autor já apagou a conta
            conn.prepareStatement("INSERT INTO user_blocks (blocker_id, blocked_id, created_at) VALUES (?, ?, ?) ON CONFLICT DO NOTHING").use { st ->
                st.setString(1, userId)
                st.setString(2, author)
                st.setTimestamp(3, Timestamp(System.currentTimeMillis()))
                st.executeUpdate()
            }
            return CommunityActionResult.DONE
        }
    }

    /** Relatos com denúncia que ainda não foram analisados, do mais denunciado para o menos. */
    fun pendingReports(): List<ModerationItemDto> {
        val items = mutableListOf<ModerationItemDto>()
        DatabaseFactory.getConnection().use { conn ->
            conn.prepareStatement(
                """
                SELECT i.id, i.title, i.description, i.hidden, COUNT(r.id) AS total,
                       string_agg(r.reason, ',') AS reasons, string_agg(r.details, ' | ') AS details
                FROM incidents i JOIN incident_reports r ON r.incident_id = i.id
                WHERE NOT i.reviewed
                GROUP BY i.id ORDER BY total DESC, MAX(r.created_at) DESC
                """.trimIndent()
            ).use { st ->
                st.executeQuery().use { rs ->
                    while (rs.next()) {
                        items += ModerationItemDto(
                            incidentId = rs.getString("id"),
                            title = rs.getString("title"),
                            description = rs.getString("description"),
                            reportCount = rs.getInt("total"),
                            reasons = rs.getString("reasons").orEmpty().split(',').filter { it.isNotBlank() }.distinct(),
                            details = rs.getString("details").orEmpty().split(" | ").filter { it.isNotBlank() },
                            hiddenFromEveryone = rs.getBoolean("hidden")
                        )
                    }
                }
            }
        }
        val media = mediaRepository.mediaForAll(items.map { it.incidentId })
        return items.map { it.copy(media = media[it.incidentId].orEmpty()) }
    }

    /** Apaga o relato e os arquivos dos anexos. As FKs (CASCADE) levam anexos, comentários, confirmações e denúncias. */
    fun removeIncident(incidentId: String): Boolean {
        DatabaseFactory.getConnection().use { conn ->
            if (reporterOf(conn, incidentId) == null) return false
            val files = conn.prepareStatement("SELECT file_name FROM incident_media WHERE incident_id = ?").use { st ->
                st.setString(1, incidentId)
                st.executeQuery().use { rs -> generateSequence { if (rs.next()) rs.getString(1) else null }.toList() }
            }
            conn.prepareStatement("DELETE FROM incidents WHERE id = ?").use { st -> st.setString(1, incidentId); st.executeUpdate() }
            files.forEach { File(mediaRepository.directory, it).delete() }
            return true
        }
    }

    /** O próprio autor apaga o relato (com anexos, comentários e confirmações). */
    fun deleteOwnIncident(userId: String, incidentId: String): OwnDeleteResult {
        val reporter = DatabaseFactory.getConnection().use { conn -> reporterOf(conn, incidentId) }
            ?: return OwnDeleteResult.NOT_FOUND
        if (reporter != userId) return OwnDeleteResult.NOT_AUTHOR
        return if (removeIncident(incidentId)) OwnDeleteResult.DELETED else OwnDeleteResult.NOT_FOUND
    }

    /**
     * A moderação deu razão às denúncias e apaga o relato: o autor perde 60 pontos e cada pessoa
     * que denunciou ganha 10 (antes de apagar, porque as denúncias somem junto).
     */
    fun removeByModeration(incidentId: String): Boolean {
        DatabaseFactory.getConnection().use { conn ->
            if (reporterOf(conn, incidentId) == null) return false
            TrustScoreService.onRemovedByModeration(conn, incidentId)
        }
        return removeIncident(incidentId)
    }

    /**
     * A moderação decidiu manter: o relato volta a aparecer, novas denúncias não o escondem mais sozinhas
     * e quem denunciou perde 10 pontos (denúncia improcedente).
     */
    fun keepIncident(incidentId: String): Boolean {
        DatabaseFactory.getConnection().use { conn ->
            val updated = conn.prepareStatement("UPDATE incidents SET hidden = FALSE, reviewed = TRUE WHERE id = ?").use { st ->
                st.setString(1, incidentId)
                st.executeUpdate() > 0
            }
            if (updated) TrustScoreService.onKeptByModeration(conn, incidentId)
            return updated
        }
    }

    /** Id de quem criou o relato; "" se o autor apagou a conta; null se o relato não existe. */
    private fun reporterOf(conn: java.sql.Connection, incidentId: String): String? =
        conn.prepareStatement("SELECT reporter_id FROM incidents WHERE id = ?").use { st ->
            st.setString(1, incidentId)
            st.executeQuery().use { rs -> if (rs.next()) rs.getString(1).orEmpty() else null }
        }
}

enum class OwnDeleteResult { DELETED, NOT_FOUND, NOT_AUTHOR }
