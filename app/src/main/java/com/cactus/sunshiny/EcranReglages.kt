package com.cactus.sunshiny

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun EcranReglages(modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("⚙️ Réglages", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        CarteProfil()
        CarteCleApi()
        CarteHeureRapport()
        CarteAgendas()
        CarteSection("🔐", "Autorisations") { ListePermissions() }
        CarteOutils()
    }
}

@Composable
private fun CarteProfil() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pseudo by remember { pseudoFlow(context) }.collectAsState(initial = "")
    var saisie by remember(pseudo) { mutableStateOf(pseudo) }
    val propre = nettoyerPrenom(saisie)

    CarteSection("👤", "Profil") {
        OutlinedTextField(
            value = saisie,
            onValueChange = { saisie = it.take(LONGUEUR_MAX_PRENOM) },
            label = { Text("Ton prénom ou pseudo") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        AnimatedVisibility(propre.isNotEmpty() && propre != pseudo) {
            Button(onClick = {
                scope.launch {
                    changerPseudo(context, saisie)
                    Toast.makeText(context, "Enchanté, $propre ! 👋", Toast.LENGTH_SHORT).show()
                }
            }) { Text("Enregistrer") }
        }
    }
}

@Composable
private fun CarteCleApi() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val enregistree by remember { cleApiEnregistreeFlow(context) }.collectAsState(initial = false)
    var saisie by remember { mutableStateOf("") }

    CarteSection("🔑", "Clé Mistral") {
        Text(
            if (enregistree) "✅ Une clé est enregistrée, chiffrée sur ce téléphone."
            else "Aucune clé : ton rapport sera une simple liste.",
            style = MaterialTheme.typography.bodyMedium
        )
        BlocCleApi(saisie = saisie, onSaisie = { saisie = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    scope.launch {
                        changerCleApi(context, saisie)
                        saisie = ""
                        Toast.makeText(context, "Clé enregistrée 🔒", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = saisie.isNotEmpty(),
            ) { Text(if (enregistree) "Remplacer" else "Enregistrer") }
            if (enregistree) {
                TextButton(onClick = { scope.launch { changerCleApi(context, "") } }) { Text("Supprimer") }
            }
        }
        LienConsoleMistral()
    }
}

@Composable
private fun CarteHeureRapport() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val heure by remember { heureRapportFlow(context) }.collectAsState(initial = null)
    var choix by remember(heure) { mutableStateOf(heure ?: HEURE_PAR_DEFAUT) }

    CarteSection("⏰", "Heure du rapport") {
        SelecteurHeure(heure = choix, onChange = { choix = it }, modifier = Modifier.fillMaxWidth())
        AnimatedVisibility(heure != null && choix != heure) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { heure?.let { choix = it } }) { Text("Annuler") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    scope.launch {
                        changerHeureRapport(context, choix)
                        Toast.makeText(context, "Rapport programmé ✅", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Enregistrer") }
            }
        }
    }
}

@Composable
private fun CarteAgendas() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val suivis by remember { agendasSuivisFlow(context) }.collectAsState(initial = emptyMap())
    val permissions = etatPermissions()
    var agendas by remember { mutableStateOf<List<Agenda>>(emptyList()) }
    var aRenommer by remember { mutableStateOf<Agenda?>(null) }

    LaunchedEffect(permissions.agenda) {
        agendas = withContext(Dispatchers.IO) { listerAgendas(context) }
    }

    CarteSection("📅", "Agendas suivis") {
        when {
            !permissions.agenda -> Text("Autorise l'accès à l'agenda (carte 🔐 plus bas).")
            agendas.isEmpty() -> Text("Aucun agenda trouvé sur ce téléphone.")
        }
        agendas.forEach { agenda ->
            val suivi = agenda.id in suivis
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = suivi,
                    onCheckedChange = { coche ->
                        scope.launch {
                            if (coche) suivreAgenda(context, agenda.id, "") else retirerAgenda(context, agenda.id)
                        }
                    },
                )
                Column(Modifier.weight(1f)) {
                    Text(agenda.nom, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "${agenda.compte} · #${agenda.id}" + if (agenda.synchronise) "" else " · ⚠️ non synchronisé",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (suivi) {
                    TextButton(onClick = { aRenommer = agenda }) {
                        Text("👤 " + nomAffiche(suivis[agenda.id].orEmpty()))
                    }
                }
            }
        }
    }

    aRenommer?.let { agenda ->
        DialoguePrenom(
            nomAgenda = agenda.nom,
            prenomActuel = suivis[agenda.id].orEmpty(),
            onAnnuler = { aRenommer = null },
            onValider = { prenom ->
                scope.launch { suivreAgenda(context, agenda.id, prenom) }
                aRenommer = null
            },
        )
    }
}

@Composable
private fun DialoguePrenom(
    nomAgenda: String,
    prenomActuel: String,
    onAnnuler: () -> Unit,
    onValider: (String) -> Unit,
) {
    var saisie by remember { mutableStateOf(prenomActuel) }
    AlertDialog(
        onDismissRequest = onAnnuler,
        title = { Text("À qui est « $nomAgenda » ?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = saisie,
                    onValueChange = { saisie = it.take(LONGUEUR_MAX_PRENOM) },
                    label = { Text("Prénom") },
                    singleLine = true,
                )
                Text("Laisse vide si c'est ton agenda.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = { onValider(saisie) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onAnnuler) { Text("Annuler") } },
    )
}

@Composable
private fun CarteOutils() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var ouvert by rememberSaveable { mutableStateOf(false) }

    CarteSection("🧪", "Outils de test") {
        TextButton(onClick = { ouvert = !ouvert }) { Text(if (ouvert) "Masquer ▲" else "Afficher ▼") }
        AnimatedVisibility(ouvert) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    afficherNotification(context, "Test Sunshiny ☀️", "Si tu lis ceci, les notifications marchent !")
                }) { Text("🔔 Notification de test") }
                OutlinedButton(onClick = {
                    programmerTest(context)
                    Toast.makeText(context, "Rapport dans ~1 min : verrouille le téléphone !", Toast.LENGTH_LONG).show()
                }) { Text("⏰ Rapport dans 1 minute") }
                OutlinedButton(onClick = { scope.launch { relancerOnboarding(context) } }) {
                    Text("🔁 Revoir l'accueil")
                }
            }
        }
    }
}
