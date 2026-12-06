package com.cactus.sunshiny

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters

private const val ID_NOTIF_TRAVAIL = 2

class RapportWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        if (!lireOnboardingTermine(context)) return Result.success()   // app pas encore configurée
        creerCanalNotification(context)
        val texte = composerResume(context)
        sauverDernierResume(context, texte)
        val pseudo = lirePseudo(context)
        afficherNotification(context, if (pseudo.isBlank()) "Bonjour ☀️" else "Bonjour $pseudo ☀️", texte)
        return Result.success()
    }

    /** Exigé pour le travail « expédié » sur les vieux Android (< 12). */
    override suspend fun getForegroundInfo(): ForegroundInfo {
        creerCanalNotification(applicationContext)
        val notif = NotificationCompat.Builder(applicationContext, CANAL_RESUME)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("Sunshiny prépare ton résumé…")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        return ForegroundInfo(ID_NOTIF_TRAVAIL, notif)
    }
}

fun lancerRapport(context: Context) {
    val requete = OneTimeWorkRequestBuilder<RapportWorker>()
        .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
        .build()
    WorkManager.getInstance(context)
        .enqueueUniqueWork("rapport_matin", ExistingWorkPolicy.KEEP, requete)
}
