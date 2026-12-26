# Météo & Agenda — widget Android

Application Android native en Kotlin qui remplace le widget Google par un widget sombre affichant la météo et le prochain événement de Google Agenda.

## Fonctionnalités

- Météo actuelle avec température, description et icône.
- Ville recherchée manuellement ou position GPS automatique.
- Prochain événement parmi les calendriers synchronisés sur le téléphone, y compris ceux de votre compte Google.
- Fond sombre, texte clair et widget redimensionnable.
- Icône actualiser pour forcer la mise à jour de la météo et de l’événement.
- Roue dentée du widget pour ouvrir la configuration.
- Clic sur l’événement pour ouvrir Google Agenda.
- Clic sur la ville ou « Ma position » pour ouvrir une application météo installée, avec repli vers une recherche météo dans le navigateur.
- Mise à jour automatique toutes les 30 minutes lorsque le réseau est disponible.
- Mise à jour immédiate à l’ouverture de l’application ou à l’ajout du widget.

La météo est fournie par Open-Meteo, sans clé API. Les événements sont lus localement via le provider de calendrier Android.

## Prérequis

- Android Studio avec JDK 17 et Android SDK 35.
- Un téléphone Android 8.0 ou supérieur avec Google Play Services.
- Un compte Google configuré sur le téléphone avec la synchronisation du calendrier activée.

## Compiler et installer

Ouvrez le dossier du projet dans Android Studio, laissez Gradle synchroniser, puis lancez l’application sur votre téléphone.

Pour compiler depuis un terminal :

```bash
./gradlew assembleDebug
```

L’APK de debug est généré ici :

```text
app/build/outputs/apk/debug/app-debug.apk
```

Installez cet APK sur votre téléphone en autorisant l’installation depuis la source utilisée.

## Configuration dans l’application

1. Saisissez une ville puis touchez **Enregistrer la ville**, ou touchez **Utiliser ma position** et acceptez la localisation.
2. Touchez **Connecter Google Agenda** et acceptez l’accès au calendrier.
3. Ajoutez le widget **Météo et agenda** depuis l’écran d’accueil du téléphone.

L’application ne se connecte pas directement à l’API Google Calendar. Elle lit les événements des calendriers synchronisés avec le téléphone, y compris ceux de votre compte Google, ce qui évite toute configuration Google Cloud ou OAuth. Si vos événements n’apparaissent pas, ouvrez les réglages du compte Google sur le téléphone et activez la synchronisation du calendrier.

Pour remplacer l’ancien widget Google, supprimez d’abord celui-ci, puis ajoutez **Météo et agenda** depuis la liste des widgets.

## Mises à jour et batterie

Le widget utilise WorkManager pour actualiser la météo et l’événement toutes les 30 minutes. Android peut limiter ces exécutions en arrière-plan. Si le widget reste figé, ouvrez les réglages de l’application sur le téléphone et désactivez l’optimisation de la batterie pour **Météo & Agenda**.

Si l’autorisation du calendrier est révoquée, rouvrez l’application et reconnectez Google Agenda depuis le bouton prévu.

## Confidentialité

La ville, les coordonnées et l’état de connexion du calendrier sont stockés localement sur le téléphone. Les coordonnées sont envoyées à Open-Meteo pour obtenir la météo. Les événements sont lus directement par Android via son provider de calendrier, sans serveur intermédiaire.

## Vérifications

```bash
./gradlew assembleDebug
./gradlew lintDebug
```
