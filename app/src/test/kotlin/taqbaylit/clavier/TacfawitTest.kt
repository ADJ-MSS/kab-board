package taqbaylit.clavier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TacfawitTest {

    @Test
    fun `les entrees sont classees du plus recent au plus ancien et plafonnees a 7`() {
        var liste = emptyList<Tacfawit.Entree>()
        for (i in 1..10) {
            liste = Tacfawit.ajouter(liste, "awal $i", i * 1000L)
        }
        assertEquals(Tacfawit.CAPACITE, liste.size)
        assertEquals(7, liste.size)
        assertEquals("awal 10", liste.first().texte)
        assertEquals("awal 4", liste.last().texte)
    }

    @Test
    fun `recopier un texte le remonte en tete sans creer de doublon`() {
        var liste = emptyList<Tacfawit.Entree>()
        liste = Tacfawit.ajouter(liste, "azul", 100L)
        liste = Tacfawit.ajouter(liste, "tanemmirt", 200L)
        liste = Tacfawit.ajouter(liste, "azul", 300L)
        assertEquals(listOf("azul", "tanemmirt"), liste.map { it.texte })
    }

    @Test
    fun `une entree epinglee reste en tete et survit au vidage et au debordement`() {
        var liste = emptyList<Tacfawit.Entree>()
        liste = Tacfawit.ajouter(liste, "tamurt-iw", 100L)
        liste = Tacfawit.basculerEpingle(liste, "tamurt-iw")
        assertTrue(liste.first().epinglee)

        for (i in 1..9) {
            liste = Tacfawit.ajouter(liste, "copie $i", (i + 1) * 100L)
        }
        assertEquals(Tacfawit.CAPACITE, liste.size)
        assertEquals("tamurt-iw", liste.first().texte)
        assertTrue(liste.first().epinglee)

        val apresVidage = Tacfawit.viderNonEpinglees(liste)
        assertEquals(listOf("tamurt-iw"), apresVidage.map { it.texte })

        val desepinglee = Tacfawit.basculerEpingle(apresVidage, "tamurt-iw")
        assertFalse(desepinglee.first().epinglee)
    }

    @Test
    fun `supprimer retire uniquement l entree visee`() {
        var liste = emptyList<Tacfawit.Entree>()
        liste = Tacfawit.ajouter(liste, "a", 1L)
        liste = Tacfawit.ajouter(liste, "b", 2L)
        liste = Tacfawit.supprimer(liste, "a")
        assertEquals(listOf("b"), liste.map { it.texte })
    }

    @Test
    fun `la serialisation conserve le texte multiligne et les epingles`() {
        val original = listOf(
            Tacfawit.Entree("azul\nfell-awen", 500L, epinglee = true),
            Tacfawit.Entree("tidet n tmaziɣt", 400L, epinglee = false)
        )
        val relue = Tacfawit.deserialiser(Tacfawit.serialiser(original))
        assertEquals(original, relue)
    }

    @Test
    fun `un texte vide ou blanc est ignore et un texte tres long est tronque`() {
        assertTrue(Tacfawit.ajouter(emptyList(), "   \n ", 1L).isEmpty())
        val longTexte = "a".repeat(Tacfawit.LONGUEUR_MAX + 250)
        val resultat = Tacfawit.ajouter(emptyList(), longTexte, 1L)
        assertEquals(Tacfawit.LONGUEUR_MAX, resultat.first().texte.length)
    }
}
