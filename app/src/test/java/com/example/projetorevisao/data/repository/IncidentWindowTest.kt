package com.example.projetorevisao.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Regra de 03/12/2026: mapa, lista e vídeos mostram só relatos das últimas 24 h. */
class IncidentWindowTest {
    private val now = 1_800_000_000_000L
    private val hour = 60 * 60 * 1000L

    @Test
    fun onlyLast24HoursAreVisible() {
        assertTrue(IncidentRepository.isWithinWindow(now - 1 * hour, now))
        assertTrue(IncidentRepository.isWithinWindow(now - 23 * hour, now))
        assertFalse(IncidentRepository.isWithinWindow(now - 24 * hour, now))
        assertFalse(IncidentRepository.isWithinWindow(now - 25 * hour, now))
        // Sem data (registro antigo) não aparece.
        assertFalse(IncidentRepository.isWithinWindow(0, now))
    }
}
