package com.example.projetorevisao.data.remote

import com.example.projetorevisao.data.local.IncidentEntity
import com.example.projetorevisao.data.session.SessionManager
import org.json.JSONObject
import java.net.URLEncoder

/** Rotas de incidentes do backend. A leitura é pública; o envio exige login. */
object CitizenBackendApiService {

    suspend fun isBackendOnline(): Boolean =
        BackendHttp.get("/integrations/health") is ApiResult.Success

    /** null = servidor fora do ar ou resposta inválida. */
    suspend fun fetchIncidentsFromServer(
        neighborhood: String? = null,
        category: String? = null
    ): List<IncidentEntity>? {
        val params = buildList {
            if (!neighborhood.isNullOrEmpty()) add("neighborhood=${URLEncoder.encode(neighborhood, "UTF-8")}")
            if (!category.isNullOrEmpty()) add("category=${URLEncoder.encode(category, "UTF-8")}")
        }
        val path = "/incidents" + if (params.isEmpty()) "" else params.joinToString("&", prefix = "?")
        // Com login, o servidor tira o que a pessoa denunciou/bloqueou e diz o que ela já confirmou.
        val result = BackendHttp.get(path, authenticated = SessionManager.current != null) as? ApiResult.Success ?: return null
        val array = result.root.optJSONArray("data") ?: return emptyList()
        return (0 until array.length()).mapNotNull { array.optJSONObject(it)?.toIncidentEntity(userConfirmed = false) }
    }

    /** Envia um relato novo. Em caso de sucesso, devolve o registro criado pelo servidor. */
    suspend fun postIncidentToServer(
        category: String,
        title: String,
        description: String,
        address: String,
        neighborhood: String,
        isAnonymous: Boolean,
        latitude: Double? = null,
        longitude: Double? = null
    ): Pair<ApiResult, IncidentEntity?> {
        val body = JSONObject()
            .put("category", category)
            .put("title", title)
            .put("description", description)
            .put("address", address)
            .put("neighborhood", neighborhood)
            .put("isAnonymous", isAnonymous)
        latitude?.let { body.put("latitude", it) }
        longitude?.let { body.put("longitude", it) }
        val result = BackendHttp.post("/incidents", body, authenticated = true)
        val created = (result as? ApiResult.Success)?.data?.toIncidentEntity(userConfirmed = false)
        return result to created
    }

    /** Envia um anexo. Devolve a linha "image|url" ou "video|url" em caso de sucesso. */
    suspend fun uploadMedia(incidentId: String, bytes: ByteArray, mimeType: String, fileName: String): Pair<ApiResult, String?> {
        val result = BackendHttp.upload("/incidents/$incidentId/media", bytes, mimeType, fileName)
        val line = (result as? ApiResult.Success)?.data?.toMediaLine()
        return result to line
    }

    private fun JSONObject.toMediaLine(): String? {
        val url = optString("url").takeIf { it.isNotBlank() } ?: return null
        val kind = if (optString("mimeType").startsWith("video/")) "video" else "image"
        return "$kind|${BackendHttp.absoluteUrl(url)}"
    }

