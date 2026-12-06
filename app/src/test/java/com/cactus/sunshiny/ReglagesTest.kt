package com.cactus.sunshiny

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class ReglagesTest {
    @Test
    fun `conversion aller-retour`() {
        for (h in listOf(LocalTime.of(0, 0), LocalTime.of(7, 30), LocalTime.of(23, 59))) {
            assertEquals(h, depuisMinutes(versMinutes(h)))
        }
    }

    @Test
    fun `sept heures trente vaut 450 minutes`() = assertEquals(450, versMinutes(LocalTime.of(7, 30)))
@Test
    fun `encodage aller-retour des agendas suivis`() {
        val suivis = mapOf(4L to "", 16L to "Julie", 17L to "Sam")
        assertEquals(suivis, decoderSuivis(encoderSuivis(suivis)))
    }

    @Test
    fun `un prenom contenant un egal reste intact`() =
        assertEquals(mapOf(16L to "A=B"), decoderSuivis(setOf("16=A=B")))

    @Test
    fun `les lignes abimees sont ignorees`() =
        assertEquals(mapOf(4L to ""), decoderSuivis(setOf("4=", "pasunnombre=Julie", "")))

    @Test
    fun `prenom vide signifie toi`() {
        assertEquals("toi", nomAffiche(""))
        assertEquals("toi", nomAffiche(null))
        assertEquals("toi", nomAffiche("   "))
        assertEquals("Julie", nomAffiche(" Julie "))
    }

    @Test
    fun `le prenom est nettoye`() {
        assertEquals("Julie", nettoyerPrenom("  Ju\nlie  "))
        assertEquals(LONGUEUR_MAX_PRENOM, nettoyerPrenom("x".repeat(100)).length)
    }

}