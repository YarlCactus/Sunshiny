package com.cactus.sunshiny

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

const val ACTION_RAPPORT = "com.cactus.sunshiny.ACTION_RAPPORT"

/** Aujourd'hui à [heure] si c'est encore à venir, sinon demain. Pure : facile à tester. */
fun prochainDeclenchement(maintenant: LocalDateTime, heure: LocalTime): LocalDateTime {
    val aujourdhui = maintenant.toLocalDate().atTime(heure)
    return if (aujourdhui.isAfter(maintenant)) aujourdhui else aujourdhui.plusDays(1)
}

fun peutAlarmeExacte(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

private fun intentionRapport(context: Context): PendingIntent = PendingIntent.getBroadcast(
    context, 0,
    Intent(context, AlarmeReceiver::class.java).setAction(ACTION_RAPPORT),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)

@SuppressLint("MissingPermission", "ScheduleExactAlarm")   // vérifié par peutAlarmeExacte
fun programmerA(context: Context, quand: LocalDateTime) {
    val ms = quand.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val alarmes = context.getSystemService(AlarmManager::class.java)
    if (peutAlarmeExacte(context)) {
        alarmes.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, intentionRapport(context))
    } else {
        alarmes.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, intentionRapport(context))
    }
}

/** Programme le prochain rapport à l'heure choisie (remplace l'alarme existante). */
suspend fun programmerRapport(context: Context) {
    programmerA(context, prochainDeclenchement(LocalDateTime.now(), lireHeureRapport(context)))
}

/** Test : rapport dans 1 minute. L'alarme du matin est reprogrammée juste après. */
fun programmerTest(context: Context) {
    programmerA(context, LocalDateTime.now().plusMinutes(1))
}
