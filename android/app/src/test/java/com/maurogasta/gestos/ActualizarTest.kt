package com.maurogasta.gestos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** gestos-apk-5: el aviso de versión nueva compara la corrida del release con la instalada, y la firma es SIEMPRE la del repo. */
class ActualizarTest {
    @Test fun laCorridaSaleDelTituloDelRelease() {
        assertEquals(5, corridaDelTitulo("gestos · corrida 5"))
        assertNull(corridaDelTitulo("gestos"))
    }

    @Test fun soloSeOfreceLoMasNuevo() {
        assertTrue(hayVersionNueva(5, 6))
        assertFalse(hayVersionNueva(6, 6))
        assertFalse(hayVersionNueva(9, 6))
        assertFalse(hayVersionNueva(5, null))
    }

    @Test fun elWorkflowPoneLaCorridaYFirmaConLaLlaveDelRepo() {
        val w = listOf(File("../../.github/workflows/apk.yml"), File("../.github/workflows/apk.yml")).first { it.exists() }.readText()
        assertTrue(w.contains("-PcodigoVersion=\${{ github.run_number }}"))
        assertTrue(w.contains("gestos · corrida \$CORRIDA"))
        assertTrue("sin secretos firma con la llave del repo", w.contains("firma/gestos.jks"))
        assertTrue("y no publica si la huella no es la de esa llave", w.contains("7c610a4c1587301ebe05982a6d2bab5527321300a0a5a5ba5eb2819dffeeb456"))
    }
}
