package com.example.projetorevisao.server.repository

import com.example.projetorevisao.server.config.AppConfig
import com.example.projetorevisao.server.database.DatabaseFactory
import com.example.projetorevisao.server.models.*
import java.sql.Timestamp
import java.util.UUID
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ServerRepository(private val mediaRepository: MediaRepository = MediaRepository()) {

    // --- AUTH & USER ---

    fun getUserProfile(userId: String): UserProfileDto? {
        DatabaseFactory.getConnection().use { conn ->
            val sql = "SELECT id, name, email, neighborhood, trust_score, anonymous_default, geofence_radius FROM users WHERE id = ?"
            conn.prepareStatement(sql).use { stmt ->
                stmt.setString(1, userId)
                val rs = stmt.executeQuery()
                if (rs.next()) {
                    val anonDefault = rs.getBoolean("anonymous_default")
                    val geofence = rs.getFloat("geofence_radius")

                    fun count(sql: String): Int = conn.prepareStatement(sql).use { st ->
                        st.setString(1, userId)
                        st.executeQuery().use { r -> if (r.next()) r.getInt(1) else 0 }
                    }
                    val reportsCount = count("SELECT COUNT(*) FROM incidents WHERE reporter_id = ?")
                    val confirmationsCount = count("SELECT COUNT(*) FROM incident_confirmations WHERE user_id = ?")

                    return UserProfileDto(
                        userId = rs.getString("id"),
                        name = rs.getString("name"),
                        email = rs.getString("email"),
                        neighborhood = rs.getString("neighborhood"),
                        userTrustScore = rs.getInt("trust_score"),
                        anonymousReportingDefault = anonDefault,
                        geofenceRadiusKm = geofence,
                        totalReportsCreated = reportsCount,
                        totalConfirmationsGiven = confirmationsCount
                    )
                }
            }
        }
        return null
    }

    fun updateUserProfile(userId: String, req: UpdateProfileRequest): UserProfileDto? {
        DatabaseFactory.getConnection().use { conn ->
            req.neighborhood?.let { n ->
                conn.prepareStatement("UPDATE users SET neighborhood = ? WHERE id = ?").use {
                    it.setString(1, n)
                    it.setString(2, userId)
                    it.executeUpdate()
                }
            }
            req.anonymousReportingDefault?.let { a ->
                conn.prepareStatement("UPDATE users SET anonymous_default = ? WHERE id = ?").use {
                    it.setBoolean(1, a)
                    it.setString(2, userId)
                    it.executeUpdate()
                }
            }
            req.geofenceRadiusKm?.let { g ->
                conn.prepareStatement("UPDATE users SET geofence_radius = ? WHERE id = ?").use {
                    it.setFloat(1, g)
                    it.setString(2, userId)
                    it.executeUpdate()
                }
            }
        }
        return getUserProfile(userId)
    }

    // --- INCIDENTS ---

    /**
     * Relatos visíveis. Com [viewerId], também esconde o que a pessoa denunciou e os relatos de quem ela
     * bloqueou, e diz se ela já confirmou cada um.
     */
    /**
     * Relatos visíveis, do mais novo para o mais antigo. Só entram os das últimas [windowHours] horas
     * (padrão `INCIDENT_WINDOW_HOURS`, 24 h): passou disso, o relato some do mapa, da lista e dos vídeos.
     */
    fun getIncidents(
        neighborhoodFilter: String?,
        categoryFilter: String?,
        query: String?,
        viewerId: String? = null,
        windowHours: Int = AppConfig.incidentWindowHours,
        /** Com valor: só os relatos desta pessoa ("Meus relatos"), inclusive os ocultos por denúncia. */
        authorId: String? = null
    ): List<IncidentDto> {
        val list = mutableListOf<IncidentDto>()
        DatabaseFactory.getConnection().use { conn ->
            // Contadores calculados na consulta (no SQLite eram colunas soltas que podiam ficar erradas).
            var sql = "SELECT incidents.*, " +
                "(SELECT COUNT(*) FROM incident_confirmations c WHERE c.incident_id = incidents.id) AS confirmations, " +
                "(SELECT COUNT(*) FROM comments m WHERE m.incident_id = incidents.id) AS comments_count, " +
                (if (viewerId != null) "EXISTS(SELECT 1 FROM incident_confirmations c WHERE c.incident_id = incidents.id AND c.user_id = ?)"
                else "FALSE") + " AS viewer_confirmed, " +
                (if (viewerId != null) "COALESCE(reporter_id = ?, FALSE)" else "FALSE") + " AS viewer_is_author, " +
                "(SELECT MAX(c.created_at) FROM incident_confirmations c WHERE c.incident_id = incidents.id) AS last_confirmed_at, " +
                "(SELECT COUNT(*) FROM incident_reports r WHERE r.incident_id = incidents.id) AS reports_received, " +
                "(SELECT u.trust_score FROM users u WHERE u.id = incidents.reporter_id) AS reporter_trust" +
                " FROM incidents WHERE " + (if (authorId != null) "reporter_id = ?" else "NOT hidden") +
                // windowHours é um Int da configuração (não vem do usuário).
                " AND created_at > now() - interval '$windowHours hours'"
            val params = mutableListOf<String>()
            if (viewerId != null) {
                params.add(viewerId) // viewer_confirmed
                params.add(viewerId) // viewer_is_author
            }
            if (authorId != null) params.add(authorId) // reporter_id = ?
            if (viewerId != null && authorId == null) {
                sql += " AND id NOT IN (SELECT incident_id FROM incident_reports WHERE reporter_user_id = ?)"
                params.add(viewerId)
                sql += " AND (reporter_id IS NULL OR reporter_id NOT IN (SELECT blocked_id FROM user_blocks WHERE blocker_id = ?))"
                params.add(viewerId)
            }

            // ILIKE: sem diferenciar maiúsculas, como o LIKE do SQLite fazia.
            if (!neighborhoodFilter.isNullOrEmpty()) {
                sql += " AND neighborhood ILIKE ?"
                params.add("%$neighborhoodFilter%")
            }
            if (!categoryFilter.isNullOrEmpty()) {
                sql += " AND category = ?"
                params.add(categoryFilter)
            }
            if (!query.isNullOrEmpty()) {
                sql += " AND (title ILIKE ? OR description ILIKE ? OR address ILIKE ?)"
                params.add("%$query%")
                params.add("%$query%")
                params.add("%$query%")
            }
            sql += " ORDER BY created_at DESC"

            conn.prepareStatement(sql).use { stmt ->
                params.forEachIndexed { index, p -> stmt.setString(index + 1, p) }
                val rs = stmt.executeQuery()
                while (rs.next()) {
                    val createdAt = rs.getTimestamp("created_at").time
                    val category = rs.getString("category")
                    list.add(
                        IncidentDto(
                            id = rs.getString("id"),
                            category = category,
                            customBadgeTitle = rs.getString("custom_badge_title"),
                            title = rs.getString("title"),
                            description = rs.getString("description"),
                            address = rs.getString("address"),
                            neighborhood = rs.getString("neighborhood"),
                            distanceMeters = 0, // a distância é calculada no app, com o GPS de quem vê
                            timeAgo = timeAgoLabel(createdAt),
                            verified = rs.getBoolean("verified"),
                            confirmations = rs.getInt("confirmations"),
                            commentsCount = rs.getInt("comments_count"),
                            sharesCount = 0,
                            status = rs.getString("status"),
                            authorityAssigned = AUTHORITY_NOTICE,
                            isAnonymous = rs.getBoolean("is_anonymous"),
                            mapXFraction = 0.5f,
                            mapYFraction = 0.5f,
                            latitude = rs.getDouble("latitude"),
                            longitude = rs.getDouble("longitude"),
                            aiSafetyRecommendation = safetyTipFor(category),
                            userConfirmed = rs.getBoolean("viewer_confirmed"),
                            viewerIsAuthor = rs.getBoolean("viewer_is_author"),
                            createdAtEpochMs = createdAt,
                            lastConfirmedAtEpochMs = rs.getTimestamp("last_confirmed_at")?.time,
                            reportsReceived = if (authorId != null) rs.getInt("reports_received") else null,
                            hiddenByReports = authorId != null && rs.getBoolean("hidden"),
                            reporterTrustLevel = rs.getInt("reporter_trust").takeUnless { rs.wasNull() }?.let(TrustScoreService::levelOf)
                        )
                    )
                }
            }
        }
        val media = mediaRepository.mediaForAll(list.map { it.id })
        return list.map { it.copy(media = media[it.id].orEmpty()) }
    }

    /** "Meus relatos": só as últimas 24 h, como no mapa (o autor também deixa de ver depois disso). */
    fun getMyIncidents(userId: String): List<IncidentDto> =
        getIncidents(null, null, null, viewerId = userId, authorId = userId)

    /** O relato está no ar (dentro da janela e não oculto)? Comentários só valem para esses. */
    fun isVisible(incidentId: String, windowHours: Int = AppConfig.incidentWindowHours): Boolean =
        DatabaseFactory.getConnection().use { conn ->
            conn.prepareStatement(
                "SELECT 1 FROM incidents WHERE id = ? AND NOT hidden AND created_at > now() - interval '$windowHours hours'"
            ).use { st ->
                st.setString(1, incidentId)
                st.executeQuery().use { it.next() }
            }
        }

    /** O autor avisa que "não está mais acontecendo". Devolve null se o relato não existe. */
    fun closeOwnIncident(userId: String, incidentId: String): OwnCloseResult =
        DatabaseFactory.getConnection().use { conn ->
            val reporter = conn.prepareStatement("SELECT reporter_id FROM incidents WHERE id = ?").use { st ->
                st.setString(1, incidentId)
                st.executeQuery().use { rs -> if (rs.next()) rs.getString(1).orEmpty() else null }
            }
            when (reporter) {
                null -> OwnCloseResult.NOT_FOUND
                userId -> {
                    conn.prepareStatement("UPDATE incidents SET status = ? WHERE id = ?").use { st ->
                        st.setString(1, STATUS_CLOSED)
                        st.setString(2, incidentId)
                        st.executeUpdate()
                    }
                    OwnCloseResult.CLOSED
                }
                else -> OwnCloseResult.NOT_AUTHOR
            }
        }

    /** Situação de um relato que não voltou em [getIncidents]: existe mas passou da janela de exibição? */
    fun isExpired(incidentId: String, windowHours: Int = AppConfig.incidentWindowHours): Boolean =
        DatabaseFactory.getConnection().use { conn ->
            conn.prepareStatement(
                "SELECT 1 FROM incidents WHERE id = ? AND NOT hidden AND created_at <= now() - interval '$windowHours hours'"
            ).use { st ->
                st.setString(1, incidentId)
                st.executeQuery().use { it.next() }
            }
        }

    fun createIncident(reporterId: String, req: CreateIncidentRequest): IncidentDto {
        val id = "inc-${UUID.randomUUID().toString().take(8)}"
        val now = System.currentTimeMillis()
        val (lat, lon) = getCoordsForNeighborhood(req.neighborhood)

        val newIncident = IncidentDto(
            id = id,
            category = req.category,
            customBadgeTitle = null,
            title = req.title,
            description = req.description,
            address = req.address,
            neighborhood = req.neighborhood,
            distanceMeters = 0,
            timeAgo = "Agora mesmo",
            verified = false,
            confirmations = 0,
            commentsCount = 0,
            sharesCount = 0,
            status = "REPORTADO",
            authorityAssigned = AUTHORITY_NOTICE,
            isAnonymous = req.isAnonymous,
            mapXFraction = 0.50f,
            mapYFraction = 0.50f,
            latitude = req.latitude ?: lat,
            longitude = req.longitude ?: lon,
            aiSafetyRecommendation = safetyTipFor(req.category),
            userConfirmed = false,
            viewerIsAuthor = true,
            createdAtEpochMs = now
        )

        DatabaseFactory.getConnection().use { conn ->
            val sql = """
                INSERT INTO incidents (
                    id, reporter_id, category, custom_badge_title, title, description, address, neighborhood,
                    latitude, longitude, is_anonymous, status, verified, created_at
                ) VALUES (?, ?, ?, NULL, ?, ?, ?, ?, ?, ?, ?, ?, FALSE, ?)
            """.trimIndent()

            conn.prepareStatement(sql).use { stmt ->
                stmt.setString(1, newIncident.id)
                stmt.setString(2, reporterId)
                stmt.setString(3, newIncident.category)
                stmt.setString(4, newIncident.title)
                stmt.setString(5, newIncident.description)
                stmt.setString(6, newIncident.address)
                stmt.setString(7, newIncident.neighborhood)
                stmt.setDouble(8, newIncident.latitude)
                stmt.setDouble(9, newIncident.longitude)
                stmt.setBoolean(10, newIncident.isAnonymous)
                stmt.setString(11, newIncident.status)
                stmt.setTimestamp(12, Timestamp(now))
                stmt.executeUpdate()
            }
        }

        return newIncident
    }

    /** "Eu também vi": liga ou desliga a confirmação desta pessoa. Null se o relato não existe ou está oculto. */
    fun toggleConfirmation(userId: String, incidentId: String): ConfirmIncidentResponse? {
        DatabaseFactory.getConnection().use { conn ->
            val visible = conn.prepareStatement("SELECT 1 FROM incidents WHERE id = ? AND NOT hidden").use { st ->
                st.setString(1, incidentId)
                st.executeQuery().use { it.next() }
            }
            if (!visible) return null
            val removed = conn.prepareStatement("DELETE FROM incident_confirmations WHERE incident_id = ? AND user_id = ?").use { st ->
                st.setString(1, incidentId)
                st.setString(2, userId)
                st.executeUpdate() > 0
            }
            if (!removed) {
                conn.prepareStatement("INSERT INTO incident_confirmations (incident_id, user_id, created_at) VALUES (?, ?, ?)").use { st ->
                    st.setString(1, incidentId)
                    st.setString(2, userId)
                    st.setTimestamp(3, Timestamp(System.currentTimeMillis()))
                    st.executeUpdate()
                }
                // Score de quem relatou: +5 por confirmação (uma vez por pessoa) e +15 ao chegar a 3.
                TrustScoreService.onConfirmationAdded(conn, incidentId, userId)
            }
            val total = conn.prepareStatement("SELECT COUNT(*) FROM incident_confirmations WHERE incident_id = ?").use { st ->
                st.setString(1, incidentId)
                st.executeQuery().use { rs -> if (rs.next()) rs.getInt(1) else 0 }
            }
            return ConfirmIncidentResponse(incidentId = incidentId, confirmations = total, userConfirmed = !removed)
        }
    }

    /** Devolve null quando o incidente não existe. */
    fun addComment(userId: String, incidentId: String, req: CreateCommentRequest): CommentDto? {
        val commentId = "cmt-${UUID.randomUUID().toString().take(8)}"
        val now = System.currentTimeMillis()
        val exists = DatabaseFactory.getConnection().use { conn ->
            conn.prepareStatement("SELECT 1 FROM incidents WHERE id = ?").use { stmt ->
                stmt.setString(1, incidentId)
                stmt.executeQuery().next()
            }
        }
        if (!exists) return null
        val author = if (req.isAnonymous) {
            ANONYMOUS_AUTHOR
        } else {
            getUserProfile(userId)?.name ?: FORMER_AUTHOR
        }

        val comment = CommentDto(
            id = commentId,
            incidentId = incidentId,
            authorName = author,
            content = req.content,
            timeAgo = "Agora mesmo",
            isOfficialAuthority = false,
            createdAtEpochMs = now
        )

        DatabaseFactory.getConnection().use { conn ->
            // Guarda quem escreveu (não o nome): se a pessoa mudar o nome ou apagar a conta, o comentário acompanha.
            conn.prepareStatement("""
                INSERT INTO comments (id, incident_id, author_id, is_anonymous, content, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent()).use { stmt ->
                stmt.setString(1, comment.id)
                stmt.setString(2, comment.incidentId)
                stmt.setString(3, userId)
                stmt.setBoolean(4, req.isAnonymous)
                stmt.setString(5, comment.content)
                stmt.setTimestamp(6, Timestamp(now))
                stmt.executeUpdate()
            }
        }

        return comment
    }

    fun getCommentsForIncident(incidentId: String): List<CommentDto> {
        val list = mutableListOf<CommentDto>()
        DatabaseFactory.getConnection().use { conn ->
            conn.prepareStatement(
                """
                SELECT c.id, c.incident_id, c.content, c.is_anonymous, c.created_at, u.name AS author_name
                FROM comments c LEFT JOIN users u ON u.id = c.author_id
                WHERE c.incident_id = ? ORDER BY c.created_at ASC
                """.trimIndent()
            ).use { stmt ->
                stmt.setString(1, incidentId)
                val rs = stmt.executeQuery()
                while (rs.next()) {
                    val author = when {
                        rs.getBoolean("is_anonymous") -> ANONYMOUS_AUTHOR
                        else -> rs.getString("author_name") ?: FORMER_AUTHOR
                    }
                    list.add(
                        CommentDto(
                            id = rs.getString("id"),
                            incidentId = rs.getString("incident_id"),
                            authorName = author,
                            content = rs.getString("content"),
                            timeAgo = timeAgoLabel(rs.getTimestamp("created_at").time),
                            isOfficialAuthority = false,
                            createdAtEpochMs = rs.getTimestamp("created_at").time
                        )
                    )
                }
            }
        }
        return list
    }

    // --- REELS ---
    // A tabela antiga de reels (curtida global, conteúdo fixo) saiu no Postgres. O feed de vídeos do app
    // vem dos anexos dos relatos; estas rotas ficam só para versões antigas do app não quebrarem.

    fun getReels(): List<SafetyReelDto> = emptyList()

    @Suppress("UNUSED_PARAMETER")
    fun toggleLikeReel(reelId: String): ToggleLikeResponse? = null

    // --- SOS & GUARDIANS ---

    fun triggerSosAlert(userId: String, req: SosAlertRequest): SosAlertResponse {
        val protocolId = "SOS-${UUID.randomUUID().toString().take(6).uppercase()}"
        val timestamp = SimpleDateFormat("HH:mm:ss • dd/MM/yyyy", Locale.forLanguageTag("pt-BR")).format(Date())
        val guardians = getGuardians(userId)

        DatabaseFactory.getConnection().use { conn ->
            conn.prepareStatement("""
                INSERT INTO sos_alerts (
                    protocol_id, user_id, neighborhood, latitude, longitude, emergency_type,
                    trigger_source, status, guardians_alerted_count, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent()).use { stmt ->
                stmt.setString(1, protocolId)
                stmt.setString(2, userId)
                stmt.setString(3, req.neighborhood)
                req.latitude?.let { stmt.setDouble(4, it) } ?: stmt.setNull(4, java.sql.Types.DOUBLE)
                req.longitude?.let { stmt.setDouble(5, it) } ?: stmt.setNull(5, java.sql.Types.DOUBLE)
                stmt.setString(6, req.emergencyType)
                stmt.setString(7, req.triggerSource)
                stmt.setString(8, "REGISTRADO")
                stmt.setInt(9, guardians.size)
                stmt.setTimestamp(10, Timestamp(System.currentTimeMillis()))
                stmt.executeUpdate()
            }
        }

        val status = if (guardians.isEmpty()) {
            "Alerta registrado. Você ainda não tem guardiões cadastrados. Em perigo, ligue 190."
        } else {
            "Alerta registrado. Envie a mensagem aos seus ${guardians.size} guardiões. Em perigo, ligue 190."
        }
        return SosAlertResponse(protocolId = protocolId, timestamp = timestamp, status = status, guardians = guardians)
    }

    fun getGuardians(userId: String): List<GuardianContactDto> {
        val list = mutableListOf<GuardianContactDto>()
        DatabaseFactory.getConnection().use { conn ->
            conn.prepareStatement("SELECT id, name, relation, phone FROM guardians WHERE user_id = ? ORDER BY created_at, id").use { stmt ->
                stmt.setString(1, userId)
                val rs = stmt.executeQuery()
                while (rs.next()) {
                    list.add(
                        GuardianContactDto(
                            id = rs.getString("id"),
                            name = rs.getString("name"),
                            relation = rs.getString("relation"),
                            phone = rs.getString("phone"),
                            isSharingLiveLocation = false,
                            distanceLabel = GUARDIAN_LABEL
                        )
                    )
                }
            }
        }
        return list
    }

    fun addGuardian(userId: String, req: AddGuardianRequest): GuardianContactDto {
        val dto = GuardianContactDto(
            id = "g-${UUID.randomUUID()}",
            name = req.name.trim(),
            relation = req.relation.trim(),
            phone = req.phone.trim(),
            isSharingLiveLocation = false,
            distanceLabel = GUARDIAN_LABEL
        )
        DatabaseFactory.getConnection().use { conn ->
            conn.prepareStatement("""
                INSERT INTO guardians (id, user_id, name, relation, phone, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent()).use { stmt ->
                stmt.setString(1, dto.id)
                stmt.setString(2, userId)
                stmt.setString(3, dto.name)
                stmt.setString(4, dto.relation)
                stmt.setString(5, dto.phone)
                stmt.setTimestamp(6, Timestamp(System.currentTimeMillis()))
                stmt.executeUpdate()
            }
        }
        return dto
    }

    /** Só remove guardiões do próprio usuário. */
    fun deleteGuardian(userId: String, guardianId: String): Boolean =
        DatabaseFactory.getConnection().use { conn ->
            conn.prepareStatement("DELETE FROM guardians WHERE id = ? AND user_id = ?").use { stmt ->
                stmt.setString(1, guardianId)
                stmt.setString(2, userId)
                stmt.executeUpdate() > 0
            }
        }

    private companion object {
        const val GUARDIAN_LABEL = "Recebe seu aviso de SOS pelo WhatsApp"
        const val ANONYMOUS_AUTHOR = "Cidadão Anônimo"
        /** Comentário de quem apagou a conta (ou importado do SQLite sem autor). */
        const val FORMER_AUTHOR = "Cidadão Colaborador"
        /** O relato não é encaminhado a nenhum órgão público; o texto precisa dizer isso. */
        const val AUTHORITY_NOTICE = "Não é enviado à polícia. Em perigo, ligue 190."

        fun safetyTipFor(category: String): String = when (category) {
            "ROUBO_FURTO" -> "Mantenha pertences protegidos e evite aglomerações desnecessárias."
            "INCENDIO" -> "Distancie-se da fumaça e desimpeça a via para os veículos de emergência."
            "ALAGAMENTO" -> "Não tente atravessar enxurradas a pé ou com veículos leves."
            "TEMPESTADE" -> "Procure abrigo seguro longe de árvores e estruturas metálicas."
            else -> "Atenção redobrada ao transitar por esta região."
        }
    }

    private fun getCoordsForNeighborhood(neighborhood: String): Pair<Double, Double> {
        return when {
            neighborhood.contains("Capão Redondo", ignoreCase = true) -> -23.6596 to -46.7681
            neighborhood.contains("Paulista", ignoreCase = true) -> -23.5614 to -46.6559
            neighborhood.contains("Pinheiros", ignoreCase = true) -> -23.5673 to -46.6928
            else -> -23.5505 to -46.6333
        }
    }
}

enum class OwnCloseResult { CLOSED, NOT_FOUND, NOT_AUTHOR }

/** Status de quem publicou e avisou que "não está mais acontecendo". */
const val STATUS_CLOSED = "ENCERRADO"

/** "Agora mesmo", "há 5 min", "há 3 h", "há 2 dias" — calculado na hora da leitura. */
internal fun timeAgoLabel(createdAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    val minutes = ((nowMs - createdAtMs).coerceAtLeast(0) / 60_000)
    return when {
        minutes < 1 -> "Agora mesmo"
        minutes < 60 -> "há $minutes min"
        minutes < 24 * 60 -> "há ${minutes / 60} h"
        minutes < 2 * 24 * 60 -> "ontem"
        else -> "há ${minutes / (24 * 60)} dias"
    }
}
