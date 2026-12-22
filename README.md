# android

Widget météo et agenda Android écrit en Kotlin.

## Fonctionnalités

- Widget de style Google avec agenda à gauche, météo à droite et prévisions horaires en dessous.
- Fond en dégradé bleu et violet avec des coins arrondis.
- Prochain événement de l’agenda du téléphone, y compris Google Agenda synchronisé, avec autorisation de lecture.
- Choix de la ville au moment d’ajouter le widget ou dans l’application.
- Actualisation manuelle et périodique toutes les 30 minutes.
- Données météo fournies par Open-Meteo, sans clé API.

## Technique

- Kotlin et Android AppWidget avec `RemoteViews`.
- WorkManager pour les actualisations en arrière-plan.
- API Open-Meteo Geocoding et Forecast.
- `CalendarContract` pour le prochain événement de l’agenda.
- Variant Gradle `weather` pour un APK limité au widget météo et agenda.

## Vérification

```bash
./gradlew testWeatherDebugUnitTest
./gradlew lintWeatherDebug assembleWeatherDebug
```
