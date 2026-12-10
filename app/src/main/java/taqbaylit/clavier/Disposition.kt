package taqbaylit.clavier

/**
 * Les lettres du clavier. KABYLE (AZERTY kabylisé) reste la disposition par défaut ;
 * UIAE propose une disposition ergonomique optionnelle optimisée pour la phonologie kabyle
 * et adaptée à la graphie b ou v. AZERTY et QWERTY servent à écrire en français ou en
 * anglais sans changer de clavier : ni correction kabyle, ni lettres kabyles.
 */
enum class Disposition(val cle: String, val nom: String, val detail: String) {
    KABYLE("kab", "Taqbaylit", "AZERTY"),
    UIAE("uiae", "Taqbaylit", "UIAE"),
    AZERTY("azerty", "Français", "AZERTY"),
    QWERTY("qwerty", "English", "QWERTY");

    val estKabyle: Boolean get() = this == KABYLE || this == UIAE

    /** Les rangées des dispositions latines (et UIAE par défaut en graphie v). */
    val rangees: List<Array<String>>
        get() = rangeesPour(GraphieBV.Mode.V)

    /**
     * Les rangées de touches pour une graphie donnée (b ou v).
     * Pour KABYLE, les rangées restent construites dans KeyboardLayoutManager.
     * Pour UIAE : voyelles à gauche (u i a e) + bloc pharyngal en col. 5 (h / ɛ / ḥ),
     * consonnes cardinales à droite (d t n r l) avec emphatiques alignées (d/ḍ, t/ṭ),
     * touches libres optimisées contre les conflits de digrammes, barre d'espace dégagée,
     * et touche v/b adaptée dynamiquement au réglage GraphieBV.
     */
    fun rangeesPour(graphie: GraphieBV.Mode): List<Array<String>> = when (this) {
        KABYLE -> emptyList()
        UIAE -> listOf(
            arrayOf("w", "g", "x", "z", "h", "s", "k", "m", "y", "f"),
            arrayOf("u", "i", "a", "e", "ɛ", "d", "t", "n", "r", "l"),
            arrayOf("⇧", "q", "j", "c", "ḥ", "ḍ", "ṭ",
                    if (graphie == GraphieBV.Mode.V) "v" else "b", "ɣ", "⌫"),
            arrayOf("123", ",", "-", " ", ".", "MICRO", "⏎")
        )
        AZERTY -> listOf(
            arrayOf("a", "z", "e", "r", "t", "y", "u", "i", "o", "p"),
            arrayOf("q", "s", "d", "f", "g", "h", "j", "k", "l", "m"),
            arrayOf("⇧", "w", "x", "c", "v", "b", "n", "'", "⌫"),
            arrayOf("123", ",", "-", " ", ".", "⏎")
        )
        QWERTY -> listOf(
            arrayOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
            arrayOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
            arrayOf("⇧", "z", "x", "c", "v", "b", "n", "m", "⌫"),
            arrayOf("123", ",", "-", " ", "'", ".", "⏎")
        )
    }

    companion object {
        /** Une valeur absente ou inconnue ramène au kabyle (AZERTY). */
        fun depuisCle(cle: String?): Disposition = values().firstOrNull { it.cle == cle } ?: KABYLE
    }
}
