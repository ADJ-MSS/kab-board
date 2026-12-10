package taqbaylit.clavier

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.util.Log

/**
 * Tacfawit : historique chronologique du presse-papiers (style HeliBoard).
 *
 * Conserve au plus [CAPACITE] entrées (du plus récent au plus ancien), avec épinglage,
 * déduplication et respect strict de la vie privée : rien n'est retenu dans un champ
 * sensible ni pour un texte marqué comme sensible par Android 13+ (mots de passe, OTP).
 */
object Tacfawit {

    private const val TAG = "Tacfawit"
    private const val PREFS_NAME = "taqbaylit_tacfawit"
    private const val KEY_ENTREES = "entrees"

    /** Nombre maximal d'entrées conservées (5 à 7, réglé sur 7). */
    const val CAPACITE = 7

    /** Taille maximale conservée par entrée, pour éviter d'encombrer la mémoire. */
    const val LONGUEUR_MAX = 1_000

    private const val SEP_ENTREE = "\u001E"
    private const val SEP_CHAMP = "\u001F"

    data class Entree(
        val texte: String,
        val horodatage: Long,
        val epinglee: Boolean = false
    )

    /** Faux dans un champ dont le contenu ne doit rien laisser derrière lui. */
    @Volatile
    private var enregistrementAutorise = true

    private var ecouteur: ClipboardManager.OnPrimaryClipChangedListener? = null

    fun setEnregistrementAutorise(autorise: Boolean) {
        enregistrementAutorise = autorise
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Commence à écouter le presse-papiers système pour le service IME. */
    fun demarrer(context: Context) {
        val appCtx = context.applicationContext
        val cm = appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        if (ecouteur != null) return
        val listener = ClipboardManager.OnPrimaryClipChangedListener {
            synchroniser(appCtx)
        }
        ecouteur = listener
        runCatching { cm.addPrimaryClipChangedListener(listener) }
        synchroniser(appCtx)
    }

    /** Arrête l'écoute du presse-papiers système à la fermeture du service. */
    fun arreter(context: Context) {
        val listener = ecouteur ?: return
        ecouteur = null
        val cm = context.applicationContext
            .getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        runCatching { cm.removePrimaryClipChangedListener(listener) }
    }

    /** Relit l'élément courant du presse-papiers système s'il n'est pas sensible. */
    fun synchroniser(context: Context) {
        if (!enregistrementAutorise) return
        val cm = context.applicationContext
            .getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = runCatching { cm.primaryClip }.getOrNull() ?: return
        if (estSensible(clip)) {
            Log.d(TAG, "Presse-papiers sensible ignoré")
            return
        }
        if (clip.itemCount <= 0) return
        val brut = runCatching { clip.getItemAt(0).coerceToText(context)?.toString() }
            .getOrNull() ?: return
        enregistrer(context, brut)
    }

    private fun estSensible(clip: ClipData): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val extras = clip.description.extras
            if (extras != null && extras.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false)) {
                return true
            }
        }
        return false
    }

    /** Les entrées mémorisées : épinglées d'abord, puis du plus récent au plus ancien. */
    fun lire(context: Context): List<Entree> =
        deserialiser(prefs(context).getString(KEY_ENTREES, null))

    /** Ajoute un texte copié, sauf dans un champ sensible. */
    fun enregistrer(context: Context, texte: String, maintenant: Long = System.currentTimeMillis()) {
        if (!enregistrementAutorise) return
        val misAJour = ajouter(lire(context), texte, maintenant)
        ecrire(context, misAJour)
    }

    /** Épingle ou désépingle l'entrée correspondant à [texte]. */
    fun basculerEpingle(context: Context, texte: String) {
        ecrire(context, basculerEpingle(lire(context), texte))
    }

    /** Retire une entrée précise de l'historique. */
    fun supprimer(context: Context, texte: String) {
        ecrire(context, supprimer(lire(context), texte))
    }

    /** Vide toutes les entrées non épinglées (comme HeliBoard). */
    fun viderNonEpinglees(context: Context) {
        ecrire(context, viderNonEpinglees(lire(context)))
    }

    /** Vide tout l'historique, y compris les entrées épinglées (depuis les réglages). */
    fun viderTout(context: Context) {
        prefs(context).edit().remove(KEY_ENTREES).apply()
    }

    private fun ecrire(context: Context, entrees: List<Entree>) {
        prefs(context).edit()
            .putString(KEY_ENTREES, serialiser(entrees))
            .apply()
    }

    // ===== LOGIQUE PURE (TESTABLE SUR JVM) =====

    internal fun nettoyer(texte: String): String {
        val sansControle = texte.replace(SEP_ENTREE, "").replace(SEP_CHAMP, "").trim()
        return if (sansControle.length > LONGUEUR_MAX) sansControle.take(LONGUEUR_MAX)
        else sansControle
    }

    internal fun ajouter(
        existantes: List<Entree>,
        texte: String,
        maintenant: Long
    ): List<Entree> {
        val propre = nettoyer(texte)
        if (propre.isEmpty()) return existantes
        val deja = existantes.firstOrNull { it.texte == propre }
        val nouvelle = Entree(propre, maintenant, epinglee = deja?.epinglee ?: false)
        val autres = existantes.filter { it.texte != propre }
        return ordonnerEtPlafonner(listOf(nouvelle) + autres)
    }

    internal fun basculerEpingle(existantes: List<Entree>, texte: String): List<Entree> =
        ordonnerEtPlafonner(existantes.map {
            if (it.texte == texte) it.copy(epinglee = !it.epinglee) else it
        })

    internal fun supprimer(existantes: List<Entree>, texte: String): List<Entree> =
        existantes.filter { it.texte != texte }

    internal fun viderNonEpinglees(existantes: List<Entree>): List<Entree> =
        existantes.filter { it.epinglee }

    internal fun ordonnerEtPlafonner(entrees: List<Entree>): List<Entree> {
        val epinglees = entrees.filter { it.epinglee }.sortedByDescending { it.horodatage }
        val recentes = entrees.filter { !it.epinglee }.sortedByDescending { it.horodatage }
        return (epinglees + recentes).take(CAPACITE)
    }

    internal fun serialiser(entrees: List<Entree>): String =
        entrees.joinToString(SEP_ENTREE) { e ->
            "${if (e.epinglee) "1" else "0"}$SEP_CHAMP${e.horodatage}$SEP_CHAMP${e.texte}"
        }

    internal fun deserialiser(brut: String?): List<Entree> {
        if (brut.isNullOrEmpty()) return emptyList()
        return ordonnerEtPlafonner(
            brut.split(SEP_ENTREE).mapNotNull { bloc ->
                val parts = bloc.split(SEP_CHAMP, limit = 3)
                if (parts.size < 3 || parts[2].isEmpty()) return@mapNotNull null
                val epinglee = parts[0] == "1"
                val horodatage = parts[1].toLongOrNull() ?: 0L
                Entree(parts[2], horodatage, epinglee)
            }
        )
    }
}
