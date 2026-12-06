package com.cactus.sunshiny

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/*
 * Coffre-fort pour petits secrets (la clé API Mistral).
 * La clé AES est gardée par l'Android Keystore : elle ne sort jamais du téléphone.
 */

private const val FOURNISSEUR = "AndroidKeyStore"
private const val ALIAS = "sunshiny_coffre"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val TAILLE_IV = 12     // octets
private const val TAILLE_TAG = 128   // bits

private fun cleDuCoffre(): SecretKey {
    val coffre = KeyStore.getInstance(FOURNISSEUR).apply { load(null) }
    (coffre.getKey(ALIAS, null) as? SecretKey)?.let { return it }

    val generateur = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, FOURNISSEUR)
    generateur.init(
        KeyGenParameterSpec.Builder(
            ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            // Pas de setUnlockedDeviceRequired(true) : le rapport tourne téléphone verrouillé.
            .build()
    )
    return generateur.generateKey()
}

/** Texte → Base64(IV + texte chiffré). */
suspend fun chiffrer(texte: String): String = withContext(Dispatchers.IO) {
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, cleDuCoffre())
    val chiffre = cipher.doFinal(texte.encodeToByteArray())
    Base64.getEncoder().encodeToString(cipher.iv + chiffre)
}

/** L'inverse. null si le paquet est abîmé ou vient d'un autre téléphone. */
suspend fun dechiffrer(paquet: String): String? = withContext(Dispatchers.IO) {
    try {
        val octets = Base64.getDecoder().decode(paquet)
        val iv = octets.copyOfRange(0, TAILLE_IV)
        val chiffre = octets.copyOfRange(TAILLE_IV, octets.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, cleDuCoffre(), GCMParameterSpec(TAILLE_TAG, iv))
        cipher.doFinal(chiffre).decodeToString()
    } catch (e: Exception) {
        null
    }
}
