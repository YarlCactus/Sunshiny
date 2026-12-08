<div align="center">

<img src="app/src/main/ic_launcher-playstore.png" alt="Logo Sunshiny" width="120">

# Sunshiny

**Chaque matin, une notification qui résume ta journée, rédigée par une IA sur un ton chaleureux.**

![Version](https://img.shields.io/badge/version-1.0-f59e0b)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)
![IA](https://img.shields.io/badge/IA-Mistral-FA520F)

[**Télécharger l'APK**](../../releases)

</div>

## En bref

Sunshiny lit les agendas du téléphone (les tiens et ceux des personnes que tu suis), puis envoie à l'heure choisie
une notification qui résume la journée : rendez-vous, anniversaires, activités des proches.
Le texte est rédigé par l'API Mistral ; sans clé ou sans réseau, l'app envoie quand même une liste simple.

| | |
|---|---|
| 📅 **Plusieurs agendas** | agendas du téléphone (Google, Samsung…), chacun associé à une personne suivie |
| ⏰ **Toujours à l'heure** | alarme exacte + WorkManager, reprogrammée automatiquement après un redémarrage |
| ✦ **Résumé par IA** | Mistral (`ministral-8b`), ton libre mais faits stricts : aucune invention d'heure ou d'événement |
| 🛟 **Mode dégradé** | sans clé API, sans réseau ou en cas d'erreur : liste brute des événements, jamais de notification vide |
| 🔐 **Clé API protégée** | chiffrée en AES-GCM avec une clé de l'Android Keystore, qui ne quitte jamais le téléphone |

## Fonctionnement

```mermaid
flowchart LR
    A[Alarme exacte<br/>ou redémarrage] --> W[RapportWorker<br/>WorkManager]
    W --> C[Agendas suivis<br/>CalendarContract]
    C --> E{Clé Mistral<br/>disponible ?}
    E -- oui --> M[API Mistral<br/>résumé chaleureux]
    E -- non / erreur --> L[Liste brute<br/>de secours]
    M --> N[Notification<br/>du matin]
    L --> N
    W -.-> R[Reprogrammation<br/>du lendemain]
```

## Points techniques notables

- **Prompt robuste** : le prompt système sépare ce qui est libre (le ton) de ce qui ne l'est pas (les faits).
  Les événements sont envoyés en JSON et leurs titres sont traités comme des **données, jamais comme des instructions**,
  ce qui protège contre l'injection de prompt via un titre d'événement.
- **Sécurité** : clé API chiffrée en AES/GCM (IV de 12 octets, tag de 128 bits) avec une clé AES générée dans
  l'Android Keystore.
- **Fiabilité de la planification** : alarme exacte, travail WorkManager prioritaire, récepteur `BOOT_COMPLETED`,
  et alerte dans la notification si un agenda suivi n'est pas synchronisé.
- **Code testable** : la logique de planification et de réglages est écrite en fonctions pures, couvertes par des
  tests unitaires JUnit.
- **Interface** : Jetpack Compose et Material 3, avec écran d'accueil (onboarding), écran « Aujourd'hui » et réglages.

## Stack

`Kotlin` · `Jetpack Compose` · `Material 3` · `WorkManager` · `AlarmManager` · `DataStore` · `CalendarContract` ·
`Android Keystore` · `API Mistral` · `JUnit`

## Installer

L'APK est disponible dans les [Releases](../../releases). L'application n'est pas publiée sur le Play Store : Android
affichera un avertissement à l'installation. Une clé API Mistral (gratuite) est demandée au premier lancement.

## Compiler

Ouvrir le projet dans Android Studio, ou :

```powershell
.\gradlew assembleRelease
.\gradlew test             # tests unitaires
```

---

## Auteur

**Lucas Gagosz** : étudiant en BUT Réseaux et Télécommunications (parcours Cybersécurité) à l'IUT de La Roche-sur-Yon,
en alternance.

[LinkedIn](https://www.linkedin.com/in/lucas-gagosz-a58440357) · [Portfolio](https://lucas-gagosz-webfolio.netlify.app) · [GitHub](https://github.com/YarlCactus)
