package com.cactus.sunshiny

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalTime

/** Carte arrondie avec un titre « emoji + texte ». */
@Composable
fun CarteSection(
    emoji: String,
    titre: String,
    modifier: Modifier = Modifier,
    contenu: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("$emoji  $titre", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            contenu()
        }
    }
}

private const val PAS_MINUTES = 5

/** Un nombre qui défile, ▲ au-dessus, ▼ en dessous. */
@Composable
fun Molette(valeur: Int, onPlus: () -> Unit, onMoins: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onPlus) { Text("▲", style = MaterialTheme.typography.titleLarge) }
        AnimatedContent(
            targetState = valeur,
            transitionSpec = {
                val monte = targetState > initialState
                (slideInVertically { h -> if (monte) h else -h } + fadeIn()) togetherWith
                        (slideOutVertically { h -> if (monte) -h else h } + fadeOut())
            },
            label = "molette",
        ) { v ->
            Text(
                text = "%02d".format(v),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        IconButton(onClick = onMoins) { Text("▼", style = MaterialTheme.typography.titleLarge) }
    }
}

/** HH : MM avec deux molettes. Sans état : c'est l'appelant qui garde l'heure. */
@Composable
fun SelecteurHeure(heure: LocalTime, onChange: (LocalTime) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Molette(
            valeur = heure.hour,
            onPlus = { onChange(heure.withHour((heure.hour + 1) % 24)) },
            onMoins = { onChange(heure.withHour(Math.floorMod(heure.hour - 1, 24))) },
        )
        Text(":", style = MaterialTheme.typography.displayMedium, modifier = Modifier.padding(horizontal = 12.dp))
        Molette(
            valeur = heure.minute,
            onPlus = { onChange(heure.withMinute((heure.minute + PAS_MINUTES) % 60)) },
            onMoins = { onChange(heure.withMinute(Math.floorMod(heure.minute - PAS_MINUTES, 60))) },
        )
    }
}
