# android

Widget Android qui affiche la RAM et l’espace de stockage interne disponibles.

## Utilisation

1. Compiler puis installer l’application sur un appareil Android 8.0 ou supérieur.
2. Maintenir l’écran d’accueil et ouvrir la section **Widgets**.
3. Ajouter le widget **RAM et stockage**.

Le widget indique la RAM disponible et l’espace libre de la partition de stockage interne. Il se met à jour lors de son ajout puis automatiquement toutes les 30 minutes. Appuie sur l’icône de rafraîchissement pour actualiser immédiatement les valeurs.

## Compilation et vérifications

```bash
./gradlew testDebugUnitTest assembleDebug lintDebug
```
