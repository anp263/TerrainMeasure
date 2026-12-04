# TerrainMeasure

Application Android libre pour mesurer la surface d'un terrain en marchant
autour de son périmètre. Enregistre les points GPS, calcule la surface
(formule de laçage) et permet l'export en CSV, KML et KMZ.

## Licence

Ce projet est distribué sous licence GNU General Public License v3.0.
Voir le fichier `LICENSE` pour le texte complet.

## État du projet

En cours de développement. Ce code a été écrit avec l'assistance d'outils
d'IA (DeepSeek) et relu par un mainteneur humain avant chaque commit.

## Prérequis

- Java 17
- Android SDK (API 35)
- Gradle 8.10.2 (via le wrapper `./gradlew`)

## Compilation

```bash
./gradlew assembleDebug
