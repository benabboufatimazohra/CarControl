# Protocole Car Control (téléphone ⇄ voiture)

Liaison **Wi-Fi en UDP**. Par défaut la voiture (ESP32) crée son propre point d'accès
et écoute sur `192.168.4.1`, port `4210` (modifiables dans l'application).

- Un datagramme contient une ou plusieurs lignes de texte ASCII, terminées par `\n`.
- La voiture **répond à l'adresse et au port d'où viennent les datagrammes** du téléphone.

## Téléphone → voiture

| Message | Sens | Fréquence |
|---|---|---|
| `MOT <g> <d>` | Vitesse des moteurs gauche et droit, de `-100` (recule) à `100` (avance), en % | toutes les 100 ms en mode manuel |
| `MODE MANU` / `MODE LIGNE` / `MODE OBST` | Mode manuel, suivi de ligne, évitement d'obstacles | au changement + toutes les secondes |
| `PHARES 0\|1` | Phares éteints / allumés | au changement + toutes les secondes |
| `WARN 0\|1` | Feux de détresse | au changement + toutes les secondes |
| `KLAXON 0\|1` | Klaxon (1 tant que le bouton est appuyé) | au changement + toutes les secondes |
| `STOP` | Arrêt immédiat des moteurs (envoyé 2 fois) | bouton STOP, sortie de l'écran |
| `PING <n>` | Mesure de la latence | toutes les secondes |

Les états (mode, phares…) sont renvoyés chaque seconde car un datagramme UDP peut se perdre.

## Voiture → téléphone

| Message | Sens |
|---|---|
| `PONG <n>` | Réponse au `PING <n>` (même numéro) |
| `TEL dist=<cm> bat=<volts> g=<%> d=<%>` | Télémétrie, idéalement toutes les 200 ms. Toutes les clés sont facultatives. |

## Sécurité côté voiture (à faire dans le programme de l'ESP32)

- Si aucun message n'est reçu depuis **500 ms**, couper les moteurs (perte du Wi-Fi, téléphone verrouillé…).
- `STOP` coupe les moteurs et repasse en mode manuel.
