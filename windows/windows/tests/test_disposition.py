"""La disposition UIAE : voyelles à gauche, consonnes cardinales à droite, adaptation b/v."""
import unittest

import commun  # noqa: F401
import disposition


class LaDispositionUiae(unittest.TestCase):

    def test_azerty_reste_la_disposition_par_defaut(self):
        self.assertEqual(disposition.rangees(), disposition.RANGEES)
        self.assertEqual(disposition.rangees("inconnue", "v"), disposition.RANGEES)

    def test_uiae_ligne_de_repos_et_alignements(self):
        for graphie in ("b", "v"):
            g = disposition.rangees("uiae", graphie)
            # Voyelles à gauche + bloc pharyngal en col. 5 + consonnes cardinales à droite
            self.assertEqual("".join(t[0] for t in g[1]), "uiaeɛdtnrl")
            # Alignements verticaux OCP : h/ɛ/ḥ (col 5), d/ḍ (col 6), t/ṭ (col 7)
            self.assertEqual((g[0][4][0], g[1][4][0], g[2][4][0]), ("h", "ɛ", "ḥ"))
            self.assertEqual((g[1][5][0], g[2][5][0]), ("d", "ḍ"))
            self.assertEqual((g[1][6][0], g[2][6][0]), ("t", "ṭ"))
            # Barre inférieure dégagée (sans doublon ḍ/ḥ)
            self.assertEqual([t[0] for t in g[3]], ["123", ",", "-", "␣", ".", "⏎"])

    def test_uiae_suit_la_graphie_b_ou_v(self):
        g_v = disposition.rangees("uiae", "v")
        g_b = disposition.rangees("uiae", "b")
        self.assertEqual(g_v[2][7], ("v", "b", "p"))
        self.assertEqual(g_v[0][9], ("f",))
        self.assertEqual(g_b[2][7], ("b", "p"))
        self.assertEqual(g_b[0][9], ("f", "v"))

    def test_toutes_les_lettres_kabyles_sont_accessibles(self):
        attendues = set("abcdefghijklmnopqrstuvwxyzɣɛḍḥṭẓṣǧčṛ")
        for graphie in ("b", "v"):
            g = disposition.rangees("uiae", graphie)
            presentes = {c for row in g for touche in row for c in touche}
            self.assertTrue(attendues.issubset(presentes), attendues - presentes)
        self.assertIn("ṭ", disposition.KABYLES)


if __name__ == "__main__":
    unittest.main()
