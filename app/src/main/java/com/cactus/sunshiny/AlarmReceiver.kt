package com.cactus.sunshiny

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AlarmeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val resultat = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (intent.action == ACTION_RAPPORT) lancerRapport(appContext)
                programmerRapport(appContext)   // redémarrage, mise à jour, fuseau… : on reprogramme
            } finally {
                resultat.finish()
            }
        }
    }
}
