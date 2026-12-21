# android

Widgets Android écrits en Kotlin.

## Fonctionnalités

- Widget météo de style Google avec agenda à gauche, météo à droite et prévisions horaires en dessous.
- Prochain événement de l’agenda du téléphone, y compris Google Agenda synchronisé, avec autorisation de lecture.
- Widget TV séparé et scrollable avec les 26 chaînes TNT nationales, en indiquant le programme en cours et suivant.
- Variantes APK `full` avec tous les widgets et `tv` avec uniquement le widget TV.
- Choix de la ville au moment d’ajouter le widget météo ou dans l’application.
- Actualisation manuelle et périodique toutes les 30 minutes.
- Données météo fournies par Open-Meteo, sans clé API.
- Programme TV fourni par le guide ouvert Agence Buzzle, sans clé API.

## Technique

- Kotlin et Android AppWidget avec `RemoteViews`.
- WorkManager pour les actualisations en arrière-plan.
- API Open-Meteo Geocoding et Forecast.
- `CalendarContract` pour le prochain événement de l’agenda.
- Flux JSON XMLTV France pour le programme TV.
- Variants Gradle `full` et `tv`.

## Vérification

```bash
./gradlew testFullDebugUnitTest testTvDebugUnitTest
./gradlew lintFullDebug lintTvDebug
./gradlew assembleFullDebug assembleTvDebug
```
