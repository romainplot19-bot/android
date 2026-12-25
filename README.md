# Widget RER C — Saint-Chéron

Nouvelle application Android autonome qui affiche le prochain départ du RER C à la gare de **Saint-Chéron**, uniquement dans le sens **Paris / Invalides**. Les trains vers **Dourdan-la-Forêt** sont exclus.

Le widget utilise l’API officielle **Île-de-France Mobilités — Prochains passages (requête unitaire)** et s’actualise toutes les 15 minutes ainsi qu’au clic sur **Actualiser**.

## Configuration de la clé API

1. Créez un compte sur le [portail API Île-de-France Mobilités](https://portal.api.iledefrance-mobilites.fr/fr/) et souscrivez à l’API « Prochains passages — requête unitaire ».
2. Installez le APK et ouvrez l’application **Widget RER C**.
3. Saisissez votre clé API dans le champ prévu, puis touchez **Enregistrer la clé**.

La clé est enregistrée uniquement dans les préférences privées de l’application sur cet appareil. Elle n’est ni commitée ni incluse dans le APK. Sans clé API, le widget affiche une erreur de configuration au lieu d’essayer d’accéder à l’API.

## Paramètres RER C

- Gare : `STIF:StopArea:SP:47952:` (Saint-Chéron)
- Ligne : `STIF:Line::C01727:` (RER C)
- Endpoint : `https://prim.iledefrance-mobilites.fr/marketplace/stop-monitoring`

Le parser conserve les passages de la ligne RER C dont la destination ou la direction ne contient pas « Dourdan », ignore les passages annulés ou passés, puis sélectionne le départ le plus proche.

La disponibilité des données temps réel dépend du périmètre publié par Île-de-France Mobilités. Les données sont soumises à la licence ODbL.

## Compilation et tests

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug assembleDebug
```

Le APK de debug est généré dans `app/build/outputs/apk/debug/app-debug.apk`.

## Installation du widget

Installez le APK sur un téléphone Android, ouvrez l’application pour saisir votre clé API, puis ajoutez le widget **Prochain RER C — Saint-Chéron** depuis la liste des widgets de l’écran d’accueil.
