package com.cactus.sunshiny

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.cactus.sunshiny.ui.theme.SunshinyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime

/*
 * Premier lancement :
 * 👋 pseudo → 🔑 clé → ⏰ heure → 🔐 autorisations → 📅 agendas → 👥 prénoms.
 * Chaque « Suivant » enregistre son étape. La dernière écrit onboarding_termine = true
 * et AppSunshiny bascule tout seul vers l'app : l'interface suit la donnée.
 */

const val URL_CLES_MISTRAL = "https://console.mistral.ai/api-keys"

private enum class Etape(val emoji: String, val titre: String) {
    PSEUDO("👋", "Comment je t'appelle ?"),
    CLE_API("🔑", "Ta clé Mistral"),
    HEURE("⏰", "Ton rendez-vous du matin"),
    PERMISSIONS("🔐", "Les autorisations"),
    AGENDAS("📅", "Quels agendas suivre ?"),
    PRENOMS("👥", "À qui sont ces agendas ?"),
}

@Composable
fun EcranOnboarding() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val permissions = etatPermissions()   // relu à chaque retour dans l'app

    var etape by rememberSaveable { mutableStateOf(Etape.PSEUDO) }
    var pseudo by rememberSaveable { mutableStateOf("") }
    var heure by rememberSaveable { mutableStateOf(HEURE_PAR_DEFAUT) }
    var choix by rememberSaveable { mutableStateOf<Map<Long, String>>(emptyMap()) }   // id → prénom
    var cle by remember { mutableStateOf("") }   // secret : volontairement PAS rememberSaveable
    var occupe by remember { mutableStateOf(false) }
    var prerempli by rememberSaveable { mutableStateOf(false) }
    var agendas by remember { mutableStateOf<List<Agenda>?>(null) }   // null = chargement

    // « Revoir l'accueil » : on repart des valeurs actuelles.
    LaunchedEffect(Unit) {
        if (!prerempli) {
            pseudo = lirePseudo(context)
            heure = lireHeureRapport(context)
            choix = lireAgendasSuivis(context)
            prerempli = true
        }
    }

    // La liste des agendas se charge dès que l'accès est accordé.
    LaunchedEffect(permissions.agenda) {
        agendas = if (permissions.agenda) withContext(Dispatchers.IO) { listerAgendas(context) }
        else emptyList()
    }

    // Aucun agenda coché → pas d'étape « prénoms ».
    val etapes = if (choix.isEmpty()) Etape.entries - Etape.PRENOMS else Etape.entries
    val index = etapes.indexOf(etape)
    val estPremiere = index == 0
    val estDerniere = index == etapes.lastIndex

    fun precedente() {
        etapes.getOrNull(index - 1)?.let { etape = it }
    }
    BackHandler(enabled = !estPremiere && !occupe) { precedente() }

    fun suivant() {
        scope.launch {
            occupe = true
            try {
                when (etape) {
                    Etape.PSEUDO -> changerPseudo(context, pseudo)
                    Etape.CLE_API -> if (cle.isNotEmpty()) changerCleApi(context, cle)
                    Etape.HEURE -> changerHeureRapport(context, heure)
                    Etape.PERMISSIONS -> Unit   // rien à enregistrer : Android garde les autorisations
                    Etape.AGENDAS, Etape.PRENOMS -> modifierSuivis(context) { choix }   // remplace tout
                }
                val suivante = etapes.getOrNull(index + 1)
                if (suivante != null) etape = suivante
                else terminerOnboarding(context)   // ← AppSunshiny bascule
            } finally {
                occupe = false
            }
        }
    }

    val peutContinuer = !occupe && (etape != Etape.PSEUDO || nettoyerPrenom(pseudo).isNotEmpty())
    val libelle = when {
        etape == Etape.CLE_API && cle.isEmpty() -> "Passer"
        etape == Etape.AGENDAS && choix.isEmpty() -> "Terminer sans agenda"
        estDerniere -> "C'est parti ☀️"
        else -> "Suivant"
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Points(index.coerceAtLeast(0), etapes.size, Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(24.dp))

            AnimatedContent(
                targetState = etape,
                transitionSpec = {
                    val avance = targetState.ordinal > initialState.ordinal
                    (slideInHorizontally { l -> if (avance) l else -l } + fadeIn()) togetherWith
                            (slideOutHorizontally { l -> if (avance) -l else l } + fadeOut())
                },
                label = "etape",
                modifier = Modifier.weight(1f),
            ) { e ->   // utiliser e, PAS etape
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(e.emoji, style = MaterialTheme.typography.displayMedium)
                    Text(e.titre, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    when (e) {
                        Etape.PSEUDO -> EtapePseudo(pseudo, onChange = { pseudo = it })
                        Etape.CLE_API -> EtapeCle(cle, onChange = { cle = it })
                        Etape.HEURE -> EtapeHeure(heure, onChange = { heure = it })
                        Etape.PERMISSIONS -> EtapePermissions()
                        Etape.AGENDAS -> EtapeAgendas(
                            autorise = permissions.agenda,
                            agendas = agendas,
                            coches = choix.keys,
                            onCocher = { id, coche -> choix = if (coche) choix + (id to "") else choix - id },
                        )
                        Etape.PRENOMS -> EtapePrenoms(
                            agendas = agendas.orEmpty().filter { it.id in choix },
                            prenoms = choix,
                            onChange = { id, prenom -> choix = choix + (id to prenom.take(LONGUEUR_MAX_PRENOM)) },
                        )
                    }
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!estPremiere) {
                    TextButton(onClick = { precedente() }, enabled = !occupe) { Text("Retour") }
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = { suivant() }, enabled = peutContinuer) {
                    if (occupe) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(libelle)
                }
            }
        }
    }
}

