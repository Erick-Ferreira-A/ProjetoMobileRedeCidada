package com.example.projetorevisao.ui.screens

import com.example.projetorevisao.data.session.ageFromBirthDate
import com.example.projetorevisao.ui.theme.RcTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class ProfileRulesTest {

    private fun day(y: Int, m: Int, d: Int) = Calendar.getInstance().apply { set(y, m - 1, d) }

    @Test
    fun masks_formatWhileTyping() {
        assertEquals("24/05/1998", formatBirthDate("24051998"))
        assertEquals("24/05", formatBirthDate("2405"))
        assertEquals("(11) 98765-4321", formatPhone("11987654321"))
        assertEquals("(11) 3456-7890", formatPhone("1134567890"))
        assertEquals("05866-000", formatCep("05866000"))
        assertEquals("24/05/1998", formatBirthDate("24/05/1998 extra 123"))
    }

    @Test
    fun age_countsBirthdayCorrectly() {
        assertEquals(28, ageFromBirthDate("24/05/1998", day(2026, 11, 24)))
        assertEquals(27, ageFromBirthDate("25/11/1998", day(2026, 11, 24)))
        assertNull(ageFromBirthDate("31/13/1998", day(2026, 11, 24)))
        assertNull(ageFromBirthDate("24/05", day(2026, 11, 24)))
    }

    @Test
    fun trustLevels_followScoreBands() {
        // Mesmas faixas do servidor (LEVANTAMENTO_V2 §A5).
        assertEquals("Referência", trustLevelOf(850).label)
        assertEquals("Confiável", trustLevelOf(849).label)
        assertEquals("Confiável", trustLevelOf(600).label)
        assertEquals("Novo", trustLevelOf(500).label)
        assertEquals("Novo", trustLevelOf(300).label)
        assertEquals("Em revisão", trustLevelOf(299).label)
        // Vermelho só para o que pede ação agora (Guia §2.1): score baixo é atenção, não crítico.
        assertEquals(RcTone.WARNING, trustLevelOf(0).tone)
    }

    /** Simula a digitação dígito a dígito com o cursor no fim, como no celular. */
    private fun typeMasked(digits: String, format: (String) -> String): Pair<String, Int> {
        var text = ""
        var cursor = 0
        for (d in digits) {
            val typed = text.substring(0, cursor) + d + text.substring(cursor)
            val digitsBefore = typed.take(cursor + 1).count(Char::isDigit)
            text = format(typed)
            cursor = cursorAfterDigits(text, digitsBefore)
        }
        return text to cursor
    }

    @Test
    fun masks_keepDigitsInOrderAndCursorAtEnd() {
        // Bug do Figma (03/12/2026): ao digitar a data e o CEP, os caracteres trocavam de lugar.
        assertEquals("13/04/2000" to 10, typeMasked("13042000", ::formatBirthDate))
        assertEquals("05858-010" to 9, typeMasked("05858010", ::formatCep))
        assertEquals("(11) 98765-4321" to 15, typeMasked("11987654321", ::formatPhone))
        assertEquals(2, cursorAfterDigits("13/04", 2))
        assertEquals(4, cursorAfterDigits("13/04", 3))
        assertEquals(0, cursorAfterDigits("13/04", 0))
    }
}
