package com.cactus.sunshiny

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

const val CANAL_RESUME = "resume_matin"
private const val ID_NOTIF_RESUME = 1

fun creerCanalNotification(context: Context) {
    val canal = NotificationChannel(
        CANAL_RESUME, "Résumé du matin", NotificationManager.IMPORTANCE_DEFAULT,
    ).apply { description = "Le résumé de ta journée, chaque matin" }
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
}

/** Vrai si l'app a le droit de notifier (permission Android 13+ ET notifs non coupées). */
fun aLaPermissionNotif(context: Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled()

@SuppressLint("MissingPermission")   // vérifié juste en dessous
fun afficherNotification(context: Context, titre: String, texte: String) {
    if (!aLaPermissionNotif(context)) return
    val ouvrirApp = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    val court = raccourcir(texte)
    val notif = NotificationCompat.Builder(context, CANAL_RESUME)
        .setSmallIcon(R.drawable.ic_notif)
        .setContentTitle(titre)
        .setContentText(court)
        .setStyle(NotificationCompat.BigTextStyle().bigText(court))
        .setContentIntent(ouvrirApp)
        .setAutoCancel(true)
        .build()
    NotificationManagerCompat.from(context).notify(ID_NOTIF_RESUME, notif)
}
