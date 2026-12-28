# android

Widget Android affichant l’évolution sur un mois du CAC 40, du MSCI World et du FTSE 100, avec la valeur et la variation du jour.

## Indices

- CAC 40 : `^FCHI`
- MSCI World : `^990100-USD-STRD`
- FTSE 100 : `^FTSE`

Les données sont récupérées depuis l’endpoint chart public de Yahoo Finance. Elles peuvent être différées et ce endpoint non officiel peut être indisponible. Le widget conserve le dernier cache valide et permet d’actualiser manuellement en touchant son fond.

## Build

```bash
./gradlew testDebugUnitTest assembleDebug
```

Après installation de l’APK, ajouter le widget **Indices marché** depuis les widgets de l’écran d’accueil Android.
