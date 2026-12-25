# Widget RER C — Saint-Chéron

Application Android autonome qui affiche le prochain départ du RER C à la gare de **Saint-Chéron**, uniquement dans le sens **Paris / Invalides**. Les trains vers **Dourdan-la-Forêt** sont exclus.

Le widget utilise les **horaires publics GTFS d’Île-de-France Mobilités**. Ce sont des horaires théoriques : aucune clé API n’est nécessaire, mais les retards et perturbations en temps réel ne sont pas pris en compte.

## Données publiques

- Source : [GTFS Datahub Île-de-France Mobilités](https://data.iledefrance-mobilites.fr/explore/dataset/offre-horaires-tc-gtfs-idfm/information/)
- Fichier GTFS : [IDFM-gtfs.zip](https://eu.ftp.opendatasoft.com/stif/GTFS/IDFM-gtfs.zip)
- Gare : `IDFM:monomodalStopPlace:47952` (Saint-Chéron)
- Ligne : `IDFM:C01727` (RER C)

Le fichier `app/src/main/assets/rer_c_departures.json` contient les prochains départs calculés pour les 30 prochains jours. Le widget sélectionne le départ futur le plus proche et fonctionne hors ligne.

## Mise à jour des horaires

Pour régénérer les horaires à partir d’un nouveau GTFS public :

```bash
python3 scripts/generate_schedule.py IDFM-gtfs.zip app/src/main/assets/rer_c_departures.json
```

## Compilation et tests

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug assembleDebug
```

Le APK de debug est généré dans `app/build/outputs/apk/debug/app-debug.apk`.

## Installation du widget

Installez le APK sur un téléphone Android, puis ajoutez le widget **Prochain RER C — Saint-Chéron** depuis la liste des widgets de l’écran d’accueil.
