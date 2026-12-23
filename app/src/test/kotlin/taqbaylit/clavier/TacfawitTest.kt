package taqbaylit.clavier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TacfawitTest {

    private fun copier(vararg textes: String) =
        textes.foldIndexed(emptyList<Tacfawit.Entree>()) { i, l, t -> Tacfawit.ajouter(l, t, i * 1000L) }

    @Test
    fun `les copies vont de la plus recente a la plus ancienne et sont plafonnees`() {
        val liste = copier(*Array(10) { "awal ${it + 1}" })
        assertEquals(Tacfawit.CAPACITE, liste.size)
        assertEquals("awal 10", liste.first().texte)
        assertEquals("awal 4", liste.last().texte)
    }

    @Test
    fun `recopier un texte le remonte en tete sans doublon`() {
        assertEquals(listOf("azul", "tanemmirt"), copier("azul", "tanemmirt", "azul").map { it.texte })
    }

    @Test
    fun `relire la copie en cours ne prolonge pas sa duree`() {
        val liste = Tacfawit.ajouter(copier("azul"), "azul", 5_000L)
        assertEquals(0L, liste.single().instant)
    }

    @Test
    fun `une copie s oublie au bout d une heure`() {
        val liste = copier("azul", "tanemmirt")
        assertEquals(listOf("tanemmirt"), Tacfawit.valides(liste, Tacfawit.DUREE_MS).map { it.texte })
        assertTrue(Tacfawit.valides(liste, Tacfawit.DUREE_MS + 1000L).isEmpty())
    }

    @Test
    fun `le texte est garde tel quel`() {
        val texte = "  azul\nfell-awen " + "a".repeat(5_000)
        assertEquals(texte, copier(texte).single().texte)
    }

    @Test
    fun `un texte blanc ou demesure n est pas garde`() {
        assertTrue(copier(" \n ").isEmpty())
        assertTrue(copier("a".repeat(Tacfawit.LONGUEUR_MAX + 1)).isEmpty())
    }
}
