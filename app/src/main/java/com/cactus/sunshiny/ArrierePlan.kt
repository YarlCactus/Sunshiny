package com.cactus.sunshiny

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

fun estXiaomi(): Boolean =
    listOf("xiaomi", "redmi", "poco").any {
        Build.MANUFACTURER.equals(it, ignoreCase = true) || Build.BRAND.equals(it, ignoreCase = true)
    }

fun batterieSansRestriction(context: Context): Boolean =
    context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

private fun ouvrir(context: Context, intent: Intent): Boolean =
    runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess

fun ouvrirInfosApp(context: Context) {
    ouvrir(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
}

fun ouvrirReglagesNotifications(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    if (!ouvrir(context, intent)) ouvrirInfosApp(context)
}

@SuppressLint("BatteryLife")
fun demanderBatterieSansRestriction(context: Context) {
    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
    if (!ouvrir(context, intent)) ouvrirInfosApp(context)
}

/** Écran « Démarrage automatique » de HyperOS, sinon la fiche de l'app. */
fun ouvrirDemarrageAuto(context: Context) {
    val intent = Intent().setComponent(
        ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
    )
    if (!ouvrir(context, intent)) ouvrirInfosApp(context)
}
