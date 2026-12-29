# Rallye 3D Android

Jeu de rallye arcade 3D realise avec Unity 2022.3 LTS et le pipeline integre. La piste, la voiture et les decorations sont generees par code, sans asset externe.

## Commandes

- `<` et `>` : direction
- `GAZ` : acceleration
- `FREIN` : frein, puis marche arriere a l arret
- `RECOMMENCER` : nouveau tour

Au clavier, utiliser les fleches ou ZQSD. Espace ou Entree recommence le tour.

## Lancer le projet

1. Installer Unity Hub et Unity 2022.3 LTS avec Android Build Support.
2. Ouvrir ce dossier dans Unity.
3. Ouvrir `Assets/Scenes/Main.unity`, puis cliquer sur Play.

## Build Android

1. Dans Unity, ouvrir File > Build Settings > Android, puis cliquer sur Switch Platform.
2. Verifier que le bundle identifier est `com.romainplot19.rallye3d`.
3. Choisir Build App Bundle pour un AAB, ou Build And Run pour tester sur un appareil.

Le script `Assets/Editor/AndroidProjectSetup.cs` definit le nom et l identifiant du projet. Sur mobile, le jeu force l orientation paysage et le plein ecran.

## Regles

Les checkpoints doivent etre franchis dans l ordre. Le prochain checkpoint est vert. Une sortie de piste prolongee replace la voiture sur la route. Le chrono s arrete au dernier checkpoint.
