# android

Widget Android qui affiche la RAM, le stockage, la batterie, la température CPU, le réseau et les adresses IP.

## Utilisation

1. Compiler puis installer l’application sur un appareil Android 8.0 ou supérieur.
2. Maintenir l’écran d’accueil et ouvrir la section **Widgets**.
3. Ajouter le widget **Système complet**.

Le widget indique la RAM libre, l’espace de stockage libre, le niveau de batterie, la température CPU, le réseau Wi-Fi ou mobile, ainsi que les adresses IP locale et publique. La température CPU dépend des zones thermiques exposées par l’appareil ; l’IP publique nécessite une connexion Internet. Le widget se met à jour lors de son ajout puis automatiquement toutes les 30 minutes. Appuie sur l’icône de rafraîchissement pour actualiser immédiatement les valeurs.

## Compilation et vérifications

```bash
./gradlew testDebugUnitTest assembleDebug lintDebug
```
