# android

Widget météo Android écrit en Kotlin.

## Fonctionnalités

- Widget redimensionnable de style Google avec ville, grande température, icône, conditions, vent et prévisions horaires.
- Prochain événement de l’agenda du téléphone, y compris Google Agenda synchronisé, avec autorisation de lecture.
- Choix de la ville au moment d’ajouter le widget ou dans l’application.
- Actualisation manuelle et périodique toutes les 30 minutes.
- Données météo fournies par Open-Meteo, sans clé API.

## Technique

- Kotlin et Android AppWidget avec `RemoteViews`.
- WorkManager pour les actualisations en arrière-plan.
- API Open-Meteo Geocoding et Forecast.
- `CalendarContract` pour le prochain événement de l’agenda.

## Vérification

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
