package com.cactus.sunshiny

import android.Manifest
import android.accounts.Account
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

val PERMISSIONS_AGENDA = arrayOf(
    Manifest.permission.READ_CALENDAR,
    Manifest.permission.WRITE_CALENDAR,
)

fun aLesPermissionsAgenda(context: Context): Boolean = PERMISSIONS_AGENDA.all {
    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
}

data class Agenda(
    val id: Long,
    val nom: String,
    val compte: String,
    val typeCompte: String,
    val synchronise: Boolean,
)

data class Evenement(
    val titre: String,
    val debut: String,      // "09:00" ("" si journée entière)
    val fin: String,
    val lieu: String,
    val agendaId: Long,
    val debutMs: Long,
    val finMs: Long,
    val journeeEntiere: Boolean,
)

fun listerAgendas(context: Context): List<Agenda> {
    if (!aLesPermissionsAgenda(context)) return emptyList()
    val c = CalendarContract.Calendars::class.java   // (juste pour la lisibilité ci-dessous)
    val colonnes = arrayOf(
        CalendarContract.Calendars._ID,
        CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
        CalendarContract.Calendars.ACCOUNT_NAME,
        CalendarContract.Calendars.ACCOUNT_TYPE,
        CalendarContract.Calendars.SYNC_EVENTS,
    )
    val agendas = mutableListOf<Agenda>()
    context.contentResolver.query(
        CalendarContract.Calendars.CONTENT_URI, colonnes, null, null,
        "${CalendarContract.Calendars._ID} ASC",
    )?.use { curseur ->
        while (curseur.moveToNext()) {
            agendas += Agenda(
                id = curseur.getLong(0),
                nom = curseur.getString(1) ?: "(sans nom)",
                compte = curseur.getString(2) ?: "",
                typeCompte = curseur.getString(3) ?: "",
                synchronise = curseur.getInt(4) == 1,
            )
        }
    }
    return agendas
}

/** Demande à Android de synchroniser tout de suite les comptes des agendas suivis. */
fun forcerSynchro(context: Context, agendas: List<Agenda>, ids: Set<Long>) {
    val extras = Bundle().apply {
        putBoolean(ContentResolver.SYNC_EXTRAS_MANUAL, true)
        putBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED, true)
    }
    agendas
        .filter { it.id in ids && it.typeCompte != CalendarContract.ACCOUNT_TYPE_LOCAL && it.compte.isNotEmpty() }
        .map { Account(it.compte, it.typeCompte) }
        .distinct()
        .forEach { compte ->
            runCatching { ContentResolver.requestSync(compte, CalendarContract.AUTHORITY, extras) }
        }
}

/** Événements d'aujourd'hui des agendas [ids], sauf ceux déjà terminés avant [apres] (ms). */
fun evenementsDuJour(context: Context, ids: Set<Long>, apres: Long = 0L): List<Evenement> {
    if (ids.isEmpty() || !aLesPermissionsAgenda(context)) return emptyList()

    val zone = ZoneId.systemDefault()
    val aujourdhui = LocalDate.now(zone)
    val debutJour = aujourdhui.atStartOfDay(zone).toInstant().toEpochMilli()
    val finJour = aujourdhui.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().apply {
        ContentUris.appendId(this, debutJour)
        ContentUris.appendId(this, finJour)
    }.build()
    val colonnes = arrayOf(
        CalendarContract.Instances.TITLE,
        CalendarContract.Instances.BEGIN,
        CalendarContract.Instances.END,
        CalendarContract.Instances.EVENT_LOCATION,
        CalendarContract.Instances.CALENDAR_ID,
        CalendarContract.Instances.ALL_DAY,
    )
    // Les ids sont des Long : aucune injection SQL possible.
    val selection = "${CalendarContract.Instances.CALENDAR_ID} IN (${ids.joinToString(",")})"
    val formatHeure = DateTimeFormatter.ofPattern("HH:mm")
    fun heure(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).format(formatHeure)

    val resultat = mutableListOf<Evenement>()
    context.contentResolver.query(uri, colonnes, selection, null, "${CalendarContract.Instances.BEGIN} ASC")
        ?.use { curseur ->
            while (curseur.moveToNext()) {
                val debutMs = curseur.getLong(1)
                val finMs = curseur.getLong(2)
                val journeeEntiere = curseur.getInt(5) == 1

                if (journeeEntiere) {
                    // Les journées entières sont stockées en UTC : on compare les DATES.
                    val premier = Instant.ofEpochMilli(debutMs).atZone(ZoneOffset.UTC).toLocalDate()
                    val dernierExclu = Instant.ofEpochMilli(finMs).atZone(ZoneOffset.UTC).toLocalDate()
                    if (aujourdhui < premier || aujourdhui >= dernierExclu) continue
                } else if (finMs <= apres) {
                    continue   // déjà terminé
                }

                resultat += Evenement(
                    titre = curseur.getString(0)?.trim().orEmpty().ifEmpty { "(sans titre)" },
                    debut = if (journeeEntiere) "" else heure(debutMs),
                    fin = if (journeeEntiere) "" else heure(finMs),
                    lieu = curseur.getString(3)?.trim().orEmpty(),
                    agendaId = curseur.getLong(4),
                    debutMs = debutMs,
                    finMs = finMs,
                    journeeEntiere = journeeEntiere,
                )
            }
        }
    // Journées entières d'abord, puis par heure.
    return resultat.sortedWith(compareByDescending<Evenement> { it.journeeEntiere }.thenBy { it.debutMs })
}
