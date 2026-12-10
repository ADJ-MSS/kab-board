package taqbaylit.clavier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DispositionTest {

    @Test
    fun `sans reglage ou avec une valeur inconnue, le clavier reste kabyle`() {
        assertEquals(Disposition.KABYLE, Disposition.depuisCle(null))
        assertEquals(Disposition.KABYLE, Disposition.depuisCle("dvorak"))
    }

    @Test
    fun `chaque disposition se relit depuis sa cle`() {
        for (d in Disposition.values()) assertEquals(d, Disposition.depuisCle(d.cle))
    }

    @Test
    fun `AZERTY et QWERTY commencent par leurs lettres`() {
        assertEquals("azertyuiop", Disposition.AZERTY.rangees[0].joinToString(""))
        assertEquals("qwertyuiop", Disposition.QWERTY.rangees[0].joinToString(""))
        assertEquals("asdfghjkl", Disposition.QWERTY.rangees[1].joinToString(""))
    }

    @Test
    fun `aucune lettre kabyle dans les dispositions latines`() {
        val kabyles = setOf("ɣ", "ɛ", "ḍ", "ḥ", "ṭ", "ẓ", "ṣ", "ǧ", "č", "ṛ")
        for (d in listOf(Disposition.AZERTY, Disposition.QWERTY)) {
            val touches = d.rangees.flatMap { it.toList() }
            assertTrue(d.name, touches.none { it in kabyles })
            // la dictee est kabyle : elle reste sur la disposition kabyle
            assertFalse(d.name, "MICRO" in touches)
            for (indispensable in listOf("⇧", "⌫", "⏎", " ", "123"))
                assertTrue("$indispensable manque en ${d.name}", indispensable in touches)
        }
    }

    @Test
    fun `UIAE est une disposition kabyle optionnelle optimisee`() {
        assertTrue(Disposition.UIAE.estKabyle)
        assertTrue(Disposition.KABYLE.estKabyle)
        val rV = Disposition.UIAE.rangeesPour(GraphieBV.Mode.V)
        val rB = Disposition.UIAE.rangeesPour(GraphieBV.Mode.B)

        // Voyelles à gauche + bloc pharyngal en col. 5 + consonnes cardinales à droite
        assertEquals("uiaeɛdtnrl", rV[1].joinToString(""))
        assertEquals("uiaeɛdtnrl", rB[1].joinToString(""))

        // Alignements verticaux OCP : h/ɛ/ḥ (col 5), d/ḍ (col 6), t/ṭ (col 7)
        assertEquals("h", rV[0][4])
        assertEquals("ɛ", rV[1][4])
        assertEquals("ḥ", rV[2][4])
        assertEquals("d", rV[1][5])
        assertEquals("ḍ", rV[2][5])
        assertEquals("t", rV[1][6])
        assertEquals("ṭ", rV[2][6])

        // Adaptation dynamique à la graphie b / v (côté droit, col 8 R3)
        assertEquals("v", rV[2][7])
        assertEquals("b", rB[2][7])

        // Barre inférieure dégagée (sans doublon ḍ/ḥ) avec micro et espace
        val barre = rV[3].toList()
        assertEquals(listOf("123", ",", "-", " ", ".", "MICRO", "⏎"), barre)
    }
}
