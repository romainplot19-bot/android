# Atome Widget

Application Android qui affiche la puissance instantanée d’un compteur Linky via le service TotalEnergies Conso Live.

## Fonctionnalités

- Widget de puissance instantanée sur l’écran d’accueil.
- Actualisation manuelle depuis le widget ou l’application.
- Rafraîchissement périodique toutes les 15 minutes lorsque le réseau est disponible.
- Identifiants chiffrés dans le Keystore Android via EncryptedSharedPreferences.
- Affichage de la puissance souscrite et de l’état de connexion de la clé Atome.

## Configuration

1. Installer l’application sur un appareil Android 6.0 ou supérieur.
2. Ouvrir l’application et saisir votre e-mail TotalEnergies, votre mot de passe, votre `user_id` et votre référence client `account_id`.
3. Enregistrer la configuration puis actualiser.
4. Ajouter le widget « Puissance instantanée » depuis les widgets de l’écran d’accueil.

Le `user_id` et le `account_id` sont ceux utilisés par l’intégration KeyAtome. Leur récupération peut demander des étapes supplémentaires décrites dans le README de ce projet.

## Attention

L’API Atome utilisée ici est non documentée et non officielle. Elle peut changer ou cesser de fonctionner sans préavis. Les identifiants sont nécessaires uniquement sur votre appareil et ne sont pas transmis à un serveur tiers par cette application.

Le service temps réel nécessite une [clé Conso Live](https://www.totalenergies.fr/particuliers/nos-services/mieux-consommer/consolive) branchée sur le compteur Linky.

## Compilation

```bash
./gradlew testDebugUnitTest assembleDebug
```

## Sources

- [TotalEnergies Conso Live](https://www.totalenergies.fr/particuliers/nos-services/mieux-consommer/consolive)
- [KeyAtome](https://github.com/jugla/keyatome)
- [pyKeyAtome](https://github.com/jugla/pyKeyAtome)
