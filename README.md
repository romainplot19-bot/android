# Météo & Agenda — widget Android

Application Android native en Kotlin qui remplace le widget Google par un widget sombre affichant la météo et le prochain événement de Google Agenda.

## Fonctionnalités

- Météo actuelle avec température, description et icône.
- Ville recherchée manuellement ou position GPS automatique.
- Prochain événement parmi les calendriers sélectionnés de Google Agenda.
- Fond sombre, texte clair et widget redimensionnable.
- Mise à jour automatique toutes les 30 minutes lorsque le réseau est disponible.
- Mise à jour immédiate à l’ouverture de l’application ou à l’ajout du widget.

La météo est fournie par Open-Meteo, sans clé API. Google Agenda est lu en lecture seule via l’API Google Calendar.

## Prérequis

- Android Studio avec JDK 17 et Android SDK 35.
- Un téléphone Android 8.0 ou supérieur avec Google Play Services.
- Un compte Google configuré sur le téléphone pour Google Agenda.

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
2. Touchez **Connecter Google Agenda**.
3. Choisissez votre compte Google et acceptez l’accès en lecture seule à votre agenda.
4. Ajoutez le widget **Météo et agenda** depuis l’écran d’accueil du téléphone.

Pour remplacer l’ancien widget Google, supprimez d’abord celui-ci, puis ajoutez **Météo et agenda** depuis la liste des widgets.

Aucun secret OAuth ni clé privée n’est inclus dans le dépôt. Si Google signale une application non vérifiée, créez un projet Google Cloud, activez l’API Google Calendar, configurez l’écran de consentement OAuth et ajoutez votre compte Google comme utilisateur de test. Ne committez jamais les identifiants ou fichiers de clés.

## Mises à jour et batterie

Le widget utilise WorkManager pour actualiser la météo et l’événement toutes les 30 minutes. Android peut limiter ces exécutions en arrière-plan. Si le widget reste figé, ouvrez les réglages de l’application sur le téléphone et désactivez l’optimisation de la batterie pour **Météo & Agenda**.

Si l’autorisation Google expire, rouvrez l’application et reconnectez Google Agenda depuis le bouton prévu.

## Confidentialité

La ville, les coordonnées et le compte Google choisi sont stockés localement sur le téléphone. Les coordonnées sont envoyées à Open-Meteo pour obtenir la météo. Les données d’agenda sont demandées directement à Google via son API, sans serveur intermédiaire.

## Vérifications

```bash
./gradlew assembleDebug
./gradlew lintDebug
```