    private fun JSONObject.toIncidentEntity(userConfirmed: Boolean) = IncidentEntity(
        id = optString("id"),
        category = optString("category"),
        customBadgeTitle = if (isNull("customBadgeTitle")) null else optString("customBadgeTitle"),
        title = optString("title"),
        description = optString("description"),
        address = optString("address"),
        neighborhood = optString("neighborhood"),
        distanceMeters = 0,
        timeAgo = optString("timeAgo", "Recente"),
        verified = optBoolean("verified", false),
        confirmations = optInt("confirmations", 0),
        commentsCount = optInt("commentsCount", 0),
        sharesCount = optInt("sharesCount", 0),
        status = optString("status", "REPORTADO"),
        authorityAssigned = optString("authorityAssigned", "Não é enviado à polícia. Em perigo, ligue 190."),
        isAnonymous = optBoolean("isAnonymous", true),
        mapXFraction = optDouble("mapXFraction", 0.5).toFloat(),
        mapYFraction = optDouble("mapYFraction", 0.5).toFloat(),
        latitude = optDouble("latitude", -23.6596),
        longitude = optDouble("longitude", -46.7681),
        aiSafetyRecommendation = optString("aiSafetyRecommendation", "Em perigo, ligue 190."),
        userConfirmed = userConfirmed || optBoolean("userConfirmed", false),
        media = optJSONArray("media")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.toMediaLine() }.joinToString("\n")
        }.orEmpty(),
        createdAtEpochMs = optLong("createdAtEpochMs", 0L),
        fromServer = true,
        isOwn = optBoolean("viewerIsAuthor", false),
        reporterTrustLevel = optString("reporterTrustLevel").takeIf { it.isNotBlank() && it != "null" }
    )

    /** Apaga o próprio relato no servidor (403 se não for o autor; 404 se já não existe). */
    suspend fun deleteIncident(incidentId: String): ApiResult =
        BackendHttp.delete("/incidents/$incidentId")

    /** "Eu também vi". Devolve (resultado, total de confirmações, se a pessoa confirmou). */
    suspend fun toggleConfirmation(incidentId: String): Triple<ApiResult, Int?, Boolean?> {
        val result = BackendHttp.post("/incidents/$incidentId/confirm", authenticated = true)
        val data = (result as? ApiResult.Success)?.data
        return Triple(result, data?.optInt("confirmations"), data?.optBoolean("userConfirmed"))
    }

    suspend fun reportIncident(incidentId: String, reason: String, details: String): ApiResult =
        BackendHttp.post(
            "/incidents/$incidentId/report",
            JSONObject().put("reason", reason).put("details", details.take(500)),
            authenticated = true
        )

    suspend fun blockAuthor(incidentId: String): ApiResult =
        BackendHttp.post("/incidents/$incidentId/block-author", authenticated = true)

    /** Comentários do relato, do mais antigo ao mais novo. null = falhou (veja a mensagem em [ApiResult.Failure]). */
    suspend fun fetchComments(incidentId: String): Pair<ApiResult, List<IncidentComment>> {
        val result = BackendHttp.get("/incidents/$incidentId/comments")
        val array = (result as? ApiResult.Success)?.root?.optJSONArray("data") ?: return result to emptyList()
        return result to (0 until array.length()).mapNotNull { array.optJSONObject(it)?.toComment() }
    }

    suspend fun postComment(incidentId: String, content: String, isAnonymous: Boolean): Pair<ApiResult, IncidentComment?> {
        val result = BackendHttp.post(
            "/incidents/$incidentId/comments",
            JSONObject().put("content", content).put("isAnonymous", isAnonymous),
            authenticated = true
        )
        return result to (result as? ApiResult.Success)?.data?.toComment()
    }

    /** Linha do tempo do Detalhe: situação atual e a confirmação mais recente. */
    suspend fun fetchTimeline(incidentId: String): Pair<ApiResult, IncidentTimeline?> {
        val result = BackendHttp.get("/incidents/$incidentId", authenticated = SessionManager.current != null)
        val data = (result as? ApiResult.Success)?.data ?: return result to null
        return result to IncidentTimeline(
            status = data.optString("status", "REPORTADO"),
            confirmations = data.optInt("confirmations", 0),
            commentsCount = data.optInt("commentsCount", 0),
            lastConfirmedAtEpochMs = data.optLong("lastConfirmedAtEpochMs", 0L).takeIf { it > 0 }
        )
    }

    /** O autor avisa que "não está mais acontecendo". */
    suspend fun closeIncident(incidentId: String): ApiResult =
        BackendHttp.post("/incidents/$incidentId/close", authenticated = true)

    /** "Meus relatos": só os da pessoa, nas últimas 24 h, com as denúncias recebidas. */
    suspend fun fetchMyIncidents(): Pair<ApiResult, List<MyIncident>> {
        val result = BackendHttp.get("/me/incidents", authenticated = true)
        val array = (result as? ApiResult.Success)?.root?.optJSONArray("data") ?: return result to emptyList()
        return result to (0 until array.length()).mapNotNull { i ->
            array.optJSONObject(i)?.let { json ->
                MyIncident(
                    incident = json.toIncidentEntity(userConfirmed = false).copy(isOwn = true),
                    reportsReceived = json.optInt("reportsReceived", 0),
                    hiddenByReports = json.optBoolean("hiddenByReports", false)
                )
            }
        }
    }

    /** Score de confiabilidade da pessoa logada: número, faixa e os últimos eventos. */
    suspend fun fetchTrust(): Pair<ApiResult, TrustSummary?> {
        val result = BackendHttp.get("/me/trust", authenticated = true)
        val data = (result as? ApiResult.Success)?.data ?: return result to null
        val events = data.optJSONArray("events")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { TrustEvent(it.optString("type"), it.optInt("points"), it.optLong("createdAtEpochMs")) }
            }
        }.orEmpty()
        return result to TrustSummary(score = data.optInt("score", 500), events = events)
    }

    private fun JSONObject.toComment() = IncidentComment(
        id = optString("id"),
        authorName = optString("authorName", "Cidadão Anônimo"),
        content = optString("content"),
        createdAtEpochMs = optLong("createdAtEpochMs", 0L)
    )
}

/** Comentário de um relato. O nome já vem como "Cidadão Anônimo" quando a pessoa escolheu o anonimato. */
data class IncidentComment(
    val id: String,
    val authorName: String,
    val content: String,
    val createdAtEpochMs: Long
)

data class IncidentTimeline(
    val status: String,
    val confirmations: Int,
    val commentsCount: Int,
    val lastConfirmedAtEpochMs: Long?
)

data class MyIncident(
    val incident: com.example.projetorevisao.data.local.IncidentEntity,
    val reportsReceived: Int,
    val hiddenByReports: Boolean
)

/** Um acontecimento que mudou o score ("por que mudou"). */
data class TrustEvent(val type: String, val points: Int, val createdAtEpochMs: Long) {
    /** Texto para a pessoa. Tipos novos do servidor aparecem como "Ajuste no score". */
    val label: String
        get() = when (type) {
            "CONFIRMACAO_RECEBIDA" -> "Alguém confirmou um relato seu"
            "RELATO_CONFIRMADO_3" -> "Um relato seu chegou a 3 confirmações"
            "RELATO_REMOVIDO" -> "A moderação removeu um relato seu denunciado"
            "DENUNCIA_PROCEDENTE" -> "A moderação deu razão à sua denúncia"
            "DENUNCIA_IMPROCEDENTE" -> "A moderação manteve um relato que você denunciou"
            else -> "Ajuste no score"
        }
}

data class TrustSummary(val score: Int, val events: List<TrustEvent>)
