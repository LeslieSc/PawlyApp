package com.example.pawlyapp.ui.legal

import com.example.pawlyapp.ui.legal.model.LegalDocumentType
import com.example.pawlyapp.ui.legal.model.legalParagraphs
import com.example.pawlyapp.ui.legal.view.formatLegalDate
import com.example.pawlyapp.ui.legal.viewmodel.LegalDocumentViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegalModelTest {
    @Test
    fun paragraphsKeepLineBreaksInsideEachParagraph() {
        assertEquals(
            listOf("Uno", "1. Título\nTexto", "Tres"),
            legalParagraphs("Uno\r\n\r\n1. Título\nTexto\n \nTres\n")
        )
    }

    @Test
    fun routeUsesTheApiEnumNames() {
        assertEquals("legal/AVISO_PRIVACIDAD", LegalDocumentViewModel.route(LegalDocumentType.AVISO_PRIVACIDAD))
        assertEquals(LegalDocumentType.TERMINOS_CONDICIONES, LegalDocumentType.fromRoute("TERMINOS_CONDICIONES"))
        assertNull(LegalDocumentType.fromRoute("OTRO"))
    }

    @Test
    fun dateIsShownAsUtcCalendarDay() {
        assertEquals("9 nov 2026", formatLegalDate("2026-11-09T00:00:00.000Z")?.replace(".", ""))
        assertNull(formatLegalDate("no-es-fecha"))
        assertNull(formatLegalDate(null))
    }
}
