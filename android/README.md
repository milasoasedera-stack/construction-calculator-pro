# Construction Calculator Pro — application Android native

Version Android native de la calculatrice : même affichage et même logique que le site
(`index.html`, `style.css`, `app.js`), sans WebView.

## Pourquoi c'est léger

- **Aucune WebView, aucune bibliothèque** : ni AndroidX, ni Compose, ni Material.
  Seulement le SDK Android et la bibliothèque standard Kotlin, réduite par R8.
- **Une seule `Activity`.** Les touches, l'écran, les fenêtres et les thèmes sont dessinés
  directement (`Canvas`, `Paint`), sans fichiers XML de mise en page.
- **Rien n'est demandé** : pas d'Internet, pas de permission.
- APK release : **304 Ko**, dont 210 Ko pour les 7 captures du guide. Aucune permission.

## Structure

```
android/
├── engine/   Moteur de calcul en Kotlin pur (port fidèle de app.js), testé sur JVM
│   └── src/test/…/WebParityTest.kt  849 séquences de touches enregistrées sur le site,
│                                     rejouées : l'affichage doit être identique
└── app/      Interface Android
    ├── MainActivity.kt     assemblage, sauvegarde (mêmes clés que localStorage), plein écran
    ├── CalcLayout.kt       mise en page portrait / paysage / tablette (comme style.css)
    ├── KeyButton.kt        une touche (couleurs, dégradés, ombre, petite inscription SHIFT)
    ├── MainDisplayView.kt  ligne principale avec curseur clignotant
    ├── ThemeSpec.kt        les 6 thèmes (light, default, emerald, nature, horror, rose)
    ├── Overlays.kt         Bienvenue, À propos, Historique, visionneuse d'image
    └── HelpContent.kt      guide d'utilisation (18 sections, captures, schémas)
```

## Compiler

Il faut le JDK 17 ou plus récent et le SDK Android (plateforme 36). Le plus simple est
d'ouvrir le dossier `android/` dans Android Studio, puis **Build › Build APK(s)**.

En ligne de commande :

```bash
cd android
echo "sdk.dir=/chemin/vers/Android/Sdk" > local.properties
./gradlew :engine:test        # vérifie le moteur contre le site
./gradlew :app:testDebugUnitTest  # captures d'écran (Robolectric) dans app/build/screenshots
./gradlew assembleRelease     # APK : app/build/outputs/apk/release/app-release.apk
```

Sans clé de signature, l'APK release est signé avec la clé de debug : il s'installe pour
des tests, mais il ne convient pas au Play Store. Pour publier :

1. Créez une clé :
   ```bash
   keytool -genkey -v -keystore ccp.jks -keyalg RSA -keysize 2048 -validity 10000 -alias ccp
   ```
2. Créez `android/keystore.properties` avec ce contenu (ce fichier n'est jamais commité) :
   ```
   storeFile=../ccp.jks
   storePassword=...
   keyAlias=ccp
   keyPassword=...
   ```

## Ce qui diffère du site

- **Pas de bouton « Installer »** : l'application est déjà installée.
- **Exporter** (historique) ouvre le sélecteur de fichiers d'Android, au lieu d'un téléchargement.
- **SHIFT** reste rouge quand il est actif, dans tous les thèmes. Sur le site, certains thèmes
  le laissaient sans changement.
- **Lisibilité** : dans le thème clair, l'historique et la croix de fermeture sont lisibles.
  Dans le thème rose, le texte juridique est lisible.
