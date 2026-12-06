# Sunshiny

Application Android qui lit les agendas que l'on suit et envoie chaque matin une notification résumant la journée, rédigée par une IA dans un ton chaleureux.

- Kotlin, Jetpack Compose et Material 3
- Lecture des agendas du téléphone, suivi de plusieurs personnes
- Planification avec alarmes exactes et WorkManager, y compris après un redémarrage
- Résumé rédigé par l'API Mistral, avec une liste de secours sans IA
- Clé API chiffrée en AES-GCM grâce à l'Android Keystore ; les titres d'événements sont traités comme des données, pas comme des instructions

## Télécharger

L'APK est disponible dans les [Releases](../../releases). L'application n'est pas publiée sur le Play Store : Android affichera un avertissement à l'installation. Une clé API Mistral (gratuite) est demandée au premier lancement.

## Compiler

Ouvrir le projet dans Android Studio, ou :

```powershell
.\gradlew assembleRelease
```
