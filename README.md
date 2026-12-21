# android

Widget météo Android écrit en Kotlin.

## Fonctionnalités

- Widget redimensionnable avec ville, température, conditions et vent.
- Choix de la ville au moment d’ajouter le widget ou dans l’application.
- Actualisation manuelle et périodique toutes les 30 minutes.
- Données météo fournies par Open-Meteo, sans clé API.

## Technique

- Kotlin et Android AppWidget avec `RemoteViews`.
- WorkManager pour les actualisations en arrière-plan.
- API Open-Meteo Geocoding et Forecast.

## Vérification

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
