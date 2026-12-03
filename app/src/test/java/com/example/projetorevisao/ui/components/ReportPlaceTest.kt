package com.example.projetorevisao.ui.components

import com.example.projetorevisao.data.local.IncidentEntity
import com.example.projetorevisao.ui.viewmodel.IncidentStatus
import com.example.projetorevisao.ui.viewmodel.toIncidentAlert
import org.junit.Assert.assertEquals
import org.junit.Test

class ReportPlaceTest {

    @Test
    fun pickedPlace_showsStreetAndNeighborhoodOnly() {
        assertEquals("Rua Direita · Sé", PickedPlace("Rua Direita", "Sé").label)
        assertEquals("Sé", PickedPlace(null, "Sé").label)
        assertEquals("Sé", PickedPlace("Sé", "Sé").label)
        assertEquals("", PickedPlace(" ", null).label)
    }

    private fun entity(status: String) = IncidentEntity(
        "inc-1", "TRANSITO", null, "Semáforo apagado", "", "Rua Direita", "Sé",
        0, "Agora mesmo", false, 0, 0, 0, status, "", true, 0.5f, 0.5f,
        -23.55, -46.63, "", false, "", System.currentTimeMillis(), true, false
    )

    @Test
    fun status_closedIsKeptAndUnknownFallsBackToReported() {
        assertEquals(IncidentStatus.ENCERRADO, entity("ENCERRADO").toIncidentAlert()?.status)
        // Status antigo (CONTROLADO) não pode sumir com o relato da tela.
        assertEquals(IncidentStatus.REPORTADO, entity("CONTROLADO").toIncidentAlert()?.status)
    }
}
