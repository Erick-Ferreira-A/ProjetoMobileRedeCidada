package com.example.projetorevisao.data.session

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.projetorevisao.data.remote.ApiResult
import com.example.projetorevisao.data.remote.BackendHttp
import io.ktor.http.HttpMethod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/** Raios oferecidos no app (km). Um só valor vale para o Mapa e para os Vídeos. */
val AlertRadiusOptionsKm = listOf(1, 2, 5, 10)
const val DEFAULT_ALERT_RADIUS_KM = 2

/** Opção mais próxima de um raio vindo do servidor (que aceita de 0,5 a 50 km). */
fun nearestRadiusOption(km: Double): Int = AlertRadiusOptionsKm.minByOrNull { kotlin.math.abs(it - km) } ?: DEFAULT_ALERT_RADIUS_KM

/**
 * Raio de alerta da pessoa. Fica neste aparelho e, com conta, em `users.geofence_radius`
 * (`PUT /auth/profile`), para valer em outro aparelho também.
 * Se a gravação no servidor falhar (sem internet), fica marcada e vai na próxima sincronização.
 */
object AlertRadiusStore {
    private const val PREFS = "alert_radius"
    private const val KEY_RADIUS = "radiusKm"
    private const val KEY_PENDING = "pendingUpload"
    private var prefs: SharedPreferences? = null
    private val _radiusKm = MutableStateFlow(DEFAULT_ALERT_RADIUS_KM)
    val radiusKm: StateFlow<Int> = _radiusKm.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        _radiusKm.value = p.getInt(KEY_RADIUS, DEFAULT_ALERT_RADIUS_KM).takeIf { it in AlertRadiusOptionsKm } ?: DEFAULT_ALERT_RADIUS_KM
    }

    private fun saveLocal(km: Int, pending: Boolean) {
        prefs?.edit { putInt(KEY_RADIUS, km).putBoolean(KEY_PENDING, pending) }
        _radiusKm.value = km
    }

    /** A pessoa escolheu um raio: grava aqui na hora e tenta gravar no perfil. */
    suspend fun set(km: Int) {
        if (km !in AlertRadiusOptionsKm) return
        val loggedIn = SessionManager.current != null
        saveLocal(km, pending = loggedIn)
        if (loggedIn) upload(km)
    }

    /**
     * Ao entrar (ou abrir o app logado): se há uma escolha local ainda não enviada, envia;
     * senão, adota o raio salvo no perfil (escolhido em outro aparelho).
     */
    suspend fun sync() {
        if (SessionManager.current == null) return
        if (prefs?.getBoolean(KEY_PENDING, false) == true) {
            upload(_radiusKm.value)
            return
        }
        val result = BackendHttp.get("/auth/me", authenticated = true)
        if (result is ApiResult.Success) {
            val remote = result.data?.optDouble("geofenceRadiusKm", Double.NaN) ?: Double.NaN
            // O servidor omite o valor padrão (2 km) na resposta.
            val km = if (remote.isNaN()) DEFAULT_ALERT_RADIUS_KM else nearestRadiusOption(remote)
            saveLocal(km, pending = false)
        }
    }

    private suspend fun upload(km: Int) {
        val result = BackendHttp.request(
            HttpMethod.Put,
            "/auth/profile",
            JSONObject().put("geofenceRadiusKm", km.toDouble()),
            authenticated = true
        )
        if (result is ApiResult.Success) prefs?.edit { putBoolean(KEY_PENDING, false) }
    }
}
