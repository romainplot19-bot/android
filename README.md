# android

Application Android de romainplot19-bot.

## Widget de consommation d’eau

L’application affiche la dernière consommation reçue d’HTTP Request Shortcuts dans un widget Android. Elle ne contient aucun identifiant Veolia.

### Configurer HTTP Request Shortcuts

1. Créez un shortcut HTTP qui récupère votre consommation Veolia.
2. Dans la section **Run on Success**, utilisez le script JavaScript suivant en adaptant `data.consumption` au champ de votre réponse :

```js
const data = JSON.parse(response.body);
sendIntent({
  type: 'broadcast',
  action: 'com.romainplot19.water.action.CONSUMPTION_UPDATED',
  packageName: 'com.romainplot19.water',
  extras: [
    { name: 'consumption', type: 'double', value: data.consumption },
    { name: 'unit', type: 'string', value: 'm³' },
    { name: 'timestamp', type: 'long', value: Date.now() }
  ]
});
```

3. Ouvrez l’application **Eau Veolia**, collez le lien profond du shortcut — disponible via le menu du shortcut puis **Show Info** — et appuyez sur **Actualiser via HTTP Shortcuts**.
4. Ajoutez le widget **Eau Veolia** depuis les widgets de l’écran d’accueil. Un appui sur le widget ouvre l’application.

### Tester la réception d’une mesure

```bash
adb shell am broadcast -a com.romainplot19.water.action.CONSUMPTION_UPDATED -n com.romainplot19.water/.WaterConsumptionReceiver --ef consumption 12.34 --es unit m³ --el timestamp 1730000000000
```

### Vérifier le projet

```bash
./gradlew testDebugUnitTest assembleDebug
```
