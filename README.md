# android

Widget Android qui affiche la RAM, le stockage, la batterie, la température CPU, le nom du réseau et les adresses IP.

## Utilisation

1. Compiler puis installer l’application sur un appareil Android 8.0 ou supérieur.
2. Maintenir l’écran d’accueil et ouvrir la section **Widgets**.
3. Ajouter le widget **Système complet**.

Le widget indique la RAM libre, l’espace de stockage libre, le niveau de batterie, la température CPU, le nom du Wi-Fi ou de l’opérateur mobile, ainsi que les adresses IP locale et publique. Pour afficher le SSID du Wi-Fi, active les services de localisation. Sur Android 10 et supérieur, appuie sur l’icône de rafraîchissement pour accorder la permission de localisation ; sur Android 11 et supérieur, sélectionne aussi **Toujours autoriser** dans les réglages de l’application si cela est demandé. L’IP publique nécessite une connexion Internet. Le widget se met à jour automatiquement toutes les 30 minutes.

## Compilation et vérifications

```bash
./gradlew testDebugUnitTest assembleDebug lintDebug
```