/** ● ━━ ● ● : la pastille courante s'allonge. */
@Composable
private fun Points(courant: Int, total: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(total) { i ->
            val largeur by animateDpAsState(if (i == courant) 28.dp else 8.dp, label = "point")
            val couleur = if (i <= courant) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
            Box(
                Modifier
                    .height(8.dp)
                    .width(largeur)
                    .clip(CircleShape)
                    .background(couleur)
            )
        }
    }
}

@Composable
private fun EtapePseudo(pseudo: String, onChange: (String) -> Unit) {
    Text(
        "Bienvenue dans Sunshiny ! Chaque matin, je te résume ta journée. " +
                "Mais d'abord : comment veux-tu que je t'appelle ?",
        style = MaterialTheme.typography.bodyLarge,
    )
    OutlinedTextField(
        value = pseudo,
        onValueChange = { onChange(it.take(LONGUEUR_MAX_PRENOM)) },
        label = { Text("Ton prénom ou pseudo") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        modifier = Modifier.fillMaxWidth(),
    )
    val propre = nettoyerPrenom(pseudo)
    if (propre.isNotEmpty()) {
        Text("Aperçu : « Bonjour $propre ☀️ »", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EtapeCle(cle: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    val dejaEnregistree by remember { cleApiEnregistreeFlow(context) }.collectAsState(initial = false)

    Text(
        "Sunshiny utilise Mistral, une IA française, pour rédiger ton résumé. " +
                "Il te faut une clé API personnelle (gratuite) :",
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        """
        1. Ouvre la console Mistral et connecte-toi
        2. Active le plan gratuit « Experiment » (vérification par SMS)
        3. Va dans « API Keys » → « Create new key »
        4. Copie la clé et colle-la ci-dessous
        """.trimIndent(),
        style = MaterialTheme.typography.bodyMedium,
    )
    LienConsoleMistral()
    if (dejaEnregistree) {
        Text("✅ Une clé est déjà enregistrée : tu peux passer.", color = MaterialTheme.colorScheme.primary)
    }
    BlocCleApi(saisie = cle, onSaisie = onChange)
    Text(
        "🔒 La clé est chiffrée sur ce téléphone et ne sert qu'à parler à Mistral. " +
                "Sans clé, tu recevras simplement la liste de tes événements.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun EtapeHeure(heure: LocalTime, onChange: (LocalTime) -> Unit) {
    Text("À quelle heure veux-tu recevoir ton résumé ?", style = MaterialTheme.typography.bodyLarge)
    SelecteurHeure(heure, onChange, Modifier.fillMaxWidth())
    Text(
        "Tu pourras la changer dans ⚙️ Réglages.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun EtapePermissions() {
    val etat = etatPermissions()
    Text(
        "Pour fonctionner, Sunshiny a besoin de quelques autorisations. Appuie sur chaque bouton :",
        style = MaterialTheme.typography.bodyLarge,
    )
    ListePermissions()
    if (!etat.essentiellesOk) {
        Text(
            "⚠️ Sans l'agenda et les notifications, pas de résumé du matin. " +
                    "L'accès à l'agenda est nécessaire pour l'étape suivante.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun EtapeAgendas(
    autorise: Boolean,
    agendas: List<Agenda>?,
    coches: Set<Long>,
    onCocher: (Long, Boolean) -> Unit,
) {
    val context = LocalContext.current
    // Le résultat n'est pas utilisé ici : etatPermissions() relit tout au retour (ON_RESUME).
    val lanceur = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    when {
        !autorise -> {
            Text(
                "Pour afficher tes agendas, Sunshiny doit pouvoir les lire.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(onClick = { lanceur.launch(PERMISSIONS_AGENDA) }) { Text("📅 Autoriser l'agenda") }
            TextButton(onClick = { ouvrirInfosApp(context) }) { Text("Refusé par erreur ? Ouvrir les paramètres") }
        }
        agendas == null -> CircularProgressIndicator()
        agendas.isEmpty() -> Text(
            "Aucun agenda trouvé sur ce téléphone. Ajoute un compte (Google…) puis coche-les dans ⚙️ Réglages.",
            style = MaterialTheme.typography.bodyLarge,
        )
        else -> {
            Text(
                "Coche les agendas à inclure dans ton résumé : le tien, et ceux de tes proches si tu veux.",
                style = MaterialTheme.typography.bodyLarge,
            )
            agendas.groupBy { it.compte.ifEmpty { "Sur ce téléphone" } }.forEach { (compte, liste) ->
                Text(compte, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                liste.forEach { agenda ->
                    val coche = agenda.id in coches
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onCocher(agenda.id, !coche) },   // toute la ligne est cliquable
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = coche, onCheckedChange = { onCocher(agenda.id, it) })
                        Column(Modifier.weight(1f)) {
                            Text(agenda.nom, style = MaterialTheme.typography.bodyLarge)
                            if (!agenda.synchronise) {
                                Text(
                                    "⚠️ non synchronisé",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EtapePrenoms(
    agendas: List<Agenda>,
    prenoms: Map<Long, String>,
    onChange: (Long, String) -> Unit,
) {
    Text(
        "Indique à qui appartient chaque agenda. Laisse vide pour les tiens : je dirai « toi ».",
        style = MaterialTheme.typography.bodyLarge,
    )
    agendas.forEach { agenda ->
        val prenom = prenoms[agenda.id].orEmpty()
        OutlinedTextField(
            value = prenom,
            onValueChange = { onChange(agenda.id, it) },
            label = { Text(agenda.nom) },
            placeholder = { Text("Vide = toi") },
            supportingText = { Text("Dans le résumé : « ${nomAffiche(nettoyerPrenom(prenom))} »") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// ═══ Réutilisés par la carte « Clé Mistral » des Réglages ════════

@Composable
fun LienConsoleMistral() {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    OutlinedButton(onClick = {
        runCatching { uriHandler.openUri(URL_CLES_MISTRAL) }
            .onFailure { Toast.makeText(context, "Aucun navigateur trouvé", Toast.LENGTH_SHORT).show() }
    }) { Text("🔗 Ouvrir la console Mistral") }
}

@Composable
fun BlocCleApi(saisie: String, onSaisie: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    var enTest by remember { mutableStateOf(false) }
    var resultat by remember { mutableStateOf<ResultatTestCle?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = saisie,
            onValueChange = {
                onSaisie(nettoyerCleApi(it))
                resultat = null
            },
            label = { Text("Clé API Mistral") },
            singleLine = true,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) { Text(if (visible) "🙈" else "👁️") }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        enTest = true
                        try {
                            resultat = testerCleApi(saisie)
                        } finally {
                            enTest = false
                        }
                    }
                },
                enabled = saisie.isNotEmpty() && !enTest,
            ) { Text("Tester la clé") }
            if (enTest) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
        resultat?.let { Text(it.message, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Preview(showBackground = true)
@Composable
private fun ApercuOnboarding() {
    SunshinyTheme { EcranOnboarding() }
}
