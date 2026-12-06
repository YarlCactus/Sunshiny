package com.cactus.sunshiny

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class Programme(val evenements: List<Evenement>, val nonSynchro: List<Agenda>)

private suspend fun chargerProgramme(context: Context, ids: Set<Long>, synchroniser: Boolean): Programme =
    withContext(Dispatchers.IO) {
        val agendas = listerAgendas(context).filter { it.id in ids }
        if (synchroniser) forcerSynchro(context, agendas, ids)
        Programme(evenementsDuJour(context, ids), agendas.filter { !it.synchronise })
    }

@Composable
fun EcranAujourdhui(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pseudo by remember { pseudoFlow(context) }.collectAsState(initial = "")
    val heureRapport by remember { heureRapportFlow(context) }.collectAsState(initial = HEURE_PAR_DEFAUT)
    val suivis by remember { agendasSuivisFlow(context) }.collectAsState(initial = null)
    val permissions = etatPermissions()

    var resume by remember { mutableStateOf(lireDernierResume(context)) }
    var generation by remember { mutableStateOf(false) }
    var programme by remember { mutableStateOf<Programme?>(null) }
    var actualisation by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { programmerRapport(context) }

    // Recharge quand les agendas suivis changent ou quand l'accès à l'agenda arrive.
    LaunchedEffect(suivis, permissions.agenda) {
        val ids = suivis?.keys ?: return@LaunchedEffect
        programme = chargerProgramme(context, ids, synchroniser = false)
    }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        EnTete(pseudo)

        if (!permissions.essentiellesOk) {
            CarteSection("🔐", "Il manque des autorisations") { ListePermissions() }
        }

        CarteResume(
            resume = resume,
            generation = generation,
            heureRapport = heureRapport,
            onGenerer = {
                scope.launch {
                    generation = true
                    try {
                        val texte = composerResume(context)
                        sauverDernierResume(context, texte)
                        resume = texte
                    } finally {
                        generation = false
                    }
                }
            },
        )

        programme?.nonSynchro?.takeIf { it.isNotEmpty() }?.let { AlerteSynchro(it) }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "📋 Au programme",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                enabled = !actualisation && suivis != null,
                onClick = {
                    val ids = suivis?.keys ?: return@TextButton
                    scope.launch {
                        actualisation = true
                        try {
                            programme = chargerProgramme(context, ids, synchroniser = true)
                        } finally {
                            actualisation = false
                        }
                    }
                },
            ) { Text(if (actualisation) "…" else "🔄 Actualiser") }
        }

        val p = programme
        val s = suivis
        when {
            !permissions.agenda -> EtatVide("🔒", "Agenda non autorisé", "Autorise l'accès juste au-dessus.")
            p == null || s == null -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            s.isEmpty() -> EtatVide("📅", "Aucun agenda suivi", "Coche tes agendas dans ⚙️ Réglages.")
            p.evenements.isEmpty() -> EtatVide("🌤️", "Rien de prévu aujourd'hui", "Journée libre, profite !")
            else -> p.evenements.forEach { LigneEvenement(it, s[it.agendaId].orEmpty()) }
        }
    }
}

@Composable
private fun EnTete(pseudo: String) {
    val date = LocalDate.now()
        .format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH))
        .replaceFirstChar { it.uppercase() }
    Column {
        Text(
            if (pseudo.isBlank()) "Bonjour ☀️" else "Bonjour $pseudo ☀️",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(date, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun texteProchainRapport(heure: LocalTime): String {
    val maintenant = LocalDateTime.now()
    val prochain = prochainDeclenchement(maintenant, heure)
    val jour = if (prochain.toLocalDate() == maintenant.toLocalDate()) "aujourd'hui" else "demain"
    return "⏰ Prochain rapport : $jour à ${prochain.format(DateTimeFormatter.ofPattern("HH:mm"))}"
}

@Composable
private fun CarteResume(resume: String?, generation: Boolean, heureRapport: LocalTime, onGenerer: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("📝 Ton résumé", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                resume ?: "Pas encore de résumé. Appuie sur « Générer » pour essayer !",
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(onClick = onGenerer, enabled = !generation) {
                if (generation) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Rédaction…")
                } else {
                    Text("✨ Générer maintenant")
                }
            }
            Text(texteProchainRapport(heureRapport), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun AlerteSynchro(agendas: List<Agenda>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Text(
            "⚠️ Non synchronisé : ${agendas.joinToString { it.nom }}. Des événements peuvent manquer.",
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun LigneEvenement(e: Evenement, prenom: String) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.width(64.dp)) {
            if (e.journeeEntiere) {
                Text("Journée", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            } else {
                Text(
                    e.debut,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(e.fin, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(e.titre, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (e.lieu.isNotBlank()) {
                Text("📍 ${e.lieu}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (prenom.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ) {
                Text(prenom, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun EtatVide(emoji: String, titre: String, texte: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(emoji, style = MaterialTheme.typography.displaySmall)
        Text(titre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(texte, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
