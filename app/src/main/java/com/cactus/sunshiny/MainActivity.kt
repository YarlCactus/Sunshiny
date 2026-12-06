package com.cactus.sunshiny

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.cactus.sunshiny.ui.theme.SunshinyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        creerCanalNotification(this)
        enableEdgeToEdge()
        setContent {
            SunshinyTheme { AppSunshiny() }
        }
    }
}

enum class Onglet(val emoji: String, val libelle: String) {
    AUJOURDHUI("☀️", "Aujourd'hui"),
    REGLAGES("⚙️", "Réglages"),
}

/** Aiguillage : accueil tant que l'onboarding n'est pas terminé, sinon l'app. */
@Composable
fun AppSunshiny() {
    val context = LocalContext.current
    val onboardingTermine by remember { onboardingTermineFlow(context) }
        .collectAsState(initial = null)

    Crossfade(targetState = onboardingTermine, label = "aiguillage") { termine ->
        when (termine) {
            null -> Surface(Modifier.fillMaxSize()) {}   // lecture en cours : fond uni, pas de flash
            false -> EcranOnboarding()
            true -> AppPrincipale()
        }
    }
}

@Composable
private fun AppPrincipale() {
    var onglet by rememberSaveable { mutableStateOf(Onglet.AUJOURDHUI) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                Onglet.entries.forEach { o ->
                    NavigationBarItem(
                        selected = onglet == o,
                        onClick = { onglet = o },
                        icon = { Text(o.emoji, fontSize = 20.sp) },
                        label = { Text(o.libelle) },
                    )
                }
            }
        },
    ) { marges ->
        when (onglet) {
            Onglet.AUJOURDHUI -> EcranAujourdhui(Modifier.padding(marges))
            Onglet.REGLAGES -> EcranReglages(Modifier.padding(marges))
        }
    }
}

@Preview(name = "Clair", showBackground = true)
@Composable
private fun ApercuClair() {
    SunshinyTheme(darkTheme = false) { AppPrincipale() }
}

@Preview(name = "Sombre", showBackground = true)
@Composable
private fun ApercuSombre() {
    SunshinyTheme(darkTheme = true) { AppPrincipale() }
}
