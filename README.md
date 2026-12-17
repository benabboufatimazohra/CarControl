<p align="center">
  <img src="docs/icone.svg" width="128" alt="Icône Car Control">
</p>

<h1 align="center">Car Control</h1>

<p align="center">
  <img src="https://img.shields.io/badge/statut-en%20cours-B56E4B" alt="Statut : en cours">
  <img src="https://img.shields.io/badge/Android-Java-BD4307" alt="Android Java">
  <img src="https://img.shields.io/badge/minSdk-24-412419" alt="minSdk 24">
</p>

> 🚧 **Projet en cours de développement.**

**Car Control** est une application Android (Java + vues XML) qui pilote une petite voiture
à base d'ESP32 en Wi-Fi.

## Écrans

- **Accueil** : adresse IP et port de la voiture (mémorisés), « Mode démo » pour essayer sans voiture.
- **Pilotage** (paysage, plein écran) :
  - joystick de conduite (vitesse + direction), boutons « Pivoter » sur place ;
  - modes **Manuel / Ligne / Obstacles** ;
  - distance mesurée par le capteur ultrason (jauge verte → orange → rouge) ;
  - vitesse des moteurs gauche et droit, limite de vitesse réglable ;
  - phares, warnings, klaxon et gros bouton **STOP** ;
  - état de la liaison, latence et tension de la batterie.

La voiture s'arrête dès qu'on quitte l'écran de pilotage. Le dialogue avec la voiture est décrit
dans [PROTOCOLE.md](PROTOCOLE.md).

## Palette

| Cuivre | Orange brûlé | Noir expresso | Brun profond | Brun moka | Taupe | Gris rosé |
|---|---|---|---|---|---|---|
| `#B56E4B` | `#BD4307` | `#140B0A` | `#412419` | `#553A2F` | `#8A7978` | `#C8B8B9` |

Toutes les couleurs sont dans `app/src/main/res/values/colors.xml`.

## Organisation du code

| Fichier | Rôle |
|---|---|
| `MainActivity` | Accueil et réglages de connexion |
| `ControlActivity` | Écran de pilotage |
| `ControlViewModel` | Garde la liaison, envoie les commandes toutes les 100 ms, lit la télémétrie |
| `JoystickView` | Joystick dessiné à la main (vue personnalisée) |
| `DriveMixer` | Joystick → vitesses des deux moteurs |
| `net/UdpCarLink` | Liaison Wi-Fi UDP |
| `net/DemoCarLink` | Fausse voiture pour le mode démo |
| `net/Protocol` | Écriture et lecture des messages |

## Lancer le projet

1. Ouvrir le dossier `CarControl` dans **Android Studio** (et non le dossier parent).
2. **Émulateur** : choisir un appareil virtuel, Run ▶, puis activer « Mode démo » sur l'accueil
   (l'émulateur ne peut pas joindre la vraie voiture).
3. **Téléphone** : activer les options développeur et le débogage USB, brancher le téléphone, Run ▶.
   Avec la voiture : connecter le téléphone au Wi-Fi de la voiture, puis « Connecter ».

Tests unitaires : `./gradlew test`.
