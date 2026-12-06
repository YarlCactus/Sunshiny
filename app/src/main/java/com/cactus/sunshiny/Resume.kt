package com.cactus.sunshiny

import android.content.Context

const val LONGUEUR_MAX_NOTIF = 450
private const val FICHIER = "sunshiny"
private const val CLE_DERNIER = "dernier_resume"

/** Coupe proprement à un espace et ajoute « … » si le texte est trop long. */
fun raccourcir(texte: String, max: Int = LONGUEUR_MAX_NOTIF): String {
    if (texte.length <= max) return texte
    val coupe = texte.take(max - 1)
    val espace = coupe.lastIndexOf(' ')
    val base = if (espace > max / 2) coupe.take(espace) else coupe
    return base.trimEnd() + "…"
}

fun sauverDernierResume(context: Context, texte: String) {
    context.getSharedPreferences(FICHIER, Context.MODE_PRIVATE).edit()
        .putString(CLE_DERNIER, texte)
        .apply()
}

fun lireDernierResume(context: Context): String? =
    context.getSharedPreferences(FICHIER, Context.MODE_PRIVATE).getString(CLE_DERNIER, null)
