package com.cactus.sunshiny

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

data class EtatPermissions(
    val agenda: Boolean,
    val notifications: Boolean,
    val batterie: Boolean,
) {
    /** Sans agenda ni notifications, l'app ne sert à rien. */
    val essentiellesOk: Boolean get() = agenda && notifications
}

fun lireEtatPermissions(context: Context) = EtatPermissions(
    agenda = aLesPermissionsAgenda(context),
    notifications = aLaPermissionNotif(context),
    batterie = batterieSansRestriction(context),
)

/** L'état des autorisations, relu à chaque fois que l'app revient au premier plan. */
@Composable
fun etatPermissions(): EtatPermissions {
    val context = LocalContext.current
    var etat by remember { mutableStateOf(lireEtatPermissions(context)) }
    // Après une fenêtre de permission ou un passage dans les paramètres : ON_RESUME → on relit.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { etat = lireEtatPermissions(context) }
    return etat
}

@Composable
fun ListePermissions(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val etat = etatPermissions()

    // Après un refus, Android peut ne plus afficher la fenêtre : on envoie alors vers les paramètres.
    var agendaRefuse by rememberSaveable { mutableStateOf(false) }
    var notifRefusee by rememberSaveable { mutableStateOf(false) }

    val lanceurAgenda = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { reponses -> agendaRefuse = !reponses.values.all { it } }

    val lanceurNotif = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { accordee -> notifRefusee = !accordee }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LignePermission(
            emoji = "📅", titre = "Agenda", essentielle = true,
            explication = "Lire tes événements du jour pour les résumer.",
            accordee = etat.agenda,
            libelle = if (agendaRefuse) "Paramètres" else "Autoriser",
            onClick = {
                if (agendaRefuse) ouvrirInfosApp(context) else lanceurAgenda.launch(PERMISSIONS_AGENDA)
            },
        )
        val peutDemanderNotif = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifRefusee
        LignePermission(
            emoji = "🔔", titre = "Notifications", essentielle = true,
            explication = "Recevoir ton résumé chaque matin.",
            accordee = etat.notifications,
            libelle = if (peutDemanderNotif) "Autoriser" else "Paramètres",
            onClick = {
                if (peutDemanderNotif) lanceurNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
                else ouvrirReglagesNotifications(context)
            },
        )
        LignePermission(
            emoji = "🔋", titre = "Batterie sans restriction", essentielle = false,
            explication = "Pour que le téléphone ne bloque pas le rapport du matin.",
            accordee = etat.batterie,
            libelle = "Autoriser",
            onClick = { demanderBatterieSansRestriction(context) },
        )
        if (estXiaomi()) {
            LignePermission(
                emoji = "🚀", titre = "Démarrage automatique", essentielle = false,
                explication = "Spécial Xiaomi : active Sunshiny dans la liste, pour survivre aux redémarrages.",
                accordee = null,   // Android ne permet pas de savoir si c'est fait
                libelle = "Ouvrir",
                onClick = { ouvrirDemarrageAuto(context) },
            )
        }
    }
}

/** accordee : true = ✅, false = bouton, null = statut inconnu (bouton quand même). */
@Composable
private fun LignePermission(
    emoji: String,
    titre: String,
    explication: String,
    essentielle: Boolean,
    accordee: Boolean?,
    libelle: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(emoji, style = MaterialTheme.typography.headlineSmall)
        Column(Modifier.weight(1f)) {
            Text(
                if (essentielle) "$titre · essentielle" else titre,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                explication,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (accordee == true) {
            Text("✅", style = MaterialTheme.typography.titleLarge)
        } else {
            FilledTonalButton(onClick = onClick) { Text(libelle) }
        }
    }
}
