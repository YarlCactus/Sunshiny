package com.cactus.sunshiny

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalTime

/*
 * Tous les réglages, rangés dans DataStore (fichier "reglages").
 * L'interface ne touche jamais DataStore directement : elle passe par ces fonctions.
 */

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "reglages")

// ═══ Heure du rapport ═════════════════════════════════════════
val HEURE_PAR_DEFAUT: LocalTime = LocalTime.of(7, 0)
private val CLE_HEURE = intPreferencesKey("heure_rapport")

fun versMinutes(heure: LocalTime): Int = heure.hour * 60 + heure.minute

fun depuisMinutes(minutes: Int): LocalTime {
    val m = Math.floorMod(minutes, 24 * 60)
    return LocalTime.of(m / 60, m % 60)
}

fun heureRapportFlow(context: Context): Flow<LocalTime> =
    context.dataStore.data.map { prefs -> prefs[CLE_HEURE]?.let(::depuisMinutes) ?: HEURE_PAR_DEFAUT }

suspend fun lireHeureRapport(context: Context): LocalTime = heureRapportFlow(context).first()

/** Enregistre l'heure ET reprogramme l'alarme : impossible d'oublier l'un des deux. */
suspend fun changerHeureRapport(context: Context, heure: LocalTime) {
    context.dataStore.edit { it[CLE_HEURE] = versMinutes(heure) }
    programmerRapport(context)
}

// ═══ Agendas suivis (id → prénom, "" = l'utilisateur) ══════════
val AGENDAS_PAR_DEFAUT: Map<Long, String> = emptyMap()
const val LONGUEUR_MAX_PRENOM = 30
private val CLE_SUIVIS = stringPreferencesKey("agendas_suivis")

/** Retire les séparateurs du format (= et ;), les caractères invisibles et les espaces en trop. */
fun nettoyerPrenom(brut: String): String =
    brut.filter { it != '=' && it != ';' && !it.isISOControl() }
        .trim()
        .replace(Regex("\\s+"), " ")
        .take(LONGUEUR_MAX_PRENOM)
        .trim()

fun nomAffiche(prenom: String): String = prenom.ifEmpty { "toi" }

/** {4="", 16="Julie"} → "4=;16=Julie" */
fun encoderSuivis(suivis: Map<Long, String>): String =
    suivis.entries.joinToString(";") { (id, prenom) -> "$id=${nettoyerPrenom(prenom)}" }

fun decoderSuivis(texte: String): Map<Long, String> =
    texte.split(";").mapNotNull { morceau ->
        val id = morceau.substringBefore("=").trim().toLongOrNull() ?: return@mapNotNull null
        id to nettoyerPrenom(morceau.substringAfter("=", ""))
    }.toMap()

fun agendasSuivisFlow(context: Context): Flow<Map<Long, String>> =
    context.dataStore.data.map { prefs -> prefs[CLE_SUIVIS]?.let(::decoderSuivis) ?: AGENDAS_PAR_DEFAUT }

suspend fun lireAgendasSuivis(context: Context): Map<Long, String> = agendasSuivisFlow(context).first()

/** Lecture + modification + écriture dans UNE transaction : aucune modif perdue. */
suspend fun modifierSuivis(context: Context, transformation: (Map<Long, String>) -> Map<Long, String>) {
    context.dataStore.edit { prefs ->
        val actuels = prefs[CLE_SUIVIS]?.let(::decoderSuivis) ?: AGENDAS_PAR_DEFAUT
        prefs[CLE_SUIVIS] = encoderSuivis(transformation(actuels))
    }
}

suspend fun suivreAgenda(context: Context, id: Long, prenom: String) =
    modifierSuivis(context) { it + (id to nettoyerPrenom(prenom)) }

suspend fun retirerAgenda(context: Context, id: Long) =
    modifierSuivis(context) { it - id }

// ═══ Pseudo ═══════════════════════════════════════════════════
private val CLE_PSEUDO = stringPreferencesKey("pseudo")

fun pseudoFlow(context: Context): Flow<String> =
    context.dataStore.data.map { it[CLE_PSEUDO] ?: "" }

suspend fun lirePseudo(context: Context): String = pseudoFlow(context).first()

suspend fun changerPseudo(context: Context, brut: String) {
    context.dataStore.edit { it[CLE_PSEUDO] = nettoyerPrenom(brut) }
}

// ═══ Premier lancement ════════════════════════════════════════
private val CLE_ONBOARDING = booleanPreferencesKey("onboarding_termine")

fun onboardingTermineFlow(context: Context): Flow<Boolean> =
    context.dataStore.data.map { it[CLE_ONBOARDING] ?: false }

suspend fun lireOnboardingTermine(context: Context): Boolean = onboardingTermineFlow(context).first()

suspend fun terminerOnboarding(context: Context) {
    context.dataStore.edit { it[CLE_ONBOARDING] = true }
}

suspend fun relancerOnboarding(context: Context) {
    context.dataStore.edit { it[CLE_ONBOARDING] = false }
}

// ═══ Clé API Mistral (chiffrée, voir Coffre.kt) ════════════════
private val CLE_API_CHIFFREE = stringPreferencesKey("cle_api_chiffree")

/** Garde seulement l'ASCII imprimable : ni espace, ni accent, ni caractère invisible. */
fun nettoyerCleApi(brute: String): String = brute.filter { it in '!'..'~' }

fun cleApiEnregistreeFlow(context: Context): Flow<Boolean> =
    context.dataStore.data.map { !it[CLE_API_CHIFFREE].isNullOrEmpty() }

/** La clé enregistrée dans l'app (chiffrée), sinon null. */
suspend fun lireCleApi(context: Context): String? {
    val paquet = context.dataStore.data.first()[CLE_API_CHIFFREE] ?: return null
    return dechiffrer(paquet)
}

/** Enregistre la clé chiffrée. Une saisie vide la supprime. */
suspend fun changerCleApi(context: Context, brute: String) {
    val cle = nettoyerCleApi(brute)
    if (cle.isEmpty()) {
        context.dataStore.edit { it.remove(CLE_API_CHIFFREE) }
    } else {
        val paquet = chiffrer(cle)
        context.dataStore.edit { it[CLE_API_CHIFFREE] = paquet }
    }
}
