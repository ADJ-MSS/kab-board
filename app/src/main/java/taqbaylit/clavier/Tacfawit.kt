package taqbaylit.clavier

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.SystemClock

/**
 * Les dernières copies, pour les recoller. Tout reste en mémoire vive : rien n'est écrit sur le
 * téléphone, et une copie s'oublie au bout d'une heure.
 */
object Tacfawit {

    const val CAPACITE = 7
    const val DUREE_MS = 60 * 60 * 1000L

    /** Au-delà, la copie n'est pas gardée : « Coller » la prend dans le presse-papiers. */
    const val LONGUEUR_MAX = 100_000

    data class Entree(val texte: String, val instant: Long)

    private var entrees = emptyList<Entree>()

    // Faux tant qu'on ne sait pas dans quel champ on est.
    private var autorise = false

    // Vrai quand la copie en cours a été faite dans un champ privé.
    private var copiePrivee = false

    private var ecouteur: ClipboardManager.OnPrimaryClipChangedListener? = null

    /** Prévenu quand la liste a pu changer. */
    var surChangement: (() -> Unit)? = null

    private fun presse(context: Context) = context.applicationContext
        .getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

    fun setEnregistrementAutorise(oui: Boolean) { autorise = oui }

    fun demarrer(context: Context) {
        if (ecouteur != null) return
        val app = context.applicationContext
        val nouveau = ClipboardManager.OnPrimaryClipChangedListener {
            copiePrivee = !autorise
            synchroniser(app)
            surChangement?.invoke()
        }
        ecouteur = nouveau
        presse(app)?.addPrimaryClipChangedListener(nouveau)
    }

    fun arreter(context: Context) {
        ecouteur?.let { presse(context)?.removePrimaryClipChangedListener(it) }
        ecouteur = null
        surChangement = null
        entrees = emptyList()
        autorise = false
        copiePrivee = false
    }

    private fun texteCourant(context: Context): String? {
        val clip = runCatching { presse(context)?.primaryClip }.getOrNull() ?: return null
        if (clip.itemCount == 0 || estSensible(clip)) return null
        return clip.getItemAt(0).text?.toString()
    }

    /** Prend la copie en cours, sauf si elle est privée. */
    fun synchroniser(context: Context) {
        if (!autorise || copiePrivee) return
        // Avant Android 13, une application ne peut pas signaler un mot de passe copié : on ne
        // garde alors que la copie en cours, comme le téléphone lui-même.
        val avant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) entrees else emptyList()
        val texte = texteCourant(context)
        entrees = if (texte == null) avant else ajouter(avant, texte, SystemClock.elapsedRealtime())
    }

    private fun estSensible(clip: ClipData): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            clip.description.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true

    fun lire(): List<Entree> {
        entrees = valides(entrees, SystemClock.elapsedRealtime())
        return entrees
    }

    /** Oublie une copie, y compris dans le presse-papiers si c'est celle en cours. */
    fun supprimer(context: Context, texte: String) {
        val courant = texteCourant(context) == texte
        entrees = entrees.filter { it.texte != texte }
        if (courant) viderPresse(context)
    }

    fun vider(context: Context) {
        entrees = emptyList()
        viderPresse(context)
    }

    private fun viderPresse(context: Context) {
        val cm = presse(context) ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) cm.clearPrimaryClip()
            else cm.setPrimaryClip(ClipData.newPlainText("", ""))
        }
    }

    internal fun ajouter(existantes: List<Entree>, texte: String, maintenant: Long): List<Entree> {
        if (texte.isBlank() || texte.length > LONGUEUR_MAX) return existantes
        if (existantes.firstOrNull()?.texte == texte) return existantes
        return (listOf(Entree(texte, maintenant)) + existantes.filter { it.texte != texte })
            .take(CAPACITE)
    }

    internal fun valides(existantes: List<Entree>, maintenant: Long): List<Entree> =
        existantes.filter { maintenant - it.instant < DUREE_MS }
}
