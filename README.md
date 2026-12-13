# Lumen TV

Application Android TV native, sans publicité, pour Chromecast avec Google TV 4K et tout appareil Android TV / Google TV.
Kotlin · Jetpack Compose for TV · Media3 (ExoPlayer) · MVVM.

Sources vidéo autorisées : **PeerTube** (API publique, instance au choix) et un **catalogue personnel** en JSON
(tes vidéos HLS, DASH ou MP4, ou des vidéos sous licence libre). Aucun flux YouTube n'est extrait.

## Fonctionnalités

- Accueil : bandeau « À la une », Reprendre la lecture, Tendances, Recommandées, Dernières vidéos, rangées du catalogue.
- Barre latérale : Accueil, Recherche, Abonnements, Bibliothèque, Historique, Favoris, Réglages.
- Recherche : clavier Android TV, recherche vocale, suggestions en direct et recherches récentes, résultats paginés.
- Page vidéo : Lecture / Reprendre / Recommencer, Favori, S'abonner, Voir la chaîne.
- Lecteur Media3 plein écran : HLS/DASH adaptatif jusqu'en 4K, choix de la qualité, sous-titres, pistes audio,
  reprise automatique, ±10 s (accélère si on maintient), touches média, nouvelle tentative automatique en cas de coupure.
- Historique, favoris et abonnements stockés uniquement sur la TV.

## Compiler l'APK

### Option A : Android Studio (recommandé)
1. Installe Android Studio (inclut JDK et SDK Android) : https://developer.android.com/studio
2. *File › Open* → choisis ce dossier. Laisse Gradle synchroniser (première fois : quelques minutes).
3. *Build › Build App Bundle(s) / APK(s) › Build APK(s)*.
4. APK généré : `app/build/outputs/apk/debug/app-debug.apk`.

### Option B : ligne de commande
```bash
# Nécessite JDK 17+ et la variable ANDROID_HOME (ou un fichier local.properties avec sdk.dir=...)
./gradlew assembleDebug          # Windows : gradlew.bat assembleDebug
```

### Option C : GitHub Actions (sans rien installer)
Pousse ce dossier dans un dépôt GitHub : le workflow `.github/workflows/build-apk.yml` compile l'APK
et le publie dans l'onglet *Actions* (artefact `lumen-tv-debug-apk`).

### Version release
`./gradlew assembleRelease` produit un APK optimisé (R8). Il est signé avec la clé debug par défaut ;
pour une vraie clé, crée un keystore (*Build › Generate Signed App Bundle / APK*) et remplace `signingConfig`
dans `app/build.gradle.kts`.

## Installer sur la Chromecast avec Google TV 4K

1. **Mode développeur** : *Paramètres › Système › À propos* → appuie 7 fois sur *Build du système d'exploitation Android TV*.
2. **Débogage** : *Paramètres › Système › Options pour les développeurs* → active *Débogage USB*.
3. **Adresse IP** : *Paramètres › Réseau et Internet* → ton Wi-Fi → note l'adresse IP.
4. Sur ton ordinateur (même Wi-Fi), avec `adb` (fourni par Android Studio ou les *platform-tools*) :
   ```bash
   adb connect 192.168.1.42:5555        # remplace par l'IP de la Chromecast
   # Accepte « Autoriser le débogage » sur la TV (coche « Toujours autoriser »)
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
   Si le port 5555 ne répond pas (Google TV récent) : *Options pour les développeurs › Débogage sans fil ›
   Associer l'appareil avec un code*, puis `adb pair IP:PORT` (code affiché), puis `adb connect IP:PORT`.
5. L'app « Lumen TV » apparaît dans *Vos applications* sur l'accueil Google TV.

Sans ordinateur : installe *Downloader* ou *Send Files to TV* depuis le Play Store de la TV,
autorise l'installation d'applications inconnues pour cette app, puis ouvre l'APK.

## Ajouter tes vidéos (catalogue personnel)

Héberge un fichier `catalog.json` (même format que `app/src/main/assets/catalog.json`) et indique son URL dans
*Réglages › Catalogue personnel*. Champs d'une vidéo : `id`, `title`, `streamUrl`, `type` (`HLS`, `DASH` ou
`PROGRESSIVE`), et en option `description`, `thumbnailUrl`, `durationSec`, `channelId`, `publishedAt`,
`subtitles` (`url`, `language`, `label`). Les rangées de l'accueil se définissent dans `shelves`.

## Architecture

```
ui (Compose for TV)  →  ViewModels (StateFlow)  →  VideoRepository / LibraryStore
                                                     ↓
                                   VideoSource (PeerTubeSource, CatalogSource, …)
```

Ajouter une source = implémenter `data/source/VideoSource.kt` puis l'ajouter à la liste dans `LumenApp.kt` (AppContainer).
