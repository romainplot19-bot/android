# Linky Widget

Application Android qui affiche la dernière puissance moyenne consommée sur un pas de 30 minutes via [Conso API](https://conso.boris.sh/documentation/).

## Fonctionnalités

- Widget de consommation sur l’écran d’accueil.
- Affichage de la dernière moyenne de puissance sur 30 minutes et de son horodatage.
- Actualisation manuelle depuis le widget ou l’application.
- Rafraîchissement automatique quotidien vers 9 h, les données Enedis étant disponibles à J+1.
- Token Conso API chiffré dans le Keystore Android via EncryptedSharedPreferences.

## Configuration

1. Dans votre compte Enedis, activez « Enregistrement de la consommation horaire » et « Collecte de ma consommation horaire ».
2. Créez un token personnel sur [Conso API](https://conso.boris.sh/).
3. Installez l’application sur un appareil Android 6.0 ou supérieur.
4. Saisissez votre PRM à 14 chiffres et votre token Conso API.
5. Enregistrez la configuration puis actualisez.
6. Ajoutez le widget « Consommation 30 min » depuis les widgets de l’écran d’accueil.

## Attention

Conso API est un service tiers open-source qui fait office d’intermédiaire entre votre compte Enedis et l’API Enedis. Les données ne sont pas temps réel : elles sont généralement disponibles le lendemain. Le token est stocké chiffré sur votre appareil et transmis uniquement à Conso API pour authentifier vos requêtes.

## Compilation

```bash
./gradlew testDebugUnitTest assembleDebug lintDebug
```

## Sources

- [Conso API](https://conso.boris.sh/documentation/)
- [Accéder aux données fournies par Enedis](https://www.enedis.fr/acceder-aux-donnees-fournies-par-enedis)
